package com.lembraai.app;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Botões "Feito" e "Adiar 10 min" da notificação. */
public class ActionReceiver extends BroadcastReceiver {
    static final String DONE = "com.lembraai.app.DONE";
    static final String LATER = "com.lembraai.app.LATER";

    @Override
    public void onReceive(Context c, Intent i) {
        String id = i.getStringExtra("id");
        if (id == null) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(Scheduler.notifId(id));

        if (DONE.equals(i.getAction())) {
            Store.markDone(c, id);
        } else if (LATER.equals(i.getAction())) {
            Store.setPending(c, id, false);
            Scheduler.cancelNag(c, id);
            Scheduler.scheduleSnooze(c, id);
        }
    }
}
