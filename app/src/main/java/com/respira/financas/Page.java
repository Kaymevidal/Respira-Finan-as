package com.respira.financas;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Uma tela. Reconstrói o conteúdo em reload() quando os dados mudam. */
abstract class Page {
    final MainActivity a;
    final Db db;
    final FrameLayout host;
    LinearLayout body;

    Page(MainActivity a) {
        this.a = a;
        this.db = Db.get(a);
        host = new FrameLayout(a);
        host.setBackgroundColor(Ui.BG);
        host.setClickable(true);
    }

    View view() {
        reload();
        return host;
    }

    void reload() {
        host.removeAllViews();
        View v;
        try {
            v = create();
        } catch (RuntimeException e) {
            // nunca deixar uma tela derrubar o app: mostra a recuperação com acesso ao backup
            v = recovery(e);
        }
        host.addView(v, -1, -1);
    }

    /** Tela mostrada quando outra tela falha ao montar (ex.: dado inválido no banco). */
    private View recovery(RuntimeException e) {
        android.widget.ScrollView sv = new android.widget.ScrollView(a);
        android.widget.LinearLayout c = Ui.col(a);
        c.setPadding(dp(24), dp(40), dp(24), dp(24));
        sv.addView(c);
        c.addView(Ui.text(a, "Não consegui abrir esta tela", 20, Ui.TEXT, 2));
        android.widget.TextView msg = Ui.text(a, "Algum dado salvo impediu a montagem da tela. Seus dados não foram apagados. "
                + "Faça um backup agora e, se o problema continuar, confira os últimos lançamentos no Extrato.", 14, Ui.SUB, 0);
        msg.setLineSpacing(0, 1.25f);
        c.addView(msg, Ui.mt(10));
        c.addView(Ui.button(a, "Fazer backup", true, () ->
                a.createDocument("application/octet-stream", "respira-backup-" + MainActivity.fileStamp() + ".db", MainActivity.REQ_BACKUP)), Ui.mt(24));
        c.addView(Ui.button(a, "Exportar CSV", false, () ->
                a.createDocument("text/csv", "respira-" + MainActivity.fileStamp() + ".csv", MainActivity.REQ_EXPORT)), Ui.mt(10));
        c.addView(Ui.button(a, "Abrir o Extrato", false, () -> a.push(new StatementPage(a))), Ui.mt(10));
        android.widget.TextView detail = Ui.text(a, "Detalhe técnico: " + e.getClass().getSimpleName()
                + (e.getMessage() != null ? ": " + e.getMessage() : ""), 11.5f, Ui.MUTED, 0);
        c.addView(detail, Ui.mt(20));
        return sv;
    }

    abstract View create();

    static int dp(float v) {
        return Ui.dp(v);
    }

    /** Moldura de subtela: voltar, título, ação opcional e corpo rolável em {@link #body}. */
    View frame(String title, int actionIcon, String actionDesc, Runnable action) {
        LinearLayout col = Ui.col(a);
        LinearLayout h = Ui.row(a);
        h.setPadding(dp(6), dp(10), dp(10), dp(6));
        h.addView(Ui.iconButton(a, R.drawable.ic_back, Ui.SUB, "Voltar", a::pop));
        TextView tt = Ui.text(a, title, 18, Ui.TEXT, 2);
        tt.setPadding(dp(4), 0, 0, 0);
        h.addView(Ui.oneLine(tt), Ui.lpw());
        if (actionIcon != 0) h.addView(Ui.iconButton(a, actionIcon, Ui.ACCENT, actionDesc, action));
        col.addView(h);
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        body = Ui.col(a);
        body.setPadding(dp(20), dp(6), dp(20), dp(28));
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    TextView emptyText(String s) {
        TextView t = Ui.text(a, s, 13.5f, Ui.MUTED, 0);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.3f);
        t.setPadding(dp(12), dp(28), dp(12), dp(28));
        return t;
    }

    /** Lista de lançamentos agrupada por dia, como no extrato do protótipo. */
    void addTxGroups(LinearLayout into, List<Db.Tx> list) {
        Map<Long, String> names = db.accountNames();
        boolean multi = names.size() > 1;
        int i = 0;
        boolean firstGroup = true;
        while (i < list.size()) {
            String date = list.get(i).date;
            int j = i;
            long net = 0;
            while (j < list.size() && list.get(j).date.equals(date)) {
                net += list.get(j).signed();
                j++;
            }
            LinearLayout gh = Ui.row(a);
            gh.setPadding(0, dp(firstGroup ? 8 : 10), 0, dp(6));
            if (!firstGroup) gh.setBackground(topLine());
            gh.addView(Ui.label(a, Money.dayLabel(LocalDate.parse(date))), Ui.lpw());
            gh.addView(Ui.text(a, (net >= 0 ? "+ " : "− ") + Money.brl(Math.abs(net)), 11.5f, Ui.MUTED, 0));
            into.addView(gh);
            for (int k = i; k < j; k++) into.addView(txRow(list.get(k), k > i, multi ? names.get(list.get(k).accountId) : null));
            i = j;
            firstGroup = false;
        }
    }

    private android.graphics.drawable.Drawable topLine() {
        android.graphics.drawable.GradientDrawable line = new android.graphics.drawable.GradientDrawable();
        line.setColor(Ui.LINE);
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{line});
        ld.setLayerHeight(0, Math.max(1, dp(1)));
        ld.setLayerGravity(0, Gravity.TOP);
        return ld;
    }

    View txRow(Db.Tx t, boolean line, String accountName) {
        LinearLayout r = Ui.row(a);
        r.setMinimumHeight(dp(58));
        r.setPadding(0, dp(8), 0, dp(8));
        if (line) r.setBackground(topLine());
        boolean in = t.in();
        r.addView(Ui.iconBox(a, Ui.catIcon(t.category, in), in ? Ui.ACCENT : Ui.SUB, in ? Ui.ACCENT_TINT : Ui.SURFACE2, 38, 13, 18, 0));
        LinearLayout c = Ui.col(a);
        c.setPadding(dp(12), 0, dp(8), 0);
        c.addView(Ui.oneLine(Ui.text(a, t.description.isEmpty() ? t.category : t.description, 14, Ui.TEXT, 2)));
        LinearLayout sub = Ui.row(a);
        sub.setPadding(0, dp(4), 0, 0);
        String tag;
        boolean warn = false;
        switch (t.kind) {
            case "fixa": tag = "Fixa"; warn = true; break;
            case "parcela": tag = "Parcela"; warn = true; break;
            case "ajuste": tag = "Ajuste"; break;
            default: tag = in ? "Entrada" : t.category; break;
        }
        sub.addView(Ui.tag(a, tag, warn));
        StringBuilder info = new StringBuilder();
        if (t.time != null) info.append(t.time);
        if (accountName != null) info.append(info.length() > 0 ? " · " : "").append(accountName);
        if (info.length() > 0) {
            TextView it = Ui.oneLine(Ui.text(a, info.toString(), 11.5f, Ui.MUTED, 0));
            it.setPadding(dp(6), 0, 0, 0);
            sub.addView(it);
        }
        c.addView(sub);
        r.addView(c, Ui.lpw());
        r.addView(Ui.text(a, Money.signed(t.amount, in), 14.5f, in ? Ui.ACCENT : Ui.TEXT, 2));
        Ui.onClick(r, () -> a.push(new TxEditorPage(a, t, null)));
        return r;
    }

    FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(-1, -1);
    }
}
