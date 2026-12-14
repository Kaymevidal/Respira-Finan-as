package com.respira.financas;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

/** Cartões, compras parceladas e dívidas. */
final class DebtsPage extends Page {
    DebtsPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        View v = frame("Dívidas e parcelas", R.drawable.ic_plus, "Nova compra parcelada", () -> edit(a, null, null));
        Finance f = new Finance(db);
        List<Db.Purchase> all = db.purchases(false);
        long rest = 0;
        for (Db.Purchase p : all) rest += p.remaining();

        LinearLayout sum = Ui.card(a);
        sum.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout r = Ui.row(a);
        LinearLayout c1 = Ui.col(a);
        c1.addView(Ui.label(a, "Parcelas por mês"));
        TextView m = Ui.serif(a, Money.brl(f.monthlyInstallments()), 26, Ui.TEXT);
        m.setPadding(0, dp(6), 0, 0);
        c1.addView(m);
        r.addView(c1, Ui.lpw());
        LinearLayout c2 = Ui.col(a);
        c2.addView(Ui.label(a, "Falta pagar"));
        TextView rr = Ui.serif(a, Money.brl(rest), 18, Ui.WARN);
        rr.setPadding(0, dp(8), 0, 0);
        c2.addView(rr);
        r.addView(c2);
        sum.addView(r);
        if (f.incomeKnown() && f.monthlyIncome() > 0) {
            long pct = f.monthlyInstallments() * 100 / f.monthlyIncome();
            TextView t = Ui.text(a, pct + "% da sua renda vai para parcelas" + (pct > 30 ? " — acima do recomendado (30%)" : ""), 12, pct > 30 ? Ui.WARN : Ui.SUB, 0);
            t.setPadding(0, dp(10), 0, 0);
            sum.addView(t);
        }
        body.addView(sum);

        if (all.isEmpty()) {
            body.addView(emptyText("Nenhuma compra parcelada.\nToque no + ou diga no Chat:\n\"comprei uma geladeira de 3000 em 10x\"."));
            return v;
        }
        LinearLayout list = Ui.card(a);
        boolean first = true;
        for (Db.Purchase p : all) {
            if (!first) list.addView(Ui.divider(a));
            first = false;
            list.addView(row(p, f.today));
        }
        body.addView(list, Ui.mt(18));
        return v;
    }

    private View row(Db.Purchase p, LocalDate today) {
        LinearLayout r = Ui.row(a);
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.addView(Ui.iconBox(a, R.drawable.ic_card, p.done() ? Ui.MUTED : Ui.ACCENT, Ui.SURFACE2, 36, 12, 18, 0));
        LinearLayout c = Ui.col(a);
        c.setPadding(dp(12), 0, dp(8), 0);
        c.addView(Ui.oneLine(Ui.text(a, p.description, 14, p.done() ? Ui.MUTED : Ui.TEXT, 2)));
        String st;
        int color = Ui.MUTED;
        if (p.done()) st = "quitada · " + p.n + "× de " + Money.brl(p.instValue);
        else {
            LocalDate next = Finance.purchaseNextDue(p);
            long days = java.time.temporal.ChronoUnit.DAYS.between(today, next);
            st = p.paidCount + "/" + p.n + " pagas · próxima " + Money.ddMM(next);
            if (days < 0) {
                st = p.paidCount + "/" + p.n + " pagas · atrasada desde " + Money.ddMM(next);
                color = Ui.DANGER;
            } else if (days <= 3) color = Ui.WARN;
        }
        TextView s = Ui.text(a, st, 11.5f, color, 0);
        s.setPadding(0, dp(3), 0, 0);
        c.addView(s);
        // barra de progresso
        LinearLayout bar = Ui.row(a);
        bar.setBackground(Ui.shape(Ui.TRACK, 2, 0));
        View done = new View(a);
        done.setBackground(Ui.shape(Ui.ACCENT, 2, 0));
        float w = p.n == 0 ? 0 : p.paidCount / (float) p.n;
        if (w > 0) bar.addView(done, new LinearLayout.LayoutParams(0, -1, w));
        if (w < 1) bar.addView(new View(a), new LinearLayout.LayoutParams(0, -1, 1 - w));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(4));
        bp.topMargin = dp(8);
        c.addView(bar, bp);
        r.addView(c, Ui.lpw());
        r.addView(Ui.text(a, Money.num(p.instValue), 14.5f, Ui.TEXT, 2));
        r.setBackground(Ui.ripple(0x00000000, 20, 0));
        String[] opts = p.done() ? new String[]{"Editar", "Excluir"} : new String[]{"Pagar parcela " + (p.paidCount + 1) + "/" + p.n, "Editar", "Excluir"};
        Ui.onClick(r, () -> Form.choose(a, p.description, opts, i -> {
            if (p.done()) i++;
            if (i == 0) payInstallment(a, p, null);
            else if (i == 1) edit(a, p, null);
            else Form.confirm(a, "Excluir " + p.description + "?", "As parcelas já pagas continuam no extrato.", "Excluir", () -> {
                    db.deletePurchase(p.id);
                    a.dataChanged();
                });
        }));
        return r;
    }

    static void payInstallment(MainActivity a, Db.Purchase p, Runnable after) {
        Db db = Db.get(a);
        Form f = new Form(a, "Pagar parcela " + (p.paidCount + 1) + "/" + p.n);
        EditText val = f.input("Valor pago (R$)", Money.plain(p.instValue), Form.MONEY);
        f.show("Confirmar pagamento", form -> {
            long v = Form.money(val);
            if (v <= 0) return Form.error(a, val, "Digite o valor");
            Db.Tx t = new Db.Tx();
            t.type = "out";
            t.amount = v;
            t.description = p.description + " (" + (p.paidCount + 1) + "/" + p.n + ")";
            t.category = "Dívidas";
            t.kind = "parcela";
            t.purchaseId = p.id;
            t.date = LocalDate.now().toString();
            LocalTime n = LocalTime.now();
            t.time = String.format(Money.BR, "%02d:%02d", n.getHour(), n.getMinute());
            t.accountId = db.defaultAccountId();
            db.addTx(t);
            p.paidCount = Math.min(p.n, p.paidCount + 1);
            db.updatePurchase(p);
            a.dataChanged();
            a.toast("Parcela registrada");
            if (after != null) after.run();
            return true;
        });
    }

    /** Cria (p == null) ou edita uma compra parcelada. */
    static void edit(MainActivity a, Db.Purchase existing, Runnable after) {
        Db db = Db.get(a);
        boolean isNew = existing == null || existing.id == 0;
        Db.Purchase p = existing != null ? existing : new Db.Purchase();
        Form f = new Form(a, isNew ? "Nova compra parcelada" : "Editar compra");
        EditText desc = f.input("O que foi comprado", p.description, Form.TEXT);
        EditText total = f.input("Valor total (R$)", Money.plain(p.total), Form.MONEY);
        EditText n = f.input("Número de parcelas", p.n > 1 ? String.valueOf(p.n) : "", Form.NUMBER);
        EditText inst = f.input("Valor da parcela (R$) — deixe vazio para dividir igual", p.instValue > 0 && !isNew ? Money.plain(p.instValue) : (p.instValue > 0 ? Money.plain(p.instValue) : ""), Form.MONEY);
        EditText day = f.input("Dia do vencimento", String.valueOf(p.dueDay > 0 ? p.dueDay : 10), Form.NUMBER);
        EditText paid = f.input("Parcelas já pagas", String.valueOf(p.paidCount), Form.NUMBER);
        YearMonth now = YearMonth.now();
        String sel = p.firstMonth == null || p.firstMonth.compareTo(now.toString()) > 0 ? "Próximo mês" : p.firstMonth.equals(now.toString()) ? "Este mês" : "Já começou";
        Form.Chips start = f.chips("Primeira parcela", new String[]{"Este mês", "Próximo mês", "Já começou"}, sel);
        f.show(isNew ? "Cadastrar" : "Salvar", form -> {
            String d = Form.str(desc);
            long t = Form.money(total);
            int k = Form.integer(n, 0);
            long iv = Form.money(inst);
            int dd = Form.integer(day, 10);
            int pc = Form.integer(paid, 0);
            if (d.isEmpty()) return Form.error(a, desc, "Descreva a compra");
            if (k < 1 || k > 120) return Form.error(a, n, "Número de parcelas entre 1 e 120");
            if (t <= 0 && iv <= 0) return Form.error(a, total, "Digite o valor");
            if (iv <= 0) iv = Math.round((double) t / k);
            if (t <= 0) t = iv * k;
            if (dd < 1 || dd > 31) return Form.error(a, day, "Dia entre 1 e 31");
            p.description = d;
            p.total = t;
            p.n = k;
            p.instValue = iv;
            p.dueDay = dd;
            p.paidCount = Math.max(0, Math.min(k, pc));
            if (start.selected.equals("Este mês")) p.firstMonth = now.toString();
            else if (start.selected.equals("Próximo mês")) p.firstMonth = now.plusMonths(1).toString();
            else if (p.firstMonth == null || p.firstMonth.compareTo(now.toString()) >= 0)
                p.firstMonth = now.minusMonths(p.paidCount).toString(); // a próxima parcela cai neste mês
            if (isNew) db.addPurchase(p);
            else db.updatePurchase(p);
            a.dataChanged();
            if (after != null) after.run();
            return true;
        });
    }
}
