package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.BoxMonEntry
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.multiplayer.LinkMode
import com.tamapoke.mobile.multiplayer.LinkTradeUiState
import com.tamapoke.mobile.multiplayer.PeerDevice
import com.tamapoke.mobile.multiplayer.TradePhase
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.theme.TamaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkTradeLobbySheet(
    mode: LinkMode,
    state: LinkTradeUiState,
    onHost: () -> Unit,
    onScan: () -> Unit,
    onJoinPeer: (PeerDevice) -> Unit,
    onJoinManual: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var manualHost by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(
            modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(if (mode == LinkMode.LAN) "LAN Wi-Fi Trade" else "Bluetooth Link Trade", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            if (state.statusBanner.isNotEmpty()) {
                Text(state.statusBanner, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.CobaltBlue)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onHost, modifier = Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk)) {
                    Text("Host Trade", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onScan, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(if (mode == LinkMode.LAN) "Scan Wi-Fi" else "Paired List", fontWeight = FontWeight.Bold)
                }
            }
            state.peers.forEach { peer ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onJoinPeer(peer) }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(peer.name, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                        Text(peer.detail, fontSize = 12.sp, color = TamaColors.InkMuted)
                    }
                }
            }
            if (mode == LinkMode.LAN) {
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
fun LinkTradeArena(
    state: LinkTradeUiState,
    onSelectSlot: (Int) -> Unit,
    onToggleAccept: () -> Unit,
    onExit: () -> Unit,
) {
    if (state.phase == TradePhase.HOSTING || state.phase == TradePhase.CONNECTING ||
        state.phase == TradePhase.ERROR || state.phase == TradePhase.COMPLETED
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(TamaColors.CreamBg).padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val headline = if (state.phase == TradePhase.COMPLETED) "Traded for ${state.tradedName}!" else state.statusBanner.ifEmpty { "Waiting for partner…" }
            Text(headline, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            Spacer(Modifier.height(18.dp))
            Button(onClick = onExit, colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue)) {
                Text(if (state.phase == TradePhase.COMPLETED) "Done" else "Cancel / Back", fontWeight = FontWeight.Bold)
            }
        }
        return
    }
    val boxList = remember(state.mySlot) { TamaPokeEngine.readAllBoxMons() }
    val activeSlot = remember { TamaPokeEngine.readBoxSlot(-1) }
    Column(
        modifier = Modifier.fillMaxSize().background(TamaColors.CreamBg).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Link Trade", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
        Text(state.statusBanner, fontSize = 12.sp, color = TamaColors.CobaltBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TradeOfferCard("You Offer", state.myOffer, state.myAccepted, Modifier.weight(1f))
            TradeOfferCard("Partner Offers", state.peerOffer, state.peerAccepted, Modifier.weight(1f))
        }
        Text("Choose what to trade:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TamaColors.InkDark)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            activeSlot?.let { a ->
                FilterChip(
                    selected = state.mySlot == -1,
                    onClick = { onSelectSlot(-1) },
                    label = { Text("Active: ${a.displayName} Lv.${a.level}") },
                )
            }
            boxList.forEach { m ->
                FilterChip(
                    selected = state.mySlot == m.slot,
                    onClick = { onSelectSlot(m.slot) },
                    label = { Text("Box ${m.slot + 1}: ${m.displayName} Lv.${m.level}") },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onToggleAccept,
                enabled = state.myOffer != null && state.peerOffer != null,
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (state.myAccepted) TamaColors.AmberWarn else TamaColors.EmeraldOk),
            ) {
                Text(if (state.myAccepted) "Waiting Partner…" else "Confirm Trade", fontWeight = FontWeight.ExtraBold, color = if (state.myAccepted) TamaColors.InkDark else Color.White)
            }
            OutlinedButton(onClick = onExit, modifier = Modifier.height(52.dp)) { Text("Cancel") }
        }
    }
}
@Composable
private fun TradeOfferCard(title: String, mon: BoxMonEntry?, accepted: Boolean, modifier: Modifier) {
    val bmp = remember(mon?.speciesId, mon?.shiny) {
        mon?.let { TamaPokeEngine.renderDexBitmap(it.speciesId, it.shiny, false, 96) }
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, if (accepted) TamaColors.EmeraldOk else TamaColors.TrackBeige),
        colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkMuted)
            PixelSprite(bmp, Modifier.size(72.dp))
            if (mon != null) {
                Text("${if (mon.shiny) "*" else ""}${mon.displayName} Lv.${mon.level}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = TamaColors.InkDark)
                Text("Bond ${mon.bond} • +${mon.trAtk}/${mon.trDef}/${mon.trSpe}", fontSize = 11.sp, color = TamaColors.InkMuted)
            } else {
                Text("Waiting…", fontSize = 13.sp, color = TamaColors.InkMuted)
            }
            Text(if (accepted) "READY" else "Picking…", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (accepted) TamaColors.EmeraldOk else TamaColors.CobaltBlue)
        }
    }
}
