package com.tamapoke.watch;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

public class StepTracker implements SensorEventListener {
    private static final String PREFS_NAME = "tamapoke_wear_steps";
    private static final String KEY_LAST_TOTAL = "last_sensor_total";
    private static final long NO_BASELINE = -1L;
    private static final int MAX_DELTA = 50000;

    public interface Listener {
        void onStepsDelta(int delta);
    }

    private final SensorManager sensorManager;
    private final Sensor stepSensor;
    private final SharedPreferences prefs;
    private final Listener listener;
    private boolean registered = false;

    public StepTracker(Context context, Listener listener) {
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.stepSensor = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) : null;
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.listener = listener;
    }

    public boolean isSupported() {
        return stepSensor != null;
    }

    public void start() {
        if (registered || sensorManager == null || stepSensor == null) return;
        registered = sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL);
    }

    public void stop() {
        if (!registered || sensorManager == null) return;
        sensorManager.unregisterListener(this);
        registered = false;
    }

    public void resetBaseline() {
        prefs.edit().remove(KEY_LAST_TOTAL).apply();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length == 0) return;
        long currentTotal = (long) Math.floor(event.values[0]);
        if (currentTotal < 0) return;

        long previous = prefs.getLong(KEY_LAST_TOTAL, NO_BASELINE);
        prefs.edit().putLong(KEY_LAST_TOTAL, currentTotal).apply();

        if (previous == NO_BASELINE) {
            return;
        }
        long rawDelta = currentTotal >= previous ? (currentTotal - previous) : currentTotal;
        if (rawDelta <= 0) return;
        int clamped = (int) Math.min(rawDelta, MAX_DELTA);
        if (listener != null) {
            listener.onStepsDelta(clamped);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
