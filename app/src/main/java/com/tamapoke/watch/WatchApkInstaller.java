package com.tamapoke.watch;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;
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
    private static final String APK_MIME = "application/vnd.android.package-archive";

    private WatchApkInstaller() {}

    public static File getUpdateApkFile(Context ctx) {
        File dir = new File(ctx.getCacheDir(), "updates");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "pokegatchi-watch-update.apk");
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
            sendStatus(ctx, replyNodeId, "Allow installs for PokeGatchi on watch, then retry");
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + ctx.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Exception e) {
                sendStatus(ctx, replyNodeId, "Watch blocked unknown-app settings: " + e.getMessage());
            }
            return;
        }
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
            ctx.startActivity(i);
            sendStatus(ctx, replyNodeId, "Confirm install prompt on watch");
        } catch (Exception e) {
            sendStatus(ctx, replyNodeId, "Watch cannot open installer: " + e.getMessage());
        }
    }
}
