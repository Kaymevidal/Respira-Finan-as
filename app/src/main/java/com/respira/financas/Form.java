package com.respira.financas;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Formulário em diálogo, no visual do app. */
final class Form {
    interface Submit {
        /** Retorne false para manter o diálogo aberto (ex.: valor inválido). */
        boolean ok(Form f);
    }

    static final int MONEY = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    static final int NUMBER = InputType.TYPE_CLASS_NUMBER;
    static final int TEXT = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
    static final int NAME = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;

    final Activity a;
    final LinearLayout box;
    private AlertDialog dialog;

    static final class Chips {
        String selected;
        final List<TextView> views = new ArrayList<>();
    }

    Form(Activity a, String title) {
        this.a = a;
        box = Ui.col(a);
        box.setPadding(Ui.dp(22), Ui.dp(22), Ui.dp(22), Ui.dp(18));
        box.addView(Ui.text(a, title, 18, Ui.TEXT, 2));
    }

    Form note(String s) {
        TextView t = Ui.text(a, s, 13, Ui.SUB, 0);
        t.setLineSpacing(0, 1.25f);
        box.addView(t, Ui.mt(8));
        return this;
    }

    EditText input(String label, String value, int type) {
        TextView l = Ui.text(a, label, 11.5f, Ui.SUB, 1);
        box.addView(l, Ui.mt(16));
        EditText e = Ui.input(a, "", value == null ? "" : value, type);
        box.addView(e, Ui.mt(7));
        return e;
    }

    Chips chips(String label, String[] options, String selected) {
        Chips ch = new Chips();
        ch.selected = selected;
        box.addView(Ui.text(a, label, 11.5f, Ui.SUB, 1), Ui.mt(16));
        LinearLayout row = Ui.row(a);
        for (String o : options) {
            TextView t = Ui.chip(a, o, o.equals(selected));
            Ui.onClick(t, () -> {
                ch.selected = o;
                for (TextView v : ch.views) Ui.styleChip(v, v.getText().toString().equals(o));
            });
            ch.views.add(t);
            row.addView(t, Ui.chipLp());
        }
        box.addView(Ui.hscroll(a, row), Ui.mt(9));
        return ch;
    }

    void show(String okLabel, Submit submit) {
        show(okLabel, "Cancelar", submit, null);
    }

    void show(String okLabel, String cancelLabel, Submit submit, Runnable onCancel) {
        LinearLayout buttons = Ui.row(a);
        if (cancelLabel != null) {
            TextView c = Ui.button(a, cancelLabel, false, () -> {
                dialog.dismiss();
                if (onCancel != null) onCancel.run();
            });
            buttons.addView(c, Ui.lpw());
            buttons.addView(Ui.space(a, 1), new LinearLayout.LayoutParams(Ui.dp(10), 1));
        }
        TextView ok = Ui.button(a, okLabel, true, () -> {
            if (submit == null || submit.ok(this)) dialog.dismiss();
        });
        buttons.addView(ok, Ui.lpw());
        box.addView(buttons, Ui.mt(22));

        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        dialog = new AlertDialog.Builder(a).setView(sv).create();
        dialog.setCancelable(cancelLabel != null);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(Ui.shape(Ui.SURFACE, 26, Ui.BORDER));
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    // ------------------------------------------------------------ utilidades

    /** Lê um valor em centavos. Acima do limite, marca o campo com o erro e retorna {@link Money#TOO_BIG}. */
    static long money(EditText e) {
        long v = Money.parse(e.getText().toString());
        e.setError(v == Money.TOO_BIG ? "O valor máximo é " + Money.MAX_LABEL : null);
        return v;
    }

    static int integer(EditText e, int def) {
        try {
            return Integer.parseInt(e.getText().toString().trim());
        } catch (NumberFormatException x) {
            return def;
        }
    }

    static String str(EditText e) {
        return e.getText().toString().trim();
    }

    static boolean error(Activity a, EditText e, String msg) {
        // se o campo já tem um erro próprio (ex.: valor acima do limite), mostra esse
        if (e != null && e.getError() != null) msg = e.getError().toString();
        else if (e != null) e.setError(msg);
        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
        if (e != null) e.requestFocus();
        return false;
    }

    static void confirm(Activity a, String title, String message, String ok, Runnable r) {
        new Form(a, title).note(message).show(ok, f -> {
            r.run();
            return true;
        });
    }

    /** Lista de opções. */
    static void choose(Activity a, String title, String[] items, java.util.function.IntConsumer cb) {
        Form f = new Form(a, title);
        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            TextView t = Ui.text(a, items[i], 15, items[i].startsWith("Excluir") || items[i].startsWith("Apagar") ? Ui.DANGER : Ui.TEXT, 1);
            t.setPadding(Ui.dp(4), Ui.dp(14), Ui.dp(4), Ui.dp(14));
            t.setBackground(Ui.ripple(0x00000000, 12, 0));
            Ui.onClick(t, () -> {
                holder[0].dismiss();
                cb.accept(idx);
            });
            f.box.addView(t, Ui.mt(i == 0 ? 10 : 0));
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(f.box);
        holder[0] = new AlertDialog.Builder(a).setView(sv).create();
        holder[0].show();
        if (holder[0].getWindow() != null) holder[0].getWindow().setBackgroundDrawable(Ui.shape(Ui.SURFACE, 26, Ui.BORDER));
    }
}
