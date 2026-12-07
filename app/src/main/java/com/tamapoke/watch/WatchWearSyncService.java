package com.tamapoke.watch;

import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import com.google.android.gms.wearable.ChannelClient;
import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.Wearable;
import com.google.android.gms.wearable.WearableListenerService;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WatchWearSyncService extends WearableListenerService {
    static {
        System.loadLibrary("tamapoke_wear");
    }

    private final ExecutorService installExec = Executors.newSingleThreadExecutor();
    private final Map<ChannelClient.Channel, File> pendingFiles = new ConcurrentHashMap<>();
    private final Map<ChannelClient.Channel, String> replyNodes = new ConcurrentHashMap<>();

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
        File dir = new File(getCacheDir(), "updates");
        if (!dir.exists()) dir.mkdirs();
        File target = new File(dir, "pokegatchi-watch-update.apk");
        if (target.exists()) target.delete();
        pendingFiles.put(channel, target);
        replyNodes.put(channel, channel.getNodeId());
        WatchApkInstaller.sendStatus(this, channel.getNodeId(), "Receiving APK on watch…");
        Wearable.getChannelClient(this).receiveFile(channel, Uri.fromFile(target), false)
                .addOnFailureListener(e ->
                        WatchApkInstaller.sendStatus(this, channel.getNodeId(), "Receive error: " + e.getMessage()));
    }

    @Override
    public void onInputClosed(ChannelClient.Channel channel, int closeReason, int appSpecificErrorCode) {
        if (!WatchApkInstaller.PATH_UPDATE_APK.equals(channel.getPath())) return;
        File target = pendingFiles.remove(channel);
        String nodeId = replyNodes.remove(channel);
        Wearable.getChannelClient(this).close(channel);
        if (closeReason == ChannelClient.ChannelCallback.CLOSE_REASON_NORMAL && target != null && target.length() > 0L) {
            installExec.execute(() -> WatchApkInstaller.installApk(getApplicationContext(), target, nodeId));
        } else {
            WatchApkInstaller.sendStatus(this, nodeId, "APK transfer incomplete (" + closeReason + ")");
        }
    }

    @Override
    public void onMessageReceived(MessageEvent msg) {
        if (!WatchApkInstaller.PATH_VERSION_REQ.equals(msg.getPath())) return;
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = info.getLongVersionCode();
            String reply = (info.versionName != null ? info.versionName : "1.0") + "|" + code;
            Wearable.getMessageClient(this).sendMessage(
                    msg.getSourceNodeId(), WatchApkInstaller.PATH_VERSION_RES, reply.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroy() {
        installExec.shutdownNow();
        super.onDestroy();
    }
}
