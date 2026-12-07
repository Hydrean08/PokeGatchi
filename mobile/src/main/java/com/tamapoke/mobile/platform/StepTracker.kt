package com.tamapoke.mobile.platform

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.floor

class StepTracker(context: Context, private val onDelta: (Int) -> Unit) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var registered = false

    fun isSupported(): Boolean = stepSensor != null

    fun start() {
        if (registered || sensorManager == null || stepSensor == null) return
        registered = sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        if (!registered || sensorManager == null) return
        sensorManager.unregisterListener(this)
        registered = false
    }

    fun resetBaseline() {
        prefs.edit().remove(KEY_LAST_TOTAL).apply()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val v = event?.values?.firstOrNull() ?: return
        val currentTotal = floor(v.toDouble()).toLong()
        if (currentTotal < 0L) return

        val previous = prefs.getLong(KEY_LAST_TOTAL, NO_BASELINE)
        prefs.edit().putLong(KEY_LAST_TOTAL, currentTotal).apply()
        if (previous == NO_BASELINE) return

        val rawDelta = if (currentTotal >= previous) currentTotal - previous else currentTotal
        if (rawDelta <= 0L) return
        onDelta(minOf(rawDelta, MAX_DELTA.toLong()).toInt())
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    companion object {
        private const val PREFS_NAME = "tamapoke_phone_steps"
        private const val KEY_LAST_TOTAL = "last_sensor_total"
        private const val NO_BASELINE = -1L
        private const val MAX_DELTA = 50000
    }
}
