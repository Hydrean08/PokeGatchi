package com.tamapoke.watch;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.util.Log;
import com.google.android.gms.wearable.ChannelClient;
import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.Wearable;
import com.google.android.gms.wearable.WearableListenerService;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WatchWearSyncService extends WearableListenerService {
    static {
        System.loadLibrary("tamapoke_wear");
    }

    private static final ExecutorService INSTALL_EXEC = Executors.newSingleThreadExecutor();
    private static volatile ChannelClient.Channel activeChannel = null;

    @Override
    public void onDataChanged(DataEventBuffer dataEvents) {
        super.onDataChanged(dataEvents);
        for (DataEvent event : dataEvents) {
            if (event.getType() == DataEvent.TYPE_CHANGED) {
                WearSyncClient.applyRemoteItem(this, event.getDataItem());
            }
        }
    }

    @Override
    public void onChannelOpened(ChannelClient.Channel channel) {
        if (!WatchApkInstaller.PATH_UPDATE_APK.equals(channel.getPath())) return;
        ChannelClient.Channel prev = activeChannel;
        activeChannel = channel;
        if (prev != null && !prev.equals(channel)) {
            Wearable.getChannelClient(this).close(prev);
        }
        File target = WatchApkInstaller.getUpdateApkFile(this);
        if (target.exists()) target.delete();
        String nodeId = channel.getNodeId();
        Log.i("PokeGatchi", "onChannelOpened update-apk from " + nodeId);
        WatchApkInstaller.sendStatus(this, nodeId, "Receiving APK on watch…");
        Wearable.getChannelClient(this).receiveFile(channel, Uri.fromFile(target), false)
                .addOnFailureListener(e ->
                        WatchApkInstaller.sendStatus(this, nodeId, "Receive error: " + e.getMessage()));
    }

    @Override
    public void onInputClosed(ChannelClient.Channel channel, int closeReason, int appSpecificErrorCode) {
        if (!WatchApkInstaller.PATH_UPDATE_APK.equals(channel.getPath())) return;
        final Context appCtx = getApplicationContext();
        final String nodeId = channel.getNodeId();
        Wearable.getChannelClient(appCtx).close(channel);
        ChannelClient.Channel cur = activeChannel;
        if (cur != null && !cur.equals(channel)) {
            Log.i("PokeGatchi", "Ignoring superseded update channel close reason=" + closeReason);
            return;
        }
        activeChannel = null;
        INSTALL_EXEC.execute(() -> {
            File target = WatchApkInstaller.getUpdateApkFile(appCtx);
            long len = target.length();
            if (len == 0L) {
                try { Thread.sleep(400L); } catch (InterruptedException ignored) {}
                len = target.length();
            }
            Log.i("PokeGatchi", "onInputClosed reason=" + closeReason + " bytes=" + len);
            boolean okReason = closeReason == ChannelClient.ChannelCallback.CLOSE_REASON_NORMAL
                    || closeReason == ChannelClient.ChannelCallback.CLOSE_REASON_REMOTE_CLOSE;
            if (okReason && target.exists() && len > 100_000L) {
                WatchApkInstaller.installApk(appCtx, target, nodeId);
            } else {
                WatchApkInstaller.sendStatus(appCtx, nodeId,
                        "APK transfer incomplete (r=" + closeReason + ", bytes=" + len + ")");
            }
        });
    }

    @Override
    public void onMessageReceived(MessageEvent msg) {
        if (!WatchApkInstaller.PATH_VERSION_REQ.equals(msg.getPath())) return;
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            String reply = (info.versionName != null ? info.versionName : "1.0") + "|" + info.getLongVersionCode();
            Wearable.getMessageClient(this).sendMessage(
                    msg.getSourceNodeId(), WatchApkInstaller.PATH_VERSION_RES, reply.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }
}
