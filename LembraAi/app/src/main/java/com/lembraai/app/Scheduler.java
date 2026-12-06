package com.lembraai.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Calcula o próximo aviso, agenda alarmes e mostra as notificações. */
final class Scheduler {
    private Scheduler() {}

    static final String CHANNEL = "lembretes";
    static final String ACTION_FIRE = "com.lembraai.app.FIRE";
    static final String ACTION_NAG = "com.lembraai.app.NAG";
    static final String ACTION_SNOOZE = "com.lembraai.app.SNOOZE_FIRE";
    static final long TEN_MIN = 10L * 60L * 1000L;
    static final int MAX_NAGS = 3;

    // ---------- horários ----------
    static int toMin(String t) {
        try {
            String[] p = t.split(":");
            return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        } catch (Exception e) {
            return 0;
        }
    }

    static List<Integer> slots(JSONObject r) {
        List<Integer> out = new ArrayList<>();
        if ("fixed".equals(r.optString("mode"))) {
            out.add(toMin(r.optString("time", "08:00")));
            return out;
        }
        int s = toMin(r.optString("start", "07:00"));
        int e = toMin(r.optString("end", "22:00"));
        int every = Math.max(5, r.optInt("every", 60));
        for (int m = s; m <= e; m += every) out.add(m);
        return out;
    }

    static boolean activeOn(JSONObject r, Calendar day) {
        JSONArray d = r.optJSONArray("days");
        if (d == null) return true;
        return d.optBoolean(day.get(Calendar.DAY_OF_WEEK) - 1, true); // 0 = domingo
    }

    /** Horário (em ms) do próximo aviso depois de "after", ou -1 se não houver. */
    static long nextAfter(Context c, long after) {
        List<JSONObject> list = Store.reminders(c);
        long best = -1;
        for (int dayOffset = 0; dayOffset <= 7; dayOffset++) {
            Calendar day = Calendar.getInstance();
            day.setTimeInMillis(after);
            day.add(Calendar.DAY_OF_YEAR, dayOffset);
            day.set(Calendar.HOUR_OF_DAY, 0);
            day.set(Calendar.MINUTE, 0);
            day.set(Calendar.SECOND, 0);
            day.set(Calendar.MILLISECOND, 0);
            for (JSONObject r : list) {
                if (!activeOn(r, day)) continue;
                for (int m : slots(r)) {
                    Calendar t = (Calendar) day.clone();
                    t.set(Calendar.HOUR_OF_DAY, m / 60);
                    t.set(Calendar.MINUTE, m % 60);
                    long ms = t.getTimeInMillis();
                    if (ms > after && (best < 0 || ms < best)) best = ms;
                }
            }
            if (best > 0) return best;
        }
        return best;
    }

    /** Lembretes que caem exatamente no minuto "at". */
    static List<JSONObject> dueAt(Context c, long at) {
        List<JSONObject> out = new ArrayList<>();
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(at);
        int minute = t.get(Calendar.HOUR_OF_DAY) * 60 + t.get(Calendar.MINUTE);
        for (JSONObject r : Store.reminders(c)) {
            if (activeOn(r, t) && slots(r).contains(minute)) out.add(r);
        }
        return out;
    }

    // ---------- alarmes ----------
    private static PendingIntent pi(Context c, String action, int code, String id, int attempt, long at) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(action);
        if (id != null) i.putExtra("id", id);
        i.putExtra("attempt", attempt);
        i.putExtra("at", at);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void setAlarm(Context c, long at, PendingIntent p) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        }
    }

    static void scheduleNext(Context c) {
        long at = nextAfter(c, System.currentTimeMillis());
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent p = pi(c, ACTION_FIRE, 1, null, 0, at);
        if (at < 0) {
            if (am != null) am.cancel(p);
            return;
        }
        setAlarm(c, at, p);
    }

    static void scheduleNag(Context c, String id, int attempt) {
        long at = System.currentTimeMillis() + TEN_MIN;
        setAlarm(c, at, pi(c, ACTION_NAG, 1000 + (id.hashCode() & 0xFFFF), id, attempt, at));
    }

    static void cancelNag(Context c, String id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pi(c, ACTION_NAG, 1000 + (id.hashCode() & 0xFFFF), id, 0, 0));
    }

    static void scheduleSnooze(Context c, String id) {
        long at = System.currentTimeMillis() + TEN_MIN;
        setAlarm(c, at, pi(c, ACTION_SNOOZE, 200000 + (id.hashCode() & 0xFFFF), id, 0, at));
    }

    // ---------- notificações ----------
    static void ensureChannel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Avisos dos seus lembretes");
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
    }

    static int notifId(String id) {
        return 5000 + (id.hashCode() & 0xFFFF);
    }

    static void show(Context c, String id, String title, String body, boolean withActions) {
        ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_bell)
                .setColor(0xFF6D28D9)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(openPi)
                .setAutoCancel(true);

        if (withActions) {
            Intent done = new Intent(c, ActionReceiver.class).setAction(ActionReceiver.DONE).putExtra("id", id);
            Intent later = new Intent(c, ActionReceiver.class).setAction(ActionReceiver.LATER).putExtra("id", id);
            int code = id.hashCode() & 0xFFFF;
            b.addAction(new Notification.Action.Builder(null, "Adiar 10 min",
                    PendingIntent.getBroadcast(c, 300000 + code, later, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
            b.addAction(new Notification.Action.Builder(null, "Feito",
                    PendingIntent.getBroadcast(c, 400000 + code, done, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
        }
        try {
            nm.notify(notifId(id), b.build());
        } catch (SecurityException ignored) {
            // sem permissão de notificação
        }
    }

    /** Mostra o aviso de um lembrete e, se pedido, agenda a insistência. */
    static void remind(Context c, JSONObject r, int attempt) {
        String id = r.optString("id");
        String name = r.optString("name", "Lembrete");
        String qty = r.optString("qty", "");
        String title = attempt > 0 ? "Ainda não marcou: " + name.toLowerCase() : "Hora de: " + name.toLowerCase();
        String body = (qty.isEmpty() ? "" : qty + " · ") + "Toque em Feito para registrar";
        show(c, id, title, body, true);
        if (r.optBoolean("insist", false) && attempt < MAX_NAGS) {
            Store.setPending(c, id, true);
            scheduleNag(c, id, attempt + 1);
        }
    }
}
