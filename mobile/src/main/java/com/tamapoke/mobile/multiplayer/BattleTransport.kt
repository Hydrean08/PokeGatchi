package com.tamapoke.mobile.multiplayer

data class PeerDevice(
    val id: String,
    val name: String,
    val detail: String,
    val host: String = "",
    val port: Int = 0,
)

interface BattleTransport {
    fun interface Listener {
        fun onConnected(isHost: Boolean, peerName: String)
    }

    fun interface MessageListener {
        fun onMessage(line: String)
    }

    fun interface ErrorListener {
        fun onError(reason: String)
    }

    fun startHosting(
        serviceLabel: String,
        onReady: (String) -> Unit,
        onConnected: Listener,
        onMessage: MessageListener,
        onError: ErrorListener,
    )

    fun startDiscovery(onPeersUpdated: (List<PeerDevice>) -> Unit, onError: ErrorListener)
    fun stopDiscovery()
    fun connectToPeer(
        peer: PeerDevice,
        onConnected: Listener,
        onMessage: MessageListener,
        onError: ErrorListener,
    )

    fun send(line: String)
    fun close()
}
