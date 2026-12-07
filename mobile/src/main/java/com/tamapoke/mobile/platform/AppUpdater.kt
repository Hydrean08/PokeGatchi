package com.tamapoke.mobile.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import com.tamapoke.mobile.MainActivity
import com.tamapoke.mobile.R
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

enum class UpdatePhase { IDLE, CHECKING, AVAILABLE, UP_TO_DATE, DOWNLOADING, INSTALLING, ERROR }

data class AppUpdateState(
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val installedVersion: String = "",
    val installedCode: Long = 0L,
    val latestTag: String? = null,
    val latestApkName: String? = null,
    val downloadUrl: String? = null,
    val watchApkName: String? = null,
    val watchDownloadUrl: String? = null,
    val progress: Float? = null,
    val error: String? = null,
) {
    fun statusLine(): String = when (phase) {
        UpdatePhase.IDLE -> "Version $installedVersion ($installedCode) • Tap Check to look for updates"
        UpdatePhase.CHECKING -> "Checking GitHub releases…"
        UpdatePhase.UP_TO_DATE -> "Up to date ($installedVersion)"
        UpdatePhase.AVAILABLE -> "Update available: ${latestTag ?: latestApkName}"
        UpdatePhase.DOWNLOADING -> progress?.let { "Downloading update… ${(it * 100).toInt()}%" } ?: "Downloading update…"
        UpdatePhase.INSTALLING -> "Installer opened — confirm install to finish"
        UpdatePhase.ERROR -> "Update failed: ${error ?: "unknown error"}"
    }
}

object AppUpdater {
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/Hydrean08/PokeGatchi/releases/latest"
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val CHANNEL_ID = "pokegatchi_updates"
    private const val NOTIF_ID = 4201
    private const val PREFS_NAME = "pokegatchi_updates"
    private const val KEY_NOTIFIED_VERSION = "notified_version"
    private const val TIMEOUT_MS = 10_000
    private val PHONE_BUILD_RE = Regex("phone(\\d+)", RegexOption.IGNORE_CASE)

    private val exec = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var inFlight = false

    fun readInstalledVersion(context: Context): Pair<String, Long> {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
            (info.versionName ?: "1.0") to code
        } catch (_: Exception) {
            "1.0" to 0L
        }
    }

    internal fun isNewerRelease(installedVersion: String, remoteApkName: String, remoteTag: String): Boolean {
        val localBuild = PHONE_BUILD_RE.find(installedVersion)?.groupValues?.get(1)?.toIntOrNull()
        val remoteBuild = PHONE_BUILD_RE.find(remoteApkName)?.groupValues?.get(1)?.toIntOrNull()
            ?: PHONE_BUILD_RE.find(remoteTag)?.groupValues?.get(1)?.toIntOrNull()
        if (localBuild != null && remoteBuild != null) return remoteBuild > localBuild
        val localNums = Regex("\\d+").findAll(installedVersion).mapNotNull { it.value.toIntOrNull() }.toList()
        val remoteNums = Regex("\\d+").findAll(remoteTag.ifEmpty { remoteApkName }).mapNotNull { it.value.toIntOrNull() }.toList()
        for (i in 0 until maxOf(localNums.size, remoteNums.size)) {
            val l = localNums.getOrElse(i) { 0 }; val r = remoteNums.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun checkForUpdate(context: Context, onResult: (AppUpdateState) -> Unit) {
        val (instVer, instCode) = readInstalledVersion(context)
        exec.execute {
            try {
                val conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT_MS; readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "PokeGatchi-Android")
                }
                val code = conn.responseCode
                if (code !in 200..299) { conn.disconnect(); throw IllegalStateException("HTTP $code") }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "")
                val assets = json.optJSONArray("assets")
                var apkName: String? = null; var apkUrl: String? = null
                var wearName: String? = null; var wearUrl: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val n = a.optString("name", "")
                        if (!n.endsWith(".apk", ignoreCase = true)) continue
                        val u = a.optString("browser_download_url", "")
                        if (apkName == null && n.contains("phone", ignoreCase = true)) {
                            apkName = n; apkUrl = u
                        } else if (wearName == null && n.contains("wear", ignoreCase = true)) {
                            wearName = n; wearUrl = u
                        }
                    }
                }
                if (apkName.isNullOrEmpty() || apkUrl.isNullOrEmpty()) {
                    throw IllegalStateException("No Phone APK in latest release")
                }
                val phase = if (isNewerRelease(instVer, apkName, tag)) UpdatePhase.AVAILABLE else UpdatePhase.UP_TO_DATE
                val st = AppUpdateState(phase, instVer, instCode, tag, apkName, apkUrl, wearName, wearUrl)
                mainHandler.post { onResult(st) }
            } catch (e: Exception) {
                val st = AppUpdateState(UpdatePhase.ERROR, instVer, instCode, error = e.message ?: "network error")
                mainHandler.post { onResult(st) }
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    fun openUnknownSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun openStreamWithRedirects(url: String): HttpURLConnection {
        var cur = url
        for (hop in 0..5) {
            val conn = (URL(cur).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000; readTimeout = 30_000; instanceFollowRedirects = false
                setRequestProperty("User-Agent", "PokeGatchi-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val next = conn.getHeaderField("Location") ?: error("Redirect without Location")
                conn.disconnect(); cur = next; continue
            }
            if (code !in 200..299) { conn.disconnect(); error("HTTP $code") }
            return conn
        }
        error("Too many redirects")
    }

    private fun downloadToFile(
        context: Context,
        url: String,
        fileName: String,
        onProgress: (Float?) -> Unit,
        onComplete: (File) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (inFlight) { onError("Download already in progress"); return }
        inFlight = true
        val appCtx = context.applicationContext
        exec.execute {
            var target: File? = null
            try {
                val dir = File(appCtx.cacheDir, "updates").apply { mkdirs() }
                target = File(dir, fileName).also { if (it.exists()) it.delete() }
                val conn = openStreamWithRedirects(url)
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buf = ByteArray(64 * 1024); var count = 0L; var lastEmitted = -1f
                        while (true) {
                            val r = input.read(buf); if (r < 0) break
                            output.write(buf, 0, r); count += r
                            if (total > 0L) {
                                val p = count.toFloat() / total.toFloat()
                                if (p - lastEmitted >= 0.01f || p >= 1f) {
                                    lastEmitted = p; mainHandler.post { onProgress(p) }
                                }
                            } else mainHandler.post { onProgress(null) }
                        }
                        output.fd.sync()
                    }
                }
                conn.disconnect()
                if (target.length() <= 0L) error("Downloaded file is empty")
                onComplete(target)
            } catch (e: Exception) {
                try { target?.delete() } catch (_: Exception) {}
                mainHandler.post { onError(e.message ?: "download failed") }
            } finally {
                inFlight = false
            }
        }
    }

    fun downloadAndInstall(
        context: Context, url: String,
        onProgress: (Float?) -> Unit, onLaunched: () -> Unit, onError: (String) -> Unit,
    ) {
        val appCtx = context.applicationContext
        downloadToFile(
            context = context,
            url = url,
            fileName = "pokegatchi-update.apk",
            onProgress = onProgress,
            onComplete = { target ->
                val uri = FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", target)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, APK_MIME)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                mainHandler.post(onLaunched)
            },
            onError = onError,
        )
    }

    fun downloadWatchApk(
        context: Context, url: String,
        onProgress: (Float?) -> Unit, onReady: (File) -> Unit, onError: (String) -> Unit,
    ) {
        downloadToFile(
            context = context,
            url = url,
            fileName = "pokegatchi-watch-update.apk",
            onProgress = onProgress,
            onComplete = { file -> mainHandler.post { onReady(file) } },
            onError = onError,
        )
    }

    fun notifyUpdateAvailable(context: Context, state: AppUpdateState) {
        if (state.phase != UpdatePhase.AVAILABLE) return
        val versionKey = state.latestTag ?: state.latestApkName ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_NOTIFIED_VERSION, null) == versionKey) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "App Updates", NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = "Notifies when a new PokeGatchi update is ready"
            nm.createNotificationChannel(ch)
        }
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, 3)
        }
        val pi = PendingIntent.getActivity(
            context, NOTIF_ID, tapIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_pokeball)
            .setContentTitle("PokeGatchi update available")
            .setContentText("$versionKey is ready — open Settings to install.")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID, notif)
        prefs.edit().putString(KEY_NOTIFIED_VERSION, versionKey).apply()
    }
}
