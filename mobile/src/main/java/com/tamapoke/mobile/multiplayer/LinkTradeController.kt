package com.tamapoke.mobile.multiplayer

import android.os.Handler
import android.os.Looper
import com.tamapoke.mobile.engine.BoxMonEntry
import com.tamapoke.mobile.engine.TamaPokeEngine

enum class TradePhase { IDLE, HOSTING, CONNECTING, NEGOTIATING, COMPLETED, ERROR }

data class LinkTradeUiState(
    val mode: LinkMode = LinkMode.NONE,
    val phase: TradePhase = TradePhase.IDLE,
    val isHost: Boolean = false,
    val statusBanner: String = "",
    val peers: List<PeerDevice> = emptyList(),
    val mySlot: Int = -1,
    val myOffer: BoxMonEntry? = null,
    val peerOffer: BoxMonEntry? = null,
    val myAccepted: Boolean = false,
    val peerAccepted: Boolean = false,
    val tradedName: String = "",
) {
    val isActive: Boolean get() = phase != TradePhase.IDLE
}

class LinkTradeController(
    private val onState: (LinkTradeUiState) -> Unit,
    private val onTradeCommitted: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var transport: BattleTransport? = null
    private var state = LinkTradeUiState()
    private var committed = false

    private fun publish(next: LinkTradeUiState) {
        state = next
        mainHandler.post { onState(next) }
    }

    private fun pickInitialOffer(): Pair<Int, BoxMonEntry?> {
        TamaPokeEngine.readBoxSlot(-1)?.let { return -1 to it }
        TamaPokeEngine.readBoxSlot(0)?.let { return 0 to it }
        return -1 to null
    }

    fun startDiscovery(newTransport: BattleTransport, mode: LinkMode) {
        closeTransportOnly()
        transport = newTransport
        publish(LinkTradeUiState(mode = mode, statusBanner = "Scanning for trade partners…"))
        newTransport.startDiscovery(
            onPeersUpdated = { list -> publish(state.copy(peers = list, statusBanner = if (list.isEmpty()) "No peers found…" else "${list.size} peer(s) found")) },
            onError = { err -> publish(state.copy(statusBanner = err)) },
        )
    }

    fun host(newTransport: BattleTransport, mode: LinkMode) {
        closeTransportOnly()
        committed = false
        transport = newTransport
        val (slot, offer) = pickInitialOffer()
        publish(LinkTradeUiState(mode = mode, phase = TradePhase.HOSTING, isHost = true, mySlot = slot, myOffer = offer, statusBanner = "Waiting for trade partner…"))
        newTransport.startHosting(
            serviceLabel = "PokeTrade-${offer?.displayName?.take(8) ?: "Player"}",
            onReady = { b -> publish(state.copy(statusBanner = b)) },
            onConnected = { isH, name -> onConnected(isH, name) },
            onMessage = { line -> onMessage(line) },
            onError = { err -> onTransportError(err) },
        )
    }

    fun join(newTransport: BattleTransport, mode: LinkMode, peer: PeerDevice) {
        closeTransportOnly()
        committed = false
        transport = newTransport
        val (slot, offer) = pickInitialOffer()
        publish(LinkTradeUiState(mode = mode, phase = TradePhase.CONNECTING, isHost = false, mySlot = slot, myOffer = offer, statusBanner = "Connecting to ${peer.name}…"))
        newTransport.connectToPeer(
            peer = peer,
            onConnected = { isH, name -> onConnected(isH, name) },
            onMessage = { line -> onMessage(line) },
            onError = { err -> onTransportError(err) },
        )
    }
    private fun onConnected(isHost: Boolean, peerName: String) {
        committed = false
        publish(state.copy(isHost = isHost, phase = TradePhase.NEGOTIATING, statusBanner = "Connected to $peerName"))
        state.myOffer?.let { sendOffer(it) }
    }

    fun selectSlot(slot: Int) {
        if (state.phase != TradePhase.NEGOTIATING || committed) return
        val offer = TamaPokeEngine.readBoxSlot(slot) ?: return
        publish(state.copy(mySlot = slot, myOffer = offer, myAccepted = false, peerAccepted = false))
        sendOffer(offer)
    }

    fun toggleAccept() {
        if (state.phase != TradePhase.NEGOTIATING || committed) return
        if (state.myOffer == null || state.peerOffer == null) return
        val next = !state.myAccepted
        publish(state.copy(myAccepted = next))
        transport?.send("TRADE_ACCEPT|${if (next) 1 else 0}")
        maybeCommitAsHost()
    }

    fun quit() {
        if (state.phase != TradePhase.IDLE && state.phase != TradePhase.COMPLETED && state.phase != TradePhase.ERROR) {
            transport?.send("QUIT")
        }
        closeTransportOnly()
        publish(LinkTradeUiState())
    }

    private fun sendOffer(m: BoxMonEntry) {
        val safeNick = m.nick.replace("|", "")
        val sh = if (m.shiny) 1 else 0
        transport?.send(
            "TRADE_OFFER|${m.speciesId}|${m.ageMinutes}|${m.geneAtk}|${m.geneDef}|${m.geneSpe}" +
                "|${m.trAtk}|${m.trDef}|${m.trSpe}|${m.bond}|$sh|${m.medals}|$safeNick"
        )
    }
    private fun onMessage(line: String) {
        val parts = line.split("|")
        if (parts.isEmpty()) return
        when (parts[0]) {
            "TRADE_OFFER" -> parseOffer(parts)?.let { offer ->
                publish(state.copy(phase = TradePhase.NEGOTIATING, peerOffer = offer, myAccepted = false, peerAccepted = false))
            }
            "TRADE_ACCEPT" -> if (parts.size >= 2) {
                val acc = (parts[1].toIntOrNull() ?: 0) != 0
                publish(state.copy(peerAccepted = acc))
                maybeCommitAsHost()
            }
            "TRADE_GO" -> if (!state.isHost) commitTrade()
            "QUIT" -> {
                closeTransportOnly()
                publish(state.copy(phase = TradePhase.ERROR, statusBanner = "Partner left the trade"))
            }
        }
    }

    private fun parseOffer(p: List<String>): BoxMonEntry? {
        if (p.size < 12) return null
        val dex = p[1].toIntOrNull() ?: return null
        if (dex !in 1..386) return null
        val ageMin = p[2].toIntOrNull() ?: 0
        val nick = p.getOrElse(12) { "" }.take(11)
        val spName = TamaPokeEngine.speciesName(dex)
        return BoxMonEntry(
            slot = -2, speciesId = dex, level = (1 + ageMin / 60).coerceIn(1, 999),
            ageMinutes = ageMin,
            geneAtk = p[3].toIntOrNull() ?: 100, geneDef = p[4].toIntOrNull() ?: 100, geneSpe = p[5].toIntOrNull() ?: 100,
            trAtk = p[6].toIntOrNull() ?: 0, trDef = p[7].toIntOrNull() ?: 0, trSpe = p[8].toIntOrNull() ?: 0,
            bond = p[9].toIntOrNull() ?: 0, shiny = (p[10].toIntOrNull() ?: 0) != 0,
            medals = p[11].toIntOrNull() ?: 0, nick = nick, displayName = nick.ifBlank { spName },
        )
    }

    private fun maybeCommitAsHost() {
        if (!state.isHost || committed || !state.myAccepted || !state.peerAccepted) return
        if (state.myOffer == null || state.peerOffer == null) return
        transport?.send("TRADE_GO")
        commitTrade()
    }

    private fun commitTrade() {
        if (committed) return
        val incoming = state.peerOffer ?: return
        committed = true
        val ok = TamaPokeEngine.applyTrade(state.mySlot, incoming)
        closeTransportOnly()
        if (ok) {
            val resName = if (state.mySlot >= 0) TamaPokeEngine.readBoxSlot(state.mySlot)?.displayName
                          else TamaPokeEngine.readPetSnapshot().name
            val finalName = resName?.takeIf { it.isNotBlank() } ?: incoming.displayName
            val evoNote = if (finalName != incoming.displayName) " & evolved into $finalName!" else "!"
            publish(state.copy(phase = TradePhase.COMPLETED, tradedName = finalName, statusBanner = "Received $finalName$evoNote"))
            mainHandler.post { onTradeCommitted() }
        } else {
            publish(state.copy(phase = TradePhase.ERROR, statusBanner = "Could not apply trade on selected slot"))
        }
    }

    private fun onTransportError(err: String) {
        closeTransportOnly()
        if (state.phase != TradePhase.COMPLETED) publish(state.copy(phase = TradePhase.ERROR, statusBanner = err))
    }

    private fun closeTransportOnly() {
        transport?.close(); transport = null
    }
}
