package com.tamapoke.watch;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class PetNotificationScheduler {
    public static final String CHANNEL_ID = "pokegatchi_pet_alerts";
    public static final String ACTION_PET_ALERT = "com.pokegatchi.app.ACTION_PET_ALERT";
    public static final String EXTRA_ALERT_TYPE = "alert_type";
    public static final String EXTRA_PET_NAME = "pet_name";

    public static final int TYPE_CARE = 1001;
    public static final int TYPE_RESTED = 1002;
    public static final int TYPE_EVOLVE = 1003;
    public static final int TYPE_FAREWELL = 1004;
    public static final int TYPE_HATCH = 1005;

    private static final int[] ALL_TYPES = {
            TYPE_CARE, TYPE_RESTED, TYPE_EVOLVE, TYPE_FAREWELL, TYPE_HATCH
    };

    private static final String PREFS_NAME = "tamapoke_wear_alerts";
    private static final String KEY_ENABLED = "alerts_enabled";
    private static final String KEY_PET_NAME = "pet_name";
    private static final String KEY_TRIGGER_PREFIX = "trigger_";
    private static final long MS_PER_MINUTE = 60_000L;

    private PetNotificationScheduler() {
    }

    public static void ensureChannel(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "PokeGatchi Alerts", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Care, evolution, rest, and egg hatch alerts");
        nm.createNotificationChannel(ch);
    }

    public static boolean isEnabledInPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ENABLED, false);
    }

    public static void cancelAll(Context context, boolean clearEnabledFlag) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        SharedPreferences.Editor ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        if (clearEnabledFlag) ed.putBoolean(KEY_ENABLED, false);
        for (int type : ALL_TYPES) {
            if (am != null) {
                PendingIntent pi = buildAlarmIntent(context, type, "", PendingIntent.FLAG_NO_CREATE);
                if (pi != null) {
                    am.cancel(pi);
                    pi.cancel();
                }
            }
            if (nm != null) nm.cancel(type);
            ed.remove(KEY_TRIGGER_PREFIX + type);
        }
        ed.apply();
    }

    public static void scheduleFromSnapshot(Context context, int[] schedule, String petName) {
        if (schedule == null || schedule.length < 6 || schedule[0] == 0) {
            cancelAll(context, true);
            return;
        }
        ensureChannel(context);
        cancelAll(context, false);

        String safeName = (petName != null && !petName.isEmpty()) ? petName : "PokeGatchi";
        long nowMs = System.currentTimeMillis();
        SharedPreferences.Editor ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        ed.putBoolean(KEY_ENABLED, true);
        ed.putString(KEY_PET_NAME, safeName);

        int[] mins = {schedule[1], schedule[2], schedule[3], schedule[4], schedule[5]};
        for (int i = 0; i < ALL_TYPES.length; i++) {
            if (mins[i] <= 0) continue;
            long triggerAt = nowMs + mins[i] * MS_PER_MINUTE;
            ed.putLong(KEY_TRIGGER_PREFIX + ALL_TYPES[i], triggerAt);
            armAlarm(context, ALL_TYPES[i], safeName, triggerAt);
        }
        ed.apply();
    }

    public static void rescheduleAfterBoot(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_ENABLED, false)) return;
        ensureChannel(context);
        String petName = prefs.getString(KEY_PET_NAME, "PokeGatchi");
        long nowMs = System.currentTimeMillis();
        for (int type : ALL_TYPES) {
            long triggerAt = prefs.getLong(KEY_TRIGGER_PREFIX + type, 0L);
            if (triggerAt > nowMs) {
                armAlarm(context, type, petName, triggerAt);
            }
        }
    }

    private static void armAlarm(Context context, int type, String petName, long triggerAtMs) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = buildAlarmIntent(context, type, petName, PendingIntent.FLAG_UPDATE_CURRENT);
        if (pi != null) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
        }
    }

    private static PendingIntent buildAlarmIntent(Context context, int type, String petName, int flags) {
        Intent intent = new Intent(context, PetNotificationReceiver.class);
        intent.setAction(ACTION_PET_ALERT);
        intent.putExtra(EXTRA_ALERT_TYPE, type);
        intent.putExtra(EXTRA_PET_NAME, petName);
        return PendingIntent.getBroadcast(context, type, intent, flags | PendingIntent.FLAG_IMMUTABLE);
    }
}
