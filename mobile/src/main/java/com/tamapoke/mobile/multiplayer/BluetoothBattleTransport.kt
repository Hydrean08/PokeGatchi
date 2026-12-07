package com.tamapoke.mobile.multiplayer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.Executors

class BluetoothBattleTransport(context: Context) : BattleTransport {
    private val btAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private val ioExec = Executors.newCachedThreadPool()
    private val pairedMap = linkedMapOf<String, BluetoothDevice>()
    private var serverSock: BluetoothServerSocket? = null
    private var clientSock: BluetoothSocket? = null
    private var writer: BufferedWriter? = null
    @Volatile private var closed = false

    fun isAvailable(): Boolean = btAdapter != null && btAdapter.isEnabled

    @SuppressLint("MissingPermission")
    override fun startHosting(
        serviceLabel: String,
        onReady: (String) -> Unit,
        onConnected: BattleTransport.Listener,
        onMessage: BattleTransport.MessageListener,
        onError: BattleTransport.ErrorListener,
    ) {
        closed = false
        val adapter = btAdapter
        if (adapter == null || !adapter.isEnabled) {
            onError.onError("Enable Bluetooth first")
            return
        }
        ioExec.execute {
            try {
                val ss = adapter.listenUsingRfcommWithServiceRecord("PokeGatchiLink", SERVICE_UUID)
                serverSock = ss
                onReady("Waiting for paired phone over Bluetooth…")
                val sock = ss.accept()
                ss.close()
                if (closed) { sock.close(); return@execute }
                val name = sock.remoteDevice?.name ?: "Opponent"
                attachSocket(sock, true, name, onConnected, onMessage, onError)
            } catch (e: SecurityException) {
                if (!closed) onError.onError("Bluetooth permission required")
            } catch (e: Exception) {
                if (!closed) onError.onError(e.message ?: "Bluetooth host failed")
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun startDiscovery(onPeersUpdated: (List<PeerDevice>) -> Unit, onError: BattleTransport.ErrorListener) {
        val adapter = btAdapter
        if (adapter == null || !adapter.isEnabled) {
            onError.onError("Enable Bluetooth first")
            return
        }
        try {
            pairedMap.clear()
            val list = adapter.bondedDevices.orEmpty().map { dev ->
                pairedMap[dev.address] = dev
                PeerDevice(dev.address, dev.name ?: dev.address, "Paired • ${dev.address}")
            }
            onPeersUpdated(list)
        } catch (_: SecurityException) {
            onError.onError("Bluetooth permission required")
        }
    }

    override fun stopDiscovery() {}

    @SuppressLint("MissingPermission")
    override fun connectToPeer(
        peer: PeerDevice,
        onConnected: BattleTransport.Listener,
        onMessage: BattleTransport.MessageListener,
        onError: BattleTransport.ErrorListener,
    ) {
        closed = false
        val dev = pairedMap[peer.id] ?: btAdapter?.getRemoteDevice(peer.id)
        if (dev == null) {
            onError.onError("Device not found")
            return
        }
        ioExec.execute {
            try {
                try { btAdapter?.cancelDiscovery() } catch (_: SecurityException) {}
                val sock = dev.createRfcommSocketToServiceRecord(SERVICE_UUID)
                sock.connect()
                if (closed) { sock.close(); return@execute }
                attachSocket(sock, false, dev.name ?: peer.name, onConnected, onMessage, onError)
            } catch (e: SecurityException) {
                if (!closed) onError.onError("Bluetooth permission required")
            } catch (e: Exception) {
                if (!closed) onError.onError(e.message ?: "Bluetooth connect failed")
            }
        }
    }

    override fun send(line: String) {
        val w = writer ?: return
        ioExec.execute {
            try {
                w.write(line)
                w.write("\n")
                w.flush()
            } catch (_: Exception) {}
        }
    }

    override fun close() {
        closed = true
        try { serverSock?.close() } catch (_: Exception) {}
        try { clientSock?.close() } catch (_: Exception) {}
        serverSock = null
        clientSock = null
        writer = null
    }

    private fun attachSocket(
        sock: BluetoothSocket, isHost: Boolean, peerName: String,
        onConnected: BattleTransport.Listener,
        onMessage: BattleTransport.MessageListener,
        onError: BattleTransport.ErrorListener,
    ) {
        clientSock = sock
        writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
        val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
        onConnected.onConnected(isHost, peerName)
        try {
            while (!closed) {
                val line = reader.readLine() ?: break
                onMessage.onMessage(line)
            }
        } catch (_: Exception) {}
        if (!closed) onError.onError("Bluetooth disconnected")
    }

    companion object {
        private val SERVICE_UUID: UUID = UUID.fromString("7a6d706b-4261-7474-6c65-54616d61506f")
    }
}
