package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PokeTypeUi
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.components.TypePairRow
import com.tamapoke.mobile.ui.theme.TamaColors

private data class StarterChoice(val dex: Int, val type1: Int, val type2: Int, val accent: Color, val tagline: String)

private val STARTERS = listOf(
    StarterChoice(1, PokeTypeUi.GRASS.ordinal, PokeTypeUi.POISON.ordinal, TamaColors.EmeraldOk, "Balanced Grass/Poison partner"),
    StarterChoice(4, PokeTypeUi.FIRE.ordinal, 15, TamaColors.CrimsonBad, "Fast Fire attacker"),
    StarterChoice(7, PokeTypeUi.WATER.ordinal, 15, TamaColors.CobaltBlue, "Sturdy Water defender"),
)

@Composable
fun StarterScreen(onPicked: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TamaColors.CreamBg)
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Choose Your Starter",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TamaColors.InkDark,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pick your first egg partner — all 151 Gen-1 Pokémon await!",
            fontSize = 14.sp,
            color = TamaColors.InkMuted,
        )
        Spacer(Modifier.height(22.dp))

        STARTERS.forEach { st ->
            val name = remember(st.dex) { TamaPokeEngine.speciesName(st.dex) }
            val bmp = remember(st.dex) { TamaPokeEngine.renderDexBitmap(st.dex, shiny = false, silhouette = false, size = 96) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .border(2.dp, st.accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .clickable { onPicked(st.dex) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PixelSprite(bmp, Modifier.size(72.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                        Spacer(Modifier.height(4.dp))
                        TypePairRow(st.type1, st.type2)
                        Spacer(Modifier.height(6.dp))
                        Text(st.tagline, fontSize = 13.sp, color = TamaColors.InkMuted)
                    }
                }
            }
        }
    }
}
