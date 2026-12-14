package com.respira.financas;

import android.app.DatePickerDialog;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Novo lançamento / editar lançamento (folha inferior do protótipo). */
final class TxEditorPage extends Page {
    private final Db.Tx tx;
    private final boolean isNew;
    private final Runnable onSaved;
    private String type, category;
    private LocalDate date;
    private long accountId;
    private boolean fixed;

    private EditText amountField, descField;
    private LinearLayout catRow;
    private final List<TextView> typeViews = new ArrayList<>();
    private TextView dateText;
    private View fixedBlock;

    TxEditorPage(MainActivity a, Db.Tx t, Runnable onSaved) {
        super(a);
        this.onSaved = onSaved;
        isNew = t == null || t.id == 0;
        tx = t != null ? t : new Db.Tx();
        type = tx.type;
        category = tx.category;
        date = tx.date != null ? LocalDate.parse(tx.date) : LocalDate.now();
        accountId = tx.accountId > 0 ? tx.accountId : db.defaultAccountId();
        fixed = "fixa".equals(tx.kind);
    }

    @Override
    void reload() {
        if (host.getChildCount() == 0) host.addView(create(), -1, -1);
    }

    @Override
    View create() {
        LinearLayout sheet = Ui.col(a);
        sheet.setBackground(Ui.shape(Ui.NAV, 0, 0));

        View handle = new View(a);
        handle.setBackground(Ui.shape(Ui.HANDLE, 2, 0));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(40), dp(4));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        hp.topMargin = dp(12);
        sheet.addView(handle, hp);

        LinearLayout head = Ui.row(a);
        head.setPadding(dp(20), dp(6), dp(10), 0);
        head.addView(Ui.text(a, isNew ? "Novo lançamento" : "Editar lançamento", 18, Ui.TEXT, 2), Ui.lpw());
        head.addView(Ui.iconButton(a, R.drawable.ic_close, Ui.SUB, "Fechar", a::pop));
        sheet.addView(head);

        ScrollView sv = new ScrollView(a);
        LinearLayout c = Ui.col(a);
        c.setPadding(dp(20), dp(8), dp(20), dp(16));
        sv.addView(c);
        sheet.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        // entrada / saída
        LinearLayout seg = Ui.row(a);
        seg.setBackground(Ui.shape(Ui.SURFACE, 16, 0));
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        String[][] types = {{"in", "Entrada"}, {"out", "Saída"}};
        for (String[] ty : types) {
            TextView t = Ui.text(a, ty[1], 13.5f, Ui.SUB, 2);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(42));
            t.setTag(ty[0]);
            Ui.onClick(t, () -> {
                if (type.equals(ty[0])) return;
                type = ty[0];
                category = type.equals("in") ? "Entrada" : "Outros";
                styleTypes();
                buildCategories();
                fixedBlock.setVisibility(type.equals("out") && isNew ? View.VISIBLE : View.GONE);
            });
            typeViews.add(t);
            seg.addView(t, Ui.lpw());
        }
        c.addView(seg);
        styleTypes();

        // valor
        c.addView(center(Ui.label(a, "Valor")), Ui.mt(22));
        LinearLayout vr = Ui.row(a);
        vr.setGravity(Gravity.CENTER);
        vr.addView(Ui.text(a, "R$", 19, Ui.MUTED, 2));
        amountField = new EditText(a);
        amountField.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amountField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44);
        amountField.setTypeface(Ui.SERIF);
        amountField.setTextColor(Ui.TEXT);
        amountField.setHint("0,00");
        amountField.setHintTextColor(0xFF3F5A55);
        amountField.setBackground(null);
        amountField.setGravity(Gravity.CENTER);
        amountField.setMinWidth(dp(120));
        amountField.setPadding(dp(8), 0, dp(8), 0);
        amountField.setText(Money.plain(tx.amount));
        vr.addView(amountField);
        c.addView(vr, Ui.mt(4));

        // descrição
        c.addView(Ui.text(a, "Descrição", 11.5f, Ui.SUB, 1), Ui.mt(20));
        descField = Ui.input(a, "Ex.: Mercado São Judas", tx.description, Form.TEXT);
        c.addView(descField, Ui.mt(7));

        // categoria
        c.addView(Ui.text(a, "Categoria", 11.5f, Ui.SUB, 1), Ui.mt(18));
        catRow = Ui.row(a);
        c.addView(Ui.hscroll(a, catRow), Ui.mt(9));
        buildCategories();

        // conta
        List<Db.Account> accs = db.accounts();
        if (accs.size() > 1) {
            c.addView(Ui.text(a, "Conta", 11.5f, Ui.SUB, 1), Ui.mt(18));
            LinearLayout ar = Ui.row(a);
            List<TextView> av = new ArrayList<>();
            for (Db.Account acc : accs) {
                TextView t = Ui.chip(a, acc.name, acc.id == accountId);
                Ui.onClick(t, () -> {
                    accountId = acc.id;
                    for (TextView v : av) Ui.styleChip(v, v == t);
                });
                av.add(t);
                ar.addView(t, Ui.chipLp());
            }
            c.addView(Ui.hscroll(a, ar), Ui.mt(9));
        }

        // conta fixa + data
        LinearLayout box = Ui.card(a);
        box.setBackground(Ui.shape(Ui.SURFACE, 18, Ui.BORDER));
        box.setPadding(dp(16), dp(6), dp(16), dp(6));
        LinearLayout fx = Ui.col(a);
        LinearLayout fr = Ui.row(a);
        fr.setPadding(0, dp(8), 0, dp(8));
        LinearLayout ft = Ui.col(a);
        ft.addView(Ui.text(a, "Conta fixa", 13.5f, Ui.TEXT, 2));
        TextView fs = Ui.text(a, "repete todo mês no mesmo dia e te aviso antes", 11.5f, Ui.MUTED, 0);
        fs.setPadding(0, dp(2), 0, 0);
        ft.addView(fs);
        fr.addView(ft, Ui.lpw());
        Switch sw = Ui.toggle(a, fixed);
        sw.setOnCheckedChangeListener((b, on) -> fixed = on);
        fr.addView(sw);
        fx.addView(fr);
        fx.addView(Ui.divider(a));
        fixedBlock = fx;
        fixedBlock.setVisibility(type.equals("out") && isNew ? View.VISIBLE : View.GONE);
        box.addView(fx);

        LinearLayout dr = Ui.row(a);
        dr.setPadding(0, dp(10), 0, dp(10));
        dr.addView(Ui.iconBox(a, R.drawable.ic_calendar, Ui.ACCENT, Ui.SURFACE2, 34, 12, 17, 0));
        dateText = Ui.text(a, Money.longDate(date), 13.5f, Ui.TEXT, 1);
        dateText.setPadding(dp(12), 0, 0, 0);
        dr.addView(dateText, Ui.lpw());
        dr.addView(Ui.icon(a, R.drawable.ic_chevron, Ui.MUTED, 18));
        Ui.onClick(dr, () -> new DatePickerDialog(a, (v, y, m, d) -> {
            date = LocalDate.of(y, m + 1, d);
            dateText.setText(Money.longDate(date));
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show());
        box.addView(dr);
        c.addView(box, Ui.mt(18));

        // botões
        LinearLayout bottom = Ui.col(a);
        bottom.setPadding(dp(20), dp(8), dp(20), dp(18));
        TextView save = Ui.button(a, isNew ? "Salvar lançamento" : "Salvar alterações", true, this::save);
        bottom.addView(save);
        if (!isNew) {
            TextView del = Ui.text(a, "Excluir lançamento", 13.5f, Ui.DANGER, 2);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, dp(14), 0, dp(4));
            Ui.onClick(del, () -> Form.confirm(a, "Excluir lançamento?", "Isso não pode ser desfeito.", "Excluir", () -> {
                db.deleteTx(tx.id);
                a.pop();
                a.dataChanged();
            }));
            bottom.addView(del);
        }
        sheet.addView(bottom);

        if (isNew && tx.amount == 0) amountField.post(() -> {
            amountField.requestFocus();
            android.view.inputmethod.InputMethodManager im = a.getSystemService(android.view.inputmethod.InputMethodManager.class);
            im.showSoftInput(amountField, 0);
        });
        return sheet;
    }

    private View center(TextView t) {
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void styleTypes() {
        for (TextView t : typeViews) {
            boolean sel = t.getTag().equals(type);
            t.setBackground(sel ? Ui.shape(Ui.LIGHT, 13, 0) : null);
            t.setTextColor(sel ? Ui.ON_LIGHT : Ui.SUB);
        }
    }

    private void buildCategories() {
        catRow.removeAllViews();
        String[] cats = type.equals("in") ? Assistant.IN_CATS : Assistant.OUT_CATS;
        boolean found = false;
        for (String s : cats) if (s.equals(category)) found = true;
        if (!found) category = cats[cats.length - 1];
        List<TextView> views = new ArrayList<>();
        for (String s : cats) {
            TextView t = Ui.chip(a, s, s.equals(category));
            Ui.onClick(t, () -> {
                category = s;
                for (TextView v : views) Ui.styleChip(v, v == t);
            });
            views.add(t);
            catRow.addView(t, Ui.chipLp());
        }
    }

    private void save() {
        long amount = Form.money(amountField);
        if (amount <= 0) {
            Form.error(a, amountField, "Digite um valor");
            return;
        }
        String desc = Form.str(descField);
        tx.type = type;
        tx.amount = amount;
        tx.description = desc.isEmpty() ? category : desc;
        tx.category = category;
        tx.accountId = accountId;
        String old = tx.date;
        tx.date = date.toString();
        if (isNew && tx.time == null && date.equals(LocalDate.now())) {
            LocalTime n = LocalTime.now();
            tx.time = String.format(Money.BR, "%02d:%02d", n.getHour(), n.getMinute());
        } else if (!isNew && old != null && !old.equals(tx.date)) tx.time = null;

        if (isNew && fixed && type.equals("out") && tx.billId == 0) {
            Db.Bill b = new Db.Bill();
            b.name = tx.description;
            b.amount = amount;
            b.dueDay = date.getDayOfMonth();
            b.category = category;
            b.lastPaid = YearMonth.from(date).toString();
            tx.billId = db.addBill(b);
            tx.kind = "fixa";
        }
        if (isNew) db.addTx(tx);
        else db.updateTx(tx);
        a.hideKeyboard();
        a.pop();
        a.dataChanged();
        if (onSaved != null) onSaved.run();
        else a.toast("Salvo");
    }
}
