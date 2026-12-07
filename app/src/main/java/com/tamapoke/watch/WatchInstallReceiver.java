package com.tamapoke.watch;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import java.io.File;

public class WatchInstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        String nodeId = intent.getStringExtra(WatchApkInstaller.EXTRA_REPLY_NODE);

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = Build.VERSION.SDK_INT >= 33
                    ? intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class)
                    : intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (WatchApkInstaller.isForeground()) {
                    try {
                        context.startActivity(confirm);
                        WatchApkInstaller.sendStatus(context, nodeId, "Confirm update prompt on your watch");
                        return;
                    } catch (Exception ignored) {
                    }
                }
                WatchApkInstaller.setPendingConfirm(confirm);
                PendingIntent pi = PendingIntent.getActivity(
                        context, 4303, confirm, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                boolean posted = WatchApkInstaller.postUpdateNotification(
                        context, "PokeGatchi update ready", "Tap to confirm install", pi);
                WatchApkInstaller.sendStatus(context, nodeId, posted
                        ? "Tap watch notification to confirm update"
                        : "Open PokeGatchi on watch to confirm update");
            }
            return;
        }
        WatchApkInstaller.clearPendingState(context);
        File cached = new File(new File(context.getCacheDir(), "updates"), "pokegatchi-watch-update.apk");
        if (cached.exists()) cached.delete();
        if (status == PackageInstaller.STATUS_SUCCESS) {
            WatchApkInstaller.sendStatus(context, nodeId, "Watch updated successfully!");
        } else {
            WatchApkInstaller.sendStatus(context, nodeId,
                    "Watch install blocked (" + status + "): " + (msg != null ? msg : "unknown error"));
        }
    }
}
