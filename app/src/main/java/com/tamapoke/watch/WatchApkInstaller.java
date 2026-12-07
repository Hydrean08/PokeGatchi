package com.tamapoke.watch;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public final class WatchApkInstaller {
    public static final String PATH_UPDATE_STATUS = "/pokegatchi/watch-update-status";
    public static final String PATH_UPDATE_APK = "/pokegatchi/update-apk";
    public static final String PATH_VERSION_REQ = "/pokegatchi/watch-version-req";
    public static final String PATH_VERSION_RES = "/pokegatchi/watch-version-res";
    public static final String EXTRA_REPLY_NODE = "reply_node";
    public static final String EXTRA_UPDATE_ACTION = "watch_update_action";
    public static final String ACTION_INSTALL_PENDING = "install_pending";
    private static final String APK_MIME = "application/vnd.android.package-archive";
    private static final String CHANNEL_UPDATES = "pokegatchi_watch_updates";
    private static final int NOTIF_ID_UPDATE = 4302;
    private static final String PREFS_UPDATE = "pokegatchi_watch_update";
    private static final String KEY_PENDING_INSTALL = "pending_install";
    private static final String KEY_PENDING_NODE = "pending_reply_node";

    private static volatile boolean foreground = false;
    private static volatile Intent pendingConfirmIntent = null;

    private WatchApkInstaller() {}

    public static void setForeground(boolean isForeground) {
        foreground = isForeground;
    }

    public static boolean isForeground() {
        return foreground;
    }

    public static void setPendingConfirm(Intent confirm) {
        pendingConfirmIntent = confirm;
    }

    public static Intent consumePendingConfirm() {
        Intent out = pendingConfirmIntent;
        pendingConfirmIntent = null;
        return out;
    }

    public static void markPendingInstall(Context ctx, String nodeId) {
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDING_INSTALL, true)
                .putString(KEY_PENDING_NODE, nodeId != null ? nodeId : "")
                .apply();
    }

    public static String consumePendingInstallNode(Context ctx) {
        if (ctx == null) return null;
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_PENDING_INSTALL, false)) return null;
        String node = prefs.getString(KEY_PENDING_NODE, "");
        prefs.edit().putBoolean(KEY_PENDING_INSTALL, false).remove(KEY_PENDING_NODE).apply();
        return node;
    }

    public static void clearPendingState(Context ctx) {
        pendingConfirmIntent = null;
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDING_INSTALL, false)
                .remove(KEY_PENDING_NODE)
                .apply();
        cancelUpdateNotification(ctx);
    }

    public static File getUpdateApkFile(Context ctx) {
        File dir = new File(ctx.getCacheDir(), "updates");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "pokegatchi-watch-update.apk");
    }

    public static boolean postUpdateNotification(
            Context ctx, String title, String body, PendingIntent contentIntent) {
        if (ctx == null) return false;
        if (Build.VERSION.SDK_INT >= 33 &&
                ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return false;
        if (nm.getNotificationChannel(CHANNEL_UPDATES) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_UPDATES, "PokeGatchi Updates", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Watch app update prompts pushed from your phone");
            nm.createNotificationChannel(ch);
        }
        Notification notif = new Notification.Builder(ctx, CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.ic_notif_pokeball)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build();
        nm.notify(NOTIF_ID_UPDATE, notif);
        return true;
    }

    public static void cancelUpdateNotification(Context ctx) {
        if (ctx == null) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIF_ID_UPDATE);
    }

    public static boolean openUnknownSourcesFromForeground(Activity activity, String replyNodeId) {
        if (activity == null) return false;
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(i);
            return true;
        } catch (Exception e) {
            Toast.makeText(activity, "Allow installs via ADB appops (see README)", Toast.LENGTH_LONG).show();
            sendStatus(activity, replyNodeId, "Watch hides unknown-apps menu — run ADB appops from README");
            return false;
        }
    }

    public static void sendStatus(Context ctx, String nodeId, String msg) {
        if (ctx == null || msg == null) return;
        Log.i("PokeGatchi", "WatchUpdateStatus: " + msg);
        byte[] data = msg.getBytes(StandardCharsets.UTF_8);
        if (nodeId != null && !nodeId.isEmpty()) {
            Wearable.getMessageClient(ctx).sendMessage(nodeId, PATH_UPDATE_STATUS, data);
        } else {
            Wearable.getNodeClient(ctx).getConnectedNodes().addOnSuccessListener(nodes -> {
                for (Node n : nodes) {
                    Wearable.getMessageClient(ctx).sendMessage(n.getId(), PATH_UPDATE_STATUS, data);
                }
            });
        }
    }

    public static void installApk(Context ctx, File apkFile, String replyNodeId) {
        if (ctx == null || apkFile == null || !apkFile.exists() || apkFile.length() <= 0L) {
            sendStatus(ctx, replyNodeId, "APK missing on watch");
            return;
        }
        if (!ctx.getPackageManager().canRequestPackageInstalls()) {
            markPendingInstall(ctx, replyNodeId);
            Intent launch = new Intent(ctx, MainActivity.class);
            launch.putExtra(EXTRA_UPDATE_ACTION, ACTION_INSTALL_PENDING);
            launch.putExtra(EXTRA_REPLY_NODE, replyNodeId);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            if (isForeground()) {
                try {
                    ctx.startActivity(launch);
                    sendStatus(ctx, replyNodeId, "Allow installs for PokeGatchi on watch");
                } catch (Exception e) {
                    sendStatus(ctx, replyNodeId, "Open PokeGatchi on watch to allow installs & update");
                }
            } else {
                PendingIntent pi = PendingIntent.getActivity(
                        ctx, NOTIF_ID_UPDATE, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                boolean posted = postUpdateNotification(
                        ctx, "PokeGatchi update ready", "Tap to allow installs & update", pi);
                sendStatus(ctx, replyNodeId, posted
                        ? "Tap watch notification to allow installs & update"
                        : "Open PokeGatchi on watch to allow installs & update");
            }
            return;
        }
        ctx.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDING_INSTALL, false)
                .remove(KEY_PENDING_NODE)
                .apply();
        sendStatus(ctx, replyNodeId, "Starting install on watch…");
        PackageInstaller installer = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        PackageInstaller.Session session = null;
        try {
            int sessionId = installer.createSession(params);
            session = installer.openSession(sessionId);
            try (FileInputStream in = new FileInputStream(apkFile);
                 OutputStream out = session.openWrite("watch_update", 0, apkFile.length())) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
                session.fsync(out);
            }
            Intent cb = new Intent(ctx, WatchInstallReceiver.class);
            cb.putExtra(EXTRA_REPLY_NODE, replyNodeId);
            PendingIntent pi = PendingIntent.getBroadcast(
                    ctx, 4301, cb, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            session.commit(pi.getIntentSender());
        } catch (Exception e) {
            if (session != null) session.abandon();
            sendStatus(ctx, replyNodeId, "Session failed (" + e.getMessage() + "), trying viewer…");
            fallbackActionView(ctx, apkFile, replyNodeId);
        }
    }

    private static void fallbackActionView(Context ctx, File apkFile, String replyNodeId) {
        try {
            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", apkFile);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, APK_MIME);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            if (isForeground()) {
                ctx.startActivity(i);
                sendStatus(ctx, replyNodeId, "Confirm install prompt on watch");
            } else {
                setPendingConfirm(i);
                PendingIntent pi = PendingIntent.getActivity(
                        ctx, 4304, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                boolean posted = postUpdateNotification(
                        ctx, "PokeGatchi update ready", "Tap to install update", pi);
                sendStatus(ctx, replyNodeId, posted
                        ? "Tap watch notification to install update"
                        : "Open PokeGatchi on watch to install update");
            }
        } catch (Exception e) {
            sendStatus(ctx, replyNodeId, "Watch cannot open installer: " + e.getMessage());
        }
    }
}
