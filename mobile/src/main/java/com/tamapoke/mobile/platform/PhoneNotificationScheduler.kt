package com.tamapoke.mobile.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object PhoneNotificationScheduler {
    const val CHANNEL_ID = "pokegatchi_phone_alerts"
    const val ACTION_PET_ALERT = "com.pokegatchi.app.ACTION_PET_ALERT"
    const val EXTRA_ALERT_TYPE = "alert_type"
    const val EXTRA_PET_NAME = "pet_name"

    const val TYPE_CARE = 2001
    const val TYPE_RESTED = 2002
    const val TYPE_EVOLVE = 2003
    const val TYPE_FAREWELL = 2004
    const val TYPE_HATCH = 2005

    private val ALL_TYPES = intArrayOf(TYPE_CARE, TYPE_RESTED, TYPE_EVOLVE, TYPE_FAREWELL, TYPE_HATCH)
    private const val PREFS_NAME = "tamapoke_phone_alerts"
    private const val KEY_ENABLED = "alerts_enabled"
    private const val KEY_PET_NAME = "pet_name"
    private const val KEY_TRIGGER_PREFIX = "trigger_"
    private const val MS_PER_MINUTE = 60_000L

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val ch = NotificationChannel(CHANNEL_ID, "PokeGatchi Alerts", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "Care, evolution, rest, and egg hatch alerts"
        nm.createNotificationChannel(ch)
    }

    fun isEnabledInPrefs(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun cancelAll(context: Context, clearEnabledFlag: Boolean) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (clearEnabledFlag) ed.putBoolean(KEY_ENABLED, false)
        for (type in ALL_TYPES) {
            val pi = buildAlarmIntent(context, type, "", PendingIntent.FLAG_NO_CREATE)
            if (pi != null) {
                am?.cancel(pi)
                pi.cancel()
            }
            nm?.cancel(type)
            ed.remove(KEY_TRIGGER_PREFIX + type)
        }
        ed.apply()
    }

    fun scheduleFromSnapshot(context: Context, schedule: IntArray, petName: String) {
        if (schedule.size < 6 || schedule[0] == 0) {
            cancelAll(context, true)
            return
        }
        ensureChannel(context)
        cancelAll(context, false)

        val safeName = petName.ifEmpty { "PokeGatchi" }
        val nowMs = System.currentTimeMillis()
        val ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        ed.putBoolean(KEY_ENABLED, true)
        ed.putString(KEY_PET_NAME, safeName)

        for (i in ALL_TYPES.indices) {
            val mins = schedule[i + 1]
            if (mins <= 0) continue
            val triggerAt = nowMs + mins * MS_PER_MINUTE
            ed.putLong(KEY_TRIGGER_PREFIX + ALL_TYPES[i], triggerAt)
            armAlarm(context, ALL_TYPES[i], safeName, triggerAt)
        }
        ed.apply()
    }

    fun rescheduleAfterBoot(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return
        ensureChannel(context)
        val petName = prefs.getString(KEY_PET_NAME, "PokeGatchi") ?: "PokeGatchi"
        val nowMs = System.currentTimeMillis()
        for (type in ALL_TYPES) {
            val triggerAt = prefs.getLong(KEY_TRIGGER_PREFIX + type, 0L)
            if (triggerAt > nowMs) armAlarm(context, type, petName, triggerAt)
        }
    }

    private fun armAlarm(context: Context, type: Int, petName: String, triggerAtMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildAlarmIntent(context, type, petName, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
    }

    private fun buildAlarmIntent(context: Context, type: Int, petName: String, flags: Int): PendingIntent? {
        val intent = Intent(context, PhoneNotificationReceiver::class.java).apply {
            action = ACTION_PET_ALERT
            putExtra(EXTRA_ALERT_TYPE, type)
            putExtra(EXTRA_PET_NAME, petName)
        }
        return PendingIntent.getBroadcast(context, type, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }
}
