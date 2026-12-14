package com.respira.financas;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/** "Para onde foi": resumo do mês por categoria. */
final class SummaryPage extends Page {
    private YearMonth month = YearMonth.now();

    SummaryPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        View v = frame("Para onde foi", 0, null, null);
        body.addView(monthNav());

        LocalDate from = month.atDay(1);
        LocalDate to = month.equals(YearMonth.now()) ? LocalDate.now() : month.atEndOfMonth();
        long in = db.sum("in", null, null, from, to);
        long out = db.sum("out", null, null, from, to);
        long fixas = db.sum("out", "fixas", null, from, to);
        long diarias = db.sum("out", "diaria", null, from, to);

        LinearLayout cards = Ui.row(a);
        cards.addView(stat("Entrou", Money.brl(in), Ui.ACCENT), Ui.lpw());
        cards.addView(Ui.space(a, 1), new LinearLayout.LayoutParams(dp(10), 1));
        cards.addView(stat("Saiu", Money.brl(out), Ui.TEXT), Ui.lpw());
        body.addView(cards, Ui.mt(14));

        LinearLayout res = Ui.card(a);
        res.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout rr = Ui.row(a);
        rr.addView(Ui.text(a, "Resultado do mês", 13.5f, Ui.SUB, 1), Ui.lpw());
        rr.addView(Ui.serif(a, (in - out >= 0 ? "+ " : "− ") + Money.brl(Math.abs(in - out)), 20, in - out >= 0 ? Ui.ACCENT : Ui.WARN));
        res.addView(rr);
        TextView split = Ui.text(a, "Fixas e parcelas: " + Money.brl(fixas) + " · Dia a dia: " + Money.brl(diarias), 12, Ui.MUTED, 0);
        split.setPadding(0, dp(8), 0, 0);
        res.addView(split);
        body.addView(res, Ui.mt(10));

        Map<String, Long> cats = db.outByCategory(from, to);
        body.addView(Ui.label(a, "Por categoria"), Ui.mt(22));
        if (cats.isEmpty()) {
            body.addView(emptyText("Nenhum gasto neste mês."));
            return v;
        }
        YearMonth prev = month.minusMonths(1);
        Map<String, Long> prevCats = db.outByCategory(prev.atDay(1), prev.atEndOfMonth());
        long max = 0;
        for (long x : cats.values()) max = Math.max(max, x);
        LinearLayout list = Ui.card(a);
        list.setPadding(dp(16), dp(6), dp(16), dp(10));
        for (Map.Entry<String, Long> e : cats.entrySet()) {
            LinearLayout item = Ui.col(a);
            item.setPadding(0, dp(10), 0, dp(4));
            LinearLayout top = Ui.row(a);
            top.addView(Ui.icon(a, Ui.catIcon(e.getKey(), false), Ui.SUB, 16));
            TextView name = Ui.text(a, e.getKey(), 13.5f, Ui.TEXT, 1);
            name.setPadding(dp(8), 0, 0, 0);
            top.addView(name, Ui.lpw());
            long pct = out > 0 ? e.getValue() * 100 / out : 0;
            top.addView(Ui.text(a, Money.brl(e.getValue()) + "  ·  " + pct + "%", 12.5f, Ui.SUB, 1));
            item.addView(top);
            LinearLayout bar = Ui.row(a);
            bar.setBackground(Ui.shape(Ui.TRACK, 3, 0));
            float w = max == 0 ? 0 : e.getValue() / (float) max;
            View fill = new View(a);
            fill.setBackground(Ui.shape(Ui.ACCENT, 3, 0));
            if (w > 0) bar.addView(fill, new LinearLayout.LayoutParams(0, -1, w));
            if (w < 1) bar.addView(new View(a), new LinearLayout.LayoutParams(0, -1, 1 - w));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(6));
            bp.topMargin = dp(8);
            item.addView(bar, bp);
            Long pv = prevCats.get(e.getKey());
            if (pv != null && pv > 0 && !month.equals(YearMonth.now())) {
                long diff = (e.getValue() - pv) * 100 / pv;
                TextView cmp = Ui.text(a, (diff >= 0 ? "+" : "") + diff + "% vs " + Money.monthName(prev), 11, diff > 15 ? Ui.WARN : Ui.MUTED, 0);
                cmp.setPadding(0, dp(5), 0, 0);
                item.addView(cmp);
            }
            list.addView(item);
        }
        body.addView(list, Ui.mt(9));

        if (month.equals(YearMonth.now())) {
            List<String> tips = new Finance(db).tips();
            if (!tips.isEmpty()) {
                LinearLayout tip = Ui.col(a);
                tip.setBackground(Ui.shape(Ui.ACCENT_SOFT, 20, Ui.ACCENT_BORDER));
                tip.setPadding(dp(16), dp(14), dp(16), dp(14));
                tip.addView(Ui.label(a, "Dica do Respira"));
                TextView tt = Ui.text(a, Ui.rich(tips.get(0)), 13.5f, Ui.TEXT2, 0);
                tt.setLineSpacing(0, 1.3f);
                tt.setPadding(0, dp(8), 0, dp(8));
                tip.addView(tt);
                TextView more = Ui.text(a, "Ver mais dicas no Chat", 12.5f, 0xFF5EEAD4, 2);
                Ui.onClick(more, () -> a.openChat("Me dá dicas para poupar"));
                tip.addView(more);
                body.addView(tip, Ui.mt(18));
            }
        }
        return v;
    }

    private View monthNav() {
        LinearLayout r = Ui.row(a);
        r.setBackground(Ui.shape(Ui.SURFACE, 16, 0));
        r.addView(Ui.iconButton(a, R.drawable.ic_back, Ui.SUB, "Mês anterior", () -> {
            month = month.minusMonths(1);
            reload();
        }));
        TextView t = Ui.text(a, Money.monthYear(month), 14.5f, Ui.TEXT, 2);
        t.setGravity(Gravity.CENTER);
        r.addView(t, Ui.lpw());
        boolean canNext = month.isBefore(YearMonth.now());
        r.addView(Ui.iconButton(a, R.drawable.ic_chevron, canNext ? Ui.SUB : 0x33FFFFFF, "Próximo mês", () -> {
            if (canNext) {
                month = month.plusMonths(1);
                reload();
            }
        }));
        return r;
    }

    private View stat(String label, String value, int color) {
        LinearLayout c = Ui.card(a);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.addView(Ui.label(a, label));
        TextView v = Ui.serif(a, value, 19, color);
        v.setPadding(0, dp(8), 0, 0);
        c.addView(v);
        return c;
    }
}
