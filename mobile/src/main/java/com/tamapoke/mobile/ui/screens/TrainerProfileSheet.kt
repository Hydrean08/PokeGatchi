package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.theme.TamaColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrainerProfileSheet(
    pet: PetSnapshot,
    onDismiss: () -> Unit,
) {
    val unlockedCount = Integer.bitCount(pet.trainerMedals and 0x3FFFFFFF)
    val badgeCount = Integer.bitCount(pet.gymBadges and 0xFFFFFF)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Trainer Profile", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                Text("$unlockedCount/30 Medals", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TamaColors.EmeraldOk)
            }
            Text(
                "Wins: ${pet.battleWins} • Caught: ${pet.catchCount} • Badges: $badgeCount/24 • Farewells: ${pet.farewellCount}",
                fontSize = 12.sp, color = TamaColors.InkMuted,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TamaPokeEngine.KANTO_GYMS.forEach { gym ->
                    val earned = (pet.gymBadges and (1 shl gym.index)) != 0
                    Text(
                        gym.badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (earned) Color.White else TamaColors.InkMuted,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (earned) TamaColors.CobaltBlue else TamaColors.TrackBeige)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            HorizontalDivider(color = TamaColors.TrackBeige)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
                items(TamaPokeEngine.TRAINER_ACHIEVEMENTS, key = { it.bit }) { ach ->
                    val got = (pet.trainerMedals and (1 shl ach.bit)) != 0
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (got) TamaColors.EmeraldOk else TamaColors.TrackBeige),
                        colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ach.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                                Text(ach.desc, fontSize = 11.sp, color = TamaColors.InkMuted)
                            }
                            Text(if (got) "UNLOCKED" else "LOCKED", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (got) TamaColors.EmeraldOk else TamaColors.InkMuted)
                        }
                    }
                }
            }
        }
    }
}
