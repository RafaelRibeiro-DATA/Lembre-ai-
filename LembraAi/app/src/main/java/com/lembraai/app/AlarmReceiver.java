package com.lembraai.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

/** Disparado pelo AlarmManager na hora de um lembrete. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String action = i.getAction();
        if (Scheduler.ACTION_FIRE.equals(action)) {
            long at = i.getLongExtra("at", System.currentTimeMillis());
            for (JSONObject r : Scheduler.dueAt(c, at)) Scheduler.remind(c, r, 0);
            Scheduler.scheduleNext(c);
        } else if (Scheduler.ACTION_NAG.equals(action)) {
            String id = i.getStringExtra("id");
            if (id == null || !Store.isPending(c, id)) return;
            JSONObject r = Store.find(c, id);
            if (r != null) Scheduler.remind(c, r, i.getIntExtra("attempt", 1));
        } else if (Scheduler.ACTION_SNOOZE.equals(action)) {
            String id = i.getStringExtra("id");
            JSONObject r = id == null ? null : Store.find(c, id);
            if (r != null) Scheduler.remind(c, r, 0);
        }
    }
}
