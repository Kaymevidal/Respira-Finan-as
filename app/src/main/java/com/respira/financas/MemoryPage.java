package com.respira.financas;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** O que o assistente sabe sobre a vida financeira do usuário. */
final class MemoryPage extends Page {
    MemoryPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        View v = frame("Memória do assistente", R.drawable.ic_plus, "Nova anotação", this::addNote);
        Finance f = new Finance(db);

        TextView intro = Ui.text(a, "Uso isso para calcular quanto sobra, avisar vencimentos e responder se uma compra cabe no seu mês. Fica só neste celular.", 12.5f, Ui.SUB, 0);
        intro.setLineSpacing(0, 1.3f);
        body.addView(intro);

        body.addView(Ui.label(a, "Sobre você"), Ui.mt(20));
        LinearLayout me = Ui.card(a);
        String nome = db.mem("nome");
        me.addView(Ui.listRow(a, 0, "Nome", null, nome != null ? nome : "—", () -> editText("Nome", "nome", nome)));
        me.addView(Ui.divider(a));
        me.addView(Ui.listRow(a, 0, "Renda mensal", f.salary() > 0 ? "você me contou" : "sem renda informada: uso a média das entradas",
                f.salary() > 0 ? Money.brl(f.salary()) : "—", this::editSalary));
        me.addView(Ui.divider(a));
        Integer pd = f.payday();
        me.addView(Ui.listRow(a, 0, "Dia do pagamento", "o saldo livre é calculado até esse dia", pd != null ? "dia " + pd : "—", this::editPayday));
        me.addView(Ui.divider(a));
        String goal = f.goalStatus();
        me.addView(Ui.listRow(a, 0, "Meta", goal != null ? goal.replace("**", "") : "nenhuma meta definida", null, this::editGoal));
        body.addView(me, Ui.mt(9));

        body.addView(Ui.label(a, "O que eu calculo"), Ui.mt(20));
        LinearLayout calc = Ui.card(a);
        calc.addView(Ui.listRow(a, 0, "Renda considerada", null, f.incomeKnown() ? Money.brl(f.monthlyIncome()) : "—", null));
        calc.addView(Ui.divider(a));
        calc.addView(Ui.listRow(a, 0, "Contas fixas", null, Money.brl(f.monthlyFixed()), null));
        calc.addView(Ui.divider(a));
        calc.addView(Ui.listRow(a, 0, "Parcelas", null, Money.brl(f.monthlyInstallments()), null));
        calc.addView(Ui.divider(a));
        calc.addView(Ui.listRow(a, 0, "Gastos do dia a dia", "média mensal", Money.brl(f.monthlyVariable()), null));
        calc.addView(Ui.divider(a));
        calc.addView(Ui.listRow(a, 0, "Sobra por mês", null, f.incomeKnown() ? Money.brl(f.freeMargin()) : "—", null));
        body.addView(calc, Ui.mt(9));

        body.addView(Ui.label(a, "Anotações"), Ui.mt(20));
        List<String[]> notes = db.notes();
        if (notes.isEmpty()) {
            body.addView(emptyText("Nada anotado. No Chat, diga: \"lembre que o IPVA vence em janeiro\"."));
        } else {
            LinearLayout nl = Ui.card(a);
            boolean first = true;
            for (String[] n : notes) {
                if (!first) nl.addView(Ui.divider(a));
                first = false;
                String date = n[2] != null ? Money.ddMM(LocalDate.parse(n[2])) : null;
                nl.addView(Ui.listRow(a, 0, n[1], date, null, () -> Form.confirm(a, "Apagar anotação?", n[1], "Apagar", () -> {
                    db.deleteNote(Long.parseLong(n[0]));
                    reload();
                })));
            }
            body.addView(nl, Ui.mt(9));
        }

        TextView wipe = Ui.text(a, "Apagar memória e conversa", 13.5f, Ui.DANGER, 2);
        wipe.setPadding(0, dp(24), 0, dp(8));
        Ui.onClick(wipe, () -> Form.confirm(a, "Apagar memória?", "Apaga nome, renda, metas, anotações e a conversa. Seus lançamentos e contas continuam.", "Apagar", () -> {
            db.clearMemory();
            a.dataChanged();
        }));
        body.addView(wipe);
        return v;
    }

    private void editText(String title, String key, String value) {
        Form f = new Form(a, title);
        EditText e = f.input(title, value, Form.NAME);
        f.show("Salvar", form -> {
            db.setMem(key, Form.str(e));
            a.dataChanged();
            return true;
        });
    }

    private void editSalary() {
        Form f = new Form(a, "Renda mensal");
        long s = new Finance(db).salary();
        EditText e = f.input("Quanto você ganha por mês (R$)", s > 0 ? Money.plain(s) : "", Form.MONEY);
        f.note("Deixe vazio para eu usar a média das suas entradas.");
        f.show("Salvar", form -> {
            long v = Form.money(e);
            db.setMem("salario", v > 0 ? String.valueOf(v) : null);
            a.dataChanged();
            return true;
        });
    }

    private void editPayday() {
        Form f = new Form(a, "Dia do pagamento");
        Integer p = new Finance(db).payday();
        EditText e = f.input("Dia do mês em que você recebe", p != null ? String.valueOf(p) : "", Form.NUMBER);
        f.show("Salvar", form -> {
            int d = Form.integer(e, 0);
            if (d != 0 && (d < 1 || d > 31)) return Form.error(a, e, "Dia entre 1 e 31");
            db.setMem("dia_pagamento", d == 0 ? null : String.valueOf(d));
            a.dataChanged();
            return true;
        });
    }

    private void editGoal() {
        Form f = new Form(a, "Meta");
        String v = db.mem("meta_valor");
        EditText val = f.input("Quanto quer juntar (R$)", v != null ? Money.plain(Long.parseLong(v)) : "", Form.MONEY);
        EditText desc = f.input("Para quê (opcional)", db.mem("meta_desc"), Form.TEXT);
        String prazo = db.mem("meta_prazo");
        EditText months = f.input("Em quantos meses (opcional)", prazo != null
                ? String.valueOf(Math.max(1, java.time.temporal.ChronoUnit.MONTHS.between(YearMonth.now(), YearMonth.parse(prazo)))) : "", Form.NUMBER);
        f.show("Salvar", form -> {
            long g = Form.money(val);
            if (g <= 0) {
                db.setMem("meta_valor", null);
                db.setMem("meta_desc", null);
                db.setMem("meta_prazo", null);
            } else {
                db.setMem("meta_valor", String.valueOf(g));
                db.setMem("meta_desc", Form.str(desc));
                int m = Form.integer(months, 0);
                db.setMem("meta_prazo", m > 0 ? YearMonth.now().plusMonths(m).toString() : null);
            }
            a.dataChanged();
            return true;
        });
    }

    private void addNote() {
        Form f = new Form(a, "Nova anotação");
        EditText e = f.input("O que eu devo lembrar?", "", Form.TEXT);
        f.show("Guardar", form -> {
            String s = Form.str(e);
            if (s.isEmpty()) return Form.error(a, e, "Escreva algo");
            db.addNote(s);
            reload();
            return true;
        });
    }
}
