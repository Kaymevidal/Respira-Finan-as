package com.respira.financas;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.List;

/** Contas físicas: bancos, carteira, poupança. */
final class AccountsPage extends Page {
    static final String[] TYPES = {"Banco", "Carteira", "Poupança", "Investimento"};

    AccountsPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        View v = frame("Contas e carteiras", R.drawable.ic_plus, "Nova conta", () -> edit(null));
        List<Db.Account> accs = db.accounts();
        LinearLayout sum = Ui.card(a);
        sum.setPadding(dp(18), dp(16), dp(18), dp(16));
        sum.addView(Ui.label(a, "Saldo geral"));
        TextView t = Ui.serif(a, Money.brl(db.totalBalance()), 28, Ui.TEXT);
        t.setPadding(0, dp(6), 0, 0);
        sum.addView(t);
        body.addView(sum);

        LinearLayout list = Ui.card(a);
        boolean first = true;
        for (Db.Account acc : accs) {
            if (!first) list.addView(Ui.divider(a));
            first = false;
            LinearLayout r = Ui.listRow(a, R.drawable.ic_wallet, acc.name, typeLabel(acc.type), Money.brl(acc.balance), () -> options(acc, accs.size()));
            list.addView(r);
        }
        body.addView(list, Ui.mt(16));
        TextView hint = Ui.text(a, "Se o saldo do app não bater com o do banco, toque na conta e use \"Ajustar saldo\".", 12, Ui.MUTED, 0);
        hint.setLineSpacing(0, 1.3f);
        body.addView(hint, Ui.mt(12));
        return v;
    }

    static String typeLabel(String type) {
        for (String t : TYPES) if (Assistant.basic(t).equals(Assistant.basic(type))) return t;
        return "Banco";
    }

    private void options(Db.Account acc, int count) {
        String[] opts = count > 1 ? new String[]{"Ajustar saldo", "Renomear", "Excluir conta"} : new String[]{"Ajustar saldo", "Renomear"};
        Form.choose(a, acc.name, opts, i -> {
            if (i == 0) adjust(acc);
            else if (i == 1) edit(acc);
            else Form.confirm(a, "Excluir " + acc.name + "?", "Todos os lançamentos desta conta também serão apagados.", "Excluir", () -> {
                    db.deleteAccount(acc.id);
                    a.dataChanged();
                });
        });
    }

    private void adjust(Db.Account acc) {
        Form f = new Form(a, "Ajustar saldo");
        f.note("Saldo no app: " + Money.brl(acc.balance) + ". Digite o saldo real de " + acc.name + " hoje; eu lanço a diferença como ajuste.");
        EditText val = f.input("Saldo real (R$). Negativo: comece com -", "", Form.MONEY | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        f.show("Ajustar", form -> {
            String raw = Form.str(val);
            boolean neg = raw.startsWith("-") || raw.startsWith("−");
            long v = neg ? Money.parse(raw.substring(1)) : Form.money(val);
            if (v == Money.TOO_BIG) val.setError("O valor máximo é " + Money.MAX_LABEL);
            if (v < 0) return Form.error(a, val, "Digite o saldo");
            if (neg) v = -v;
            long diff = v - acc.balance;
            if (diff == 0) return true;
            Db.Tx t = new Db.Tx();
            t.type = diff > 0 ? "in" : "out";
            t.amount = Math.abs(diff);
            t.description = "Ajuste de saldo";
            t.category = "Ajuste";
            t.kind = "ajuste";
            t.accountId = acc.id;
            t.date = LocalDate.now().toString();
            db.addTx(t);
            a.dataChanged();
            return true;
        });
    }

    private void edit(Db.Account existing) {
        boolean isNew = existing == null;
        Form f = new Form(a, isNew ? "Nova conta" : "Renomear conta");
        EditText name = f.input("Nome (ex.: Nubank, Carteira)", isNew ? "" : existing.name, Form.NAME);
        Form.Chips type = f.chips("Tipo", TYPES, isNew ? "Banco" : typeLabel(existing.type));
        EditText bal = isNew ? f.input("Saldo atual (R$)", "", Form.MONEY) : null;
        f.show(isNew ? "Criar" : "Salvar", form -> {
            String n = Form.str(name);
            if (n.isEmpty()) return Form.error(a, name, "Dê um nome");
            long b = isNew ? Form.money(bal) : 0;
            if (b == Money.TOO_BIG) return Form.error(a, bal, "");
            if (isNew) db.addAccount(n, type.selected, Math.max(0, b));
            else {
                existing.name = n;
                existing.type = type.selected;
                db.updateAccount(existing);
            }
            a.dataChanged();
            return true;
        });
    }
}
