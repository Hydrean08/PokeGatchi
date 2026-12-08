package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.theme.TamaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedBottomSheet(pet: PetSnapshot, onDismiss: () -> Unit, onRefresh: () -> Unit) {
    var vitMsg by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Feed ${pet.name}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
            val favMsg = if (pet.favBerry in 0..2) {
                "Favorite: ${listOf("Red", "Blue", "Green")[pet.favBerry]} Berry (+35 Food, +10 Joy, +2 Bond)"
            } else {
                "Try all 3 berries to discover your Pokémon's favorite!"
            }
            Text(favMsg, fontSize = 13.sp, color = if (pet.favBerry in 0..2) TamaColors.EmeraldOk else TamaColors.InkMuted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BerryBtn("Red", TamaColors.CrimsonBad, Modifier.weight(1f)) { TamaPokeEngine.feedBerry(0); onRefresh(); onDismiss() }
                BerryBtn("Blue", TamaColors.CobaltBlue, Modifier.weight(1f)) { TamaPokeEngine.feedBerry(1); onRefresh(); onDismiss() }
                BerryBtn("Green", TamaColors.EmeraldOk, Modifier.weight(1f)) { TamaPokeEngine.feedBerry(2); onRefresh(); onDismiss() }
            }
            Button(
                onClick = { TamaPokeEngine.feedCandy(); onRefresh(); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = TamaColors.AmberWarn),
            ) { Text("Candy (+10 Food, +12 Joy, +12 Weight)", color = TamaColors.InkDark, fontWeight = FontWeight.Bold) }
            Text("Vitamins & Boosts (Gym / Boss / Step rewards)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkMuted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VitBtn("Protein x${pet.protein}", "+10 ATK EV", TamaColors.CrimsonBad, pet.protein > 0 && pet.trAtk < 100, Modifier.weight(1f)) {
                    if (TamaPokeEngine.useVitamin(0)) { onRefresh(); onDismiss() } else vitMsg = "ATK EVs already MAX!"
                }
                VitBtn("Iron x${pet.iron}", "+10 DEF EV", TamaColors.CobaltBlue, pet.iron > 0 && pet.trDef < 100, Modifier.weight(1f)) {
                    if (TamaPokeEngine.useVitamin(1)) { onRefresh(); onDismiss() } else vitMsg = "DEF EVs already MAX!"
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VitBtn("Carbos x${pet.carbos}", "+10 SPD EV", TamaColors.AmberWarn, pet.carbos > 0 && pet.trSpe < 100, Modifier.weight(1f), TamaColors.InkDark) {
                    if (TamaPokeEngine.useVitamin(2)) { onRefresh(); onDismiss() } else vitMsg = "SPD EVs already MAX!"
                }
                VitBtn("Rare Candy x${pet.rareCandy}", "+1 Level", Color(0xFF7D53B8), pet.rareCandy > 0 && pet.level < 999, Modifier.weight(1f)) {
                    if (TamaPokeEngine.useVitamin(3)) { onRefresh(); onDismiss() } else vitMsg = "Already Lv.999!"
                }
            }
            if (vitMsg.isNotEmpty()) Text(vitMsg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.CrimsonBad)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun VitBtn(
    title: String, sub: String, color: Color, enabled: Boolean, modifier: Modifier, fg: Color = Color.White, onClick: () -> Unit
) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(52.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color), shape = RoundedCornerShape(12.dp),
    ) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (enabled) fg else TamaColors.InkMuted)
            Text(sub, fontSize = 10.sp, color = if (enabled) fg else TamaColors.InkMuted)
        }
    }
}

@Composable
private fun BerryBtn(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = color), shape = RoundedCornerShape(12.dp)) {
        Text(label, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayBottomSheet(pet: PetSnapshot, onDismiss: () -> Unit, onRefresh: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) } // 0=menu, 1=ball, 2=sack, 3=memory
    when (mode) {
        1 -> BallJuggleDialog(
            pet = pet,
            onResult = { score -> TamaPokeEngine.playBallResult(score); onRefresh() },
            onDismiss = onDismiss,
        )
        2 -> PunchingBagDialog(
            pet = pet,
            onFinish = { hits -> val g = TamaPokeEngine.trainStrength(hits); onRefresh(); g },
            onDismiss = onDismiss,
        )
        3 -> MemoryGameDialog(
            pet = pet,
            onResult = { matched, cleared -> TamaPokeEngine.memoryGameResult(matched, cleared); onRefresh() },
            onDismiss = onDismiss,
        )
        else -> ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Play & Train", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                Button(
                    onClick = { TamaPokeEngine.playQuick(); onRefresh(); onDismiss() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                ) { Text("Quick Play (+25 Joy)", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { mode = 1 },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                ) { Text("Ball Juggle (Trains SPD • Best: ${pet.gameHi})", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { mode = 3 },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7D53B8)),
                ) { Text("Memory Match (Trains DEF • Best: ${pet.memHi})", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { mode = 2 },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CrimsonBad),
                ) { Text("Punching Bag (Trains ATK • Best: ${pet.strHi})", fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun RenameDialog(currentName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Pokémon") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 11) text = it },
                singleLine = true,
                label = { Text("Nickname (blank = default)") },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
