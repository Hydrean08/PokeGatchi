package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.HabitatStage
import com.tamapoke.mobile.ui.components.StatMeter
import com.tamapoke.mobile.ui.components.TypePairRow
import com.tamapoke.mobile.ui.components.statusBarColor
import com.tamapoke.mobile.ui.theme.TamaColors

@Composable
fun HomeScreen(pet: PetSnapshot, onOpenGuide: () -> Unit = {}, onRefresh: () -> Unit) {
    var showFeed by remember { mutableStateOf(false) }
    var showPlay by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showRelease by remember { mutableStateOf(false) }
    var showEvolve by remember { mutableStateOf(false) }
    var showFarewell by remember { mutableStateOf(false) }
    var showBox by remember { mutableStateOf(false) }
    var showTrainer by remember { mutableStateOf(false) }
    var showMart by remember { mutableStateOf(false) }
    var bathStartMs by remember { mutableLongStateOf(0L) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TamaColors.CreamBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeHeader(pet = pet, onRenameClick = { if (!pet.isEgg) showRename = true }, onOpenGuide = onOpenGuide)
        HabitatStage(
            pet = pet,
            bathStartMs = bathStartMs,
            onSweepPoop = { TamaPokeEngine.sweepPoop(); onRefresh() },
        ) {
            if (pet.isEgg) TamaPokeEngine.eggTap() else TamaPokeEngine.caress()
            onRefresh()
        }
        if (pet.showMedalBanner && pet.newMedalName.isNotEmpty()) {
            BannerCard("New Medal: ${pet.newMedalName}", TamaColors.AmberWarn, TamaColors.InkDark) {}
        }
        if (pet.showMilestoneBanner) {
            BannerCard("Great! ${pet.streak}-day Care Streak!", TamaColors.EmeraldOk, Color.White) {}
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
            onClean = { bathStartMs = System.currentTimeMillis(); TamaPokeEngine.clean(); onRefresh() },
        )
        MartBannerBar(pet = pet, onOpenMart = { showMart = true })
        if (pet.isEgg && !pet.awaitingStarter) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Egg Hatch Region", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TamaColors.InkDark)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Kanto", "Johto", "Hoenn", "All").forEachIndexed { idx, lbl ->
                            FilterChip(
                                selected = pet.eggRegion == idx,
                                onClick = { TamaPokeEngine.setEggRegion(idx); onRefresh() },
                                label = { Text(lbl, fontSize = 11.sp) },
                            )
                        }
                    }
                }
            }
        }
        if (!pet.isEgg) CompanionDetailsCard(
            pet = pet,
            onOpenBox = { showBox = true },
            onOpenTrainer = { showTrainer = true },
            onRelease = { showRelease = true },
        )
    }
    if (showBox) BoxSheet(pet = pet, onDismiss = { showBox = false }, onRefresh = onRefresh)
    if (showTrainer) TrainerProfileSheet(pet = pet, onDismiss = { showTrainer = false })
    if (showMart) PokeMartSheet(pet = pet, onDismiss = { showMart = false }, onRefresh = onRefresh)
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
private fun HomeHeader(pet: PetSnapshot, onRenameClick: () -> Unit, onOpenGuide: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).clickable(onClick = onRenameClick)) {
            val title = if (pet.isEgg) "Mystery Egg" else "${if (pet.shiny) "*" else ""}${pet.name}  Lv.${pet.level}"
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            val sub = if (pet.isEgg) "Cracks: ${pet.eggCracks}/3  •  Tap egg or walk"
            else "${60 - (pet.ageMinutes % 60)}m to Lv.${pet.level + 1}  •  Tap name to rename"
            Text(sub, fontSize = 12.sp, color = TamaColors.InkMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            BadgePill(Icons.Default.LocalFireDepartment, TamaColors.CrimsonBad, "${pet.streak}")
            BadgePill(Icons.Default.Favorite, TamaColors.BerryPink, "${pet.bond}")
            GuideInfoButton(onClick = onOpenGuide, compact = true)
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
private fun CompanionDetailsCard(pet: PetSnapshot, onOpenBox: () -> Unit, onOpenTrainer: () -> Unit, onRelease: () -> Unit) {
    val detail = remember(pet.speciesId) { TamaPokeEngine.readDexDetail(pet.speciesId) }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Partner Profile", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TamaColors.InkDark)
                if (detail != null) TypePairRow(detail.type1, detail.type2)
            }
            val lvClamped = pet.level.coerceIn(1, 100)
            val statCap = maxOf(60, lvClamped * 3)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMeter("ATK", pet.atkStat, statCap, TamaColors.CrimsonBad, Modifier.weight(1f))
                StatMeter("DEF", pet.defStat, statCap, TamaColors.CobaltBlue, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMeter("SPD", pet.speStat, statCap, TamaColors.AmberWarn, Modifier.weight(1f))
                StatMeter("WGT", pet.weight, 100, Color(0xFFB39860), Modifier.weight(1f))
            }
            val intoLvl = pet.ageMinutes % 60
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Next Lv.${pet.level + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                Text("${60 - intoLvl}m left", fontSize = 12.sp, color = TamaColors.InkMuted)
            }
            LinearProgressIndicator(
                progress = { intoLvl / 60f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = TamaColors.EmeraldOk,
                trackColor = TamaColors.TrackBeige,
            )
            val evoText = when {
                detail == null || detail.evolvesTo == 0 -> "Evolution: Final Form"
                pet.level >= detail.evolveLevel + pet.careMistakes ->
                    if (minOf(pet.fullness, minOf(pet.joy, minOf(pet.energy, pet.hygiene))) >= 40) "Evolution: Ready!"
                    else "Evolution: Raise all stats to 40+"
                else -> "Evolves to ${detail.evolvesToName} in ${(detail.evolveLevel + pet.careMistakes) - pet.level} lv"
            }
            Text(evoText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.CobaltBlue)
            val berryTxt = if (pet.favBerry in 0..2) listOf("Red", "Blue", "Green")[pet.favBerry] else "Unknown"
            Text(
                "Age: ${pet.ageMinutes / 1440}d • Best Streak: ${pet.bestStreak}d • Slip-ups: ${pet.careMistakes}",
                fontSize = 12.sp, color = TamaColors.InkMuted,
            )
            Text(
                "Wins: ${pet.battleWins} (Best ${pet.battleBestStreak}) • Fav Berry: $berryTxt • Steps: ${pet.stepsToday}",
                fontSize = 12.sp, color = TamaColors.InkMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Step Goals:", fontSize = 11.sp, color = TamaColors.InkMuted)
                listOf("500" to 1, "2K" to 2, "5K" to 4).forEach { (lbl, bit) ->
                    val hit = (pet.stepGoalMask and bit) != 0
                    Text(
                        lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = if (hit) Color.White else TamaColors.InkMuted,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (hit) TamaColors.EmeraldOk else TamaColors.TrackBeige)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            fun fmtEv(label: String, tr: Int): String {
                val live = ((tr.coerceIn(0, 100) * 63 / 100) * lvClamped) / 100
                val tag = if (tr >= 100) "MAX" else "$tr/100"
                return "$label $tag (+$live)"
            }
            Text(
                "Training EVs: ${fmtEv("ATK", pet.trAtk)} • ${fmtEv("DEF", pet.trDef)} • ${fmtEv("SPD", pet.trSpe)}",
                fontSize = 12.sp, color = TamaColors.InkMuted,
            )
            val heldLbl = TamaPokeEngine.HELD_NAMES.getOrElse(pet.heldItem) { "None" }
            Text("Held Gear: $heldLbl  •  Potions: ${pet.potions}/15", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.CobaltBlue)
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
                if ((pet.medalsMask and (1 shl 8)) != 0) {
                    Text(
                        "Champion", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                        color = TamaColors.InkDark,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(TamaColors.AmberWarn)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            val trCnt = Integer.bitCount(pet.trainerMedals and 0x3FFFFFFF)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenBox, modifier = Modifier.weight(1f)) {
                    Text("Box (${pet.boxCount}/36)", color = TamaColors.CobaltBlue)
                }
                OutlinedButton(onClick = onOpenTrainer, modifier = Modifier.weight(1f)) {
                    Text("Trainer ($trCnt/30)", color = TamaColors.EmeraldOk)
                }
                OutlinedButton(onClick = onRelease, modifier = Modifier.weight(1f)) {
                    Text("Release", color = TamaColors.CrimsonBad)
                }
            }
        }
    }
}

@Composable
private fun MartBannerBar(pet: PetSnapshot, onOpenMart: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenMart),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            val held = TamaPokeEngine.HELD_NAMES.getOrElse(pet.heldItem) { "None" }
            Column(Modifier.weight(1f)) {
                Text("Poké Mart & Gear", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TamaColors.InkDark)
                Text("Held: $held • Balls, Potions, Stones & Gear", fontSize = 11.sp, color = TamaColors.InkMuted)
            }
            Text(
                "₽ ${pet.money}",
                fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark,
                modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(TamaColors.AmberWarn).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
