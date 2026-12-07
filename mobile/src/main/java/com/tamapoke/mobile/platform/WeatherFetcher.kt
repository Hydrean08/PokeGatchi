package com.tamapoke.mobile.platform

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.tamapoke.mobile.engine.TamaPokeEngine
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.TimeZone
import kotlin.concurrent.thread
import kotlin.math.roundToInt

object WeatherFetcher {
    private const val PREFS = "pokegatchi_weather"
    private const val KEY_CITY = "city"
    private const val KEY_LAT = "lat"
    private const val KEY_LON = "lon"
    private const val KEY_LAST_FETCH_SEC = "last_fetch_sec"
    private const val KEY_STATUS = "status_line"

    private val mainHandler = Handler(Looper.getMainLooper())

    fun savedCity(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CITY, "") ?: ""

    fun savedStatus(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STATUS, "Not configured") ?: "Not configured"

    fun lastFetchSec(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_FETCH_SEC, 0L)

    private fun localEpochSec(): Long {
        val now = System.currentTimeMillis()
        return (now + TimeZone.getDefault().getOffset(now)) / 1000L
    }

    fun wmoToKind(code: Int): Int = when (code) {
        0, 1 -> 1
        2, 3 -> 2
        45, 48 -> 5
        in 51..67, in 80..82 -> 3
        in 71..77, in 85..86 -> 4
        in 95..99 -> 6
        else -> 1
    }

    fun kindLabel(kind: Int): String = when (kind) {
        1 -> "Clear"
        2 -> "Cloudy"
        3 -> "Rain"
        4 -> "Snow"
        5 -> "Fog"
        6 -> "Storm"
        else -> "None"
    }

    fun maybeAutoRefresh(context: Context, onUpdated: () -> Unit) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lat = p.getString(KEY_LAT, "") ?: ""
        val lon = p.getString(KEY_LON, "") ?: ""
        if (lat.isEmpty() || lon.isEmpty()) return
        val nowSec = localEpochSec()
        if (nowSec - p.getLong(KEY_LAST_FETCH_SEC, 0L) < 1800L) return
        fetchForecast(context, p.getString(KEY_CITY, "") ?: "", lat.toDouble(), lon.toDouble()) { ok, _ ->
            if (ok) onUpdated()
        }
    }

    fun setCityAndFetch(context: Context, query: String, onDone: (Boolean, String) -> Unit) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            onDone(false, "Enter a city name")
            return
        }
        val app = context.applicationContext
        thread {
            try {
                val enc = URLEncoder.encode(trimmed, "UTF-8")
                val body = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$enc&count=1&format=json")
                val results = JSONObject(body).optJSONArray("results")
                if (results == null || results.length() == 0) {
                    postStatus(app, "City not found", false, onDone)
                    return@thread
                }
                val r0 = results.getJSONObject(0)
                val lat = r0.getDouble("latitude")
                val lon = r0.getDouble("longitude")
                val label = listOfNotNull(
                    r0.optString("name").takeIf { it.isNotEmpty() },
                    r0.optString("admin1").takeIf { it.isNotEmpty() } ?: r0.optString("country_code").takeIf { it.isNotEmpty() },
                ).joinToString(", ")
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_CITY, label)
                    .putString(KEY_LAT, lat.toString())
                    .putString(KEY_LON, lon.toString())
                    .apply()
                fetchForecastSync(app, label, lat, lon, onDone)
            } catch (e: Exception) {
                postStatus(app, "Lookup failed: ${e.message ?: "network error"}", false, onDone)
            }
        }
    }

    private fun fetchForecast(context: Context, cityLabel: String, lat: Double, lon: Double, onDone: (Boolean, String) -> Unit) {
        val app = context.applicationContext
        thread { fetchForecastSync(app, cityLabel, lat, lon, onDone) }
    }

    private fun fetchForecastSync(app: Context, cityLabel: String, lat: Double, lon: Double, onDone: (Boolean, String) -> Unit) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=weather_code,temperature_2m&daily=sunrise,sunset&temperature_unit=fahrenheit&timezone=auto"
            val root = JSONObject(httpGet(url))
            val cur = root.getJSONObject("current")
            val kind = wmoToKind(cur.optInt("weather_code", 0))
            val tempF = cur.optDouble("temperature_2m", 70.0).roundToInt()
            val daily = root.optJSONObject("daily")
            val srMin = parseIsoMinute(daily?.optJSONArray("sunrise")?.optString(0), 360)
            val ssMin = parseIsoMinute(daily?.optJSONArray("sunset")?.optString(0), 1140)
            val ep = localEpochSec()
            val status = "${cityLabel.ifEmpty { "Local" }}: ${kindLabel(kind)} ${tempF}°F"
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_LAST_FETCH_SEC, ep)
                .putString(KEY_STATUS, status)
                .apply()
            mainHandler.post {
                TamaPokeEngine.setWeather(kind, tempF, srMin, ssMin, ep)
                PhoneWearSyncClient.pushSave(app, force = true)
                onDone(true, status)
            }
        } catch (e: Exception) {
            postStatus(app, "Weather error: ${e.message ?: "network"}", false, onDone)
        }
    }

    private fun parseIsoMinute(iso: String?, fallback: Int): Int {
        if (iso == null) return fallback
        val tIdx = iso.indexOf('T')
        if (tIdx < 0 || tIdx + 5 >= iso.length) return fallback
        val hh = iso.substring(tIdx + 1, tIdx + 3).toIntOrNull() ?: return fallback
        val mm = iso.substring(tIdx + 4, tIdx + 6).toIntOrNull() ?: return fallback
        return (hh * 60 + mm).coerceIn(0, 1439)
    }

    private fun postStatus(app: Context, msg: String, ok: Boolean, onDone: (Boolean, String) -> Unit) {
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_STATUS, msg).apply()
        mainHandler.post { onDone(ok, msg) }
    }

    private fun httpGet(urlStr: String): String {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.requestMethod = "GET"
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
