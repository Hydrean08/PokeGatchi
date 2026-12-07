package com.tamapoke.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import kotlin.math.sin

private val BIOME_SOIL = listOf(
    Color(0xFF5FB45A), Color(0xFFE2C98A), Color(0xFF3E7D44),
    Color(0xFF5A423C), Color(0xFF7B7062), Color(0xFFD6E6EE),
)

private val NIGHT_STARS = listOf(
    0.25f to 0.30f, 0.71f to 0.25f, 0.79f to 0.45f,
    0.20f to 0.49f, 0.60f to 0.19f, 0.34f to 0.20f,
)

@Composable
fun HabitatSceneCanvas(
    biome: Int,
    hour: Int,
    night: Boolean,
    timeMs: Long,
    modifier: Modifier = Modifier,
    weatherKind: Int = 0,
    sunriseMin: Int = 360,
    sunsetMin: Int = 1140,
    holiday: Int = 0,
    minuteOfDay: Int = hour * 60,
) {
    val isDawn = if (weatherKind > 0) (!night && minuteOfDay in sunriseMin until (sunriseMin + 75)) else (hour < 8)
    val isSunset = if (weatherKind > 0) (!night && minuteOfDay >= (sunsetMin - 15)) else (hour >= 18)
    val skyTop: Color
    val skyBot: Color
    when {
        night -> { skyTop = Color(0xFF0C1224); skyBot = Color(0xFF1E2646) }
        isDawn -> { skyTop = Color(0xFFD16A86); skyBot = Color(0xFFF3B87C) }
        !isSunset -> { skyTop = Color(0xFF8FC8EA); skyBot = Color(0xFFDCEEE6) }
        else -> { skyTop = Color(0xFFC75A4A); skyBot = Color(0xFFF0AE64) }
    }
    val baseSoil = BIOME_SOIL[biome.coerceIn(0, BIOME_SOIL.lastIndex)]
    val soil = if (night) lerp(baseSoil, Color(0xFF161C30), 9f / 16f) else baseSoil
    val hill = lerp(soil, if (night) Color(0xFF0C1224) else Color.White, 3f / 16f)
    val detail = lerp(soil, Color(0xFF101820), (if (night) 11f else 7f) / 16f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val hor = h * 0.72f
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot), 0f, hor), size = Size(w, hor))

        if (night) {
            val moonPos = Offset(w * 0.77f, h * 0.17f)
            val moonR = w * 0.052f
            drawCircle(Color(0xFFE8EEF5), moonR, moonPos)
            drawCircle(lerp(skyTop, skyBot, (h * 0.17f) / hor), moonR * 0.92f, Offset(moonPos.x + moonR * 0.4f, moonPos.y - moonR * 0.2f))
            NIGHT_STARS.forEach { (sx, sy) ->
                drawRect(Color.White, Offset(w * sx, h * sy), Size(4f, 4f))
            }
        } else if (!isSunset) {
            val sunCol = if (isDawn) Color(0xFFFFD98A) else Color(0xFFFFE79F)
            drawCircle(sunCol, w * 0.056f, Offset(w * 0.77f, h * 0.18f))
            val drift = ((timeMs / 90L) % (w.toInt() + 120)).toFloat() - 60f
            listOf(drift, (drift + w * 0.55f) % (w + 120f) - 60f).forEachIndexed { i, cx ->
                val cy = h * (0.14f + i * 0.09f)
                drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(cx - 26f, cy), Size(52f, 16f), CornerRadius(8f, 8f))
                drawCircle(Color.White.copy(alpha = 0.85f), 11f, Offset(cx - 6f, cy + 2f))
                drawCircle(Color.White.copy(alpha = 0.85f), 13f, Offset(cx + 10f, cy + 3f))
            }
        } else {
            drawCircle(Color(0xFFFFF1C8), w * 0.073f, Offset(w * 0.5f, hor - 4f))
        }

        if (biome == 1) {
            val sea = if (night) Color(0xFF1C3452) else Color(0xFF4F96C4)
            val foam = if (night) Color(0xFF3A5878) else Color(0xFFBFE6F5)
            val seaH = h * 0.056f
            drawRect(sea, Offset(0f, hor - seaH), Size(w, seaH))
            for (i in 0..2) {
                val wy = hor - seaH * 0.85f + i * (seaH * 0.28f)
                val off1 = w * 0.13f + ((timeMs / 60L + i * 30L) % 60L)
                val off2 = w * 0.64f - ((timeMs / 60L + i * 20L) % 60L)
                drawRect(foam, Offset(off1, wy), Size(26f, 2.5f))
                drawRect(foam, Offset(off2, wy), Size(26f, 2.5f))
            }
        }

        drawRect(soil, Offset(0f, hor), Size(w, h - hor))
        drawRoundRect(hill, Offset(-w * 0.13f, hor - 10f), Size(w * 1.26f, h * 0.13f), CornerRadius(30f, 30f))

        fun tri(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, col: Color) {
            val p = Path().apply { moveTo(ax, ay); lineTo(bx, by); lineTo(cx, cy); close() }
            drawPath(p, col)
        }

        when (biome) {
            2 -> listOf(0.13f, 0.32f, 0.77f, 0.89f).forEach { rx ->
                val tx = w * rx
                tri(tx, hor - h * 0.10f, tx - 14f, hor, tx + 14f, hor, detail)
                tri(tx, hor - h * 0.13f, tx - 11f, hor - h * 0.06f, tx + 11f, hor - h * 0.06f, detail)
            }
            3 -> {
                tri(w * 0.15f, hor, w * 0.09f, hor + h * 0.065f, w * 0.21f, hor + h * 0.065f, detail)
                tri(w * 0.86f, hor + 4f, w * 0.80f, hor + h * 0.065f, w * 0.92f, hor + h * 0.065f, detail)
                if (!night) for (e in 0..3) {
                    val pulse = 3f + sin(timeMs / 250f + e).toFloat()
                    drawRect(Color(0xFFFF9B3A), Offset(w * (0.26f + e * 0.15f), hor + 6f + (e % 2) * 5f), Size(pulse, pulse))
                }
            }
            4 -> {
                tri(w * 0.30f, hor - h * 0.11f, w * 0.13f, hor, w * 0.47f, hor, detail)
                tri(w * 0.71f, hor - h * 0.08f, w * 0.54f, hor, w * 0.88f, hor, detail)
            }
            5 -> if (!night) for (f in 0..9) {
                val fx = ((f * 53L + timeMs / 40L) % w.toInt()).toFloat()
                val fy = ((f * 90L + timeMs / 18L) % hor.toInt()).toFloat()
                drawRect(Color.White, Offset(fx, fy), Size(3.5f, 3.5f))
            }
            else -> listOf(0.17f, 0.38f, 0.64f, 0.85f).forEach { rx ->
                for (b in -1..1) {
                    val bh = if (b == 0) 12f else 8f
                    drawRect(detail, Offset(w * rx + b * 5f, hor + 6f), Size(2.5f, bh))
                }
            }
        }
        if (weatherKind == 2 || weatherKind == 3 || weatherKind == 6) {
            val cc = if (night) Color(0xFF3A4660).copy(alpha = 0.8f) else Color(0xFFBDC8D4).copy(alpha = 0.85f)
            val drift = ((timeMs / 80L + 140L) % (w.toInt() + 140)).toFloat() - 70f
            drawRoundRect(cc, Offset(drift - 34f, h * 0.22f), Size(68f, 18f), CornerRadius(9f, 9f))
            drawCircle(cc, 14f, Offset(drift + 6f, h * 0.23f))
        }
        if (weatherKind == 5) {
            val fc = (if (night) Color(0xFF4A5670) else Color(0xFFE0E8F0)).copy(alpha = 0.72f)
            val drift = ((timeMs / 100L) % 60L).toFloat()
            drawRoundRect(fc, Offset(w * 0.08f + drift, hor - 26f), Size(w * 0.45f, 14f), CornerRadius(7f, 7f))
            drawRoundRect(fc, Offset(w * 0.48f - drift, hor - 12f), Size(w * 0.44f, 14f), CornerRadius(7f, 7f))
        }
        if (weatherKind == 3 || weatherKind == 6) {
            val rc = if (weatherKind == 6) Color(0xFF88AADD) else Color(0xFF6EA8E8)
            for (i in 0..17) {
                val rx = ((i * 47L + timeMs / 5L) % w.toInt()).toFloat()
                val ry = ((i * 59L + timeMs / 3L) % (hor + 16f).toInt()).toFloat()
                drawLine(rc, Offset(rx, ry), Offset(rx - 4f, ry + 11f), 2f)
            }
            if (weatherKind == 6 && (timeMs % 6100L) < 160L) {
                val lx = w * 0.45f
                drawLine(Color(0xFFFFE070), Offset(lx, 20f), Offset(lx - 10f, 82f), 3f)
                drawLine(Color(0xFFFFE070), Offset(lx - 10f, 82f), Offset(lx + 8f, 86f), 3f)
                drawLine(Color(0xFFFFE070), Offset(lx + 8f, 86f), Offset(lx - 4f, hor - 6f), 3f)
            }
        } else if (weatherKind == 4) {
            for (f in 0..13) {
                val fx = ((f * 53L + timeMs / 38L) % w.toInt()).toFloat()
                val fy = ((f * 67L + timeMs / 18L) % (hor + 14f).toInt()).toFloat()
                drawRect(Color.White, Offset(fx, fy), Size(4f, 4f))
            }
        }
        when (holiday) {
            1, 5 -> {
                val cols = listOf(Color.Red, Color.Yellow, Color.Cyan, Color.Magenta)
                for (i in 0..7) {
                    if (holiday == 5 && ((timeMs / 400L + i) % 3L) != 0L) continue
                    val px = ((i * 61L + (if (holiday == 1) timeMs / 35L else 0L)) % w.toInt()).toFloat()
                    val py = if (holiday == 1) ((i * 73L + timeMs / 22L) % hor.toInt()).toFloat() else (28f + (i % 3) * 24f)
                    drawRect(cols[i and 3], Offset(px, py), Size(5f, 5f))
                }
            }
            2 -> listOf(0.14f, 0.86f).forEachIndexed { idx, rx ->
                val hy = hor - 6f - ((timeMs / 60L + idx * 10L) % 14L).toFloat()
                drawCircle(Color(0xFFF45284), 5f, Offset(w * rx, hy))
            }
            3, 4 -> {
                val c1 = if (holiday == 3) Color(0xFF28C848) else Color(0xFFF4A8E8)
                val c2 = if (holiday == 3) c1 else Color(0xFF88E0F8)
                drawCircle(c1, 6f, Offset(w * 0.14f, hor + 10f))
                drawCircle(c2, 6f, Offset(w * 0.86f, hor + 10f))
            }
            6 -> {
                drawCircle(Color(0xFFF27C1E), 10f, Offset(w * 0.14f, hor + 8f))
                drawRect(Color(0xFF3A8A32), Offset(w * 0.14f - 2f, hor - 4f), Size(4f, 5f))
            }
            7 -> for (i in 0..5) {
                val lx = ((i * 77L + timeMs / 34L) % w.toInt()).toFloat()
                val ly = ((i * 59L + timeMs / 24L) % hor.toInt()).toFloat()
                drawRect(if (i % 2 == 1) Color(0xFFE67E22) else Color(0xFFC0392B), Offset(lx, ly), Size(5f, 3f))
            }
            8 -> {
                val tx = w * 0.14f
                tri(tx, hor - 38f, tx - 14f, hor + 4f, tx + 14f, hor + 4f, Color(0xFF227C38))
                drawRect(Color(0xFFFFE070), Offset(tx - 3f, hor - 42f), Size(6f, 6f))
            }
        }
    }
}
