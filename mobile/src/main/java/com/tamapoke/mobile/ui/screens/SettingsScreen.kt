package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.platform.AppUpdateState
import com.tamapoke.mobile.platform.UpdatePhase
import com.tamapoke.mobile.ui.theme.TamaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    pet: PetSnapshot,
    watchStatus: String,
    syncMessage: String,
    updateState: AppUpdateState,
    watchInstalledVer: String,
    watchUpdateStatus: String,
    watchPushBusy: Boolean,
    watchPushProgress: Float?,
    weatherCity: String,
    weatherStatus: String,
    weatherBusy: Boolean,
    packStatus: String,
    packProgress: Float?,
    packBusy: Boolean,
    onInstallPack: (String) -> Unit,
    onPushPackToWatch: (String) -> Unit,
    onSetWeatherCity: (String) -> Unit,
    onToggleSteps: (Boolean) -> Unit,
    onToggleNotifs: (Boolean) -> Unit,
    onCheckWatch: () -> Unit,
    onSyncNow: () -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onPushWatchUpdate: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TamaColors.CreamBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            GuideInfoButton(onClick = onOpenGuide)
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Step Counter", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                        Text("Every 100 steps cracks eggs or burns weight & boosts joy; 500 trains SPD. Today: ${pet.stepsToday}", fontSize = 12.sp, color = TamaColors.InkMuted)
                    }
                    Switch(checked = pet.stepsEnabled, onCheckedChange = onToggleSteps)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Care & Evolution Alerts", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                        Text("Local scheduled notifications when hungry, rested, ready to evolve, or hatching.", fontSize = 12.sp, color = TamaColors.InkMuted)
                    }
                    Switch(checked = pet.notifsEnabled, onCheckedChange = onToggleNotifs)
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sound Effects", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                    Switch(
                        checked = pet.audioEnabled,
                        onCheckedChange = { TamaPokeEngine.setAudio(it, pet.audioVolume); onRefresh() },
                    )
                }
                if (pet.audioEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("High", "Med", "Low").forEachIndexed { idx, lbl ->
                            FilterChip(
                                selected = pet.audioVolume == idx,
                                onClick = { TamaPokeEngine.setAudio(true, idx); onRefresh() },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }
                Text("Language", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TamaPokeEngine.LANG_LABELS.forEachIndexed { idx, code ->
                        FilterChip(
                            selected = pet.langIndex == idx,
                            onClick = { TamaPokeEngine.setLang(idx); onRefresh() },
                            label = { Text(code) },
                        )
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Watch Sync (Wear Data Layer)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                Text(watchStatus, fontSize = 12.sp, color = TamaColors.CobaltBlue, fontWeight = FontWeight.SemiBold)
                if (syncMessage.isNotEmpty()) {
                    Text(syncMessage, fontSize = 12.sp, color = TamaColors.EmeraldOk)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSyncNow,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                    ) { Text("Sync Now", fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = onCheckWatch, modifier = Modifier.weight(1f)) {
                        Text("Check Watch")
                    }
                }
                Text("Home Screen Widget: long-press home screen → Widgets → PokeGatchi Partner.", fontSize = 12.sp, color = TamaColors.InkMuted)
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            var cityInput by remember(weatherCity) { mutableStateOf(weatherCity) }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Weather & Habitat Sky", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                Text(weatherStatus, fontSize = 12.sp, color = TamaColors.CobaltBlue, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    label = { Text("City or ZIP") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSetWeatherCity(cityInput) },
                    enabled = !weatherBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                ) {
                    Text(if (weatherBusy) "Fetching Weather…" else "Set & Refresh Weather", fontWeight = FontWeight.Bold)
                }
                Text("Syncs real sky, temperature, and type weather moods to your Watch.", fontSize = 11.sp, color = TamaColors.InkMuted)
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            val hasJohto = (pet.installedRegionsMask and 2) != 0
            val hasHoenn = (pet.installedRegionsMask and 4) != 0
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Region Sprite Packs (386 Pokémon)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                Text("Kanto (#1-151): Bundled • Johto (#152-251): ${if (hasJohto) "Installed" else "Not installed"} • Hoenn (#252-386): ${if (hasHoenn) "Installed" else "Not installed"}", fontSize = 11.sp, color = TamaColors.InkMuted)
                if (packStatus.isNotEmpty()) Text(packStatus, fontSize = 12.sp, color = TamaColors.CobaltBlue, fontWeight = FontWeight.SemiBold)
                if (packBusy) {
                    if (packProgress != null) LinearProgressIndicator(progress = { packProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = TamaColors.CobaltBlue, trackColor = TamaColors.TrackBeige)
                    else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = TamaColors.CobaltBlue, trackColor = TamaColors.TrackBeige)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onInstallPack("johto") }, enabled = !packBusy, modifier = Modifier.weight(1f)) { Text(if (hasJohto) "Reinstall Johto" else "Get Johto (28MB)", fontSize = 11.sp) }
                    Button(onClick = { onPushPackToWatch("johto") }, enabled = !packBusy, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue)) { Text("Send Johto→Watch", fontSize = 11.sp) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onInstallPack("hoenn") }, enabled = !packBusy, modifier = Modifier.weight(1f)) { Text(if (hasHoenn) "Reinstall Hoenn" else "Get Hoenn (39MB)", fontSize = 11.sp) }
                    Button(onClick = { onPushPackToWatch("hoenn") }, enabled = !packBusy, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue)) { Text("Send Hoenn→Watch", fontSize = 11.sp) }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("App Update", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                val statusCol = when (updateState.phase) {
                    UpdatePhase.ERROR -> TamaColors.CrimsonBad
                    UpdatePhase.AVAILABLE -> TamaColors.CobaltBlue
                    UpdatePhase.UP_TO_DATE -> TamaColors.EmeraldOk
                    else -> TamaColors.InkMuted
                }
                Text(updateState.statusLine(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = statusCol)
                if (updateState.phase == UpdatePhase.DOWNLOADING) {
                    val p = updateState.progress
                    if (p != null) {
                        LinearProgressIndicator(
                            progress = { p.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = TamaColors.CobaltBlue,
                            trackColor = TamaColors.TrackBeige,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = TamaColors.CobaltBlue,
                            trackColor = TamaColors.TrackBeige,
                        )
                    }
                }
                val canCheck = updateState.phase != UpdatePhase.CHECKING && updateState.phase != UpdatePhase.DOWNLOADING
                val canUpdate = updateState.phase == UpdatePhase.AVAILABLE ||
                    (updateState.phase == UpdatePhase.ERROR && !updateState.downloadUrl.isNullOrEmpty())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCheckUpdate, enabled = canCheck, modifier = Modifier.weight(1f)) {
                        Text(if (updateState.phase == UpdatePhase.CHECKING) "Checking…" else "Check Update")
                    }
                    Button(
                        onClick = onInstallUpdate,
                        enabled = canUpdate,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                    ) { Text(if (updateState.phase == UpdatePhase.DOWNLOADING) "Downloading…" else "Update", fontWeight = FontWeight.Bold) }
                }
                HorizontalDivider(color = TamaColors.TrackBeige)
                Text("Watch Update (experimental)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TamaColors.InkDark)
                if (watchInstalledVer.isNotEmpty()) {
                    Text(watchInstalledVer, fontSize = 12.sp, color = TamaColors.InkMuted)
                }
                if (watchUpdateStatus.isNotEmpty()) {
                    val wCol = when {
                        watchUpdateStatus.contains("updated", true) -> TamaColors.EmeraldOk
                        watchUpdateStatus.contains("blocked", true) || watchUpdateStatus.contains("error", true) || watchUpdateStatus.contains("failed", true) -> TamaColors.CrimsonBad
                        else -> TamaColors.CobaltBlue
                    }
                    Text(watchUpdateStatus, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = wCol)
                }
                if (watchPushBusy) {
                    val wp = watchPushProgress
                    if (wp != null) {
                        LinearProgressIndicator(progress = { wp.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = TamaColors.CobaltBlue, trackColor = TamaColors.TrackBeige)
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = TamaColors.CobaltBlue, trackColor = TamaColors.TrackBeige)
                    }
                }
                Button(
                    onClick = onPushWatchUpdate,
                    enabled = !watchPushBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                ) {
                    Text(if (watchPushBusy) "Sending to Watch…" else "Push Latest Update to Watch", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
