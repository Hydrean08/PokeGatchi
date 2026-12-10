package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.HabitatSceneCanvas
import com.tamapoke.mobile.ui.theme.TamaColors
import java.util.Calendar
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

private const val ARENA_W = 466f
private const val ARENA_H = 420f
private const val CX = 233f
private const val CY = 233f
private const val WALL_R = 205f
private const val FLOOR_Y = 384f

@Composable
fun BallJuggleDialog(pet: PetSnapshot, onResult: (Int) -> Unit, onDismiss: () -> Unit) {
    var gameKey by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var isNewHi by remember { mutableStateOf(false) }
    val pokeWasFull = remember(gameKey) { pet.pokeBalls >= 15 }
    var ballX by remember { mutableFloatStateOf(CX) }
    var ballY by remember { mutableFloatStateOf(96f) }
    var ballVX by remember { mutableFloatStateOf(2f) }
    var ballVY by remember { mutableFloatStateOf(0f) }
    var petX by remember { mutableFloatStateOf(CX) }
    var hitX by remember { mutableFloatStateOf(CX) }
    var hitY by remember { mutableFloatStateOf(96f) }
    var hitTimeMs by remember { mutableLongStateOf(0L) }
    var clockMs by remember { mutableLongStateOf(0L) }
    var spriteTick by remember { mutableIntStateOf(0) }

    fun spawnBall(curScore: Int) {
        ballX = 150f + Random.nextInt(166); ballY = 96f
        val sp = minOf(4.0f, 1.6f + curScore * 0.05f)
        ballVX = if (Random.nextBoolean()) sp else -sp; ballVY = 0f
    }

    LaunchedEffect(gameKey) {
        spawnBall(0); var lastMs = 0L; var spriteAt = 0L
        while (!gameOver) {
            withFrameMillis { nowMs ->
                clockMs = nowMs
                val dt = if (lastMs == 0L) 16f else (nowMs - lastMs).coerceIn(1L, 255L).toFloat()
                lastMs = nowMs
                val k = (dt / 85f).coerceIn(0.05f, 3.0f)
                ballVY += minOf(0.80f, 0.40f + score * 0.013f) * k
                ballX += ballVX * k; ballY += ballVY * k
                val dx = ballX - CX; val dy = ballY - CY; val d = hypot(dx, dy)
                if (d > WALL_R) {
                    val nx = dx / d; val ny = dy / d; val dot = ballVX * nx + ballVY * ny
                    if (dot > 0f) { ballVX = (ballVX - 2f * dot * nx) * 0.85f; ballVY = (ballVY - 2f * dot * ny) * 0.85f }
                    ballX = CX + nx * WALL_R; ballY = CY + ny * WALL_R
                }
                if (ballY > FLOOR_Y) {
                    misses++
                    if (misses >= 3) { gameOver = true; isNewHi = score > pet.gameHi && score > 0; onResult(score) }
                    else spawnBall(score)
                }
                petX = (petX + ((ballX - petX) * 0.12f).coerceIn(-7f, 7f) * k).coerceIn(60f, ARENA_W - 60f)
                if (nowMs - spriteAt >= 90L) { spriteAt = nowMs; spriteTick++ }
            }
        }
    }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val night = hour < 6 || hour >= 20
    val petAct = if (ballX > petX + 4f) TamaPokeEngine.ACT_WALKR else if (ballX < petX - 4f) TamaPokeEngine.ACT_WALKL else TamaPokeEngine.ACT_IDLE
    val petBmp = remember(spriteTick, petAct) { TamaPokeEngine.renderActiveBitmap(petAct, (clockMs and 0x7FFFFFFFL).toInt(), 96) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp))
                .background(TamaColors.CreamBg).border(2.dp, TamaColors.InkDark, RoundedCornerShape(22.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Ball Juggle  •  Best: ${maxOf(score, pet.gameHi)}", fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, "Close") }
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().aspectRatio(ARENA_W / ARENA_H).clip(RoundedCornerShape(16.dp))
                    .border(2.dp, TamaColors.InkDark, RoundedCornerShape(16.dp)).pointerInput(gameOver) {
                        if (gameOver) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tx = down.position.x * (ARENA_W / size.width.coerceAtLeast(1))
                            val ty = down.position.y * (ARENA_H / size.height.coerceAtLeast(1))
                            val dx = ballX - tx; val dy = ballY - ty
                            if (dx * dx + dy * dy < 74f * 74f) {
                                score++; TamaPokeEngine.playSfx(TamaPokeEngine.SFX_PLAY)
                                val lift = 6.6f + (if (score > 16) 3.5f else score * 0.22f)
                                ballVY = -lift
                                ballVX = (ballVX + dx * 0.12f).coerceIn(-6.5f, 6.5f)
                                hitX = ballX; hitY = ballY; hitTimeMs = clockMs
                            }
                        }
                    },
            ) {
                val sx = constraints.maxWidth / ARENA_W; val sy = constraints.maxHeight / ARENA_H
                HabitatSceneCanvas(pet.biome, hour, night, clockMs, Modifier.fillMaxSize())
                if (!gameOver) {
                    if (petBmp != null) {
                        val spritePx = 88f * sx
                        Image(petBmp.asImageBitmap(), null, contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
                            modifier = Modifier.size(with(androidx.compose.ui.platform.LocalDensity.current) { spritePx.toDp() })
                                .offset { IntOffset((petX * sx - spritePx / 2f).roundToInt(), (394f * sy - spritePx).roundToInt()) })
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        for (i in 0..2) {
                            val lx = (180f + i * 28f) * sx; val ly = 36f * sy
                            if (i < 3 - misses) drawCircle(TamaColors.CrimsonBad, 7f * sx, Offset(lx, ly))
                            else drawCircle(TamaColors.TrackBeige, 7f * sx, Offset(lx, ly), style = Stroke(2.5f))
                        }
                        val ht = clockMs - hitTimeMs
                        if (hitTimeMs > 0L && ht in 0L..259L) {
                            val rad = (22f + ht / 6f) * sx
                            drawCircle(Color(0xFFFFE79F), rad, Offset(hitX * sx, hitY * sy), style = Stroke(3.5f))
                        }
                        val bx = ballX * sx; val by = ballY * sy; val r = 24f * sx
                        drawCircle(Color.White, r, Offset(bx, by))
                        drawArc(TamaColors.CrimsonBad, 180f, 180f, true, Offset(bx - r, by - r), androidx.compose.ui.geometry.Size(r * 2, r * 2))
                        drawLine(TamaColors.InkDark, Offset(bx - r, by), Offset(bx + r, by), strokeWidth = 4f * sx)
                        drawCircle(TamaColors.InkDark, r, Offset(bx, by), style = Stroke(3.5f * sx))
                        drawCircle(Color.White, 6.5f * sx, Offset(bx, by))
                        drawCircle(TamaColors.InkDark, 6.5f * sx, Offset(bx, by), style = Stroke(2.5f * sx))
                    }
                    Text("$score", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = if (night) Color.White else TamaColors.InkDark,
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp))
                } else {
                    Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(18.dp))
                        .background(TamaColors.CardWhite.copy(alpha = 0.94f)).border(2.dp, TamaColors.InkDark, RoundedCornerShape(18.dp)).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Score: $score", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                        Text(if (isNewHi) "NEW RECORD!" else "Record: ${maxOf(score, pet.gameHi)}", fontWeight = FontWeight.Bold,
                            color = if (isNewHi) TamaColors.AmberWarn else TamaColors.InkMuted)
                        val speGain = minOf(100 - pet.trSpe, minOf(255, score) / 5)
                        val speEnd = minOf(100, pet.trSpe + speGain)
                        val speTxt = if (pet.trSpe >= 100) "+Joy! (SPD EVs MAX)" else "+Joy • +$speGain SPD EV ($speEnd/100)"
                        Text(speTxt, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue)
                        if (score >= 10) {
                            Text(if (pokeWasFull) "Poké Bag Full (15/15)" else "+1 Poké Ball!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TamaColors.EmeraldOk)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { score = 0; misses = 0; gameOver = false; isNewHi = false; petX = CX; hitTimeMs = 0L; gameKey++ },
                                colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk)) { Text("Again") }
                            OutlinedButton(onClick = onDismiss) { Text("Done") }
                        }
                    }
                }
            }
            Text("Keep the Pokéball in the air! Missed 3 drops ends the round.", fontSize = 12.sp, color = TamaColors.InkMuted)
        }
    }
}
