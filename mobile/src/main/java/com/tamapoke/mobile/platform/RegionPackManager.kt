package com.tamapoke.mobile.platform

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.tamapoke.mobile.engine.TamaPokeEngine
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

object RegionPackManager {
    const val PATH_REGION_PACK = "/pokegatchi/region-pack"
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun urlsFor(slug: String): List<String> = listOf(
        "https://github.com/Hydrean08/PokeGatchi/releases/download/v1.23.0/sprites-$slug.pak",
        "https://github.com/DylanPDao/TamaPoke/releases/download/v3.4/sprites-$slug.pak",
    )

    fun installOnPhone(
        context: Context,
        slug: String,
        onStatus: (String) -> Unit,
        onProgress: (Float?) -> Unit,
        onDone: (Boolean, String) -> Unit,
    ) {
        val app = context.applicationContext
        thread {
            try {
                val pakFile = downloadPakIfNeeded(app, slug, onStatus, onProgress)
                mainHandler.post { onStatus("Unpacking $slug sprites…"); onProgress(null) }
                val count = unpackTpak(pakFile, app.filesDir)
                mainHandler.post {
                    TamaPokeEngine.reloadFromDisk()
                    onProgress(null)
                    onDone(true, "Installed $slug ($count files)")
                }
            } catch (e: Exception) {
                mainHandler.post {
                    onProgress(null)
                    onDone(false, e.message ?: "Download failed")
                }
            }
        }
    }

    fun pushToWatch(
        context: Context,
        slug: String,
        onStatus: (String) -> Unit,
        onProgress: (Float?) -> Unit,
        onDone: (Boolean, String) -> Unit,
    ) {
        val app = context.applicationContext
        thread {
            try {
                val pakFile = downloadPakIfNeeded(app, slug, onStatus, onProgress)
                Wearable.getNodeClient(app).connectedNodes
                    .addOnSuccessListener { nodes ->
                        val target = nodes.firstOrNull()
                        if (target == null) {
                            onDone(false, "No watch connected")
                            return@addOnSuccessListener
                        }
                        onStatus("Sending $slug sprites to ${target.displayName}…")
                        val client = Wearable.getChannelClient(app)
                        client.openChannel(target.id, PATH_REGION_PACK)
                            .addOnSuccessListener { ch ->
                                val cb = object : ChannelClient.ChannelCallback() {
                                    override fun onOutputClosed(c: ChannelClient.Channel, reason: Int, err: Int) {
                                        client.unregisterChannelCallback(this)
                                        mainHandler.post {
                                            if (reason == CLOSE_REASON_NORMAL) onDone(true, "Sent $slug sprites to Watch!")
                                            else onDone(false, "Transfer closed ($reason)")
                                        }
                                    }
                                }
                                client.registerChannelCallback(cb)
                                client.sendFile(ch, Uri.fromFile(pakFile))
                                    .addOnFailureListener { e ->
                                        client.unregisterChannelCallback(cb)
                                        mainHandler.post { onDone(false, e.message ?: "Send failed") }
                                    }
                            }
                            .addOnFailureListener { e -> onDone(false, e.message ?: "Channel error") }
                    }
                    .addOnFailureListener { e -> onDone(false, e.message ?: "Wear unavailable") }
            } catch (e: Exception) {
                mainHandler.post { onDone(false, e.message ?: "Pack error") }
            }
        }
    }

    private fun downloadPakIfNeeded(
        app: Context,
        slug: String,
        onStatus: (String) -> Unit,
        onProgress: (Float?) -> Unit,
    ): File {
        val cachePak = File(app.cacheDir, "sprites-$slug.pak")
        if (cachePak.exists() && cachePak.length() > 1_000_000L) return cachePak
        var lastErr: Exception? = null
        for (urlStr in urlsFor(slug)) {
            try {
                mainHandler.post { onStatus("Downloading $slug pack…"); onProgress(0f) }
                val tmp = File(app.cacheDir, "sprites-$slug.part")
                val conn = URL(urlStr).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 60000
                conn.instanceFollowRedirects = true
                if (conn.responseCode !in 200..299) {
                    conn.disconnect()
                    throw IllegalStateException("HTTP ${conn.responseCode}")
                }
                val total = conn.contentLengthLong
                conn.inputStream.use { inp ->
                    FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(16384)
                        var readTotal = 0L
                        while (true) {
                            val n = inp.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            readTotal += n
                            if (total > 0) {
                                val f = readTotal.toFloat() / total.toFloat()
                                mainHandler.post { onProgress(f) }
                            }
                        }
                    }
                }
                conn.disconnect()
                if (cachePak.exists()) cachePak.delete()
                if (!tmp.renameTo(cachePak)) throw IllegalStateException("Rename failed")
                return cachePak
            } catch (e: Exception) {
                lastErr = e
            }
        }
        throw lastErr ?: IllegalStateException("Download failed")
    }

    private fun readLeU16(inp: DataInputStream): Int {
        val b = ByteArray(2)
        inp.readFully(b)
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
    }

    private fun readLeU32(inp: DataInputStream): Long {
        val b = ByteArray(4)
        inp.readFully(b)
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
    }

    private fun unpackTpak(pakFile: File, destRoot: File): Int {
        DataInputStream(BufferedInputStream(FileInputStream(pakFile))).use { inp ->
            val magic = ByteArray(4)
            inp.readFully(magic)
            if (String(magic, Charsets.US_ASCII) != "TPAK") throw IllegalStateException("Bad TPAK")
            val count = readLeU16(inp)
            if (count <= 0 || count > 2000) throw IllegalStateException("Bad entry count")
            val entries = ArrayList<Pair<String, Int>>(count)
            repeat(count) {
                val nLen = inp.readUnsignedByte()
                val nb = ByteArray(nLen)
                inp.readFully(nb)
                val rel = String(nb, Charsets.UTF_8)
                val sz = readLeU32(inp)
                if (!rel.startsWith("mons/") || rel.contains("..") || sz > 3_500_000L) {
                    throw IllegalStateException("Unsafe pak entry $rel")
                }
                entries.add(rel to sz.toInt())
            }
            val buf = ByteArray(16384)
            for ((rel, sz) in entries) {
                val outFile = File(destRoot, rel)
                outFile.parentFile?.mkdirs()
                FileOutputStream(outFile).use { fos ->
                    var rem = sz
                    while (rem > 0) {
                        val n = inp.read(buf, 0, minOf(buf.size, rem))
                        if (n <= 0) throw IllegalStateException("Unexpected EOF")
                        fos.write(buf, 0, n)
                        rem -= n
                    }
                }
            }
            return entries.size
        }
    }
}
