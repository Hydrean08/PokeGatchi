package com.tamapoke.watch;

import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.WearableListenerService;

public class WatchWearSyncService extends WearableListenerService {
    static {
        System.loadLibrary("tamapoke_wear");
    }

    @Override
    public void onDataChanged(DataEventBuffer dataEvents) {
        super.onDataChanged(dataEvents);
        for (DataEvent event : dataEvents) {
            if (event.getType() == DataEvent.TYPE_CHANGED) {
                WearSyncClient.applyRemoteItem(this, event.getDataItem());
            }
        }
    }
}
