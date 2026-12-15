package com.respira.financas;

import android.widget.EditText;

/** Primeira abertura: nome, saldo atual, renda e dia do pagamento. */
final class Onboarding {
    private Onboarding() {}

    static void show(MainActivity a) {
        Db db = Db.get(a);
        Form f = new Form(a, "Bem-vindo ao Respira");
        f.note("Seus dados ficam guardados neste celular. Não há conta, login nem backup automático: "
                + "se o app for desinstalado ou o celular trocado, os dados podem se perder. "
                + "Faça backups em Ajustes › Fazer backup.");
        f.note("Pode deixar em branco o que não souber agora.");
        EditText nome = f.input("Como posso te chamar?", db.mem("nome"), Form.NAME);
        EditText saldo = f.input("Quanto você tem hoje na conta principal? (R$)", "", Form.MONEY);
        EditText renda = f.input("Quanto você ganha por mês? (R$)", "", Form.MONEY);
        EditText dia = f.input("Em que dia do mês você recebe?", "", Form.NUMBER);
        f.show("Começar", "Pular", form -> {
            long s = Form.money(saldo);
            if (s == Money.TOO_BIG) return Form.error(a, saldo, "");
            long r = Form.money(renda);
            if (r == Money.TOO_BIG) return Form.error(a, renda, "");
            String n = Form.str(nome);
            if (!n.isEmpty()) db.setMem("nome", Character.toUpperCase(n.charAt(0)) + n.substring(1));
            int d = Form.integer(dia, 0);
            if (db.accounts().isEmpty()) db.addAccount("Conta principal", "banco", Math.max(0, s));
            if (r > 0) db.setMem("salario", String.valueOf(r));
            if (d >= 1 && d <= 31) db.setMem("dia_pagamento", String.valueOf(d));
            finish(a);
            return true;
        }, () -> {
            db.defaultAccountId();
            finish(a);
        });
    }

    private static void finish(MainActivity a) {
        a.prefs.edit().putBoolean("onboarded", true).apply();
        a.dataChanged();
    }
}
