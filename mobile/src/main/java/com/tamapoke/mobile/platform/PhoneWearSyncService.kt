package com.tamapoke.mobile.platform

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

class PhoneWearSyncService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED) {
                PhoneWearSyncClient.applyRemoteItem(this, event.dataItem)
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
        if (messageEvent.path == WatchUpdatePusher.PATH_UPDATE_STATUS) {
            val msg = String(messageEvent.data, Charsets.UTF_8)
            WatchUpdatePusher.recordWatchStatus(this, msg)
        }
    }
}
