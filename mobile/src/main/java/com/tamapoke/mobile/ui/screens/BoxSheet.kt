package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.BoxMonEntry
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.theme.TamaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxSheet(
    pet: PetSnapshot,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
) {
    val mons = remember(pet.boxCount, pet.speciesId, pet.registeredCount) { TamaPokeEngine.readAllBoxMons() }
    var releaseTarget by remember { mutableStateOf<BoxMonEntry?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pokémon Box (${mons.size}/36)", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                Text("Farewells: ${pet.farewellCount}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue)
            }
            if (mons.isEmpty()) {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
                    Text(
                        "No Pokémon stored yet. Completing a 3-day Farewell archives your partner here instead of losing them!",
                        fontSize = 13.sp, color = TamaColors.InkMuted, modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                    items(mons, key = { "${it.slot}-${it.speciesId}-${it.ageMinutes}" }) { mon ->
                        BoxMonCard(
                            mon = mon,
                            canSwap = !pet.isEgg && pet.ceremony == 0,
                            onSwap = {
                                if (TamaPokeEngine.swapWithBox(mon.slot)) {
                                    onRefresh()
                                    onDismiss()
                                }
                            },
                            onRelease = { releaseTarget = mon },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    releaseTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { releaseTarget = null },
            title = { Text("Release ${target.displayName} from Box?") },
            text = { Text("This removes them permanently from your Box (Pokédex stays unlocked).") },
            confirmButton = {
                TextButton(onClick = {
                    TamaPokeEngine.removeBoxSlot(target.slot)
                    releaseTarget = null
                    onRefresh()
                }) { Text("Release", color = TamaColors.CrimsonBad) }
            },
            dismissButton = { TextButton(onClick = { releaseTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun BoxMonCard(
    mon: BoxMonEntry,
    canSwap: Boolean,
    onSwap: () -> Unit,
    onRelease: () -> Unit,
) {
    val bmp = remember(mon.speciesId, mon.shiny) {
        TamaPokeEngine.renderDexBitmap(mon.speciesId, mon.shiny, false, 96)
    }
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, TamaColors.TrackBeige, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelSprite(bmp, Modifier.size(56.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${if (mon.shiny) "*" else ""}${mon.displayName}  Lv.${mon.level}",
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TamaColors.InkDark,
                )
                Text(
                    "Bond ${mon.bond} • +${mon.trAtk}/${mon.trDef}/${mon.trSpe} • ${mon.ageMinutes / 1440}d",
                    fontSize = 11.sp, color = TamaColors.InkMuted,
                )
            }
            OutlinedButton(onClick = onRelease, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Free", fontSize = 11.sp, color = TamaColors.CrimsonBad)
            }
            Button(
                onClick = onSwap,
                enabled = canSwap,
                colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text("Swap", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
