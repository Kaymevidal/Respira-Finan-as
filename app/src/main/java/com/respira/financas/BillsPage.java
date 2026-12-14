package com.respira.financas;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Contas fixas e vencimentos. */
final class BillsPage extends Page {
    BillsPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        View v = frame("Contas fixas e vencimentos", R.drawable.ic_plus, "Nova conta fixa", () -> edit(a, null, null));
        Finance f = new Finance(db);
        List<Db.Bill> bills = db.bills();

        LinearLayout sum = Ui.card(a);
        sum.setPadding(dp(18), dp(16), dp(18), dp(16));
        sum.addView(Ui.label(a, "Total por mês"));
        TextView tot = Ui.serif(a, Money.brl(f.monthlyFixed()), 28, Ui.TEXT);
        tot.setPadding(0, dp(6), 0, dp(4));
        sum.addView(tot);
        long week = 0;
        for (Finance.Due d : f.dues(f.today.plusDays(7))) if (d.bill != null) week++;
        sum.addView(Ui.text(a, bills.size() + (bills.size() == 1 ? " conta" : " contas") + " · " + week + " vence(m) nos próximos 7 dias", 12, Ui.SUB, 0));
        body.addView(sum);

        if (bills.isEmpty()) {
            body.addView(emptyText("Nenhuma conta fixa ainda.\nToque no + ou diga no Chat:\n\"conta fixa aluguel 950 vence dia 5\"."));
            return v;
        }

        // ordena pelo próximo vencimento
        List<Object[]> rows = new ArrayList<>();
        for (Db.Bill b : bills) rows.add(new Object[]{Finance.billNextDue(b, f.today), b});
        Collections.sort(rows, (x, y) -> ((LocalDate) x[0]).compareTo((LocalDate) y[0]));

        body.addView(Ui.label(a, "Próximos vencimentos"), Ui.mt(22));
        LinearLayout list = Ui.card(a);
        boolean first = true;
        for (Object[] r : rows) {
            if (!first) list.addView(Ui.divider(a));
            first = false;
            list.addView(billRow((Db.Bill) r[1], (LocalDate) r[0], f.today));
        }
        body.addView(list, Ui.mt(9));
        return v;
    }

    private View billRow(Db.Bill b, LocalDate due, LocalDate today) {
        LinearLayout r = Ui.row(a);
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.addView(Ui.iconBox(a, Ui.catIcon(b.category, false), Ui.SUB, Ui.SURFACE2, 36, 12, 18, 0));
        LinearLayout c = Ui.col(a);
        c.setPadding(dp(12), 0, dp(8), 0);
        c.addView(Ui.oneLine(Ui.text(a, b.name, 14, Ui.TEXT, 2)));
        long days = java.time.temporal.ChronoUnit.DAYS.between(today, due);
        boolean paid = Finance.paidThisMonth(b, today);
        String status;
        int color = Ui.MUTED;
        if (days < 0) {
            status = "atrasada há " + (-days) + (days == -1 ? " dia" : " dias");
            color = Ui.DANGER;
        } else if (days == 0) {
            status = "vence hoje";
            color = Ui.WARN;
        } else if (days == 1) {
            status = "vence amanhã";
            color = Ui.WARN;
        } else if (days <= 3) {
            status = "vence em " + days + " dias · " + Money.ddMM(due);
            color = Ui.WARN;
        } else status = (paid ? "paga · próxima " : "vence dia ") + Money.ddMM(due);
        TextView st = Ui.text(a, status, 11.5f, color, 0);
        st.setPadding(0, dp(3), 0, 0);
        c.addView(st);
        r.addView(c, Ui.lpw());
        r.addView(Ui.text(a, Money.num(b.amount), 14.5f, Ui.TEXT, 2));
        r.setBackground(Ui.ripple(0x00000000, 20, 0));
        Ui.onClick(r, () -> Form.choose(a, b.name, new String[]{"Marcar como paga", "Editar", "Excluir conta fixa"}, i -> {
            if (i == 0) pay(a, b, null);
            else if (i == 1) edit(a, b, null);
            else Form.confirm(a, "Excluir " + b.name + "?", "Os lançamentos já feitos continuam no extrato.", "Excluir", () -> {
                    db.deleteBill(b.id);
                    a.dataChanged();
                });
        }));
        return r;
    }

    /** Registra o pagamento do vencimento atual da conta. */
    static void pay(MainActivity a, Db.Bill b, Runnable after) {
        Db db = Db.get(a);
        LocalDate due = Finance.billNextDue(b, LocalDate.now());
        Form f = new Form(a, "Pagar " + b.name);
        f.note("Vencimento de " + Money.ddMM(due) + ". O valor sai do seu saldo.");
        EditText val = f.input("Valor pago (R$)", Money.plain(b.amount), Form.MONEY);
        List<Db.Account> accs = db.accounts();
        String[] names = new String[accs.size()];
        for (int i = 0; i < names.length; i++) names[i] = accs.get(i).name;
        Form.Chips ch = accs.size() > 1 ? f.chips("Pago com", names, names[0]) : null;
        f.show("Confirmar pagamento", form -> {
            long v = Form.money(val);
            if (v <= 0) return Form.error(a, val, "Digite o valor");
            Db.Tx t = new Db.Tx();
            t.type = "out";
            t.amount = v;
            t.description = b.name;
            t.category = b.category;
            t.kind = "fixa";
            t.billId = b.id;
            t.date = LocalDate.now().toString();
            LocalTime n = LocalTime.now();
            t.time = String.format(Money.BR, "%02d:%02d", n.getHour(), n.getMinute());
            t.accountId = accs.isEmpty() ? db.defaultAccountId() : accs.get(0).id;
            if (ch != null) for (Db.Account x : accs) if (x.name.equals(ch.selected)) t.accountId = x.id;
            db.addTx(t);
            b.lastPaid = YearMonth.from(due).toString();
            db.updateBill(b);
            a.dataChanged();
            a.toast(b.name + " paga");
            if (after != null) after.run();
            return true;
        });
    }

    /** Cria (b == null) ou edita uma conta fixa. */
    static void edit(MainActivity a, Db.Bill existing, Runnable after) {
        Db db = Db.get(a);
        boolean isNew = existing == null || existing.id == 0;
        Db.Bill b = existing != null ? existing : new Db.Bill();
        Form f = new Form(a, isNew ? "Nova conta fixa" : "Editar conta fixa");
        EditText name = f.input("Nome", b.name, Form.TEXT);
        EditText val = f.input("Valor por mês (R$)", Money.plain(b.amount), Form.MONEY);
        EditText day = f.input("Dia do vencimento", b.dueDay > 0 ? String.valueOf(b.dueDay) : "", Form.NUMBER);
        Form.Chips cat = f.chips("Categoria", Assistant.OUT_CATS, b.category);
        f.show(isNew ? "Cadastrar" : "Salvar", form -> {
            String n = Form.str(name);
            long v = Form.money(val);
            int d = Form.integer(day, 0);
            if (n.isEmpty()) return Form.error(a, name, "Dê um nome à conta");
            if (v <= 0) return Form.error(a, val, "Digite o valor");
            if (d < 1 || d > 31) return Form.error(a, day, "Dia entre 1 e 31");
            b.name = n;
            b.amount = v;
            b.dueDay = d;
            b.category = cat.selected;
            if (isNew) {
                if (d < LocalDate.now().getDayOfMonth() && b.lastPaid == null) b.lastPaid = YearMonth.now().toString();
                db.addBill(b);
            } else db.updateBill(b);
            a.dataChanged();
            if (after != null) after.run();
            return true;
        });
    }
}
