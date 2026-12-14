package com.respira.financas;

import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Conversa com o assistente local. Persistente entre trocas de aba. */
final class ChatPage extends Page {
    private final Assistant bot;
    private LinearLayout list;
    private ScrollView scroll;
    private EditText input;
    private ImageView actionIcon;
    private LocalDate lastDay;

    ChatPage(MainActivity a) {
        super(a);
        bot = new Assistant(db);
    }

    @Override
    void reload() {
        if (host.getChildCount() == 0) host.addView(create(), -1, -1);
    }

    @Override
    View create() {
        LinearLayout col = Ui.col(a);

        // cabeçalho
        LinearLayout h = Ui.row(a);
        h.setPadding(dp(20), dp(14), dp(10), dp(14));
        h.addView(Ui.iconBox(a, R.drawable.ic_leaf, Ui.ACCENT, Ui.ACCENT_SOFT, 38, 13, 19, Ui.ACCENT_BORDER));
        LinearLayout hc = Ui.col(a);
        hc.setPadding(dp(12), 0, 0, 0);
        hc.addView(Ui.text(a, "Conversa com o Respira", 15, Ui.TEXT, 2));
        LinearLayout st = Ui.row(a);
        st.setPadding(0, dp(3), 0, 0);
        View dot = new View(a);
        dot.setBackground(Ui.shape(Ui.ACCENT, 3, 0));
        st.addView(dot, new LinearLayout.LayoutParams(dp(6), dp(6)));
        TextView sub = Ui.text(a, "No aparelho · sem internet, seus dados", 11.5f, Ui.MUTED, 0);
        sub.setPadding(dp(6), 0, 0, 0);
        st.addView(sub);
        hc.addView(st);
        h.addView(hc, Ui.lpw());
        h.addView(Ui.iconButton(a, R.drawable.ic_trash, Ui.MUTED, "Limpar conversa", () ->
                Form.confirm(a, "Limpar conversa?", "Só as mensagens são apagadas. Seus lançamentos e o que eu sei sobre você continuam.", "Limpar", () -> {
                    db.clearChat();
                    list.removeAllViews();
                    lastDay = null;
                    welcome();
                })));
        col.addView(h);
        col.addView(Ui.divider(a));

        // mensagens
        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        list = Ui.col(a);
        list.setPadding(dp(20), dp(14), dp(20), dp(14));
        scroll.addView(list);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        // sugestões
        LinearLayout sug = Ui.row(a);
        sug.setPadding(dp(20), 0, dp(12), 0);
        for (String s : new String[]{"Quanto posso gastar hoje?", "O que vence", "Dicas para poupar", "Resumo do mês", "O que você sabe de mim?"}) {
            TextView c = Ui.chip(a, s, false);
            Ui.onClick(c, () -> send(s));
            sug.addView(c, Ui.chipLp());
        }
        col.addView(Ui.hscroll(a, sug), Ui.mt(10));

        // campo
        LinearLayout ir = Ui.row(a);
        ir.setPadding(dp(20), dp(10), dp(20), dp(12));
        FrameLayout field = new FrameLayout(a);
        field.setBackground(Ui.shape(Ui.SURFACE, 25, 0x14FFFFFF));
        input = new EditText(a);
        input.setHint("Escreva ou fale o que gastou...");
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        input.setBackground(null);
        input.setPadding(dp(18), dp(12), dp(18), dp(12));
        input.setMaxLines(4);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setRawInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_SEND || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                sendInput();
                return true;
            }
            return false;
        });
        field.addView(input, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, -2, 1);
        fp.rightMargin = dp(10);
        field.setMinimumHeight(dp(50));
        ir.addView(field, fp);

        FrameLayout btn = new FrameLayout(a);
        btn.setBackground(Ui.ripple(Ui.ACCENT, 25, 0));
        actionIcon = new ImageView(a);
        actionIcon.setImageResource(R.drawable.ic_mic);
        actionIcon.setColorFilter(Ui.ON_ACCENT);
        btn.addView(actionIcon, new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER));
        btn.setContentDescription("Gravar áudio ou enviar");
        Ui.onClick(btn, () -> {
            if (input.getText().toString().trim().isEmpty()) a.startSpeech();
            else sendInput();
        });
        ir.addView(btn, new LinearLayout.LayoutParams(dp(50), dp(50)));
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}

            public void onTextChanged(CharSequence s, int st, int b, int c) {}

            public void afterTextChanged(Editable s) {
                boolean empty = s.toString().trim().isEmpty();
                actionIcon.setImageResource(empty ? R.drawable.ic_mic : R.drawable.ic_send);
                btn.setContentDescription(empty ? "Gravar áudio" : "Enviar");
            }
        });
        col.addView(ir);

        // histórico
        List<String[]> hist = db.chat(150);
        if (hist.isEmpty()) welcome();
        else for (String[] m : hist) addBubble("user".equals(m[0]), m[1], Long.parseLong(m[2]));
        scrollDown();
        return col;
    }

    private void welcome() {
        for (String s : bot.help(new Assistant.Reply()).texts) botSay(s);
    }

    private void sendInput() {
        String s = input.getText().toString().trim();
        if (s.isEmpty()) return;
        input.setText("");
        send(s);
    }

    void send(String text) {
        if (list == null) {
            host.addView(create(), -1, -1);
        }
        text = text.trim();
        if (text.isEmpty()) return;
        db.addChat("user", text);
        addBubble(true, text, System.currentTimeMillis());
        Assistant.Reply r;
        try {
            r = bot.handle(text);
        } catch (Exception e) {
            r = new Assistant.Reply().say("Não entendi direito. Pode falar de outro jeito? Ex.: \"gastei 50 no mercado\".");
        }
        for (String s : r.texts) botSay(s);
        if (r.proposal != null) {
            if (a.prefs.getBoolean("confirmar", true)) addProposal(r.proposal);
            else {
                botSay(bot.commit(r.proposal));
                a.dataChanged();
            }
        }
        scrollDown();
    }

    private void botSay(String s) {
        db.addChat("bot", s);
        addBubble(false, s, System.currentTimeMillis());
    }

    private void addDaySeparator(long ts) {
        LocalDate d = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate();
        if (d.equals(lastDay)) return;
        lastDay = d;
        TextView t = Ui.text(a, Money.dayLabel(d).toUpperCase(Money.BR), 10.5f, Ui.MUTED, 2);
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(12), dp(4), dp(12), dp(4));
        t.setBackground(Ui.shape(Ui.SURFACE, 10, 0));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        p.topMargin = dp(list.getChildCount() == 0 ? 0 : 10);
        p.bottomMargin = dp(4);
        list.addView(t, p);
    }

    private void addBubble(boolean user, String text, long ts) {
        addDaySeparator(ts);
        TextView t = Ui.text(a, user ? text : Ui.rich(text), 14, user ? Ui.ON_LIGHT : Ui.TEXT2, user ? 1 : 0);
        t.setLineSpacing(0, 1.3f);
        t.setPadding(dp(15), dp(11), dp(15), dp(11));
        float r = 20, s = 6;
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(user ? Ui.LIGHT : Ui.SURFACE);
        if (!user) g.setStroke(Math.max(1, dp(1)), Ui.BORDER);
        float R = dp(r), S = dp(s);
        g.setCornerRadii(user ? new float[]{R, R, R, R, S, S, R, R} : new float[]{R, R, R, R, R, R, S, S});
        t.setBackground(g);
        t.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.78f));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.gravity = user ? Gravity.END : Gravity.START;
        p.topMargin = dp(12);
        list.addView(t, p);
    }

    private void addProposal(Assistant.Proposal pr) {
        LinearLayout card = Ui.col(a);
        card.setBackground(Ui.shape(Ui.ACCENT_SOFT, 20, Ui.ACCENT_BORDER));
        card.setPadding(dp(15), dp(15), dp(15), dp(13));
        LinearLayout top = Ui.row(a);
        top.addView(Ui.iconBox(a, Ui.catIcon(pr.category, pr.income), Ui.ACCENT, Ui.ACCENT_TINT, 36, 13, 18, 0));
        LinearLayout tc = Ui.col(a);
        tc.setPadding(dp(11), 0, dp(8), 0);
        tc.addView(Ui.oneLine(Ui.text(a, pr.title, 14, Ui.TEXT, 2)));
        TextView sub = Ui.text(a, pr.subtitle, 11.5f, Ui.SUB, 0);
        sub.setPadding(0, dp(2), 0, 0);
        tc.addView(sub);
        top.addView(tc, Ui.lpw());
        top.addView(Ui.serif(a, Money.num(pr.amount), 19, Ui.TEXT));
        card.addView(top);

        LinearLayout btns = Ui.row(a);
        TextView status = Ui.text(a, "Nada é salvo sem você tocar em confirmar.", 11, 0xFF91A9A4, 0);
        Runnable done = () -> {
            btns.removeAllViews();
            TextView ok = Ui.text(a, "✓  Salvo", 13, Ui.ACCENT, 2);
            ok.setPadding(0, dp(4), 0, 0);
            btns.addView(ok);
            status.setVisibility(View.GONE);
        };
        TextView confirm = Ui.smallButton(a, "Confirmar", true, () -> {
            String msg = bot.commit(pr);
            done.run();
            a.dataChanged();
            botSay(msg);
            scrollDown();
        });
        btns.addView(confirm, Ui.lpw());
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-2, -2);
        ep.leftMargin = dp(8);
        btns.addView(Ui.smallButton(a, "Editar", false, () -> edit(pr, done)), ep);
        card.addView(btns, Ui.mt(13));
        status.setPadding(0, dp(10), 0, 0);
        card.addView(status);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams((int) (a.getResources().getDisplayMetrics().widthPixels * 0.78f), -2);
        p.gravity = Gravity.START;
        p.topMargin = dp(12);
        list.addView(card, p);
    }

    private void edit(Assistant.Proposal pr, Runnable done) {
        Runnable after = () -> {
            done.run();
            botSay(bot.afterSaveText(pr));
            scrollDown();
        };
        switch (pr.kind) {
            case Assistant.Proposal.BILL:
                BillsPage.edit(a, pr.bill, after);
                break;
            case Assistant.Proposal.PURCHASE:
                DebtsPage.edit(a, pr.purchase, after);
                break;
            case Assistant.Proposal.PAY_BILL:
                BillsPage.pay(a, pr.bill, () -> {
                    done.run();
                    scrollDown();
                });
                break;
            case Assistant.Proposal.PAY_INST:
                DebtsPage.payInstallment(a, pr.purchase, () -> {
                    done.run();
                    scrollDown();
                });
                break;
            default:
                a.push(new TxEditorPage(a, pr.tx, after));
                break;
        }
    }

    private void scrollDown() {
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }
}
