package com.tamapoke.mobile.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import java.io.File

object WatchUpdatePusher {
    const val ACTION_WATCH_UPDATE_STATUS = "com.pokegatchi.app.ACTION_WATCH_UPDATE_STATUS"
    const val EXTRA_STATUS_MSG = "status_msg"
    const val PATH_UPDATE_APK = "/pokegatchi/update-apk"
    const val PATH_UPDATE_STATUS = "/pokegatchi/watch-update-status"
    const val PATH_VERSION_REQ = "/pokegatchi/watch-version-req"
    const val PATH_VERSION_RES = "/pokegatchi/watch-version-res"

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile var lastStatusMsg: String = ""
        private set
    @Volatile var lastStatusAtMs: Long = 0L
        private set
    @Volatile var pushStartedAtMs: Long = 0L
        private set
    @Volatile var transferInFlight: Boolean = false
        private set

    fun isTerminalStatus(msg: String): Boolean {
        val m = msg.lowercase()
        return m.contains("updated") || m.contains("blocked") || m.contains("confirm") ||
            m.contains("allow") || m.contains("hides") || m.contains("error") ||
            m.contains("failed") || m.contains("incomplete") || m.contains("missing") ||
            m.contains("cannot") || m.contains("tap watch") || m.contains("open pokegatchi")
    }

    fun recordWatchStatus(context: Context, msg: String) {
        lastStatusMsg = msg
        lastStatusAtMs = System.currentTimeMillis()
        if (isTerminalStatus(msg)) transferInFlight = false
        val app = context.applicationContext
        val i = Intent(ACTION_WATCH_UPDATE_STATUS).apply {
            setPackage(app.packageName)
            putExtra(EXTRA_STATUS_MSG, msg)
        }
        app.sendBroadcast(i)
    }

    fun requestWatchVersion(context: Context) {
        val app = context.applicationContext
        Wearable.getNodeClient(app).connectedNodes.addOnSuccessListener { nodes ->
            for (n in nodes) {
                Wearable.getMessageClient(app).sendMessage(n.id, PATH_VERSION_REQ, ByteArray(0))
            }
        }
    }

    fun pushApkToWatch(
        context: Context,
        apkFile: File,
        onStatus: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            onError("Watch APK file missing")
            return
        }
        if (transferInFlight) {
            onStatus("Watch transfer already in progress…")
            return
        }
        transferInFlight = true
        pushStartedAtMs = System.currentTimeMillis()
        lastStatusMsg = ""
        lastStatusAtMs = 0L
        val app = context.applicationContext
        Wearable.getNodeClient(app).connectedNodes
            .addOnSuccessListener { nodes ->
                val target = nodes.firstOrNull()
                if (target == null) {
                    transferInFlight = false
                    mainHandler.post { onError("No watch connected") }
                    return@addOnSuccessListener
                }
                mainHandler.post { onStatus("Opening transfer channel to ${target.displayName}…") }
                val channelClient = Wearable.getChannelClient(app)
                channelClient.openChannel(target.id, PATH_UPDATE_APK)
                    .addOnSuccessListener { ch ->
                        mainHandler.post { onStatus("Sending Watch APK over Wear Data Layer…") }
                        val cb = object : ChannelClient.ChannelCallback() {
                            override fun onOutputClosed(channel: ChannelClient.Channel, reason: Int, err: Int) {
                                channelClient.unregisterChannelCallback(this)
                                transferInFlight = false
                                Log.i("PokeGatchi", "onOutputClosed reason=$reason err=$err")
                                mainHandler.post {
                                    if (lastStatusAtMs >= pushStartedAtMs && isTerminalStatus(lastStatusMsg)) {
                                        onStatus(lastStatusMsg)
                                    } else if (reason == CLOSE_REASON_NORMAL) {
                                        onStatus("APK sent — waiting for watch installer…")
                                    } else {
                                        onError("Transfer closed ($reason)")
                                    }
                                }
                            }
                        }
                        channelClient.registerChannelCallback(cb)
                        channelClient.sendFile(ch, Uri.fromFile(apkFile))
                            .addOnFailureListener { e ->
                                channelClient.unregisterChannelCallback(cb)
                                transferInFlight = false
                                mainHandler.post { onError(e.message ?: "sendFile failed") }
                            }
                    }
                    .addOnFailureListener { e ->
                        transferInFlight = false
                        mainHandler.post { onError(e.message ?: "Failed to open Wear channel") }
                    }
            }
            .addOnFailureListener { e ->
                transferInFlight = false
                mainHandler.post { onError(e.message ?: "Wear services unavailable") }
            }
    }
}
