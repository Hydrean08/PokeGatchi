package com.tamapoke.watch;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

public class PetNotificationReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            PetNotificationScheduler.rescheduleAfterBoot(context);
            TamaPokeComplicationService.requestUpdate(context);
            return;
        }
        if (!PetNotificationScheduler.ACTION_PET_ALERT.equals(action)) return;
        TamaPokeComplicationService.requestUpdate(context);
        if (!PetNotificationScheduler.isEnabledInPrefs(context)) return;

        if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        int type = intent.getIntExtra(PetNotificationScheduler.EXTRA_ALERT_TYPE, -1);
        String name = intent.getStringExtra(PetNotificationScheduler.EXTRA_PET_NAME);
        if (name == null || name.isEmpty()) name = "PokeGatchi";

        String title;
        String body;
        switch (type) {
            case PetNotificationScheduler.TYPE_CARE:
                title = name + " needs care!";
                body = "Check food, mood, or cleanliness.";
                break;
            case PetNotificationScheduler.TYPE_RESTED:
                title = name + " is fully rested";
                body = "Time to wake up and play.";
                break;
            case PetNotificationScheduler.TYPE_EVOLVE:
                title = name + " is ready to evolve!";
                body = "Open PokeGatchi to witness it.";
                break;
            case PetNotificationScheduler.TYPE_FAREWELL:
                title = name + " is ready for farewell";
                body = "Open PokeGatchi to say goodbye or stay together.";
                break;
            case PetNotificationScheduler.TYPE_HATCH:
                title = "Your egg is ready to hatch!";
                body = "Open PokeGatchi to meet your new partner.";
                break;
            default:
                return;
        }

        PetNotificationScheduler.ensureChannel(context);
        Intent launch = new Intent(context, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                type,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notif = new Notification.Builder(context, PetNotificationScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_pokeball)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build();

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(type, notif);
        }
    }
}
