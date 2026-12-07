package com.tamapoke.mobile.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.components.StatMeter
import com.tamapoke.mobile.ui.components.TypePairRow
import com.tamapoke.mobile.ui.components.statusBarColor
import com.tamapoke.mobile.ui.theme.TamaColors
import java.util.Calendar

@Composable
fun HomeScreen(pet: PetSnapshot, activeSprite: Bitmap?, onRefresh: () -> Unit) {
    var showFeed by remember { mutableStateOf(false) }
    var showPlay by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showRelease by remember { mutableStateOf(false) }
    var showEvolve by remember { mutableStateOf(false) }
    var showFarewell by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TamaColors.CreamBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeHeader(pet = pet, onRenameClick = { if (!pet.isEgg) showRename = true })
        HabitatStage(pet = pet, sprite = activeSprite) {
            if (pet.isEgg) TamaPokeEngine.eggTap() else TamaPokeEngine.caress()
            onRefresh()
        }
        if (pet.showMedalBanner && pet.newMedalName.isNotEmpty()) {
            BannerCard("New Medal: ${pet.newMedalName}", TamaColors.AmberWarn, TamaColors.InkDark) {}
        }
        if (pet.canEvolve) {
            BannerCard("Ready to Evolve! Tap to witness", TamaColors.CrimsonBad, Color.White) { showEvolve = true }
        }
        if (pet.canFarewell) {
            BannerCard("${pet.name} is ready to say goodbye", TamaColors.AmberWarn, TamaColors.InkDark) { showFarewell = true }
        }
        if (pet.canRunaway) {
            BannerCard("${pet.name} feels neglected! Tap to check", TamaColors.CrimsonBad, Color.White) {
                TamaPokeEngine.runaway(); onRefresh()
            }
        }
        NeedsCard(pet)
        CareDock(
            pet = pet,
            onFeed = { showFeed = true },
            onPlay = { showPlay = true },
            onSleep = { TamaPokeEngine.toggleSleep(); onRefresh() },
            onClean = { TamaPokeEngine.clean(); onRefresh() },
        )
        if (!pet.isEgg) CompanionDetailsCard(pet = pet, onRelease = { showRelease = true })
    }
    HomeDialogs(
        pet = pet, showFeed = showFeed, showPlay = showPlay, showRename = showRename,
        showRelease = showRelease, showEvolve = showEvolve, showFarewell = showFarewell,
        onCloseFeed = { showFeed = false }, onClosePlay = { showPlay = false },
        onCloseRename = { showRename = false }, onCloseRelease = { showRelease = false },
        onCloseEvolve = { showEvolve = false }, onCloseFarewell = { showFarewell = false },
        onRefresh = onRefresh,
    )
}

@Composable
private fun HomeDialogs(
    pet: PetSnapshot,
    showFeed: Boolean, showPlay: Boolean, showRename: Boolean,
    showRelease: Boolean, showEvolve: Boolean, showFarewell: Boolean,
    onCloseFeed: () -> Unit, onClosePlay: () -> Unit, onCloseRename: () -> Unit,
    onCloseRelease: () -> Unit, onCloseEvolve: () -> Unit, onCloseFarewell: () -> Unit,
    onRefresh: () -> Unit,
) {
    if (showFeed) FeedBottomSheet(pet, onDismiss = onCloseFeed, onRefresh = onRefresh)
    if (showPlay) PlayBottomSheet(pet, onDismiss = onClosePlay, onRefresh = onRefresh)
    if (showRename) RenameDialog(pet.name, onConfirm = { TamaPokeEngine.rename(it); onCloseRename(); onRefresh() }, onDismiss = onCloseRename)
    if (showRelease) {
        AlertDialog(
            onDismissRequest = onCloseRelease,
            title = { Text("Release ${pet.name}?") },
            text = { Text("You will say goodbye and start a new egg.") },
            confirmButton = { TextButton(onClick = { TamaPokeEngine.releasePet(); onCloseRelease(); onRefresh() }) { Text("Release") } },
            dismissButton = { TextButton(onClick = onCloseRelease) { Text("Cancel") } },
        )
    }
    if (showEvolve) {
        AlertDialog(
            onDismissRequest = onCloseEvolve,
            title = { Text("Evolve ${pet.name}?") },
            confirmButton = { TextButton(onClick = { TamaPokeEngine.evolve(); onCloseEvolve(); onRefresh() }) { Text("Evolve!") } },
            dismissButton = { TextButton(onClick = { TamaPokeEngine.declineEvolve(); onCloseEvolve(); onRefresh() }) { Text("Keep form") } },
        )
    }
    if (showFarewell) {
        AlertDialog(
            onDismissRequest = onCloseFarewell,
            title = { Text("Say goodbye to ${pet.name}?") },
            text = { Text("A warm farewell blesses your next egg with higher rare & shiny odds.") },
            confirmButton = { TextButton(onClick = { TamaPokeEngine.farewell(); onCloseFarewell(); onRefresh() }) { Text("Say goodbye") } },
            dismissButton = { TextButton(onClick = { TamaPokeEngine.declineFarewell(); onCloseFarewell(); onRefresh() }) { Text("Stay together") } },
        )
    }
}

@Composable
private fun HomeHeader(pet: PetSnapshot, onRenameClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.clickable(onClick = onRenameClick)) {
            val title = if (pet.isEgg) "Mystery Egg" else "${if (pet.shiny) "*" else ""}${pet.name}  Lv.${pet.level}"
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            val sub = if (pet.isEgg) "Cracks: ${pet.eggCracks}/3  •  Tap egg or walk"
            else "${60 - (pet.ageMinutes % 60)}m to Lv.${pet.level + 1}  •  Tap name to rename"
            Text(sub, fontSize = 12.sp, color = TamaColors.InkMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BadgePill(Icons.Default.LocalFireDepartment, TamaColors.CrimsonBad, "${pet.streak}")
            BadgePill(Icons.Default.Favorite, TamaColors.BerryPink, "${pet.bond}")
        }
    }
}

@Composable
private fun BadgePill(icon: ImageVector, tint: Color, value: String) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(TamaColors.CardWhite).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(" $value", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TamaColors.InkDark)
    }
}

@Composable
private fun HabitatStage(pet: PetSnapshot, sprite: Bitmap?, onTap: () -> Unit) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val night = pet.sleeping || hour < 6 || hour >= 20
    val skyColors = when {
        night -> listOf(Color(0xFF141830), Color(0xFF283052))
        hour in 6..7 -> listOf(Color(0xFFE88D67), Color(0xFFF6D28B))
        hour in 18..19 -> listOf(Color(0xFF6B4C8C), Color(0xFFE6865A))
        else -> listOf(Color(0xFF6AB8E8), Color(0xFFBDE4F8))
    }
    val groundColor = when (pet.biome) {
        1 -> Color(0xFFE2C98A); 2 -> Color(0xFF3E7D44); 3 -> Color(0xFF5A423C)
        4 -> Color(0xFF7B7062); 5 -> Color(0xFFD6E6EE); else -> Color(0xFF5FB45A)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(2.dp, TamaColors.InkDark, RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(skyColors))
            .clickable(onClick = onTap),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(62.dp).align(Alignment.BottomCenter)
                .background(if (night) groundColor.copy(alpha = 0.65f) else groundColor),
        )
        PixelSprite(sprite, Modifier.size(144.dp).align(Alignment.BottomCenter).padding(bottom = 18.dp))
        if (pet.showHeart) {
            Icon(Icons.Default.Favorite, null, tint = TamaColors.BerryPink, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(28.dp))
        }
        Text(
            pet.statusText, color = if (night) Color.White else TamaColors.InkDark,
            fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
        )
        if (pet.poops > 0) {
            Text(
                "Clean: ${pet.poops}", color = TamaColors.CrimsonBad, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).clip(RoundedCornerShape(8.dp))
                    .background(TamaColors.CardWhite).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun BannerCard(text: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = bg)) {
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun NeedsCard(pet: PetSnapshot) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMeter("Food", pet.fullness, 100, statusBarColor(pet.fullness), Modifier.weight(1f))
                StatMeter("Joy", pet.joy, 100, statusBarColor(pet.joy), Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMeter("Energy", pet.energy, 100, statusBarColor(pet.energy), Modifier.weight(1f))
                StatMeter("Hygiene", pet.hygiene, 100, statusBarColor(pet.hygiene), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CareDock(pet: PetSnapshot, onFeed: () -> Unit, onPlay: () -> Unit, onSleep: () -> Unit, onClean: () -> Unit) {
    val awake = !pet.isEgg && !pet.sleeping
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DockButton("Feed", Icons.Default.Restaurant, TamaColors.CrimsonBad, awake, Modifier.weight(1f), onFeed)
        DockButton("Play", Icons.Default.SportsEsports, TamaColors.CobaltBlue, awake, Modifier.weight(1f), onPlay)
        DockButton(if (pet.sleeping) "Wake" else "Sleep", if (pet.sleeping) Icons.Default.WbSunny else Icons.Default.Bedtime, TamaColors.AmberWarn, !pet.isEgg, Modifier.weight(1f), onSleep)
        DockButton("Clean", Icons.Default.CleaningServices, TamaColors.EmeraldOk, !pet.isEgg, Modifier.weight(1f), onClean)
    }
}

@Composable
private fun DockButton(label: String, icon: ImageVector, color: Color, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.height(64.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = color)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanionDetailsCard(pet: PetSnapshot, onRelease: () -> Unit) {
    val detail = remember(pet.speciesId) { TamaPokeEngine.readDexDetail(pet.speciesId) }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Partner Profile", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TamaColors.InkDark)
                if (detail != null) TypePairRow(detail.type1, detail.type2)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMeter("ATK", pet.atkStat, 260, TamaColors.CrimsonBad, Modifier.weight(1f))
                StatMeter("DEF", pet.defStat, 260, TamaColors.CobaltBlue, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMeter("SPD", pet.speStat, 260, TamaColors.AmberWarn, Modifier.weight(1f))
                StatMeter("WGT", pet.weight, 100, Color(0xFFB39860), Modifier.weight(1f))
            }
            Text("Age: ${pet.ageMinutes / 1440}d  •  Slip-ups: ${pet.careMistakes}  •  Steps today: ${pet.stepsToday}", fontSize = 12.sp, color = TamaColors.InkMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TamaPokeEngine.MEDAL_LABELS.forEachIndexed { idx, label ->
                    val got = (pet.medalsMask and (1 shl idx)) != 0
                    Text(
                        label, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = if (got) Color.White else TamaColors.InkMuted,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (got) TamaColors.EmeraldOk else TamaColors.TrackBeige)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            OutlinedButton(onClick = onRelease, modifier = Modifier.fillMaxWidth()) {
                Text("Release Partner", color = TamaColors.CrimsonBad)
            }
        }
    }
}
