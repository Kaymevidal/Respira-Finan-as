package com.respira.financas;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Recebe o alarme diário e o boot do aparelho (para reagendar). */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (Reminders.ACTION.equals(action)) Reminders.check(c, false);
        else Reminders.schedule(c);
    }
}
