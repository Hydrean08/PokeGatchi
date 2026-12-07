package com.tamapoke.mobile.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.tamapoke.mobile.engine.TamaPokeEngine

object PhoneWearSyncClient {
    const val SYNC_PATH = "/pokegatchi/save"
    const val ACTION_SAVE_SYNCED = "com.pokegatchi.app.ACTION_SAVE_SYNCED"
    const val SOURCE_PHONE = "phone"

    private const val PREFS_NAME = "tamapoke_phone_sync"
    private const val KEY_LAST_LOCAL_MS = "last_local_ms"
    private const val KEY_LAST_PUSHED_MUT_MS = "last_pushed_mut_ms"
    private const val KEY_LAST_APPLIED_MS = "last_applied_ms"

    fun pushSave(context: Context, force: Boolean = false, onDone: ((Boolean, String) -> Unit)? = null) {
        val blob = TamaPokeEngine.exportSave()
        if (blob == null || blob.isEmpty()) {
            onDone?.invoke(false, "Nothing to sync yet")
            return
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mutMs = TamaPokeEngine.getMutatedMs()
        val lastPushed = prefs.getLong(KEY_LAST_PUSHED_MUT_MS, 0L)
        if (!force && (mutMs <= 0L || mutMs <= lastPushed)) {
            onDone?.invoke(false, "Already in sync")
            return
        }
        if (TamaPokeEngine.readPetSnapshot().awaitingStarter) {
            onDone?.invoke(false, "Choose a starter first")
            return
        }
        val syncMs = if (mutMs > 0L) mutMs else maxOf(prefs.getLong(KEY_LAST_LOCAL_MS, 0L), 1L)
        prefs.edit()
            .putLong(KEY_LAST_LOCAL_MS, maxOf(prefs.getLong(KEY_LAST_LOCAL_MS, 0L), syncMs))
            .putLong(KEY_LAST_PUSHED_MUT_MS, maxOf(lastPushed, syncMs))
            .apply()
        val req = PutDataMapRequest.create(SYNC_PATH).apply {
            dataMap.putByteArray("nvs_blob", blob)
            dataMap.putLong("sync_ms", syncMs)
            dataMap.putLong("weather_ts", WeatherFetcher.lastFetchSec(context))
            dataMap.putString("source", SOURCE_PHONE)
        }.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context.applicationContext).putDataItem(req)
            .addOnSuccessListener { onDone?.invoke(true, "Pushed save to Watch") }
            .addOnFailureListener { e -> onDone?.invoke(false, e.message ?: "Sync failed") }
    }

    fun pullLatest(context: Context, onMerged: ((Boolean) -> Unit)? = null) {
        val app = context.applicationContext
        Wearable.getDataClient(app).getDataItems(Uri.parse("wear://*$SYNC_PATH"))
            .addOnSuccessListener { items ->
                var merged = false
                try {
                    for (item in items) {
                        if (applyRemoteItem(app, item)) merged = true
                    }
                } finally {
                    items.release()
                }
                onMerged?.invoke(merged)
            }
            .addOnFailureListener { onMerged?.invoke(false) }
    }

    fun applyRemoteItem(context: Context, item: DataItem): Boolean {
        if (item.uri.path != SYNC_PATH) return false
        val map = DataMapItem.fromDataItem(item).dataMap
        if (map.getString("source", "") == SOURCE_PHONE) return false

        val remoteMs = map.getLong("sync_ms", 0L)
        val blob = map.getByteArray("nvs_blob") ?: return false
        if (blob.isEmpty() || remoteMs <= 0L) return false

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (remoteMs <= prefs.getLong(KEY_LAST_APPLIED_MS, 0L)) return false

        val lastLocal = prefs.getLong(KEY_LAST_LOCAL_MS, 0L)
        val remoteIsNewer = remoteMs > lastLocal
        val ok = TamaPokeEngine.mergeSaveInDir(context.filesDir.absolutePath, blob, remoteIsNewer)
        if (ok) {
            val ed = prefs.edit().putLong(KEY_LAST_APPLIED_MS, remoteMs)
            if (remoteMs > lastLocal) {
                ed.putLong(KEY_LAST_LOCAL_MS, remoteMs)
                ed.putLong(KEY_LAST_PUSHED_MUT_MS, remoteMs)
            }
            ed.apply()
            TamaPokeWidgetProvider.requestUpdate(context)
            context.sendBroadcast(Intent(ACTION_SAVE_SYNCED).setPackage(context.packageName))
        }
        return ok
    }

    fun syncNow(context: Context, onStatus: (String) -> Unit) {
        pullLatest(context) { pulled ->
            pushSave(context, force = true) { ok, msg ->
                onStatus(if (pulled && ok) "Merged watch save & pushed update" else msg)
            }
        }
    }

    fun checkWatchStatus(context: Context, onResult: (String) -> Unit) {
        Wearable.getNodeClient(context.applicationContext).connectedNodes
            .addOnSuccessListener { nodes ->
                if (nodes.isEmpty()) onResult("No watch connected")
                else onResult("Connected: ${nodes.joinToString { it.displayName }}")
            }
            .addOnFailureListener { onResult("Wear services unavailable") }
    }
}
