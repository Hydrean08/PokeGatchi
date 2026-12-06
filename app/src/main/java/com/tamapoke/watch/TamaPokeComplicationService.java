package com.tamapoke.watch;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationText;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.data.LongTextComplicationData;
import androidx.wear.watchface.complications.data.MonochromaticImage;
import androidx.wear.watchface.complications.data.PlainComplicationText;
import androidx.wear.watchface.complications.data.RangedValueComplicationData;
import androidx.wear.watchface.complications.data.ShortTextComplicationData;
import androidx.wear.watchface.complications.data.SmallImage;
import androidx.wear.watchface.complications.data.SmallImageComplicationData;
import androidx.wear.watchface.complications.data.SmallImageType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

public class TamaPokeComplicationService extends ComplicationDataSourceService {
    private static final int TAP_REQ_CODE = 3001;

    public static void requestUpdate(Context context) {
        if (context == null) return;
        try {
            ComplicationDataSourceUpdateRequester requester = ComplicationDataSourceUpdateRequester.create(
                    context.getApplicationContext(),
                    new ComponentName(context.getApplicationContext(), TamaPokeComplicationService.class)
            );
            requester.requestUpdateAll();
        } catch (RuntimeException ignored) {
        }
    }

    @Nullable
    @Override
    public ComplicationData getPreviewData(@NonNull ComplicationType type) {
        ComplicationStateStore.State sample = new ComplicationStateStore.State(
                true, "PIKACHU", 16, 85, 90, 88, 95, 0, 1250,
                false, false, false, false, false, false, true);
        return buildData(type, sample, null, null);
    }

    @Override
    public void onComplicationRequest(
            @NonNull ComplicationRequest request,
            @NonNull ComplicationRequestListener listener
    ) {
        ComplicationStateStore.State state = ComplicationStateStore.loadProjectedState(this);
        Bitmap sprite = ComplicationStateStore.loadPetIcon(this);
        ComplicationData data = buildData(request.getComplicationType(), state, sprite, buildTapAction());
        try {
            listener.onComplicationData(data);
        } catch (RemoteException ignored) {
        }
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

    private ComplicationData buildData(
            ComplicationType type,
            ComplicationStateStore.State state,
            @Nullable Bitmap sprite,
            @Nullable PendingIntent tapAction
    ) {
        String shortText = formatShortText(state);
        String shortTitle = formatShortTitle(state);
        String longText = formatLongText(state);
        String longTitle = formatLongTitle(state);
        ComplicationText contentDesc = plain(longText);

        Icon monoIcon = Icon.createWithResource(this, R.drawable.ic_notif_pokeball);
        MonochromaticImage mono = new MonochromaticImage.Builder(monoIcon).build();
        Icon colorIcon = sprite != null
                ? Icon.createWithBitmap(sprite)
                : Icon.createWithResource(this, R.drawable.ic_launcher_foreground);
        SmallImage smallImg = new SmallImage.Builder(colorIcon, SmallImageType.ICON)
                .setAmbientImage(monoIcon)
                .build();

        if (type == ComplicationType.RANGED_VALUE) {
            return new RangedValueComplicationData.Builder((float) state.gaugePercent(), 0f, 100f, contentDesc)
                    .setText(plain(shortText))
                    .setTitle(plain(shortTitle))
                    .setSmallImage(smallImg)
                    .setMonochromaticImage(mono)
                    .setTapAction(tapAction)
                    .build();
        }
        if (type == ComplicationType.SHORT_TEXT) {
            return new ShortTextComplicationData.Builder(plain(shortText), contentDesc)
                    .setTitle(plain(shortTitle))
                    .setSmallImage(smallImg)
                    .setMonochromaticImage(mono)
                    .setTapAction(tapAction)
                    .build();
        }
        if (type == ComplicationType.LONG_TEXT) {
            return new LongTextComplicationData.Builder(plain(longText), contentDesc)
                    .setTitle(plain(longTitle))
                    .setSmallImage(smallImg)
                    .setMonochromaticImage(mono)
                    .setTapAction(tapAction)
                    .build();
        }
        if (type == ComplicationType.SMALL_IMAGE) {
            return new SmallImageComplicationData.Builder(smallImg, contentDesc)
                    .setTapAction(tapAction)
                    .build();
        }
        return null;
    }

    private static String formatShortText(ComplicationStateStore.State s) {
        if (!s.valid || s.awaitingStarter) return "NEW";
        if (s.isEgg) return "EGG";
        if (s.evolveReady) return "EVO!";
        if (s.farewellReady) return "BYE!";
        if (s.sleeping) return "ZZZ";
        if (s.lowestStat() <= 30) return "!" + s.lowestStat() + "%";
        return "Lv." + s.level;
    }

    private static String formatShortTitle(ComplicationStateStore.State s) {
        if (!s.valid || s.awaitingStarter) return "TamaPoke";
        if (s.isEgg) return s.eggCracks + "/3";
        String nm = s.petName;
        if (nm.length() > 7) nm = nm.substring(0, 7);
        return s.shiny ? "*" + nm : nm;
    }

    private static String formatLongText(ComplicationStateStore.State s) {
        if (!s.valid || s.awaitingStarter) return "Open TamaPoke to choose starter";
        if (s.isEgg) return "Egg (" + s.eggCracks + "/3 cracks)";
        String prefix = (s.shiny ? "*" : "") + s.petName + " Lv." + s.level;
        if (s.evolveReady) return prefix + " • Ready to evolve!";
        if (s.farewellReady) return prefix + " • Farewell ready";
        if (s.sleeping) return prefix + " • Sleeping " + s.energy + "%";
        if (s.lowestStat() <= 30) return prefix + " • Needs care (" + s.lowestStat() + "%)";
        return prefix + " • " + s.lowestStat() + "%";
    }

    private static String formatLongTitle(ComplicationStateStore.State s) {
        if (s.stepsEnabled && s.stepsToday > 0) {
            return "Steps: " + s.stepsToday;
        }
        return "TamaPoke";
    }

    private static ComplicationText plain(String text) {
        return new PlainComplicationText.Builder(text).build();
    }
}
