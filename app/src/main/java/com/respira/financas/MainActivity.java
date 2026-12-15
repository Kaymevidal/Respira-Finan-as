package com.respira.financas;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int REQ_SPEECH = 10, REQ_EXPORT = 11, REQ_BACKUP = 12, REQ_RESTORE = 13, REQ_NOTIF = 14;

    SharedPreferences prefs;
    private FrameLayout root, content;
    private LinearLayout nav;
    private int tab = 0;
    private Page tabPage;
    private ChatPage chat;
    private final ArrayDeque<Page> stack = new ArrayDeque<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = getSharedPreferences("respira", MODE_PRIVATE);
        // o tema precisa ser escolhido antes de qualquer tela ser desenhada
        Ui.apply(Ui.wantsDark(this, prefs.getString(Ui.PREF_THEME, Ui.THEME_AUTO)));
        setTheme(Ui.dark ? R.style.Theme_Respira : R.style.Theme_Respira_Light);
        super.onCreate(savedInstanceState);
        Ui.init(this);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.NAV);

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        LinearLayout main = Ui.col(this);
        content = new FrameLayout(this);
        main.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        nav = Ui.row(this);
        main.addView(nav, new LinearLayout.LayoutParams(-1, Ui.dp(74)));
        root.addView(main, -1, -1);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                top = i.top;
                bottom = i.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, bottom);
            // teclado aberto: esconde a barra de navegação do app
            boolean ime = Build.VERSION.SDK_INT >= 30 && insets.isVisible(WindowInsets.Type.ime());
            nav.setVisibility(ime ? View.GONE : View.VISIBLE);
            return insets;
        });
        setContentView(root);
        applySystemBarIcons();

        // ao recriar (troca de tema), volta para a mesma aba
        showTab(savedInstanceState != null ? savedInstanceState.getInt("aba", 0) : 0);
        if (!prefs.getBoolean("onboarded", false)) Onboarding.show(this);
        Reminders.schedule(this);
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("aba", tab);
    }

    /** Ícones da barra de status e de navegação: escuros no tema claro, claros no tema escuro. */
    @SuppressWarnings("deprecation")
    private void applySystemBarIcons() {
        if (Build.VERSION.SDK_INT >= 30) {
            int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            android.view.WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) c.setSystemBarsAppearance(Ui.dark ? 0 : mask, mask);
        } else {
            int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            View d = getWindow().getDecorView();
            int cur = d.getSystemUiVisibility();
            d.setSystemUiVisibility(Ui.dark ? cur & ~flags : cur | flags);
        }
    }

    /** Muda o tema ("auto", "claro" ou "escuro") e redesenha o app. */
    void setThemePref(String value) {
        prefs.edit().putString(Ui.PREF_THEME, value).apply();
        recreate();
    }

    // ------------------------------------------------------------ navegação

    private void buildNav() {
        nav.removeAllViews();
        nav.setBackgroundColor(Ui.NAV);
        nav.setPadding(Ui.dp(28), Ui.dp(8), Ui.dp(28), Ui.dp(10));
        String[] labels = {"Início", "Chat", "Ajustes"};
        int[] icons = {R.drawable.ic_home, R.drawable.ic_chat, R.drawable.ic_gear};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            boolean sel = i == tab;
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            int color = sel ? Ui.INK : Ui.MUTED;
            item.addView(Ui.icon(this, icons[i], color, 20));
            TextView t = Ui.text(this, labels[i], 10.5f, color, 2);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(4), 0, 0);
            item.addView(t);
            item.setBackground(sel ? Ui.ripple(Ui.ACCENT_NAV, 16, 0) : Ui.ripple(0x00000000, 16, 0));
            Ui.onClick(item, () -> showTab(idx));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(76), Ui.dp(54));
            nav.addView(item, p);
            if (i < 2) nav.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        }
    }

    void showTab(int t) {
        while (!stack.isEmpty()) root.removeView(stack.pop().host);
        tab = t;
        content.removeAllViews();
        if (t == 1) {
            if (chat == null) chat = new ChatPage(this);
            tabPage = chat;
        } else tabPage = t == 0 ? new HomePage(this) : new SettingsPage(this);
        View v = tabPage.view();
        if (v.getParent() != null) ((FrameLayout) v.getParent()).removeView(v);
        content.addView(v, -1, -1);
        buildNav();
    }

    void openChat(String message) {
        showTab(1);
        if (message != null) chat.send(message);
    }

    void push(Page p) {
        View v = p.view();
        root.addView(v, new FrameLayout.LayoutParams(-1, -1));
        stack.push(p);
    }

    void pop() {
        if (stack.isEmpty()) return;
        root.removeView(stack.pop().host);
        hideKeyboard();
    }

    /** Dados mudaram: recarrega a tela do topo e a aba de baixo. */
    void dataChanged() {
        for (Page p : stack) p.reload();
        if (tabPage != null && tabPage != chat) tabPage.reload();
    }

    @Override
    public void onBackPressed() {
        if (!stack.isEmpty()) pop();
        else if (tab != 0) showTab(0);
        else super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (stack.isEmpty() && tabPage != null && tabPage != chat) tabPage.reload();
    }

    void hideKeyboard() {
        View f = getCurrentFocus();
        if (f != null) {
            android.view.inputmethod.InputMethodManager im = getSystemService(android.view.inputmethod.InputMethodManager.class);
            im.hideSoftInputFromWindow(f.getWindowToken(), 0);
        }
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------ voz

    void startSpeech() {
        if (!prefs.getBoolean("voz_avisado", false)) {
            Form.confirm(this, "Ditado por voz",
                    "O Respira não usa internet, mas o ditado é feito pelo serviço de voz do seu celular (normalmente o do Google), "
                            + "que pode enviar o áudio para a internet. Se preferir, digite em vez de falar.",
                    "Entendi, usar o microfone", () -> {
                        prefs.edit().putBoolean("voz_avisado", true).apply();
                        startSpeech();
                    });
            return;
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale o que gastou ou pergunte algo");
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        try {
            startActivityForResult(i, REQ_SPEECH);
        } catch (ActivityNotFoundException e) {
            toast("Este celular não tem reconhecimento de voz. Instale ou ative o app Google.");
        }
    }

    // ------------------------------------------------------------ arquivos

    void createDocument(String mime, String name, int req) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, req);
    }

    void openDocument(int req) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, req);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        if (req == REQ_SPEECH) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) {
                if (tab != 1) showTab(1);
                chat.send(r.get(0));
            }
            return;
        }
        Uri uri = data.getData();
        if (uri == null) return;
        try {
            if (req == REQ_EXPORT) {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
                    os.write(Db.get(this).csv().getBytes(StandardCharsets.UTF_8));
                }
                toast("CSV exportado");
            } else if (req == REQ_BACKUP) {
                Db.closeAll();
                File f = getDatabasePath(Db.NAME);
                try (InputStream is = new FileInputStream(f); OutputStream os = getContentResolver().openOutputStream(uri)) {
                    copy(is, os);
                }
                Backup.markDone(this);
                dataChanged();
                toast("Backup salvo");
            } else if (req == REQ_RESTORE) {
                byte[] head = new byte[16];
                try (InputStream is = getContentResolver().openInputStream(uri)) {
                    if (is == null || is.read(head) != 16 || !new String(head, 0, 15, StandardCharsets.US_ASCII).equals("SQLite format 3")) {
                        toast("Esse arquivo não é um backup do Respira");
                        return;
                    }
                }
                Db.closeAll();
                File f = getDatabasePath(Db.NAME);
                new File(f.getPath() + "-wal").delete();
                new File(f.getPath() + "-shm").delete();
                try (InputStream is = getContentResolver().openInputStream(uri); OutputStream os = new FileOutputStream(f)) {
                    copy(is, os);
                }
                chat = null;
                prefs.edit().putBoolean("onboarded", true).apply();
                showTab(0);
                toast("Backup restaurado");
            }
        } catch (Exception e) {
            toast("Não deu certo: " + e.getMessage());
        }
    }

    private static void copy(InputStream is, OutputStream os) throws java.io.IOException {
        byte[] buf = new byte[16384];
        int n;
        while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
    }

    static String fileStamp() {
        LocalDate d = LocalDate.now();
        return String.format(Locale.US, "%04d-%02d-%02d", d.getYear(), d.getMonthValue(), d.getDayOfMonth());
    }

    /** Reinicia tudo após apagar os dados. */
    void restartFresh() {
        chat = null;
        prefs.edit().putBoolean("onboarded", false).apply();
        showTab(0);
        Onboarding.show(this);
    }
}
