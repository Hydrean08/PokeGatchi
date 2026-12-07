package com.tamapoke.mobile.multiplayer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

class LanBattleTransport(context: Context) : BattleTransport {
    private val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val ioExec = Executors.newCachedThreadPool()
    private val foundPeers = linkedMapOf<String, PeerDevice>()
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private var regListener: NsdManager.RegistrationListener? = null
    private var discListener: NsdManager.DiscoveryListener? = null
    @Volatile private var closed = false

    override fun startHosting(
        serviceLabel: String,
        onReady: (String) -> Unit,
        onConnected: BattleTransport.Listener,
        onMessage: BattleTransport.MessageListener,
        onError: BattleTransport.ErrorListener,
    ) {
        closed = false
        ioExec.execute {
            try {
                val ss = ServerSocket(0)
                serverSocket = ss
                val port = ss.localPort
                val ip = localIpv4Address() ?: "Wi-Fi"
                registerNsd(serviceLabel, port)
                onReady("Hosting at $ip:$port")
                val sock = ss.accept()
                if (closed) { sock.close(); return@execute }
                attachSocket(sock, true, sock.inetAddress.hostAddress ?: "Peer", onConnected, onMessage, onError)
            } catch (e: Exception) {
                if (!closed) onError.onError(e.message ?: "Host failed")
            }
        }
    }

    override fun startDiscovery(onPeersUpdated: (List<PeerDevice>) -> Unit, onError: BattleTransport.ErrorListener) {
        stopDiscovery()
        val mgr = nsd ?: return
        synchronized(foundPeers) { foundPeers.clear() }
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, err: Int) { onError.onError("LAN scan failed ($err)") }
            override fun onStopDiscoveryFailed(serviceType: String, err: Int) {}
            override fun onServiceLost(info: NsdServiceInfo) {
                synchronized(foundPeers) { foundPeers.remove(info.serviceName) }
                onPeersUpdated(synchronized(foundPeers) { foundPeers.values.toList() })
            }
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceType != SERVICE_TYPE) return
                @Suppress("DEPRECATION")
                mgr.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(si: NsdServiceInfo, err: Int) {}
                    override fun onServiceResolved(si: NsdServiceInfo) {
                        val host = si.host?.hostAddress ?: return
                        val peer = PeerDevice(si.serviceName, si.serviceName, "$host:${si.port}", host, si.port)
                        synchronized(foundPeers) { foundPeers[peer.id] = peer }
                        onPeersUpdated(synchronized(foundPeers) { foundPeers.values.toList() })
                    }
                })
            }
        }
        discListener = listener
        try {
            mgr.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            onError.onError(e.message ?: "LAN scan failed")
        }
    }

    override fun stopDiscovery() {
        val l = discListener ?: return
        discListener = null
        try { nsd?.stopServiceDiscovery(l) } catch (_: Exception) {}
    }

    override fun connectToPeer(
        peer: PeerDevice,
        onConnected: BattleTransport.Listener,
        onMessage: BattleTransport.MessageListener,
        onError: BattleTransport.ErrorListener,
    ) {
        closed = false
        stopDiscovery()
        ioExec.execute {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(peer.host, peer.port), CONNECT_TIMEOUT_MS)
                if (closed) { sock.close(); return@execute }
                attachSocket(sock, false, peer.name, onConnected, onMessage, onError)
            } catch (e: Exception) {
                if (!closed) onError.onError(e.message ?: "Connect failed")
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
        stopDiscovery()
        regListener?.let { try { nsd?.unregisterService(it) } catch (_: Exception) {} }
        regListener = null
        try { serverSocket?.close() } catch (_: Exception) {}
        try { clientSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        clientSocket = null
        writer = null
    }

    private fun attachSocket(
        sock: Socket, isHost: Boolean, peerName: String,
        onConnected: BattleTransport.Listener,
        onMessage: BattleTransport.MessageListener,
        onError: BattleTransport.ErrorListener,
    ) {
        clientSocket = sock
        writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
        val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
        onConnected.onConnected(isHost, peerName)
        try {
            while (!closed) {
                val line = reader.readLine() ?: break
                onMessage.onMessage(line)
            }
        } catch (e: Exception) {
            if (!closed) onError.onError("Connection lost")
        }
        if (!closed) onError.onError("Opponent disconnected")
    }

    private fun registerNsd(label: String, port: Int) {
        val mgr = nsd ?: return
        val info = NsdServiceInfo().apply {
            serviceName = label
            serviceType = SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(si: NsdServiceInfo) {}
            override fun onRegistrationFailed(si: NsdServiceInfo, err: Int) {}
            override fun onServiceUnregistered(si: NsdServiceInfo) {}
            override fun onUnregistrationFailed(si: NsdServiceInfo, err: Int) {}
        }
        regListener = listener
        try { mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) } catch (_: Exception) {}
    }

    private fun localIpv4Address(): String? {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
        while (ifaces.hasMoreElements()) {
            val iface = ifaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) return addr.hostAddress
            }
        }
        return null
    }

    companion object {
        const val SERVICE_TYPE = "_pokegatchi._tcp."
        private const val CONNECT_TIMEOUT_MS = 15000
    }
}
