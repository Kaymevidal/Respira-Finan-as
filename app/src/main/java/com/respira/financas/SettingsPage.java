package com.respira.financas;

import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Ajustes, seguindo o protótipo (sem chave de API: o assistente é local). */
final class SettingsPage extends Page {
    SettingsPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        ScrollView sv = new ScrollView(a);
        LinearLayout c = Ui.col(a);
        c.setPadding(dp(20), dp(18), dp(20), dp(28));
        sv.addView(c);
        TextView title = Ui.text(a, "Ajustes", 26, Ui.TEXT, 2);
        title.setTypeface(Ui.SERIF);
        c.addView(title);

        // perfil
        String nome = db.mem("nome");
        LinearLayout prof = Ui.row(a);
        prof.setBackground(Ui.ripple(Ui.SURFACE, 22, Ui.BORDER));
        prof.setPadding(dp(15), dp(15), dp(15), dp(15));
        TextView ini = Ui.serif(a, nome != null && !nome.isEmpty() ? nome.substring(0, 1).toUpperCase(Money.BR) : "R", 19, Ui.INK);
        ini.setGravity(Gravity.CENTER);
        ini.setBackground(Ui.shape(Ui.ACCENT_SOFT, 16, Ui.ACCENT_BORDER));
        prof.addView(ini, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout pc = Ui.col(a);
        pc.setPadding(dp(13), 0, 0, 0);
        pc.addView(Ui.text(a, nome != null ? nome : "Seu nome", 15, Ui.TEXT, 2));
        TextView ps = Ui.text(a, "Seus dados ficam neste celular · sem login", 11.5f, Ui.MUTED, 0);
        ps.setPadding(0, dp(3), 0, 0);
        pc.addView(ps);
        prof.addView(pc, Ui.lpw());
        prof.addView(Ui.icon(a, R.drawable.ic_chevron, Ui.MUTED, 18));
        Ui.onClick(prof, () -> {
            Form f = new Form(a, "Seu nome");
            EditText e = f.input("Como posso te chamar?", nome, Form.NAME);
            f.show("Salvar", form -> {
                db.setMem("nome", Form.str(e));
                a.dataChanged();
                return true;
            });
        });
        c.addView(prof, Ui.mt(18));

        // dinheiro
        c.addView(Ui.label(a, "Seu dinheiro"), Ui.mt(20));
        LinearLayout money = Ui.card(a);
        money.addView(Ui.listRow(a, R.drawable.ic_wallet, "Contas e carteiras", null, String.valueOf(db.accounts().size()), () -> a.push(new AccountsPage(a))));
        money.addView(Ui.divider(a));
        money.addView(Ui.listRow(a, R.drawable.ic_calendar, "Contas fixas e vencimentos", null, String.valueOf(db.bills().size()), () -> a.push(new BillsPage(a))));
        money.addView(Ui.divider(a));
        money.addView(Ui.listRow(a, R.drawable.ic_card, "Cartões e dívidas", null, String.valueOf(db.purchases(true).size()), () -> a.push(new DebtsPage(a))));
        money.addView(Ui.divider(a));
        boolean rem = a.prefs.getBoolean("lembretes", true);
        money.addView(switchRow(R.drawable.ic_clock, "Lembretes de vencimento", "todo dia às 9h", rem, on -> {
            a.prefs.edit().putBoolean("lembretes", on).apply();
            Reminders.schedule(a);
        }));
        money.addView(Ui.divider(a));
        int ahead = a.prefs.getInt("dias_antes", 2);
        money.addView(Ui.listRow(a, R.drawable.ic_bell, "Avisar com antecedência", null, ahead == 0 ? "no dia" : ahead + (ahead == 1 ? " dia" : " dias"), () ->
                Form.choose(a, "Avisar quantos dias antes?", new String[]{"No dia do vencimento", "1 dia antes", "2 dias antes", "3 dias antes", "5 dias antes"}, i -> {
                    int[] v = {0, 1, 2, 3, 5};
                    a.prefs.edit().putInt("dias_antes", v[i]).apply();
                    reload();
                })));
        c.addView(money, Ui.mt(9));

        // assistente
        c.addView(Ui.label(a, "Assistente"), Ui.mt(20));
        LinearLayout ai = Ui.card(a);
        ai.addView(Ui.listRow(a, R.drawable.ic_brain, "Memória do assistente", "renda, metas e anotações", null, () -> a.push(new MemoryPage(a))));
        ai.addView(Ui.divider(a));
        ai.addView(switchRow(R.drawable.ic_check, "Confirmar antes de salvar", "o assistente nunca lança sozinho", a.prefs.getBoolean("confirmar", true),
                on -> a.prefs.edit().putBoolean("confirmar", on).apply()));
        c.addView(ai, Ui.mt(9));

        // aparência
        c.addView(Ui.label(a, "Aparência"), Ui.mt(20));
        LinearLayout look = Ui.card(a);
        String theme = a.prefs.getString(Ui.PREF_THEME, Ui.THEME_AUTO);
        String[] themeValues = {Ui.THEME_AUTO, Ui.THEME_LIGHT, Ui.THEME_DARK};
        String[] themeNames = {"Automático (igual ao celular)", "Claro", "Escuro"};
        String themeNow = Ui.THEME_LIGHT.equals(theme) ? "Claro" : Ui.THEME_DARK.equals(theme) ? "Escuro" : "Automático";
        look.addView(Ui.listRow(a, R.drawable.ic_eye, "Tema", Ui.THEME_AUTO.equals(theme) ? "segue o modo claro ou escuro do celular" : null, themeNow, () ->
                Form.choose(a, "Tema do app", themeNames, i -> {
                    if (!themeValues[i].equals(theme)) a.setThemePref(themeValues[i]);
                })));
        c.addView(look, Ui.mt(9));

        // dados
        c.addView(Ui.label(a, "Dados e app"), Ui.mt(20));
        LinearLayout data = Ui.card(a);
        data.addView(Ui.listRow(a, R.drawable.ic_download, "Exportar CSV", "abre no Excel ou Planilhas", null, () ->
                a.createDocument("text/csv", "respira-" + MainActivity.fileStamp() + ".csv", MainActivity.REQ_EXPORT)));
        data.addView(Ui.divider(a));
        data.addView(Ui.listRow(a, R.drawable.ic_download, "Fazer backup", Backup.statusText(a) + " O app não faz backup sozinho.", null, () -> Backup.start(a)));
        data.addView(Ui.divider(a));
        data.addView(Ui.listRow(a, R.drawable.ic_upload, "Restaurar backup", "substitui os dados atuais", null, () ->
                Form.confirm(a, "Restaurar backup?", "Todos os dados atuais deste celular serão substituídos pelos do arquivo escolhido "
                        + "e não poderão ser recuperados. Se quiser guardá-los, faça um backup antes.", "Escolher arquivo", () -> a.openDocument(MainActivity.REQ_RESTORE))));
        data.addView(Ui.divider(a));
        data.addView(Ui.listRow(a, R.drawable.ic_bell, "Testar lembrete agora", "mostra a notificação de vencimentos", null, () -> {
            Reminders.check(a, true);
            a.toast("Notificação enviada");
        }));
        data.addView(Ui.divider(a));
        data.addView(Ui.listRow(a, R.drawable.ic_trash, "Apagar todos os dados", null, null, () ->
                Form.confirm(a, "Apagar tudo?", "Lançamentos, contas, memória e conversa serão apagados deste celular. "
                        + "Não há como recuperar sem um backup. Faça um backup antes se quiser guardar.", "Apagar tudo", () -> {
                    db.wipe();
                    a.restartFresh();
                })));
        data.addView(Ui.divider(a));
        data.addView(Ui.listRow(a, R.drawable.ic_info, "Sobre o Respira", "v" + version() + " · em desenvolvimento", null, this::about));
        c.addView(data, Ui.mt(9));
        return sv;
    }

    static final String REPO = "https://github.com/Kaymevidal/Respira-Finan-as";

    private String version() {
        try {
            return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    private void about() {
        new Form(a, "Sobre o Respira")
                .note("Versão " + version() + ". O app ainda está em desenvolvimento: considere as limitações abaixo antes de guardar informações financeiras importantes.")
                .note("• Sem login e sem conta: os dados ficam só neste celular, sem sincronização entre aparelhos.")
                .note("• Sem backup automático: desinstalar o app ou trocar de celular sem um backup pode apagar os dados para sempre. "
                        + "Use Ajustes › Fazer backup com frequência. O arquivo de backup não é criptografado.")
                .note("• O Android pode incluir os dados no backup da sua conta Google, dependendo do aparelho. Isso não é garantido.")
                .note("• O ditado por voz usa o serviço de voz do celular, que pode usar a internet.")
                .note("• Sem atualização automática: novas versões ficam no repositório oficial. Baixe o APK mais recente e instale "
                        + "por cima, sem desinstalar. Faça um backup antes.")
                .note(REPO)
                .show("Abrir o repositório", "Fechar", f -> {
                    try {
                        a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(REPO)));
                    } catch (android.content.ActivityNotFoundException e) {
                        a.toast("Nenhum navegador encontrado");
                    }
                    return true;
                }, null);
    }

    interface OnToggle {
        void set(boolean on);
    }

    private View switchRow(int icon, String title, String sub, boolean on, OnToggle cb) {
        LinearLayout r = Ui.listRow(a, icon, title, sub, null, null);
        Switch s = Ui.toggle(a, on);
        s.setOnCheckedChangeListener((b, v) -> cb.set(v));
        r.addView(s);
        return r;
    }
}
