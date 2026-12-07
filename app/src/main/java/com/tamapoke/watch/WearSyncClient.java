package com.tamapoke.watch;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import com.google.android.gms.wearable.DataClient;
import com.google.android.gms.wearable.DataItem;
import com.google.android.gms.wearable.DataMap;
import com.google.android.gms.wearable.DataMapItem;
import com.google.android.gms.wearable.PutDataMapRequest;
import com.google.android.gms.wearable.Wearable;

public final class WearSyncClient {
    public static final String SYNC_PATH = "/pokegatchi/save";
    public static final String ACTION_SAVE_SYNCED = "com.pokegatchi.app.ACTION_SAVE_SYNCED";
    public static final String SOURCE_WATCH = "watch";

    private static final String PREFS_NAME = "tamapoke_wear_sync";
    private static final String KEY_LAST_LOCAL_MS = "last_local_ms";
    private static final String KEY_LAST_PUSHED_MUT_MS = "last_pushed_mut_ms";
    private static final String KEY_LAST_APPLIED_MS = "last_applied_ms";
    private static final String KEY_LAST_WEATHER_TS = "last_weather_ts";

    private WearSyncClient() {
    }

    public static native boolean nativeMergeSaveToDir(String filesDir, byte[] data, boolean remoteIsNewer);

    public static void pushSave(Context context, byte[] blob, long mutatedMs) {
        if (context == null || blob == null || blob.length == 0 || mutatedMs <= 0L) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastPushed = prefs.getLong(KEY_LAST_PUSHED_MUT_MS, 0L);
        if (mutatedMs <= lastPushed) return;
        prefs.edit()
                .putLong(KEY_LAST_LOCAL_MS, mutatedMs)
                .putLong(KEY_LAST_PUSHED_MUT_MS, mutatedMs)
                .apply();
        PutDataMapRequest req = PutDataMapRequest.create(SYNC_PATH);
        DataMap map = req.getDataMap();
        map.putByteArray("nvs_blob", blob);
        map.putLong("sync_ms", mutatedMs);
        map.putString("source", SOURCE_WATCH);
        Wearable.getDataClient(context.getApplicationContext())
                .putDataItem(req.asPutDataRequest().setUrgent());
    }

    public static void pullLatest(Context context, Runnable onMerged) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        DataClient client = Wearable.getDataClient(app);
        client.getDataItems(Uri.parse("wear://*" + SYNC_PATH)).addOnSuccessListener(items -> {
            boolean mergedAny = false;
            try {
                for (DataItem item : items) {
                    if (applyRemoteItem(app, item)) {
                        mergedAny = true;
                    }
                }
            } finally {
                items.release();
            }
            if (mergedAny && onMerged != null) {
                onMerged.run();
            }
        });
    }

    public static boolean applyRemoteItem(Context context, DataItem item) {
        if (context == null || item == null || !SYNC_PATH.equals(item.getUri().getPath())) {
            return false;
        }
        DataMap map = DataMapItem.fromDataItem(item).getDataMap();
        String source = map.getString("source", "");
        if (SOURCE_WATCH.equals(source)) return false;

        long remoteMs = map.getLong("sync_ms", 0L);
        long weatherTs = map.getLong("weather_ts", 0L);
        byte[] blob = map.getByteArray("nvs_blob");
        if (blob == null || blob.length == 0 || remoteMs <= 0L) return false;

        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastApplied = prefs.getLong(KEY_LAST_APPLIED_MS, 0L);
        long lastWeatherTs = prefs.getLong(KEY_LAST_WEATHER_TS, 0L);
        boolean hasNewWeather = weatherTs > lastWeatherTs;
        if (remoteMs <= lastApplied && !hasNewWeather) return false;

        long lastLocal = prefs.getLong(KEY_LAST_LOCAL_MS, 0L);
        boolean remoteIsNewer = remoteMs > lastLocal;
        boolean ok = nativeMergeSaveToDir(context.getFilesDir().getAbsolutePath(), blob, remoteIsNewer);
        if (ok) {
            SharedPreferences.Editor ed = prefs.edit();
            if (remoteMs > lastApplied) ed.putLong(KEY_LAST_APPLIED_MS, remoteMs);
            if (hasNewWeather) ed.putLong(KEY_LAST_WEATHER_TS, weatherTs);
            if (remoteMs > lastLocal) {
                ed.putLong(KEY_LAST_LOCAL_MS, remoteMs);
                ed.putLong(KEY_LAST_PUSHED_MUT_MS, remoteMs);
            }
            ed.apply();
            Intent intent = new Intent(ACTION_SAVE_SYNCED);
            intent.setPackage(context.getPackageName());
            context.sendBroadcast(intent);
            TamaPokeComplicationService.requestUpdate(context);
        }
        return ok;
    }
}
