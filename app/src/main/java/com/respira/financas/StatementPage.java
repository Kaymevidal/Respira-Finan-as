package com.respira.financas;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Extrato completo por mês, com filtros. */
final class StatementPage extends Page {
    private YearMonth month = YearMonth.now();
    private String filter = "tudo";

    StatementPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        View v = frame("Extrato", R.drawable.ic_plus, "Novo lançamento", () -> a.push(new TxEditorPage(a, null, null)));
        LinearLayout nav = Ui.row(a);
        nav.setBackground(Ui.shape(Ui.SURFACE, 16, 0));
        nav.addView(Ui.iconButton(a, R.drawable.ic_back, Ui.SUB, "Mês anterior", () -> {
            month = month.minusMonths(1);
            reload();
        }));
        TextView t = Ui.text(a, Money.monthYear(month), 14.5f, Ui.TEXT, 2);
        t.setGravity(Gravity.CENTER);
        nav.addView(t, Ui.lpw());
        boolean canNext = month.isBefore(YearMonth.now());
        nav.addView(Ui.iconButton(a, R.drawable.ic_chevron, canNext ? Ui.SUB : Ui.DISABLED, "Próximo mês", () -> {
            if (canNext) {
                month = month.plusMonths(1);
                reload();
            }
        }));
        body.addView(nav);

        LinearLayout chips = Ui.row(a);
        String[][] fs = {{"tudo", "Tudo"}, {"entradas", "Entradas"}, {"saidas", "Saídas"}, {"fixas", "Fixas"}, {"diarias", "Diárias"}};
        for (String[] f : fs) {
            TextView c = Ui.pill(a, f[1], f[0].equals(filter));
            Ui.onClick(c, () -> {
                filter = f[0];
                reload();
            });
            chips.addView(c, Ui.chipLp());
        }
        body.addView(Ui.hscroll(a, chips), Ui.mt(12));

        LocalDate from = month.atDay(1), to = month.atEndOfMonth();
        List<Db.Tx> list = db.txsFiltered(filter, from, to, 0);
        long in = 0, out = 0;
        for (Db.Tx x : list) if (x.in()) in += x.amount; else out += x.amount;
        TextView tot = Ui.text(a, list.size() + (list.size() == 1 ? " lançamento" : " lançamentos") + " · entrou " + Money.brl(in) + " · saiu " + Money.brl(out), 12, Ui.MUTED, 0);
        body.addView(tot, Ui.mt(12));
        if (list.isEmpty()) body.addView(emptyText("Nada por aqui neste mês."));
        else addTxGroups(body, list);
        return v;
    }
}
