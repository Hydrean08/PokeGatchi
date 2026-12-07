package com.tamapoke.mobile.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

@Composable
fun PixelSprite(bitmap: Bitmap?, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (bitmap == null) return@Canvas
        val img = bitmap.asImageBitmap()
        val side = minOf(size.width.toInt(), size.height.toInt())
        if (side <= 0) return@Canvas
        val x = (size.width.toInt() - side) / 2
        val y = (size.height.toInt() - side) / 2
        drawImage(
            image = img,
            dstOffset = IntOffset(x, y),
            dstSize = IntSize(side, side),
            filterQuality = FilterQuality.None,
        )
    }
}
