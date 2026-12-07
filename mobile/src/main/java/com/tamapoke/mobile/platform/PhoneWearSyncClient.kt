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
    private const val KEY_LAST_APPLIED_MS = "last_applied_ms"

    fun pushSave(context: Context, onDone: ((Boolean, String) -> Unit)? = null) {
        val blob = TamaPokeEngine.exportSave()
        if (blob == null || blob.isEmpty()) {
            onDone?.invoke(false, "Nothing to sync yet")
            return
        }
        val now = System.currentTimeMillis()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_LOCAL_MS, now)
            .apply()
        val req = PutDataMapRequest.create(SYNC_PATH).apply {
            dataMap.putByteArray("nvs_blob", blob)
            dataMap.putLong("sync_ms", now)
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

        val remoteIsNewer = remoteMs > prefs.getLong(KEY_LAST_LOCAL_MS, 0L)
        val ok = TamaPokeEngine.mergeSaveInDir(context.filesDir.absolutePath, blob, remoteIsNewer)
        if (ok) {
            prefs.edit().putLong(KEY_LAST_APPLIED_MS, remoteMs).apply()
            TamaPokeWidgetProvider.requestUpdate(context)
            context.sendBroadcast(Intent(ACTION_SAVE_SYNCED).setPackage(context.packageName))
        }
        return ok
    }

    fun syncNow(context: Context, onStatus: (String) -> Unit) {
        pullLatest(context) { pulled ->
            pushSave(context) { ok, msg ->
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
