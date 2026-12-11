package com.tamapoke.mobile.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.PokeTypeUi
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.multiplayer.LinkBattleUiState
import com.tamapoke.mobile.multiplayer.LinkMode
import com.tamapoke.mobile.multiplayer.LinkPhase
import com.tamapoke.mobile.multiplayer.PeerDevice
import com.tamapoke.mobile.ui.components.HabitatSceneCanvas
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.components.StatMeter
import com.tamapoke.mobile.ui.components.TypePairRow
import com.tamapoke.mobile.ui.components.statusBarColor
import com.tamapoke.mobile.ui.theme.TamaColors
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkLobbySheet(
    mode: LinkMode,
    state: LinkBattleUiState,
    onHost: (Boolean) -> Unit,
    onScan: () -> Unit,
    onJoinPeer: (PeerDevice) -> Unit,
    onJoinManual: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var manualHost by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("") }
    var flatLv50 by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(
            modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val title = if (mode == LinkMode.LAN) "LAN Wi-Fi Battle" else "Bluetooth Link Battle"
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            if (state.statusBanner.isNotEmpty()) {
                Text(state.statusBanner, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.CobaltBlue)
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(TamaColors.CardWhite).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Flat Lv.50 Rules", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                    Text("Scale both fighters to Lv.50 when hosting", fontSize = 11.sp, color = TamaColors.InkMuted)
                }
                Switch(checked = flatLv50, onCheckedChange = { flatLv50 = it })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onHost(flatLv50) }, modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                ) { Text("Host Match", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = onScan, modifier = Modifier.weight(1f).height(48.dp),
                ) { Text(if (mode == LinkMode.LAN) "Scan Wi-Fi" else "Paired List", fontWeight = FontWeight.Bold) }
            }
            if (state.peers.isNotEmpty()) {
                Text("Available Opponents (tap to join):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkMuted)
                state.peers.forEach { peer ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onJoinPeer(peer) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(peer.name, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                            Text(peer.detail, fontSize = 12.sp, color = TamaColors.InkMuted)
                        }
                    }
                }
            }
            if (mode == LinkMode.LAN) {
                Text("Or enter host IP & port directly:", fontSize = 12.sp, color = TamaColors.InkMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manualHost, onValueChange = { manualHost = it }, label = { Text("IP") }, singleLine = true, modifier = Modifier.weight(2f))
                    OutlinedTextField(value = manualPort, onValueChange = { manualPort = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(
                    onClick = {
                        val p = manualPort.trim().toIntOrNull()
                        if (manualHost.isNotBlank() && p != null && p in 1..65535) onJoinManual(manualHost.trim(), p)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Connect by IP:Port") }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun LinkBattleArena(
    state: LinkBattleUiState,
    pet: PetSnapshot,
    playerSprite: Bitmap?,
    onAction: (Int) -> Unit,
    onExit: () -> Unit,
) {
    val foeSprite = remember(state.foe.speciesId, state.foe.shiny) {
        TamaPokeEngine.renderDexBitmap(state.foe.speciesId, state.foe.shiny, false, 112)
    }
    if (state.phase == LinkPhase.HOSTING || state.phase == LinkPhase.CONNECTING || state.phase == LinkPhase.ERROR) {
        Column(
            modifier = Modifier.fillMaxSize().background(TamaColors.CreamBg).padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(state.statusBanner.ifEmpty { "Waiting for opponent…" }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
            Spacer(Modifier.height(18.dp))
            OutlinedButton(onClick = onExit) { Text("Cancel / Back") }
        }
        return
    }
    val pType = PokeTypeUi.fromId(state.specialType) ?: PokeTypeUi.NORMAL
    val effTag = when {
        state.specialEffX4 == 0 -> "0x"; state.specialEffX4 >= 16 -> "4x!"
        state.specialEffX4 >= 8 -> "2x!"; state.specialEffX4 <= 2 -> "0.5x"; else -> ""
    }
    Column(modifier = Modifier.fillMaxSize().background(TamaColors.CreamBg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${if (state.foe.shiny) "*" else ""}${state.foe.name}  Lv.${state.foe.level}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = TamaColors.InkDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.foe.heldItem > 0) {
                            Text(
                                TamaPokeEngine.HELD_NAMES.getOrElse(state.foe.heldItem) { "" },
                                fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue,
                                modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(TamaColors.TrackBeige).padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        BattleStatusBadge(state.foe.status)
                        TypePairRow(state.foe.type1, state.foe.type2)
                    }
                }
                val fPct = if (state.foe.maxHp > 0) state.foe.hp * 100 / state.foe.maxHp else 0
                StatMeter("OPPONENT HP", state.foe.hp, state.foe.maxHp, statusBarColor(fPct))
            }
        }
        var sceneMs by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) { while (true) withFrameMillis { sceneMs = it } }
        val cal = remember { Calendar.getInstance() }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minuteOfDay = hour * 60 + cal.get(Calendar.MINUTE)
        val skyNight = if (pet.weatherKind > 0) (minuteOfDay < pet.sunriseMin || minuteOfDay >= pet.sunsetMin + 45)
                       else (hour < 6 || hour >= 20)
        Box(
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(20.dp))
                .border(2.dp, TamaColors.InkDark, RoundedCornerShape(20.dp)),
        ) {
            HabitatSceneCanvas(
                biome = pet.biome,
                hour = hour,
                night = skyNight,
                timeMs = sceneMs,
                modifier = Modifier.fillMaxSize(),
                weatherKind = pet.weatherKind,
                sunriseMin = pet.sunriseMin,
                sunsetMin = pet.sunsetMin,
                holiday = pet.holiday,
                minuteOfDay = minuteOfDay,
            )
            val pOffX = (if (state.playerAnimAtk) 18 else 0) - (if (state.playerAnimHurt) 10 else 0)
            val fOffX = -(if (state.foeAnimAtk) 18 else 0) + (if (state.foeAnimHurt) 10 else 0)
            PixelSprite(playerSprite, Modifier.size(116.dp).align(Alignment.BottomStart).padding(start = 26.dp, bottom = 14.dp).offset(x = pOffX.dp))
            PixelSprite(foeSprite, Modifier.size(116.dp).align(Alignment.TopEnd).padding(top = 18.dp, end = 26.dp).offset(x = fOffX.dp))
        }
        LinkPlayerHud(state, pType, effTag, onAction, onExit)
    }
}

@Composable
private fun LinkPlayerHud(
    state: LinkBattleUiState, pType: PokeTypeUi, effTag: String, onAction: (Int) -> Unit, onExit: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${state.player.name}  Lv.${state.player.level}  (T${state.turn})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TamaColors.InkDark)
                    BattleStatusBadge(state.player.status)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.player.heldItem > 0) {
                        Text(
                            TamaPokeEngine.HELD_NAMES.getOrElse(state.player.heldItem) { "" },
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue,
                            modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(TamaColors.TrackBeige).padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    Text("Charge", fontSize = 11.sp, color = TamaColors.InkMuted)
                    repeat(3) { i ->
                        Box(
                            Modifier.size(12.dp).clip(CircleShape)
                                .background(if (i < state.player.charges) TamaColors.AmberWarn else TamaColors.TrackBeige)
                                .border(1.5.dp, TamaColors.InkDark, CircleShape),
                        )
                    }
                }
            }
            val pPct = if (state.player.maxHp > 0) state.player.hp * 100 / state.player.maxHp else 0
            StatMeter("HP", state.player.hp, state.player.maxHp, statusBarColor(pPct))
            val logCol = when (state.playerWon) {
                true -> TamaColors.EmeraldOk; false -> TamaColors.CrimsonBad; null -> TamaColors.InkDark
            }
            Text(state.logLine, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = logCol)
        }
    }
    if (state.phase == LinkPhase.FINISHED) {
        Button(onClick = onExit, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)) {
            Text("BACK TO ARENA", fontWeight = FontWeight.ExtraBold)
        }
        return
    }
    val ready = state.phase == LinkPhase.SELECT_ACTION
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { onAction(TamaPokeEngine.ACTION_TACKLE) }, enabled = ready, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Text("TACKLE (+Chg)", fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
        }
        Button(
            onClick = { onAction(TamaPokeEngine.ACTION_SPECIAL) }, enabled = ready && state.player.charges > 0,
            modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = pType.color),
        ) {
            Text(if (effTag.isNotEmpty()) "${pType.moveName} ($effTag)" else pType.moveName, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { onAction(TamaPokeEngine.ACTION_GUARD) }, enabled = ready,
            modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = TamaColors.AmberWarn),
        ) { Text("GUARD (+HP)", fontWeight = FontWeight.Bold, color = TamaColors.InkDark) }
        OutlinedButton(onClick = onExit, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Text("FORFEIT", fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
        }
    }
}
