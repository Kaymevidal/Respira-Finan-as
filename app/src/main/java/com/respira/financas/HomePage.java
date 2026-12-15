package com.respira.financas;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Tela Início: saldo, disponível depois das contas, atalhos e extrato. */
final class HomePage extends Page {
    private String filter = "tudo";

    HomePage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        Finance f = new Finance(db);
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        LinearLayout col = Ui.col(a);
        col.setPadding(dp(20), dp(14), dp(20), dp(24));
        sv.addView(col);

        // cabeçalho
        LinearLayout h = Ui.row(a);
        h.addView(Ui.iconBox(a, R.drawable.ic_leaf, Ui.ACCENT, Ui.SURFACE, 38, 13, 19, Ui.ACCENT_BORDER_SOFT));
        LinearLayout hc = Ui.col(a);
        hc.setPadding(dp(12), 0, 0, 0);
        hc.addView(Ui.label(a, Money.weekdayLabel(f.today)));
        String nome = db.mem("nome");
        TextView hello = Ui.text(a, greeting() + (nome != null ? ", " + nome : ""), 15, Ui.TEXT, 2);
        hello.setPadding(0, dp(2), 0, 0);
        hc.addView(hello);
        h.addView(hc, Ui.lpw());
        List<Finance.Due> soon = f.dues(f.today.plusDays(7));
        FrameLayout bell = Ui.iconButton(a, R.drawable.ic_bell, Ui.SUB, "Vencimentos", () -> a.push(new BillsPage(a)));
        if (!soon.isEmpty()) {
            View dot = new View(a);
            dot.setBackground(Ui.shape(Ui.WARN, 4, 0));
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(8), dp(8), Gravity.TOP | Gravity.END);
            p.setMargins(0, dp(10), dp(11), 0);
            bell.addView(dot, p);
        }
        h.addView(bell);
        col.addView(h);

        // saldo
        boolean hidden = a.prefs.getBoolean("ocultar", false);
        long bal = f.balance();
        LocalDate hz = f.horizon();
        long committed = f.committed(hz);
        long avail = Finance.minus(bal, committed);
        LinearLayout card = Ui.col(a);
        card.setBackground(Ui.ripple(Ui.SURFACE, 24, Ui.ACCENT_BORDER_SOFT));
        card.setPadding(dp(20), dp(18), dp(14), dp(16));
        LinearLayout r1 = Ui.row(a);
        r1.setGravity(Gravity.TOP);
        LinearLayout c1 = Ui.col(a);
        c1.addView(Ui.label(a, "Saldo geral"));
        TextView big = Ui.serif(a, hidden ? "R$ ••••" : Money.brl(bal), 34, Ui.TEXT);
        big.setPadding(0, dp(6), 0, 0);
        c1.addView(big);
        r1.addView(c1, Ui.lpw());
        FrameLayout eye = Ui.iconButton(a, hidden ? R.drawable.ic_eye_off : R.drawable.ic_eye, Ui.MUTED, hidden ? "Mostrar saldos" : "Ocultar saldos", () -> {
            a.prefs.edit().putBoolean("ocultar", !hidden).apply();
            reload();
        });
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(dp(44), dp(44));
        ep.topMargin = -dp(10);
        r1.addView(eye, ep);
        card.addView(r1);

        LinearLayout bar = Ui.row(a);
        bar.setBackground(Ui.shape(Ui.TRACK, 3, 0));
        float wc = bal <= 0 ? 1f : Math.max(0f, Math.min(1f, committed / (float) bal));
        View p1 = new View(a);
        p1.setBackground(Ui.shape(Ui.TRACK_FILL, 3, 0));
        View p2 = new View(a);
        p2.setBackground(Ui.shape(avail >= 0 ? Ui.ACCENT : Ui.WARN, 3, 0));
        if (wc > 0) bar.addView(p1, new LinearLayout.LayoutParams(0, -1, wc));
        if (wc < 1) bar.addView(p2, new LinearLayout.LayoutParams(0, -1, 1 - wc));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(6));
        bp.setMargins(0, dp(14), dp(6), dp(14));
        card.addView(bar, bp);

        LinearLayout r2 = Ui.row(a);
        r2.setGravity(Gravity.BOTTOM);
        r2.setPadding(0, 0, dp(6), 0);
        LinearLayout c2 = Ui.col(a);
        c2.addView(Ui.text(a, "Disponível depois das contas", 12, Ui.SUB, 0));
        TextView cm = Ui.text(a, hidden ? "toque no olho para mostrar" : Money.brl(committed) + " comprometidos até " + Money.ddMM(hz), 11.5f, Ui.MUTED, 0);
        cm.setPadding(0, dp(3), 0, 0);
        c2.addView(cm);
        r2.addView(c2, Ui.lpw());
        r2.addView(Ui.serif(a, hidden ? "••••" : Money.brl(avail), 22, avail >= 0 ? Ui.ACCENT : Ui.WARN));
        card.addView(r2);
        Ui.onClick(card, () -> a.push(new AccountsPage(a)));
        col.addView(card, Ui.mt(16));

        // atalhos 2x2
        int dueWeek = soon.size();
        LinearLayout g1 = Ui.row(a), g2 = Ui.row(a);
        g1.addView(tile(R.drawable.ic_plus, "Lançar", "entrada ou saída", true, 0, () -> a.push(new TxEditorPage(a, null, null))), Ui.lpw());
        g1.addView(Ui.space(a, 1), new LinearLayout.LayoutParams(dp(10), 1));
        g1.addView(tile(R.drawable.ic_calendar, "Contas fixas",
                dueWeek > 0 ? dueWeek + " nesta semana" : "nada vencendo", false, dueWeek,
                () -> a.push(new BillsPage(a))), Ui.lpw());
        g2.addView(tile(R.drawable.ic_card, "Dívidas", "cartão e parcelas", false, 0, () -> a.push(new DebtsPage(a))), Ui.lpw());
        g2.addView(Ui.space(a, 1), new LinearLayout.LayoutParams(dp(10), 1));
        g2.addView(tile(R.drawable.ic_chart, "Para onde foi", "resumo do mês", false, 0, () -> a.push(new SummaryPage(a))), Ui.lpw());
        col.addView(g1, Ui.mt(14));
        col.addView(g2, Ui.mt(10));

        // lembrete de backup (o app não tem backup automático)
        if (Backup.shouldRemind(a)) col.addView(backupCard(), Ui.mt(14));

        // extrato
        LinearLayout eh = Ui.row(a);
        eh.addView(Ui.text(a, "Extrato", 15, Ui.TEXT, 2), Ui.lpw());
        TextView all = Ui.text(a, "Ver tudo", 12.5f, 0xFF5EEAD4, 2);
        all.setPadding(dp(8), dp(6), 0, dp(6));
        Ui.onClick(all, () -> a.push(new StatementPage(a)));
        eh.addView(all);
        col.addView(eh, Ui.mt(20));

        LinearLayout chips = Ui.row(a);
        String[][] fs = {{"tudo", "Tudo"}, {"fixas", "Fixas"}, {"diarias", "Diárias"}};
        List<TextView> views = new ArrayList<>();
        for (String[] fl : fs) {
            TextView t = Ui.pill(a, fl[1], fl[0].equals(filter));
            Ui.onClick(t, () -> {
                filter = fl[0];
                reload();
            });
            views.add(t);
            chips.addView(t, Ui.chipLp());
        }
        col.addView(chips, Ui.mt(10));

        LinearLayout list = Ui.col(a);
        List<Db.Tx> txs = db.txsFiltered(filter, null, null, 40);
        if (txs.isEmpty()) {
            list.addView(emptyText(filter.equals("tudo")
                    ? "Nada lançado ainda.\nToque em Lançar ou fale no Chat: \"gastei 20 no lanche\"."
                    : "Nenhum lançamento aqui ainda."));
        } else addTxGroups(list, txs);
        col.addView(list, Ui.mt(6));
        return sv;
    }

    private View backupCard() {
        LinearLayout card = Ui.col(a);
        card.setBackground(Ui.shape(Ui.WARN_TINT, 18, 0));
        card.setPadding(dp(16), dp(14), dp(16), dp(12));
        card.addView(Ui.text(a, "Faça um backup dos seus dados", 14, Ui.WARN, 2));
        TextView t = Ui.text(a, Backup.statusText(a) + " O Respira não tem backup automático: se o app for desinstalado "
                + "ou o celular trocado, os dados podem se perder.", 12.5f, Ui.SUB, 0);
        t.setLineSpacing(0, 1.2f);
        t.setPadding(0, dp(4), 0, 0);
        card.addView(t);
        LinearLayout btns = Ui.row(a);
        btns.addView(Ui.smallButton(a, "Fazer backup", true, () -> Backup.start(a)), Ui.lpw());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(8);
        btns.addView(Ui.smallButton(a, "Depois", false, () -> {
            Backup.snooze(a);
            reload();
        }), lp);
        card.addView(btns, Ui.mt(10));
        return card;
    }

    private View tile(int icon, String title, String sub, boolean primary, int badge, Runnable click) {
        LinearLayout t = Ui.row(a);
        t.setMinimumHeight(dp(68));
        t.setPadding(dp(14), dp(10), dp(12), dp(10));
        t.setBackground(primary ? Ui.ripple(Ui.ACCENT_SOFT, 20, Ui.ACCENT_BORDER) : Ui.ripple(Ui.SURFACE, 20, Ui.BORDER));
        t.addView(Ui.iconBox(a, icon, Ui.ACCENT, primary ? Ui.ACCENT_TINT : Ui.SURFACE2, 34, 12, 18, 0));
        LinearLayout c = Ui.col(a);
        c.setPadding(dp(11), 0, dp(4), 0);
        c.addView(Ui.oneLine(Ui.text(a, title, 13.5f, Ui.TEXT, 2)));
        TextView s = Ui.oneLine(Ui.text(a, sub, 11, Ui.SUB, 0));
        s.setPadding(0, dp(2), 0, 0);
        c.addView(s);
        t.addView(c, Ui.lpw());
        if (badge > 0) t.addView(Ui.badge(a, String.valueOf(badge)));
        Ui.onClick(t, click);
        return t;
    }

    private static String greeting() {
        int h = LocalTime.now().getHour();
        return h < 5 ? "Boa noite" : h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite";
    }
}
