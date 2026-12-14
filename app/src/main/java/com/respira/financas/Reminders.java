package com.respira.financas;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/** Lembretes de vencimento: um alarme diário às 9h verifica contas e parcelas. */
final class Reminders {
    static final String CHANNEL = "vencimentos";
    static final String ACTION = "com.respira.financas.CHECK";

    private Reminders() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("respira", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction(ACTION);
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = pending(c);
        am.cancel(pi);
        if (!prefs(c).getBoolean("lembretes", true)) return;
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 9);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_MONTH, 1);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
    }

    static void check(Context c, boolean force) {
        if (!force && !prefs(c).getBoolean("lembretes", true)) return;
        Finance f = new Finance(Db.get(c));
        int ahead = prefs(c).getInt("dias_antes", 2);
        List<Finance.Due> list = f.dues(f.today.plusDays(ahead));
        if (list.isEmpty()) {
            if (force) notify(c, "Nenhuma conta vencendo", "Nada vence nos próximos " + Math.max(ahead, 1) + " dias. Respira.");
            return;
        }
        long total = 0;
        StringBuilder sb = new StringBuilder();
        for (Finance.Due d : list) {
            long days = d.daysFrom(f.today);
            String when = days < 0 ? "atrasada" : days == 0 ? "hoje" : days == 1 ? "amanhã" : "dia " + Money.ddMM(d.date);
            if (sb.length() > 0) sb.append('\n');
            sb.append(d.name).append(" · ").append(Money.brl(d.amount)).append(" · ").append(when);
            total += d.amount;
        }
        String title;
        if (list.size() == 1) {
            Finance.Due d = list.get(0);
            long days = d.daysFrom(f.today);
            title = d.name + (days < 0 ? " está atrasada" : days == 0 ? " vence hoje" : days == 1 ? " vence amanhã" : " vence em " + days + " dias");
        } else title = list.size() + " contas vencendo · " + Money.brl(total);
        long avail = f.available();
        sb.append("\nLivre depois das contas: ").append(Money.brl(avail));
        notify(c, title, sb.toString());
    }

    private static void notify(Context c, String title, String text) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Vencimentos", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String first = text.contains("\n") ? text.substring(0, text.indexOf('\n')) : text;
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_leaf)
                .setColor(Ui.ACCENT)
                .setContentTitle(title)
                .setContentText(first)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify(100, n);
    }
}
