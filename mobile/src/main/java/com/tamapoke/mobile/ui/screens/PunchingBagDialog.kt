package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.HabitatSceneCanvas
import com.tamapoke.mobile.ui.theme.TamaColors
import java.util.Calendar
import kotlin.math.sin

private const val SACK_DURATION_MS = 10_000L

@Composable
fun PunchingBagDialog(
    pet: PetSnapshot,
    onFinish: (Int) -> Int,
    onDismiss: () -> Unit,
) {
    var gameKey by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var shake by remember { mutableFloatStateOf(0f) }
    var remainMs by remember { mutableLongStateOf(SACK_DURATION_MS) }
    var clockMs by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }
    var strGain by remember { mutableIntStateOf(0) }
    var isNewHi by remember { mutableStateOf(false) }
    val pokeWasFull = remember(gameKey) { pet.pokeBalls >= 15 }

    LaunchedEffect(gameKey) {
        var startedAt = 0L; var lastShakeAt = 0L
        while (!finished) {
            withFrameMillis { nowMs ->
                clockMs = nowMs
                if (startedAt == 0L) { startedAt = nowMs; lastShakeAt = nowMs }
                remainMs = (SACK_DURATION_MS - (nowMs - startedAt)).coerceAtLeast(0L)
                if (nowMs - lastShakeAt >= 30L) { shake *= 0.84f; lastShakeAt = nowMs }
                if (remainMs <= 0L) { finished = true; isNewHi = hits > pet.strHi && hits > 0; strGain = onFinish(hits) }
            }
        }
    }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val night = hour < 6 || hour >= 20
    val ink = if (night) Color.White else TamaColors.InkDark

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp))
                .background(TamaColors.CreamBg).border(2.dp, TamaColors.InkDark, RoundedCornerShape(22.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Punching Bag  •  Best: ${maxOf(hits, pet.strHi)}", fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, "Close") }
            }
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.1f).clip(RoundedCornerShape(16.dp))
                    .border(2.dp, TamaColors.InkDark, RoundedCornerShape(16.dp))
                    .pointerInput(finished) {
                        if (finished) return@pointerInput
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            hits++; shake = 16f; TamaPokeEngine.playSfx(TamaPokeEngine.SFX_PLAY)
                        }
                    },
            ) {
                HabitatSceneCanvas(pet.biome, hour, night, clockMs, Modifier.fillMaxSize())
                if (!finished) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width; val h = size.height; val cx = w / 2f
                        val off = (shake * sin(clockMs * 0.05)).toFloat() * (w / 466f)
                        val sx = cx + off; val bagW = w * 0.20f; val bagH = h * 0.37f; val top = h * 0.16f
                        drawRect(ink, Offset(cx - 2f, h * 0.04f), Size(4f, top - h * 0.04f))
                        drawRect(ink, Offset(sx - 3f, top - 20f), Size(6f, 24f))
                        drawRoundRect(Color(0xFFB53A3A), Offset(sx - bagW / 2f, top), Size(bagW, bagH), CornerRadius(26f, 26f))
                        drawRoundRect(Color(0xFF7E2828), Offset(sx - bagW / 2f, top), Size(bagW, bagH * 0.16f), CornerRadius(18f, 18f))
                        drawRoundRect(ink, Offset(sx - bagW / 2f, top), Size(bagW, bagH), CornerRadius(26f, 26f), style = Stroke(3f))
                        drawRect(Color(0xFF7E2828), Offset(sx - bagW / 2f, top + bagH * 0.48f), Size(bagW, 4f))
                    }
                    Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$hits", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = ink)
                        Text("HIT FAST!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ink)
                        LinearProgressIndicator(progress = { remainMs / SACK_DURATION_MS.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                            color = TamaColors.EmeraldOk, trackColor = TamaColors.TrackBeige)
                    }
                } else {
                    Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(18.dp))
                        .background(TamaColors.CardWhite.copy(alpha = 0.94f)).border(2.dp, TamaColors.InkDark, RoundedCornerShape(18.dp)).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$hits Hits!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                        val evEnd = minOf(100, pet.trAtk + strGain)
                        val atkLabel = if (strGain > 0) "+$strGain ATK EV ($evEnd/100)" else "ATK EVs MAX (100/100)"
                        Text(atkLabel, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.CrimsonBad)
                        if (hits >= 25) {
                            Text(if (pokeWasFull) "Poké Bag Full (15/15)" else "+1 Poké Ball!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TamaColors.EmeraldOk)
                        }
                        Text(if (isNewHi) "NEW RECORD!" else "Record: ${maxOf(hits, pet.strHi)}", fontWeight = FontWeight.Bold,
                            color = if (isNewHi) TamaColors.AmberWarn else TamaColors.InkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { hits = 0; shake = 0f; remainMs = SACK_DURATION_MS; finished = false; gameKey++ },
                                colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk)) { Text("Again") }
                            OutlinedButton(onClick = onDismiss) { Text("Done") }
                        }
                    }
                }
            }
        }
    }
}
