package com.lembraai.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Guarda os lembretes e o que já foi feito em cada dia. */
final class Store {
    private Store() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("lembra", Context.MODE_PRIVATE);
    }

    static String dayKey(Calendar d) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                d.get(Calendar.YEAR), d.get(Calendar.MONTH) + 1, d.get(Calendar.DAY_OF_MONTH));
    }

    static String getRemindersRaw(Context c) {
        return prefs(c).getString("reminders", "null");
    }

    static void saveReminders(Context c, String json) {
        prefs(c).edit().putString("reminders", json).apply();
    }

    static List<JSONObject> reminders(Context c) {
        List<JSONObject> out = new ArrayList<>();
        try {
            String raw = getRemindersRaw(c);
            if (raw == null || "null".equals(raw)) return out;
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) out.add(a.getJSONObject(i));
        } catch (Exception ignored) { }
        return out;
    }

    static JSONObject find(Context c, String id) {
        for (JSONObject r : reminders(c)) if (id.equals(r.optString("id"))) return r;
        return null;
    }

    static String getDone(Context c, String day) {
        return prefs(c).getString("done_" + day, "{}");
    }

    static void markDone(Context c, String id) {
        String key = "done_" + dayKey(Calendar.getInstance());
        try {
            JSONObject d = new JSONObject(prefs(c).getString(key, "{}"));
            d.put(id, d.optInt(id, 0) + 1);
            prefs(c).edit().putString(key, d.toString()).putBoolean("pending_" + id, false).apply();
        } catch (Exception ignored) { }
        Scheduler.cancelNag(c, id);
    }

    static void setPending(Context c, String id, boolean v) {
        prefs(c).edit().putBoolean("pending_" + id, v).apply();
    }

    static boolean isPending(Context c, String id) {
        return prefs(c).getBoolean("pending_" + id, false);
    }
}
