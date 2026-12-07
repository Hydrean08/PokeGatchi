package com.tamapoke.mobile.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.platform.WeatherFetcher
import com.tamapoke.mobile.ui.theme.TamaColors
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun HabitatStage(
    pet: PetSnapshot,
    bathStartMs: Long,
    onSweepPoop: () -> Unit = {},
    onTap: () -> Unit,
) {
    var timeMs by remember { mutableLongStateOf(0L) }
    var sweepStartMs by remember { mutableLongStateOf(0L) }
    var sweepXRel by remember { mutableFloatStateOf(0.15f) }
    var petRelX by remember { mutableFloatStateOf(0.5f) }
    var targetRelX by remember { mutableFloatStateOf(0.5f) }
    var behMode by remember { mutableIntStateOf(0) } // 0=idle, 1=walk, 2=flair
    var flairAct by remember { mutableIntStateOf(TamaPokeEngine.ACT_POSE) }
    var behUntilMs by remember { mutableLongStateOf(2000L) }
    var spriteTick by remember { mutableIntStateOf(0) }
    val bubbles = remember(bathStartMs) {
        List(8) { Triple(0.32f + Random.nextFloat() * 0.36f, 0.55f + Random.nextFloat() * 0.25f, 6f + Random.nextFloat() * 10f) }
    }

    LaunchedEffect(Unit) {
        var lastMs = 0L; var lastSpriteMs = 0L
        while (true) {
            withFrameMillis { nowMs ->
                val dt = if (lastMs == 0L) 16L else (nowMs - lastMs).coerceIn(1L, 120L)
                lastMs = nowMs; timeMs = nowMs
                if (nowMs >= behUntilMs) {
                    val roll = Random.nextInt(100)
                    when {
                        roll < 40 -> { behMode = 1; targetRelX = 0.24f + Random.nextFloat() * 0.52f; behUntilMs = nowMs + 6000L }
                        roll < 65 -> {
                            behMode = 2
                            flairAct = listOf(TamaPokeEngine.ACT_POSE, TamaPokeEngine.ACT_NOD, TamaPokeEngine.ACT_BREATH)[Random.nextInt(3)]
                            behUntilMs = nowMs + 1400L
                        }
                        else -> { behMode = 0; behUntilMs = nowMs + 2200L + Random.nextLong(2500L) }
                    }
                }
                if (behMode == 1 && !pet.isEgg && !pet.sleeping && !pet.eating && !pet.evolving && pet.ceremony == 0) {
                    val d = targetRelX - petRelX
                    val step = 0.08f * dt / 1000f
                    if (abs(d) <= step) { petRelX = targetRelX; behMode = 0; behUntilMs = nowMs + 1800L }
                    else petRelX += if (d > 0f) step else -step
                }
                if (nowMs - lastSpriteMs >= 90L) { lastSpriteMs = nowMs; spriteTick++ }
            }
        }
    }

    val cal = remember { Calendar.getInstance() }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minuteOfDay = hour * 60 + cal.get(Calendar.MINUTE)
    val skyNight = if (pet.weatherKind > 0) (minuteOfDay < pet.sunriseMin || minuteOfDay >= pet.sunsetMin + 45)
                   else (hour < 6 || hour >= 20)
    val night = pet.sleeping || skyNight
    val bathElapsed = if (bathStartMs > 0L) System.currentTimeMillis() - bathStartMs else Long.MAX_VALUE
    val bathActive = bathElapsed in 0L..2999L
    val sweepElapsed = if (sweepStartMs > 0L) System.currentTimeMillis() - sweepStartMs else Long.MAX_VALUE
    val sweepActive = sweepElapsed in 0L..599L
    val act = when {
        pet.evolving -> TamaPokeEngine.ACT_IDLE
        pet.sleeping -> TamaPokeEngine.ACT_SLEEP
        pet.eating -> TamaPokeEngine.ACT_EAT
        pet.fullness < 25 || pet.joy < 25 || pet.hygiene < 25 -> TamaPokeEngine.ACT_HURT
        pet.ceremony > 0 -> if (((timeMs / 1500L) % 2L) == 0L) TamaPokeEngine.ACT_POSE else TamaPokeEngine.ACT_WALKR
        behMode == 1 -> if (targetRelX > petRelX) TamaPokeEngine.ACT_WALKR else TamaPokeEngine.ACT_WALKL
        behMode == 2 -> flairAct
        else -> TamaPokeEngine.ACT_IDLE
    }
    val sprite: Bitmap? = remember(spriteTick, act, pet.speciesId, pet.shiny, pet.eggCracks, pet.isEgg) {
        TamaPokeEngine.renderActiveBitmap(act, (timeMs and 0x7FFFFFFFL).toInt(), 128)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().height(236.dp).clip(RoundedCornerShape(22.dp))
            .border(2.dp, TamaColors.InkDark, RoundedCornerShape(22.dp)).clickable(onClick = onTap),
    ) {
        val pxW = constraints.maxWidth.toFloat(); val pxH = constraints.maxHeight.toFloat()
        HabitatSceneCanvas(
            biome = pet.biome,
            hour = hour,
            night = night,
            timeMs = timeMs,
            modifier = Modifier.fillMaxSize(),
            weatherKind = pet.weatherKind,
            sunriseMin = pet.sunriseMin,
            sunsetMin = pet.sunsetMin,
            holiday = pet.holiday,
            minuteOfDay = minuteOfDay,
        )

        Canvas(Modifier.fillMaxSize()) {
            if (sweepActive) {
                val bx = pxW * sweepXRel + sin(sweepElapsed * 0.03f) * 16f
                val by = pxH * 0.80f
                drawLine(Color(0xFF8A552F), Offset(bx + 14f, by - 36f), Offset(bx, by), 4f)
                drawRect(TamaColors.AmberWarn, Offset(bx - 12f, by - 6f), Size(24f, 12f))
                drawCircle(Color.White, 4f, Offset(bx - 10f, by - 12f))
                drawCircle(TamaColors.AmberWarn, 3f, Offset(bx + 12f, by + 2f))
            }
            if (pet.evolving) {
                val ecx = pxW * 0.5f; val ecy = pxH * 0.54f
                val pulse = ((timeMs % 2000L) / 2000f)
                val halo = 24f + pulse * 72f + 6f * sin(timeMs * 0.02f)
                for (k in 0..3) {
                    val r = halo - k * 6f
                    if (r > 0f) drawCircle(Color.White, r, Offset(ecx, ecy), style = Stroke(2.5f))
                }
                val baseA = timeMs * 0.004f
                for (i in 0..11) {
                    val a = baseA + i * (PI.toFloat() / 6f)
                    val len = 64f + 42f * (0.5f + 0.5f * sin(timeMs * 0.012f + i))
                    drawLine(Color.White, Offset(ecx, ecy), Offset(ecx + cos(a) * len, ecy + sin(a) * len), 2f)
                }
                for (i in 0..9) {
                    val a = i * (PI.toFloat() / 5f) + pulse * 4f
                    val d = ((timeMs / 14L + i * 33L) % 130L).toFloat()
                    val sx = ecx + cos(a) * d; val sy = ecy + sin(a) * d
                    drawRect(if (i % 2 == 1) Color(0xFFFFE070) else Color.White, Offset(sx, sy), Size(5f, 5f))
                }
            }
            if (bathActive) {
                val t = timeMs / 220f
                if (bathElapsed < 2200L) {
                    bubbles.forEachIndexed { idx, (bxRel, byRel, r) ->
                        val bx = pxW * bxRel + sin(t + idx) * 6f
                        val by = pxH * byRel - (bathElapsed / 45f)
                        drawCircle(Color.White.copy(alpha = 0.85f), r, Offset(bx, by))
                        drawCircle(Color(0xFF7EC8E3), r, Offset(bx, by), style = Stroke(2f))
                    }
                } else {
                    bubbles.forEachIndexed { idx, (bxRel, byRel, _) ->
                        val sx = pxW * bxRel; val sy = pxH * (byRel - 0.12f)
                        val col = if (idx % 2 == 1) TamaColors.AmberWarn else Color.White
                        drawRect(col, Offset(sx - 6f, sy - 1f), Size(12f, 3f))
                        drawRect(col, Offset(sx - 1f, sy - 6f), Size(3f, 12f))
                    }
                }
            }
        }
        val drawRelX = if (pet.isEgg || pet.sleeping || pet.evolving) 0.5f else petRelX
        val density = androidx.compose.ui.platform.LocalDensity.current
        for (i in 0 until pet.poops.coerceAtMost(4)) {
            val leftDp = (10 + i * 34).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = leftDp, bottom = 26.dp)
                    .size(34.dp)
                    .clickable {
                        sweepXRel = ((18f + i * 34f) * density.density) / pxW.coerceAtLeast(1f)
                        sweepStartMs = System.currentTimeMillis()
                        onSweepPoop()
                    },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f; val cy = size.height / 2f
                    drawCircle(Color(0xFF7B4F28), 10f, Offset(cx, cy + 5f))
                    drawCircle(Color(0xFF5D3A1A), 7f, Offset(cx, cy - 1f))
                    drawCircle(Color(0xFF5D3A1A), 4f, Offset(cx, cy - 6f))
                }
            }
        }
        if (sprite != null) {
            val spSizePx = with(density) { 136.dp.toPx() }
            Image(
                bitmap = sprite.asImageBitmap(),
                contentDescription = pet.name,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.None,
                modifier = Modifier.size(136.dp).offset {
                    IntOffset((drawRelX * pxW - spSizePx / 2f).roundToInt(), (pxH * 0.90f - spSizePx).roundToInt())
                },
            )
        }
        if (pet.sleeping) {
            Text("Zz", color = Color(0xFFBDE4F8), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 16.dp))
        }
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pet.weatherKind > 0) {
                Text(
                    "${WeatherFetcher.kindLabel(pet.weatherKind)} ${pet.weatherTempF}°F",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (pet.showHeart) {
                Icon(Icons.Default.Favorite, null, tint = TamaColors.BerryPink, modifier = Modifier.size(26.dp))
            }
        }
        val statusLabel = if (bathActive) "Splish splash!" else pet.statusText
        Text(statusLabel, color = if (night) Color.White else TamaColors.InkDark,
            fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopStart).padding(14.dp))
        if (pet.isEgg) {
            val rarText = if (pet.eggRarity >= 2) "Legendary Egg • " else if (pet.eggRarity == 1) "Rare Egg • " else ""
            Text("${rarText}Pokédex: ${pet.registeredCount}/151", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = if (night) Color.White else TamaColors.InkDark,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
        }
    }
}
