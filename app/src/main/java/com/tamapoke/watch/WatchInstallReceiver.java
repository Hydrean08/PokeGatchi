package com.tamapoke.watch;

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
                try {
                    context.startActivity(confirm);
                    WatchApkInstaller.sendStatus(context, nodeId, "Confirm update prompt on your watch");
                } catch (Exception e) {
                    WatchApkInstaller.sendStatus(context, nodeId, "Watch blocked prompt: " + e.getMessage());
                }
            }
            return;
        }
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
