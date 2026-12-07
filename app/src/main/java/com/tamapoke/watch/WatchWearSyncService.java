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
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WatchWearSyncService extends WearableListenerService {
    static {
        System.loadLibrary("tamapoke_wear");
    }

    private static final ExecutorService INSTALL_EXEC = Executors.newSingleThreadExecutor();
    private static volatile ChannelClient.Channel activeChannel = null;
    private static final String PATH_REGION_PACK = "/pokegatchi/region-pack";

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
        String p = channel.getPath();
        if (PATH_REGION_PACK.equals(p)) {
            File target = new File(getCacheDir(), "incoming_region.pak");
            if (target.exists()) target.delete();
            Wearable.getChannelClient(this).receiveFile(channel, Uri.fromFile(target), false);
            return;
        }
        if (!WatchApkInstaller.PATH_UPDATE_APK.equals(p)) return;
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
        String p = channel.getPath();
        if (PATH_REGION_PACK.equals(p)) {
            final Context appCtx = getApplicationContext();
            final String nodeId = channel.getNodeId();
            Wearable.getChannelClient(appCtx).close(channel);
            INSTALL_EXEC.execute(() -> unpackRegionOnWatch(appCtx, nodeId));
            return;
        }
        if (!WatchApkInstaller.PATH_UPDATE_APK.equals(p)) return;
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

    private static int readLeU16(DataInputStream inp) throws Exception {
        byte[] b = new byte[2];
        inp.readFully(b);
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
    }

    private static long readLeU32(DataInputStream inp) throws Exception {
        byte[] b = new byte[4];
        inp.readFully(b);
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xFFFFFFFFL;
    }

    private static void unpackRegionOnWatch(Context appCtx, String nodeId) {
        File pak = new File(appCtx.getCacheDir(), "incoming_region.pak");
        if (!pak.exists() || pak.length() < 1000L) return;
        try (DataInputStream inp = new DataInputStream(new BufferedInputStream(new FileInputStream(pak)))) {
            byte[] magic = new byte[4];
            inp.readFully(magic);
            if (!"TPAK".equals(new String(magic, StandardCharsets.US_ASCII))) return;
            int cnt = readLeU16(inp);
            if (cnt <= 0 || cnt > 2000) return;
            ArrayList<String> names = new ArrayList<>(cnt);
            int[] sizes = new int[cnt];
            for (int i = 0; i < cnt; i++) {
                int nl = inp.readUnsignedByte();
                byte[] nb = new byte[nl];
                inp.readFully(nb);
                String rel = new String(nb, StandardCharsets.UTF_8);
                long sz = readLeU32(inp);
                if (!rel.startsWith("mons/") || rel.contains("..") || sz > 3500000L) return;
                names.add(rel);
                sizes[i] = (int) sz;
            }
            byte[] buf = new byte[16384];
            for (int i = 0; i < cnt; i++) {
                File out = new File(appCtx.getFilesDir(), names.get(i));
                if (out.getParentFile() != null) out.getParentFile().mkdirs();
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    int rem = sizes[i];
                    while (rem > 0) {
                        int n = inp.read(buf, 0, Math.min(buf.length, rem));
                        if (n <= 0) return;
                        fos.write(buf, 0, n);
                        rem -= n;
                    }
                }
            }
            WatchApkInstaller.sendStatus(appCtx, nodeId, "Region sprites installed on Watch (" + cnt + ")!");
        } catch (Exception e) {
            WatchApkInstaller.sendStatus(appCtx, nodeId, "Watch sprite unpack error: " + e.getMessage());
        } finally {
            pak.delete();
        }
    }
}
