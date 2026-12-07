package com.tamapoke.watch;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Choreographer;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Toast;
import java.io.File;

public class MainActivity extends Activity implements SurfaceHolder.Callback, Choreographer.FrameCallback {
    private static final int CANVAS_SIZE = 466;
    private static final int COMPLICATION_ICON_SIZE = 64;
    private static final int FEATURE_STEPS = 0;
    private static final int FEATURE_NOTIFS = 1;
    private static final int REQ_PERM_STEPS = 201;
    private static final int REQ_PERM_NOTIFS = 202;

    static {
        System.loadLibrary("tamapoke_wear");
    }

    private SurfaceView surfaceView;
    private Bitmap frameBitmap;
    private final Rect srcRect = new Rect(0, 0, CANVAS_SIZE, CANVAS_SIZE);
    private final Rect dstRect = new Rect();
    private final Paint drawPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final AudioSynthPlayer audioPlayer = new AudioSynthPlayer();
    private final Utf8TextRasterizer textRasterizer = new Utf8TextRasterizer();
    private StepTracker stepTracker;

    private boolean surfaceReady = false;
    private boolean running = false;
    private boolean stepsEnabled = false;
    private boolean notifsEnabled = false;
    private boolean retryUpdateOnReturn = false;
    private String pendingUpdateNodeId = null;
    private int viewWidth = CANVAS_SIZE;
    private int viewHeight = CANVAS_SIZE;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBatteryFromIntent(intent);
        }
    };

    private final BroadcastReceiver syncReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            nativeReloadFromDisk();
            publishComplicationState();
            if (surfaceReady && nativeStep(frameBitmap)) drawFrame();
        }
    };

    private native void nativeInit(AssetManager assetManager, String filesDir);
    private native boolean nativeStep(Bitmap bitmap);
    private native void nativeTouch(int action, int x, int y);
    private native boolean nativeBackPressed();
    private native void nativeRotary(int delta);
    private native void nativeOnPause();
    private native void nativeOnResume();
    private native void nativeSetBattery(int percent, boolean charging);
    private native boolean[] nativeGetWearOptions();
    private native void nativeSetWearOptions(boolean stepsOn, boolean notifsOn);
    private native void nativeAddSteps(int delta);
    private native int[] nativeGetNotifSchedule();
    private native String nativeGetPetName();
    private native int[] nativeGetComplicationSnapshot();
    private native int[] nativeRenderPetIcon(int size);
    private native byte[] nativeExportSave();
    private native boolean nativeMergeSave(byte[] data, boolean remoteIsNewer);
    private native void nativeReloadFromDisk();
    private native long nativeGetMutatedMs();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        frameBitmap = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.RGB_565);
        surfaceView = new SurfaceView(this);
        surfaceView.setFocusable(true);
        surfaceView.setFocusableInTouchMode(true);
        surfaceView.getHolder().addCallback(this);
        surfaceView.setOnTouchListener((v, event) -> {
            dispatchScaledTouch(event);
            return true;
        });
        surfaceView.setOnGenericMotionListener((v, event) -> {
            if ((event.getSource() & InputDevice.SOURCE_ROTARY_ENCODER) != 0 &&
                    event.getAction() == MotionEvent.ACTION_SCROLL) {
                float delta = event.getAxisValue(MotionEvent.AXIS_SCROLL);
                if (delta != 0f) {
                    nativeRotary(delta > 0f ? 1 : -1);
                    return true;
                }
            }
            return false;
        });
        setContentView(surfaceView);
        surfaceView.requestFocus();
        hideSystemBars();
        stepTracker = new StepTracker(this, delta -> {
            if (stepsEnabled && delta > 0) {
                nativeAddSteps(delta);
            }
        });
        nativeInit(getAssets(), getFilesDir().getAbsolutePath());
        syncWearOptionsWithPermissions();
        publishComplicationState();
    }

    private void hideSystemBars() {
        View decor = getWindow().getDecorView();
        WindowInsetsController ctrl = decor.getWindowInsetsController();
        if (ctrl != null) {
            ctrl.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    private void dispatchScaledTouch(MotionEvent event) {
        int side = Math.min(viewWidth, viewHeight);
        if (side <= 0) return;
        int left = (viewWidth - side) / 2;
        int top = (viewHeight - side) / 2;
        int tx = Math.round((event.getX() - left) * CANVAS_SIZE / (float) side);
        int ty = Math.round((event.getY() - top) * CANVAS_SIZE / (float) side);
        nativeTouch(event.getActionMasked(), tx, ty);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        WatchApkInstaller.setForeground(true);
        hideSystemBars();
        IntentFilter batFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(batteryReceiver, batFilter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(batteryReceiver, batFilter);
        }
        Intent sticky = registerReceiver(null, batFilter);
        if (sticky != null) updateBatteryFromIntent(sticky);
        IntentFilter syncFilter = new IntentFilter(WearSyncClient.ACTION_SAVE_SYNCED);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(syncReceiver, syncFilter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(syncReceiver, syncFilter);
        }
        nativeOnResume();
        PetNotificationScheduler.cancelAll(this, false);
        WearSyncClient.pullLatest(this, () -> runOnUiThread(() -> {
            nativeReloadFromDisk();
            publishComplicationState();
            if (surfaceReady && nativeStep(frameBitmap)) drawFrame();
        }));
        syncWearOptionsWithPermissions();
        if (stepsEnabled) {
            stepTracker.start();
        }
        running = true;
        Choreographer.getInstance().postFrameCallback(this);
        handlePendingWatchUpdate();
    }

    @Override
    protected void onPause() {
        WatchApkInstaller.setForeground(false);
        running = false;
        Choreographer.getInstance().removeFrameCallback(this);
        if (stepTracker != null) {
            stepTracker.stop();
        }
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        try {
            unregisterReceiver(syncReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        nativeOnPause();
        publishComplicationState();
        WearSyncClient.pushSave(this, nativeExportSave(), nativeGetMutatedMs());
        if (notifsEnabled && hasNotifPermission()) {
            PetNotificationScheduler.scheduleFromSnapshot(this, nativeGetNotifSchedule(), nativeGetPetName());
        } else {
            PetNotificationScheduler.cancelAll(this, true);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        audioPlayer.release();
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (nativeBackPressed()) {
            if (nativeStep(frameBitmap) && surfaceReady) drawFrame();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
        if (nativeStep(frameBitmap)) drawFrame();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        viewWidth = width;
        viewHeight = height;
        int side = Math.min(width, height);
        int left = (width - side) / 2;
        int top = (height - side) / 2;
        dstRect.set(left, top, left + side, top + side);
        drawFrame();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!running) return;
        if (nativeStep(frameBitmap) && surfaceReady) {
            drawFrame();
        }
        Choreographer.getInstance().postFrameCallback(this);
    }

    private void drawFrame() {
        SurfaceHolder holder = surfaceView.getHolder();
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) return;
        try {
            canvas.drawColor(Color.BLACK);
            canvas.drawBitmap(frameBitmap, srcRect, dstRect, drawPaint);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    private void updateBatteryFromIntent(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int pct = (level >= 0 && scale > 0) ? (level * 100 / scale) : -1;
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL;
        nativeSetBattery(pct, charging);
    }

    public void playPcmAudio(short[] samples) {
        audioPlayer.play(samples);
    }

    public int[] rasterizeUtf8Text(String text, int size, boolean drawPixels) {
        return textRasterizer.rasterize(text, size, drawPixels);
    }

    public void onWearToggleRequested(int feature, boolean enable) {
        if (feature == FEATURE_STEPS) {
            handleStepsToggle(enable);
        } else if (feature == FEATURE_NOTIFS) {
            handleNotifsToggle(enable);
        }
    }

    private void handleStepsToggle(boolean enable) {
        if (!enable) {
            stepsEnabled = false;
            stepTracker.stop();
            stepTracker.resetBaseline();
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
            return;
        }
        if (!stepTracker.isSupported()) {
            Toast.makeText(this, "No step sensor on device", Toast.LENGTH_SHORT).show();
            return;
        }
        if (hasActivityPermission()) {
            stepsEnabled = true;
            stepTracker.resetBaseline();
            stepTracker.start();
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
        } else {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, REQ_PERM_STEPS);
        }
    }

    private void handleNotifsToggle(boolean enable) {
        if (!enable) {
            notifsEnabled = false;
            PetNotificationScheduler.cancelAll(this, true);
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
            return;
        }
        if (hasNotifPermission()) {
            notifsEnabled = true;
            PetNotificationScheduler.ensureChannel(this);
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
        } else {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_PERM_NOTIFS);
        }
    }

    private void syncWearOptionsWithPermissions() {
        boolean[] opts = nativeGetWearOptions();
        boolean savedSteps = opts != null && opts.length >= 2 && opts[0];
        boolean savedNotifs = opts != null && opts.length >= 2 && opts[1];
        boolean effectiveSteps = savedSteps && hasActivityPermission() && stepTracker.isSupported();
        boolean effectiveNotifs = savedNotifs && hasNotifPermission();
        stepsEnabled = effectiveSteps;
        notifsEnabled = effectiveNotifs;
        if (effectiveSteps != savedSteps || effectiveNotifs != savedNotifs) {
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
        }
        if (notifsEnabled) {
            PetNotificationScheduler.ensureChannel(this);
        }
    }

    private boolean hasActivityPermission() {
        return checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasNotifPermission() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void publishComplicationState() {
        int[] snap = nativeGetComplicationSnapshot();
        String name = nativeGetPetName();
        ComplicationStateStore.saveSnapshot(this, snap, name);
        int[] iconPixels = nativeRenderPetIcon(COMPLICATION_ICON_SIZE);
        ComplicationStateStore.savePetIcon(this, iconPixels, COMPLICATION_ICON_SIZE);
        TamaPokeComplicationService.requestUpdate(this);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean granted = grantResults != null && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_PERM_STEPS && granted && stepTracker.isSupported()) {
            stepsEnabled = true;
            stepTracker.resetBaseline();
            stepTracker.start();
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
        } else if (requestCode == REQ_PERM_NOTIFS && granted) {
            notifsEnabled = true;
            PetNotificationScheduler.ensureChannel(this);
            nativeSetWearOptions(stepsEnabled, notifsEnabled);
        }
        if (surfaceReady && nativeStep(frameBitmap)) {
            drawFrame();
        }
    }

    private void handlePendingWatchUpdate() {
        Intent confirm = WatchApkInstaller.consumePendingConfirm();
        if (confirm != null) {
            WatchApkInstaller.cancelUpdateNotification(this);
            try {
                startActivity(confirm);
            } catch (Exception e) {
                WatchApkInstaller.sendStatus(this, null, "Watch blocked prompt: " + e.getMessage());
            }
            return;
        }
        if (retryUpdateOnReturn) {
            retryUpdateOnReturn = false;
            String replyNode = pendingUpdateNodeId;
            pendingUpdateNodeId = null;
            File apk = WatchApkInstaller.getUpdateApkFile(this);
            if (getPackageManager().canRequestPackageInstalls() && apk.exists() && apk.length() > 100_000L) {
                Context appCtx = getApplicationContext();
                new Thread(() -> WatchApkInstaller.installApk(appCtx, apk, replyNode)).start();
            }
            return;
        }
        Intent current = getIntent();
        boolean intentPending = current != null && WatchApkInstaller.ACTION_INSTALL_PENDING.equals(
                current.getStringExtra(WatchApkInstaller.EXTRA_UPDATE_ACTION));
        String intentNode = intentPending ? current.getStringExtra(WatchApkInstaller.EXTRA_REPLY_NODE) : null;
        if (intentPending) {
            current.removeExtra(WatchApkInstaller.EXTRA_UPDATE_ACTION);
            current.removeExtra(WatchApkInstaller.EXTRA_REPLY_NODE);
        }
        String prefNode = WatchApkInstaller.consumePendingInstallNode(this);
        if (!intentPending && prefNode == null) return;

        String replyNode = intentNode != null ? intentNode : prefNode;
        File apk = WatchApkInstaller.getUpdateApkFile(this);
        if (!apk.exists() || apk.length() <= 100_000L) return;

        WatchApkInstaller.cancelUpdateNotification(this);
        if (getPackageManager().canRequestPackageInstalls()) {
            Context appCtx = getApplicationContext();
            new Thread(() -> WatchApkInstaller.installApk(appCtx, apk, replyNode)).start();
        } else {
            pendingUpdateNodeId = replyNode;
            retryUpdateOnReturn = WatchApkInstaller.openUnknownSourcesFromForeground(this, replyNode);
        }
    }
}
