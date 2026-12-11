package com.tamapoke.mobile.multiplayer

import android.os.Handler
import android.os.Looper
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine

enum class LinkMode { NONE, LAN, BLUETOOTH }

enum class LinkPhase {
    IDLE, HOSTING, CONNECTING, SELECT_ACTION, WAITING_OPPONENT, ANIMATING, FINISHED, ERROR
}

data class LinkFighter(
    val name: String = "PokeGatchi",
    val speciesId: Int = 1,
    val level: Int = 1,
    val hp: Int = 50,
    val maxHp: Int = 50,
    val atk: Int = 50,
    val def: Int = 50,
    val spe: Int = 50,
    val type1: Int = 0,
    val type2: Int = 18,
    val charges: Int = 2,
    val shiny: Boolean = false,
    val status: Int = 0,
    val sleepTurns: Int = 0,
    val heldItem: Int = 0,
    val sashUsed: Boolean = false,
)

data class LinkBattleUiState(
    val mode: LinkMode = LinkMode.NONE,
    val phase: LinkPhase = LinkPhase.IDLE,
    val isHost: Boolean = false,
    val flatLv50: Boolean = false,
    val statusBanner: String = "",
    val peers: List<PeerDevice> = emptyList(),
    val player: LinkFighter = LinkFighter(),
    val foe: LinkFighter = LinkFighter(),
    val turn: Int = 1,
    val logLine: String = "",
    val playerAnimAtk: Boolean = false,
    val playerAnimHurt: Boolean = false,
    val foeAnimAtk: Boolean = false,
    val foeAnimHurt: Boolean = false,
    val playerWon: Boolean? = null,
) {
    val isActive: Boolean get() = phase != LinkPhase.IDLE
    val specialType: Int get() = PokeTypeChart.bestSpecialType(player.type1, player.type2, foe.type1, foe.type2)
    val specialEffX4: Int get() = PokeTypeChart.effectivenessX4(specialType, foe.type1, foe.type2)
}

class LinkBattleController(
    private val onState: (LinkBattleUiState) -> Unit,
    private val onMatchRecorded: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var transport: BattleTransport? = null
    private var state = LinkBattleUiState()
    private var pendingHostAct: Int? = null
    private var pendingClientAct: Int? = null
    private var rewardRecorded = false
    private var localPet: PetSnapshot? = null
    private var sentFlatHello = false

    private fun publish(next: LinkBattleUiState) {
        state = next
        mainHandler.post { onState(next) }
    }

    fun startDiscovery(newTransport: BattleTransport, mode: LinkMode) {
        closeTransportOnly()
        transport = newTransport
        publish(LinkBattleUiState(mode = mode, statusBanner = "Scanning…"))
        newTransport.startDiscovery(
            onPeersUpdated = { list -> publish(state.copy(peers = list, statusBanner = if (list.isEmpty()) "No peers found yet…" else "${list.size} peer(s) found")) },
            onError = { err -> publish(state.copy(statusBanner = err)) },
        )
    }

    fun host(newTransport: BattleTransport, mode: LinkMode, pet: PetSnapshot, flatLv50: Boolean = false) {
        closeTransportOnly()
        rewardRecorded = false
        sentFlatHello = false
        localPet = pet
        transport = newTransport
        val mine = buildLocalFighter(pet, flatLv50)
        publish(LinkBattleUiState(mode = mode, phase = LinkPhase.HOSTING, isHost = true, flatLv50 = flatLv50, player = mine, statusBanner = "Starting host…"))
        newTransport.startHosting(
            serviceLabel = "PokeGatchi-${mine.name.take(10)}",
            onReady = { banner -> publish(state.copy(statusBanner = banner)) },
            onConnected = { isHost, peerName -> onConnected(isHost, peerName) },
            onMessage = { line -> onMessage(line) },
            onError = { err -> onTransportError(err) },
        )
    }

    fun join(newTransport: BattleTransport, mode: LinkMode, peer: PeerDevice, pet: PetSnapshot) {
        closeTransportOnly()
        rewardRecorded = false
        sentFlatHello = false
        localPet = pet
        transport = newTransport
        val mine = buildLocalFighter(pet, false)
        publish(LinkBattleUiState(mode = mode, phase = LinkPhase.CONNECTING, isHost = false, flatLv50 = false, player = mine, statusBanner = "Connecting to ${peer.name}…"))
        newTransport.connectToPeer(
            peer = peer,
            onConnected = { isHost, peerName -> onConnected(isHost, peerName) },
            onMessage = { line -> onMessage(line) },
            onError = { err -> onTransportError(err) },
        )
    }

    private fun sendHello(p: LinkFighter, flatLv50: Boolean) {
        val cleanName = p.name.replace("|", "")
        val f = if (flatLv50) 1 else 0
        transport?.send("HELLO|$cleanName|${p.speciesId}|${p.level}|${p.maxHp}|${p.atk}|${p.def}|${p.spe}|${p.type1}|${p.type2}|${if (p.shiny) 1 else 0}|$f|${p.heldItem}")
    }

    private fun onConnected(isHost: Boolean, peerName: String) {
        pendingHostAct = null
        pendingClientAct = null
        publish(state.copy(isHost = isHost, statusBanner = "Connected to $peerName! Syncing…"))
        sendHello(state.player, state.flatLv50)
    }

    fun chooseAction(act: Int) {
        if (state.phase != LinkPhase.SELECT_ACTION) return
        if (act == TamaPokeEngine.ACTION_SPECIAL && state.player.charges <= 0) {
            TamaPokeEngine.playSfx(7)
            publish(state.copy(logLine = "Need Charge! Use TACKLE or GUARD"))
            return
        }
        TamaPokeEngine.playSfx(0)
        if (state.isHost) {
            pendingHostAct = act
            publish(state.copy(phase = LinkPhase.WAITING_OPPONENT, logLine = "Waiting for opponent…"))
            tryResolveHostTurn()
        } else {
            publish(state.copy(phase = LinkPhase.WAITING_OPPONENT, logLine = "Waiting for opponent…"))
            transport?.send("ACT|${state.turn}|$act")
        }
    }

    fun quit() {
        if (state.phase != LinkPhase.IDLE && state.phase != LinkPhase.FINISHED && state.phase != LinkPhase.ERROR) {
            transport?.send("QUIT")
        }
        closeTransportOnly()
        publish(LinkBattleUiState())
    }

    private fun onMessage(line: String) {
        val parts = line.split("|")
        if (parts.isEmpty()) return
        when (parts[0]) {
            "HELLO" -> handleHello(parts)
            "ACT" -> if (state.isHost && parts.size >= 3) {
                val turn = parts[1].toIntOrNull() ?: return
                val act = parts[2].toIntOrNull() ?: return
                if (turn == state.turn) {
                    pendingClientAct = act
                    tryResolveHostTurn()
                }
            }
            "TURN" -> if (!state.isHost && parts.size >= 10) handleTurnFromHost(parts)
            "QUIT" -> {
                closeTransportOnly()
                publish(state.copy(phase = LinkPhase.ERROR, statusBanner = "Opponent left the battle", logLine = "Opponent forfeited"))
            }
        }
    }

    private fun handleHello(parts: List<String>) {
        if (parts.size < 11) return
        val hostFlat = (parts.getOrNull(11)?.toIntOrNull() ?: 0) != 0
        val opp = LinkFighter(
            name = parts[1].ifEmpty { "Rival" },
            speciesId = (parts[2].toIntOrNull() ?: 1).coerceIn(1, 386),
            level = maxOf(1, parts[3].toIntOrNull() ?: 1),
            hp = maxOf(10, parts[4].toIntOrNull() ?: 50),
            maxHp = maxOf(10, parts[4].toIntOrNull() ?: 50),
            atk = maxOf(5, parts[5].toIntOrNull() ?: 50),
            def = maxOf(5, parts[6].toIntOrNull() ?: 50),
            spe = maxOf(5, parts[7].toIntOrNull() ?: 50),
            type1 = (parts[8].toIntOrNull() ?: 0).coerceIn(0, 17),
            type2 = (parts[9].toIntOrNull() ?: 18).coerceIn(0, 18),
            charges = 2,
            shiny = (parts[10].toIntOrNull() ?: 0) != 0,
            heldItem = (parts.getOrNull(12)?.toIntOrNull() ?: 0).coerceIn(0, 5),
        )
        var myFighter = state.player
        var flat = state.flatLv50
        if (!state.isHost && hostFlat && !sentFlatHello) {
            sentFlatHello = true
            flat = true
            localPet?.let { myFighter = buildLocalFighter(it, true) }
            sendHello(myFighter, true)
        }
        if (state.phase != LinkPhase.SELECT_ACTION) TamaPokeEngine.playSfx(9)
        val tag = if (flat) " [Lv.50]" else ""
        publish(state.copy(phase = LinkPhase.SELECT_ACTION, flatLv50 = flat, player = myFighter, foe = opp, turn = 1, logLine = "VS ${opp.name} (Lv.${opp.level})$tag!"))
    }

    private fun tryResolveHostTurn() {
        val hAct = pendingHostAct ?: return
        val cAct = pendingClientAct ?: return
        pendingHostAct = null
        pendingClientAct = null

        var h = state.player
        var c = state.foe
        val hGuard = (hAct == TamaPokeEngine.ACTION_GUARD)
        val cGuard = (cAct == TamaPokeEngine.ACTION_GUARD)
        val hQc = h.heldItem == 2 && kotlin.random.Random.nextInt(100) < 25
        val cQc = c.heldItem == 2 && kotlin.random.Random.nextInt(100) < 25
        val hSpe = if (h.status == 2) h.spe / 2 else h.spe
        val cSpe = if (c.status == 2) c.spe / 2 else c.spe
        val hostFirst = when {
            hGuard && !cGuard -> true
            cGuard && !hGuard -> false
            hQc != cQc -> hQc
            hSpe != cSpe -> hSpe >= cSpe
            else -> true
        }

        val logs = mutableListOf<String>()
        fun applyStep(isHostActor: Boolean, act: Int) {
            var atkF = if (isHostActor) h else c
            var defF = if (isHostActor) c else h
            val defGuard = if (isHostActor) cGuard else hGuard
            if (act == TamaPokeEngine.ACTION_GUARD) {
                val heal = maxOf(5, atkF.maxHp / 10)
                val updated = atkF.copy(hp = minOf(atkF.maxHp, atkF.hp + heal), charges = minOf(3, atkF.charges + 1))
                if (isHostActor) h = updated else c = updated
                logs += "${atkF.name} guarded! +${heal}HP"
                return
            }
            if (atkF.status == 4) {
                if (kotlin.random.Random.nextInt(4) == 0) atkF = atkF.copy(status = 0)
                else { logs += "${atkF.name} is frozen!"; return }
            } else if (atkF.status == 5) {
                val left = maxOf(0, atkF.sleepTurns - 1)
                if (left > 0) {
                    atkF = atkF.copy(sleepTurns = left); if (isHostActor) h = atkF else c = atkF
                    logs += "${atkF.name} is asleep!"; return
                }
                atkF = atkF.copy(status = 0, sleepTurns = 0)
            } else if (atkF.status == 2 && kotlin.random.Random.nextInt(4) == 0) {
                logs += "${atkF.name} is paralyzed!"; return
            }
            val isSpec = act == TamaPokeEngine.ACTION_SPECIAL && atkF.charges > 0
            val nextChg = if (isSpec) atkF.charges - 1 else minOf(3, atkF.charges + 1)
            val hit = PokeTypeChart.calcDamage(
                atkF.name, atkF.level, atkF.atk, atkF.spe, atkF.type1, atkF.type2,
                defF.def, defF.type1, defF.type2, defGuard, isSpec,
                atkBurned = (atkF.status == 1), atkHeldItem = atkF.heldItem, defStatus = defF.status,
            )
            var finalDmg = hit.dmg; var sashHit = false
            if (finalDmg >= defF.hp && defF.heldItem == 3 && !defF.sashUsed && defF.hp > 1) {
                finalDmg = defF.hp - 1; sashHit = true
            }
            val defHp = maxOf(0, defF.hp - finalDmg)
            val nextDefSt = if (defHp > 0 && defF.status == 0 && hit.newStatus != 0) hit.newStatus else defF.status
            val nextSleep = if (nextDefSt == 5 && defF.status == 0) 1 + kotlin.random.Random.nextInt(2) else defF.sleepTurns
            atkF = atkF.copy(charges = nextChg)
            defF = defF.copy(hp = defHp, status = nextDefSt, sleepTurns = nextSleep, sashUsed = defF.sashUsed || sashHit)
            if (isHostActor) { h = atkF; c = defF } else { c = atkF; h = defF }
            logs += if (sashHit) "${atkF.name} -$finalDmg! Focus Sash!" else hit.log
        }
        fun endTick(f: LinkFighter): LinkFighter {
            if (f.hp <= 0) return f
            var nextHp = f.hp
            if (f.status == 1 || f.status == 3) nextHp = maxOf(0, nextHp - maxOf(1, f.maxHp / 8))
            if (nextHp > 0 && f.heldItem == 1 && nextHp < f.maxHp) nextHp = minOf(f.maxHp, nextHp + maxOf(1, f.maxHp / 16))
            return f.copy(hp = nextHp)
        }
        applyStep(hostFirst, if (hostFirst) hAct else cAct)
        if (h.hp > 0 && c.hp > 0) applyStep(!hostFirst, if (hostFirst) cAct else hAct)
        h = endTick(h); c = endTick(c)
        val winner = when { c.hp <= 0 -> 1; h.hp <= 0 -> 2; else -> 0 }
        val log1 = (logs.getOrNull(0) ?: "").replace("|", "")
        val log2 = (logs.getOrNull(1) ?: "").replace("|", "")
        transport?.send("TURN|${state.turn}|${h.hp}|${h.charges}|${c.hp}|${c.charges}|${if (hostFirst) 1 else 0}|$log1|$log2|$winner|${h.status}|${c.status}")
        animateTurn(h, c, hostFirst, log1, log2, winner)
    }

    private fun handleTurnFromHost(parts: List<String>) {
        val hHp = parts[2].toIntOrNull() ?: return
        val hChg = parts[3].toIntOrNull() ?: return
        val cHp = parts[4].toIntOrNull() ?: return
        val cChg = parts[5].toIntOrNull() ?: return
        val hostFirst = (parts[6].toIntOrNull() ?: 1) != 0
        val log1 = parts[7]
        val log2 = parts[8]
        val winner = parts[9].toIntOrNull() ?: 0
        val hSt = parts.getOrNull(10)?.toIntOrNull() ?: 0
        val cSt = parts.getOrNull(11)?.toIntOrNull() ?: 0
        animateTurn(state.player.copy(hp = cHp, charges = cChg, status = cSt), state.foe.copy(hp = hHp, charges = hChg, status = hSt), !hostFirst, log1, log2, winner)
    }

    private fun animateTurn(
        nextPlayer: LinkFighter, nextFoe: LinkFighter, playerWentFirst: Boolean,
        log1: String, log2: String, winner: Int
    ) {
        TamaPokeEngine.playSfx(2)
        publish(state.copy(
            phase = LinkPhase.ANIMATING, player = nextPlayer, foe = nextFoe, logLine = log1,
            playerAnimAtk = playerWentFirst, foeAnimHurt = playerWentFirst,
            foeAnimAtk = !playerWentFirst, playerAnimHurt = !playerWentFirst,
        ))
        mainHandler.postDelayed({
            if (state.phase != LinkPhase.ANIMATING) return@postDelayed
            if (log2.isNotEmpty()) {
                TamaPokeEngine.playSfx(2)
                publish(state.copy(
                    logLine = log2,
                    playerAnimAtk = !playerWentFirst, foeAnimHurt = !playerWentFirst,
                    foeAnimAtk = playerWentFirst, playerAnimHurt = playerWentFirst,
                ))
            }
            mainHandler.postDelayed({
                if (state.phase != LinkPhase.ANIMATING) return@postDelayed
                if (winner != 0) {
                    val won = (state.isHost && winner == 1) || (!state.isHost && winner == 2)
                    if (!rewardRecorded) {
                        rewardRecorded = true
                        TamaPokeEngine.recordLinkBattleResult(won)
                        onMatchRecorded()
                    }
                    publish(state.copy(
                        phase = LinkPhase.FINISHED, playerWon = won,
                        playerAnimAtk = false, playerAnimHurt = false, foeAnimAtk = false, foeAnimHurt = false,
                        logLine = if (won) "LINK VICTORY! +10XP +2ATK" else "Fainted! +4XP +1DEF",
                    ))
                } else {
                    publish(state.copy(
                        phase = LinkPhase.SELECT_ACTION, turn = state.turn + 1,
                        playerAnimAtk = false, playerAnimHurt = false, foeAnimAtk = false, foeAnimHurt = false,
                    ))
                }
            }, if (log2.isNotEmpty()) 650L else 100L)
        }, 650L)
    }

    private fun onTransportError(err: String) {
        if (state.phase == LinkPhase.IDLE || state.phase == LinkPhase.FINISHED) return
        publish(state.copy(phase = LinkPhase.ERROR, statusBanner = err, logLine = err))
    }

    private fun closeTransportOnly() {
        transport?.close()
        transport = null
    }

    private fun buildLocalFighter(pet: PetSnapshot, flatLv50: Boolean): LinkFighter {
        val d = TamaPokeEngine.readDexDetail(pet.speciesId)
        val baseHp = d?.hp ?: 50
        val lv = if (flatLv50) 50 else maxOf(1, pet.level)
        val maxHp = PokeTypeChart.calcMaxHp(baseHp, lv)
        val atk = if (flatLv50) PokeTypeChart.calcStat(d?.atk ?: 50, 100, 50, pet.trAtk) else maxOf(5, pet.atkStat)
        val def = if (flatLv50) PokeTypeChart.calcStat(d?.def ?: 50, 100, 50, pet.trDef) else maxOf(5, pet.defStat)
        val spe = if (flatLv50) PokeTypeChart.calcStat(d?.spe ?: 50, 100, 50, pet.trSpe) else maxOf(5, pet.speStat)
        return LinkFighter(
            name = pet.name, speciesId = maxOf(1, pet.speciesId), level = lv,
            hp = maxHp, maxHp = maxHp, atk = atk, def = def, spe = spe,
            type1 = d?.type1 ?: 0, type2 = d?.type2 ?: 18,
            charges = 2, shiny = pet.shiny, heldItem = pet.heldItem,
        )
    }
}
