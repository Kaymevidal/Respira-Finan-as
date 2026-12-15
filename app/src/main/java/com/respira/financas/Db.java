package com.respira.financas;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Banco local (SQLite). Tudo fica no aparelho. Valores sempre em centavos. */
final class Db extends SQLiteOpenHelper {
    static final String NAME = "respira.db";
    private static Db instance;

    static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    /** Fecha a conexão (grava o WAL no arquivo). Usado em backup e restauração. */
    static synchronized void closeAll() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    private Db(Context c) {
        super(c, NAME, null, 1);
    }

    // ------------------------------------------------------------ modelos

    static final class Account {
        long id;
        String name = "";
        String type = "banco";
        long initial;
        long balance;
    }

    static final class Tx {
        long id;
        long accountId;
        String type = "out";          // in | out
        long amount;                  // centavos, sempre positivo
        String description = "";
        String category = "Outros";
        String date;                  // yyyy-MM-dd
        String time;                  // HH:mm (opcional)
        String kind = "diaria";       // diaria | fixa | parcela | ajuste
        long billId;
        long purchaseId;

        boolean in() {
            return "in".equals(type);
        }

        long signed() {
            return in() ? amount : -amount;
        }
    }

    static final class Bill {
        long id;
        String name = "";
        long amount;
        int dueDay = 10;
        String category = "Casa";
        String lastPaid;              // yyyy-MM do último mês pago
    }

    static final class Purchase {
        long id;
        String description = "";
        long total;
        int n = 1;
        long instValue;
        String firstMonth;            // yyyy-MM da 1ª parcela
        int dueDay = 10;
        int paidCount;

        boolean done() {
            return paidCount >= n;
        }

        long remaining() {
            return (long) Math.max(0, n - paidCount) * instValue;
        }
    }

    // ------------------------------------------------------------ schema

    @Override
    public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE accounts(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, type TEXT NOT NULL DEFAULT 'banco', initial INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE tx(id INTEGER PRIMARY KEY AUTOINCREMENT, account_id INTEGER, type TEXT NOT NULL, amount INTEGER NOT NULL, description TEXT, category TEXT, date TEXT NOT NULL, time TEXT, kind TEXT NOT NULL DEFAULT 'diaria', bill_id INTEGER, purchase_id INTEGER)");
        d.execSQL("CREATE INDEX tx_date ON tx(date)");
        d.execSQL("CREATE TABLE bills(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, amount INTEGER NOT NULL, due_day INTEGER NOT NULL, category TEXT, active INTEGER NOT NULL DEFAULT 1, last_paid TEXT)");
        d.execSQL("CREATE TABLE purchases(id INTEGER PRIMARY KEY AUTOINCREMENT, description TEXT NOT NULL, total INTEGER NOT NULL, n INTEGER NOT NULL, inst_value INTEGER NOT NULL, first_month TEXT NOT NULL, due_day INTEGER NOT NULL, paid_count INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE memory(key TEXT PRIMARY KEY, value TEXT, updated TEXT)");
        d.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, created TEXT)");
        d.execSQL("CREATE TABLE chat(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, text TEXT NOT NULL, ts INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase d, int oldVersion, int newVersion) {
    }

    private SQLiteDatabase w() {
        return getWritableDatabase();
    }

    private SQLiteDatabase r() {
        return getReadableDatabase();
    }

    private long scalar(String sql, String... args) {
        try (Cursor c = r().rawQuery(sql, args)) {
            return c.moveToFirst() && !c.isNull(0) ? c.getLong(0) : 0;
        }
    }

    private static String[] a(Object... v) {
        String[] s = new String[v.length];
        for (int i = 0; i < v.length; i++) s[i] = String.valueOf(v[i]);
        return s;
    }

    // ------------------------------------------------------------ contas (bancos / carteira)

    long addAccount(String name, String type, long initial) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("type", type);
        v.put("initial", initial);
        return w().insert("accounts", null, v);
    }

    void updateAccount(Account acc) {
        ContentValues v = new ContentValues();
        v.put("name", acc.name);
        v.put("type", acc.type);
        v.put("initial", acc.initial);
        w().update("accounts", v, "id=?", a(acc.id));
    }

    void deleteAccount(long id) {
        w().delete("tx", "account_id=?", a(id));
        w().delete("accounts", "id=?", a(id));
    }

    List<Account> accounts() {
        List<Account> l = new ArrayList<>();
        try (Cursor c = r().rawQuery("SELECT a.id, a.name, a.type, a.initial, a.initial + (SELECT CAST(TOTAL(CASE WHEN t.type='in' THEN t.amount ELSE -t.amount END) AS INTEGER) FROM tx t WHERE t.account_id=a.id) FROM accounts a ORDER BY a.id", null)) {
            while (c.moveToNext()) {
                Account x = new Account();
                x.id = c.getLong(0);
                x.name = c.getString(1);
                x.type = c.getString(2);
                x.initial = c.getLong(3);
                x.balance = c.getLong(4);
                l.add(x);
            }
        }
        return l;
    }

    Account account(long id) {
        for (Account x : accounts()) if (x.id == id) return x;
        return null;
    }

    Map<Long, String> accountNames() {
        Map<Long, String> m = new HashMap<>();
        for (Account x : accounts()) m.put(x.id, x.name);
        return m;
    }

    long totalBalance() {
        return scalar("SELECT CAST((SELECT TOTAL(initial) FROM accounts) + (SELECT TOTAL(CASE WHEN type='in' THEN amount ELSE -amount END) FROM tx WHERE account_id IN (SELECT id FROM accounts)) AS INTEGER)");
    }

    long defaultAccountId() {
        long id = scalar("SELECT id FROM accounts ORDER BY id LIMIT 1");
        if (id == 0) id = addAccount("Conta principal", "banco", 0);
        return id;
    }

    // ------------------------------------------------------------ lançamentos

    private ContentValues txValues(Tx t) {
        ContentValues v = new ContentValues();
        v.put("account_id", t.accountId);
        v.put("type", t.type);
        v.put("amount", t.amount);
        v.put("description", t.description);
        v.put("category", t.category);
        v.put("date", t.date);
        v.put("time", t.time);
        v.put("kind", t.kind);
        if (t.billId > 0) v.put("bill_id", t.billId); else v.putNull("bill_id");
        if (t.purchaseId > 0) v.put("purchase_id", t.purchaseId); else v.putNull("purchase_id");
        return v;
    }

    long addTx(Tx t) {
        if (t.date == null) t.date = LocalDate.now().toString();
        if (t.accountId <= 0) t.accountId = defaultAccountId();
        t.id = w().insert("tx", null, txValues(t));
        return t.id;
    }

    void updateTx(Tx t) {
        w().update("tx", txValues(t), "id=?", a(t.id));
    }

    void deleteTx(long id) {
        w().delete("tx", "id=?", a(id));
    }

    List<Tx> txs(String where, String[] args, int limit) {
        String sql = "SELECT id, account_id, type, amount, description, category, date, time, kind, bill_id, purchase_id FROM tx"
                + (where != null ? " WHERE " + where : "")
                + " ORDER BY date DESC, COALESCE(time,'') DESC, id DESC"
                + (limit > 0 ? " LIMIT " + limit : "");
        List<Tx> l = new ArrayList<>();
        try (Cursor c = r().rawQuery(sql, args)) {
            while (c.moveToNext()) {
                Tx t = new Tx();
                t.id = c.getLong(0);
                t.accountId = c.getLong(1);
                t.type = c.getString(2);
                t.amount = c.getLong(3);
                t.description = c.isNull(4) ? "" : c.getString(4);
                t.category = c.isNull(5) ? "Outros" : c.getString(5);
                t.date = c.getString(6);
                t.time = c.isNull(7) ? null : c.getString(7);
                t.kind = c.getString(8);
                t.billId = c.isNull(9) ? 0 : c.getLong(9);
                t.purchaseId = c.isNull(10) ? 0 : c.getLong(10);
                l.add(t);
            }
        }
        return l;
    }

    Tx tx(long id) {
        List<Tx> l = txs("id=?", a(id), 1);
        return l.isEmpty() ? null : l.get(0);
    }

    /** filter: tudo | fixas | diarias | entradas | saidas */
    List<Tx> txsFiltered(String filter, LocalDate from, LocalDate to, int limit) {
        StringBuilder w = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();
        if (from != null) {
            w.append(" AND date>=? AND date<=?");
            args.add(from.toString());
            args.add(to.toString());
        }
        switch (filter) {
            case "fixas": w.append(" AND kind IN ('fixa','parcela')"); break;
            case "diarias": w.append(" AND kind='diaria'"); break;
            case "entradas": w.append(" AND type='in'"); break;
            case "saidas": w.append(" AND type='out'"); break;
            default: break;
        }
        return txs(w.toString(), args.toArray(new String[0]), limit);
    }

    /** Soma (sem ajustes de saldo). kind: null | "fixas" | "diaria" | "parcela" ... */
    long sum(String type, String kind, String category, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder("SELECT CAST(TOTAL(amount) AS INTEGER) FROM tx WHERE type=? AND kind<>'ajuste' AND date>=? AND date<=?");
        List<String> args = new ArrayList<>();
        args.add(type);
        args.add(from.toString());
        args.add(to.toString());
        if (kind != null) {
            if (kind.equals("fixas")) sql.append(" AND kind IN ('fixa','parcela')");
            else {
                sql.append(" AND kind=?");
                args.add(kind);
            }
        }
        if (category != null) {
            sql.append(" AND category=?");
            args.add(category);
        }
        return scalar(sql.toString(), args.toArray(new String[0]));
    }

    long count(String type, String category, LocalDate from, LocalDate to) {
        if (category == null)
            return scalar("SELECT COUNT(*) FROM tx WHERE type=? AND kind<>'ajuste' AND date>=? AND date<=?", a(type, from, to));
        return scalar("SELECT COUNT(*) FROM tx WHERE type=? AND kind<>'ajuste' AND category=? AND date>=? AND date<=?", a(type, category, from, to));
    }

    Map<String, Long> outByCategory(LocalDate from, LocalDate to) {
        Map<String, Long> m = new LinkedHashMap<>();
        try (Cursor c = r().rawQuery("SELECT category, CAST(TOTAL(amount) AS INTEGER) s FROM tx WHERE type='out' AND kind<>'ajuste' AND date>=? AND date<=? GROUP BY category ORDER BY s DESC", a(from, to))) {
            while (c.moveToNext()) m.put(c.isNull(0) ? "Outros" : c.getString(0), c.getLong(1));
        }
        return m;
    }

    /** {quantidade, soma} de gastos do dia a dia abaixo de um limite. */
    long[] smallExpenses(LocalDate from, LocalDate to, long below) {
        try (Cursor c = r().rawQuery("SELECT COUNT(*), CAST(TOTAL(amount) AS INTEGER) FROM tx WHERE type='out' AND kind='diaria' AND amount<? AND date>=? AND date<=?", a(below, from, to))) {
            return c.moveToFirst() ? new long[]{c.getLong(0), c.getLong(1)} : new long[]{0, 0};
        }
    }

    long txCount() {
        return scalar("SELECT COUNT(*) FROM tx");
    }

    String firstTxDate() {
        try (Cursor c = r().rawQuery("SELECT MIN(date) FROM tx", null)) {
            return c.moveToFirst() && !c.isNull(0) ? c.getString(0) : null;
        }
    }

    // ------------------------------------------------------------ contas fixas

    private ContentValues billValues(Bill b) {
        ContentValues v = new ContentValues();
        v.put("name", b.name);
        v.put("amount", b.amount);
        v.put("due_day", b.dueDay);
        v.put("category", b.category);
        v.put("last_paid", b.lastPaid);
        return v;
    }

    long addBill(Bill b) {
        b.id = w().insert("bills", null, billValues(b));
        return b.id;
    }

    void updateBill(Bill b) {
        w().update("bills", billValues(b), "id=?", a(b.id));
    }

    void deleteBill(long id) {
        w().delete("bills", "id=?", a(id));
    }

    List<Bill> bills() {
        List<Bill> l = new ArrayList<>();
        try (Cursor c = r().rawQuery("SELECT id, name, amount, due_day, category, last_paid FROM bills WHERE active=1 ORDER BY due_day, name", null)) {
            while (c.moveToNext()) {
                Bill b = new Bill();
                b.id = c.getLong(0);
                b.name = c.getString(1);
                b.amount = c.getLong(2);
                b.dueDay = c.getInt(3);
                b.category = c.isNull(4) ? "Casa" : c.getString(4);
                b.lastPaid = c.isNull(5) ? null : c.getString(5);
                l.add(b);
            }
        }
        return l;
    }

    Bill bill(long id) {
        for (Bill b : bills()) if (b.id == id) return b;
        return null;
    }

    // ------------------------------------------------------------ compras parceladas / dívidas

    private ContentValues purchaseValues(Purchase p) {
        ContentValues v = new ContentValues();
        v.put("description", p.description);
        v.put("total", p.total);
        v.put("n", p.n);
        v.put("inst_value", p.instValue);
        v.put("first_month", p.firstMonth);
        v.put("due_day", p.dueDay);
        v.put("paid_count", p.paidCount);
        return v;
    }

    long addPurchase(Purchase p) {
        p.id = w().insert("purchases", null, purchaseValues(p));
        return p.id;
    }

    void updatePurchase(Purchase p) {
        w().update("purchases", purchaseValues(p), "id=?", a(p.id));
    }

    void deletePurchase(long id) {
        w().delete("purchases", "id=?", a(id));
    }

    List<Purchase> purchases(boolean openOnly) {
        List<Purchase> l = new ArrayList<>();
        try (Cursor c = r().rawQuery("SELECT id, description, total, n, inst_value, first_month, due_day, paid_count FROM purchases"
                + (openOnly ? " WHERE paid_count < n" : "") + " ORDER BY (paid_count >= n), id DESC", null)) {
            while (c.moveToNext()) {
                Purchase p = new Purchase();
                p.id = c.getLong(0);
                p.description = c.getString(1);
                p.total = c.getLong(2);
                p.n = c.getInt(3);
                p.instValue = c.getLong(4);
                p.firstMonth = c.getString(5);
                p.dueDay = c.getInt(6);
                p.paidCount = c.getInt(7);
                l.add(p);
            }
        }
        return l;
    }

    Purchase purchase(long id) {
        for (Purchase p : purchases(false)) if (p.id == id) return p;
        return null;
    }

    // ------------------------------------------------------------ memória do assistente

    String mem(String key) {
        try (Cursor c = r().rawQuery("SELECT value FROM memory WHERE key=?", a(key))) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    void setMem(String key, String value) {
        if (value == null || value.trim().isEmpty()) {
            w().delete("memory", "key=?", a(key));
            return;
        }
        ContentValues v = new ContentValues();
        v.put("key", key);
        v.put("value", value);
        v.put("updated", LocalDateTime.now().toString());
        w().insertWithOnConflict("memory", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    long addNote(String text) {
        ContentValues v = new ContentValues();
        v.put("text", text);
        v.put("created", LocalDate.now().toString());
        return w().insert("notes", null, v);
    }

    /** cada item: {id, texto, data} */
    List<String[]> notes() {
        List<String[]> l = new ArrayList<>();
        try (Cursor c = r().rawQuery("SELECT id, text, created FROM notes ORDER BY id DESC", null)) {
            while (c.moveToNext()) l.add(new String[]{c.getString(0), c.getString(1), c.getString(2)});
        }
        return l;
    }

    void deleteNote(long id) {
        w().delete("notes", "id=?", a(id));
    }

    // ------------------------------------------------------------ conversa

    void addChat(String role, String text) {
        ContentValues v = new ContentValues();
        v.put("role", role);
        v.put("text", text);
        v.put("ts", System.currentTimeMillis());
        w().insert("chat", null, v);
    }

    /** últimas mensagens em ordem cronológica: {role, texto, ts} */
    List<String[]> chat(int limit) {
        List<String[]> l = new ArrayList<>();
        try (Cursor c = r().rawQuery("SELECT role, text, ts FROM (SELECT * FROM chat ORDER BY id DESC LIMIT " + limit + ") ORDER BY id", null)) {
            while (c.moveToNext()) l.add(new String[]{c.getString(0), c.getString(1), c.getString(2)});
        }
        return l;
    }

    void clearChat() {
        w().delete("chat", null, null);
    }

    void clearMemory() {
        w().delete("memory", null, null);
        w().delete("notes", null, null);
        w().delete("chat", null, null);
    }

    void wipe() {
        for (String t : new String[]{"tx", "bills", "purchases", "memory", "notes", "chat", "accounts"}) w().delete(t, null, null);
    }

    // ------------------------------------------------------------ exportação

    String csv() {
        Map<Long, String> names = accountNames();
        StringBuilder sb = new StringBuilder("data;hora;tipo;valor;descricao;categoria;conta;natureza\n");
        for (Tx t : txs(null, null, 0)) {
            sb.append(t.date).append(';')
                    .append(t.time == null ? "" : t.time).append(';')
                    .append(t.in() ? "entrada" : "saida").append(';')
                    .append(Money.num(t.amount).replace(".", "")).append(';')
                    .append(clean(t.description)).append(';')
                    .append(clean(t.category)).append(';')
                    .append(clean(names.get(t.accountId))).append(';')
                    .append(t.kind).append('\n');
        }
        return sb.toString();
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace(';', ',').replace('\n', ' ');
    }
}
