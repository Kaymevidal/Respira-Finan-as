package com.respira.financas;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Estado do backup manual: quando foi o último e quando lembrar. O app não tem backup automático. */
final class Backup {
    static final String LAST = "ultimo_backup";
    static final String SNOOZE = "backup_adiado_ate";
    /** Lembrar de novo depois deste número de dias sem backup. */
    static final int REMIND_DAYS = 30;
    /** Só lembra quando já existe algo que valha a pena guardar. */
    static final int MIN_TX = 5;

    private Backup() {}

    static void start(MainActivity a) {
        a.createDocument("application/octet-stream", "respira-backup-" + MainActivity.fileStamp() + ".db", MainActivity.REQ_BACKUP);
    }

    static void markDone(MainActivity a) {
        a.prefs.edit().putLong(LAST, System.currentTimeMillis()).remove(SNOOZE).apply();
    }

    static void snooze(MainActivity a) {
        a.prefs.edit().putLong(SNOOZE, System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000).apply();
    }

    /** Data do último backup, ou null se nunca foi feito. */
    static LocalDate last(MainActivity a) {
        long ms = a.prefs.getLong(LAST, 0);
        return ms == 0 ? null : Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    static boolean shouldRemind(MainActivity a) {
        if (System.currentTimeMillis() < a.prefs.getLong(SNOOZE, 0)) return false;
        LocalDate last = last(a);
        if (last != null && ChronoUnit.DAYS.between(last, LocalDate.now()) < REMIND_DAYS) return false;
        return Db.get(a).txCount() >= MIN_TX;
    }

    /** "Último backup: 14/12/2026." ou "Você ainda não fez nenhum backup." */
    static String statusText(MainActivity a) {
        LocalDate last = last(a);
        if (last == null) return "Você ainda não fez nenhum backup.";
        return "Último backup: " + String.format(Money.BR, "%02d/%02d/%d", last.getDayOfMonth(), last.getMonthValue(), last.getYear()) + ".";
    }
}
