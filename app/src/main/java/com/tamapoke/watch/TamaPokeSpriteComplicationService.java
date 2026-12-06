package com.tamapoke.watch;

import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationText;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.data.PlainComplicationText;
import androidx.wear.watchface.complications.data.SmallImage;
import androidx.wear.watchface.complications.data.SmallImageComplicationData;
import androidx.wear.watchface.complications.data.SmallImageType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

public class TamaPokeSpriteComplicationService extends ComplicationDataSourceService {
    private static final int TAP_REQ_CODE = 3002;

    @Nullable
    @Override
    public ComplicationData getPreviewData(@NonNull ComplicationType type) {
        if (type != ComplicationType.SMALL_IMAGE) return null;
        return buildSpriteData(null, "TamaPoke", null);
    }

    @Override
    public void onComplicationRequest(
            @NonNull ComplicationRequest request,
            @NonNull ComplicationRequestListener listener
    ) {
        ComplicationData data = null;
        if (request.getComplicationType() == ComplicationType.SMALL_IMAGE) {
            ComplicationStateStore.State state = ComplicationStateStore.loadProjectedState(this);
            Bitmap sprite = ComplicationStateStore.loadPetIcon(this);
            String desc = state.valid && !state.awaitingStarter
                    ? (state.isEgg ? "TamaPoke Egg" : state.petName + " Lv." + state.level)
                    : "TamaPoke";
            data = buildSpriteData(sprite, desc, buildTapAction());
        }
        try {
            listener.onComplicationData(data);
        } catch (RemoteException ignored) {
        }
    }

    private ComplicationData buildSpriteData(
            @Nullable Bitmap sprite,
            String description,
            @Nullable PendingIntent tapAction
    ) {
        Icon monoIcon = Icon.createWithResource(this, R.drawable.ic_notif_pokeball);
        Icon colorIcon = sprite != null
                ? Icon.createWithBitmap(sprite)
                : Icon.createWithResource(this, R.drawable.ic_launcher_foreground);
        SmallImage smallImg = new SmallImage.Builder(colorIcon, SmallImageType.ICON)
                .setAmbientImage(monoIcon)
                .build();
        ComplicationText contentDesc = new PlainComplicationText.Builder(description).build();
        return new SmallImageComplicationData.Builder(smallImg, contentDesc)
                .setTapAction(tapAction)
                .build();
    }

    private PendingIntent buildTapAction() {
        Intent launch = new Intent(this, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
                this,
                TAP_REQ_CODE,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
