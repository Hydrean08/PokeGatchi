package com.tamapoke.mobile.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.tamapoke.mobile.MainActivity
import com.tamapoke.mobile.R

class PhoneNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                PhoneNotificationScheduler.rescheduleAfterBoot(context)
                TamaPokeWidgetProvider.requestUpdate(context)
                return
            }
            PhoneNotificationScheduler.ACTION_PET_ALERT -> {
                TamaPokeWidgetProvider.requestUpdate(context)
                if (!PhoneNotificationScheduler.isEnabledInPrefs(context)) return
            }
            else -> return
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val type = intent.getIntExtra(PhoneNotificationScheduler.EXTRA_ALERT_TYPE, -1)
        val name = intent.getStringExtra(PhoneNotificationScheduler.EXTRA_PET_NAME)?.ifEmpty { "PokeGatchi" } ?: "PokeGatchi"

        val (title, body) = when (type) {
            PhoneNotificationScheduler.TYPE_CARE -> "$name needs care!" to "Check food, mood, or cleanliness."
            PhoneNotificationScheduler.TYPE_RESTED -> "$name is fully rested" to "Time to wake up and play."
            PhoneNotificationScheduler.TYPE_EVOLVE -> "$name is ready to evolve!" to "Open PokeGatchi to witness it."
            PhoneNotificationScheduler.TYPE_FAREWELL -> "$name is ready for farewell" to "Open PokeGatchi to say goodbye or stay."
            PhoneNotificationScheduler.TYPE_HATCH -> "Your egg is ready to hatch!" to "Open PokeGatchi to meet your new partner."
            else -> return
        }

        PhoneNotificationScheduler.ensureChannel(context)
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, type, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = Notification.Builder(context, PhoneNotificationScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_pokeball)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(type, notif)
    }
}
