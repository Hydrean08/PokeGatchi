package com.tamapoke.mobile.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.theme.TamaColors
import kotlinx.coroutines.delay

private const val MEMORY_SECONDS = 60

@Composable
fun MemoryGameDialog(
    pet: PetSnapshot,
    onResult: (matched: Int, cleared: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val deck = remember {
        val pool = (1..151).shuffled().take(6)
        (pool + pool).shuffled()
    }
    val cardBmps = remember(deck) {
        val map = mutableMapOf<Int, Bitmap?>()
        deck.distinct().forEach { d -> map[d] = TamaPokeEngine.renderDexBitmap(d, false, false, 64) }
        map
    }
    var matchedMask by remember { mutableIntStateOf(0) }
    var pickA by remember { mutableIntStateOf(-1) }
    var pickB by remember { mutableIntStateOf(-1) }
    var pairsCount by remember { mutableIntStateOf(0) }
    var secsLeft by remember { mutableIntStateOf(MEMORY_SECONDS) }
    var finished by remember { mutableStateOf(false) }
    var clearedAll by remember { mutableStateOf(false) }
    val pokeWasFull = remember { pet.pokeBalls >= 15 }

    LaunchedEffect(finished) {
        while (!finished && secsLeft > 0) {
            delay(1000L)
            if (!finished) {
                secsLeft--
                if (secsLeft <= 0) {
                    finished = true
                    clearedAll = false
                    onResult(pairsCount, false)
                }
            }
        }
    }

    LaunchedEffect(pickA, pickB) {
        if (pickA >= 0 && pickB >= 0 && !finished) {
            if (deck[pickA] == deck[pickB]) {
                matchedMask = matchedMask or (1 shl pickA) or (1 shl pickB)
                pairsCount++
                pickA = -1
                pickB = -1
                TamaPokeEngine.playSfx(TamaPokeEngine.SFX_PLAY)
                if (pairsCount >= 6) {
                    finished = true
                    clearedAll = true
                    onResult(6, true)
                }
            } else {
                delay(650L)
                pickA = -1
                pickB = -1
            }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .background(TamaColors.CreamBg)
                .border(2.dp, TamaColors.InkDark, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Memory Match", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = TamaColors.InkDark)
                    Text(
                        "Pairs: $pairsCount/6  •  Time: ${secsLeft}s  •  Best: ${pet.memHi}",
                        fontSize = 12.sp,
                        color = if (secsLeft <= 10) TamaColors.CrimsonBad else TamaColors.InkMuted,
                    )
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
            if (finished) {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(if (clearedAll) "Board Cleared!" else "Time's Up!", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                        val defGain = minOf(100 - pet.trDef, pairsCount + if (clearedAll) 2 else 0)
                        val defEnd = minOf(100, pet.trDef + defGain)
                        val defTxt = if (pet.trDef >= 100) "DEF EVs MAX (100/100)" else "+$defGain DEF EV ($defEnd/100)"
                        Text(
                            "Matched $pairsCount / 6 pairs  •  +${10 + pairsCount * 3 + if (clearedAll) 8 else 0} Joy • $defTxt",
                            fontSize = 13.sp, color = TamaColors.EmeraldOk, fontWeight = FontWeight.Bold,
                        )
                        if (clearedAll) {
                            Text(if (pokeWasFull) "Poké Bag Full (15/15)" else "+1 Poké Ball!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.EmeraldOk)
                        }
                        Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue)) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                for (row in 0..2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0..3) {
                            val idx = row * 4 + col
                            val matched = (matchedMask and (1 shl idx)) != 0
                            val revealed = matched || idx == pickA || idx == pickB
                            val bg = when {
                                matched -> TamaColors.EmeraldOk.copy(alpha = 0.22f)
                                revealed -> TamaColors.CardWhite
                                else -> TamaColors.CobaltBlue
                            }
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.9f)
                                    .clickable(enabled = !revealed && pickB < 0) {
                                        TamaPokeEngine.playSfx(TamaPokeEngine.SFX_TAP)
                                        if (pickA < 0) pickA = idx else pickB = idx
                                    },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, if (matched) TamaColors.EmeraldOk else TamaColors.InkDark),
                                colors = CardDefaults.cardColors(containerColor = bg),
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (revealed) {
                                        PixelSprite(cardBmps[deck[idx]], Modifier.size(54.dp))
                                    } else {
                                        Text("?", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
