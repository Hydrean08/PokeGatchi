package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.theme.TamaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    pet: PetSnapshot,
    onToggleSteps: (Boolean) -> Unit,
    onToggleNotifs: (Boolean) -> Unit,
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
        Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)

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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Home Screen Widget & Watch Sync", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TamaColors.InkDark)
                Text("• Long-press your phone home screen → Widgets → TamaPoke Partner to add a live sprite & stat widget.", fontSize = 12.sp, color = TamaColors.InkMuted)
                Text("• Package ID matches the Wear OS app (com.tamapoke.watch) for Phase 2 Watch Data Layer sync.", fontSize = 12.sp, color = TamaColors.InkMuted)
            }
        }
    }
}
