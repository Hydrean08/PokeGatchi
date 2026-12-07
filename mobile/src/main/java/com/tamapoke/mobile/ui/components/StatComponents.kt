package com.tamapoke.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PokeTypeUi
import com.tamapoke.mobile.ui.theme.TamaColors

@Composable
fun TypeBadge(typeId: Int, modifier: Modifier = Modifier) {
    val info = PokeTypeUi.fromId(typeId) ?: return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(info.color)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = info.label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun TypePairRow(type1: Int, type2: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TypeBadge(type1)
        if (type2 in 0..14 && type2 != type1) TypeBadge(type2)
    }
}

@Composable
fun StatMeter(
    label: String,
    value: Int,
    maxValue: Int = 100,
    barColor: Color = TamaColors.EmeraldOk,
    modifier: Modifier = Modifier,
) {
    val frac = (value.toFloat() / maxOf(1, maxValue).toFloat()).coerceIn(0f, 1f)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.InkDark)
            Text("$value", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkMuted)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(TamaColors.TrackBeige)
                .border(1.dp, TamaColors.InkDark.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .background(barColor),
            )
        }
    }
}

fun statusBarColor(value: Int): Color = when {
    value > 50 -> TamaColors.EmeraldOk
    value > 25 -> TamaColors.AmberWarn
    else -> TamaColors.CrimsonBad
}
