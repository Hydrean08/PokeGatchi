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
) {
    val skyTop: Color
    val skyBot: Color
    when {
        night -> { skyTop = Color(0xFF0C1224); skyBot = Color(0xFF1E2646) }
        hour < 8 -> { skyTop = Color(0xFFD16A86); skyBot = Color(0xFFF3B87C) }
        hour < 18 -> { skyTop = Color(0xFF8FC8EA); skyBot = Color(0xFFDCEEE6) }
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
        } else if (hour < 18) {
            val sunCol = if (hour < 8) Color(0xFFFFD98A) else Color(0xFFFFE79F)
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
    }
}
