package com.tamapoke.mobile.platform

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import java.io.File

object WatchUpdatePusher {
    const val PATH_UPDATE_APK = "/pokegatchi/update-apk"
    const val PATH_UPDATE_STATUS = "/pokegatchi/watch-update-status"
    const val PATH_VERSION_REQ = "/pokegatchi/watch-version-req"
    const val PATH_VERSION_RES = "/pokegatchi/watch-version-res"

    private val mainHandler = Handler(Looper.getMainLooper())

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
        val app = context.applicationContext
        Wearable.getNodeClient(app).connectedNodes
            .addOnSuccessListener { nodes ->
                val target = nodes.firstOrNull()
                if (target == null) {
                    onError("No watch connected")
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
                                Log.i("PokeGatchi", "onOutputClosed reason=$reason err=$err")
                                if (reason == CLOSE_REASON_NORMAL) {
                                    mainHandler.post { onStatus("APK sent — waiting for watch installer…") }
                                } else {
                                    mainHandler.post { onError("Transfer closed ($reason)") }
                                }
                            }
                        }
                        channelClient.registerChannelCallback(cb)
                        channelClient.sendFile(ch, Uri.fromFile(apkFile))
                            .addOnFailureListener { e ->
                                channelClient.unregisterChannelCallback(cb)
                                mainHandler.post { onError(e.message ?: "sendFile failed") }
                            }
                    }
                    .addOnFailureListener { e ->
                        mainHandler.post { onError(e.message ?: "Failed to open Wear channel") }
                    }
            }
            .addOnFailureListener { e ->
                mainHandler.post { onError(e.message ?: "Wear services unavailable") }
            }
    }
}
