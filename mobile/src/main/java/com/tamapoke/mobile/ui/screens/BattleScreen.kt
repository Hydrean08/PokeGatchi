package com.tamapoke.mobile.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.BattleSnapshot
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.PokeTypeUi
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.multiplayer.LinkBattleUiState
import com.tamapoke.mobile.multiplayer.LinkMode
import com.tamapoke.mobile.multiplayer.LinkTradeUiState
import com.tamapoke.mobile.ui.components.HabitatSceneCanvas
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.components.StatMeter
import com.tamapoke.mobile.ui.components.TypePairRow
import com.tamapoke.mobile.ui.components.statusBarColor
import com.tamapoke.mobile.ui.theme.TamaColors
import java.util.Calendar

@Composable
private fun BattleArena(
    pet: PetSnapshot,
    battle: BattleSnapshot,
    playerSprite: Bitmap?,
    foeSprite: Bitmap?,
    onRefresh: () -> Unit,
) {
    val specTypeId = com.tamapoke.mobile.multiplayer.PokeTypeChart.bestSpecialType(
        battle.playerType1, battle.playerType2, battle.foeType1, battle.foeType2
    )
    val pType = PokeTypeUi.fromId(specTypeId) ?: PokeTypeUi.NORMAL
    val effTag = when {
        battle.specialEffX4 == 0 -> "0x"
        battle.specialEffX4 >= 16 -> "4x!"
        battle.specialEffX4 >= 8 -> "2x!"
        battle.specialEffX4 <= 2 -> "0.5x"
        else -> ""
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TamaColors.CreamBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (battle.foeRegistered && battle.gymIndex < 0 && battle.e4Region < 0) {
                            MiniPokeballIcon()
                        }
                        Text("${if (battle.foeShiny) "*" else ""}${battle.foeName}  Lv.${battle.foeLevel}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = TamaColors.InkDark)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (battle.e4Region >= 0) {
                            Text("E4 ${battle.e4Round + 1}/5", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF7D53B8)).padding(horizontal = 6.dp, vertical = 2.dp))
                        } else if (battle.gymIndex >= 0) {
                            Text("GYM", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TamaColors.CobaltBlue).padding(horizontal = 6.dp, vertical = 2.dp))
                        } else if (battle.isBoss) {
                            Text("BOSS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TamaColors.CrimsonBad).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        BattleStatusBadge(battle.foeStatus)
                        TypePairRow(battle.foeType1, battle.foeType2)
                    }
                }
                val fPct = if (battle.foeMaxHp > 0) battle.foeHp * 100 / battle.foeMaxHp else 0
                StatMeter("FOE HP", battle.foeHp, battle.foeMaxHp, statusBarColor(fPct))
            }
        }

        var sceneMs by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) { while (true) withFrameMillis { sceneMs = it } }
        val cal = remember { Calendar.getInstance() }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minuteOfDay = hour * 60 + cal.get(Calendar.MINUTE)
        val skyNight = if (pet.weatherKind > 0) (minuteOfDay < pet.sunriseMin || minuteOfDay >= pet.sunsetMin + 45)
                       else (hour < 6 || hour >= 20)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(2.dp, TamaColors.InkDark, RoundedCornerShape(20.dp)),
        ) {
            HabitatSceneCanvas(
                biome = battle.foeBiome,
                hour = hour,
                night = skyNight,
                timeMs = sceneMs,
                modifier = Modifier.fillMaxSize(),
                weatherKind = pet.weatherKind,
                sunriseMin = pet.sunriseMin,
                sunsetMin = pet.sunsetMin,
                holiday = pet.holiday,
                minuteOfDay = minuteOfDay,
            )
            val pOffX = (if (battle.playerAnimAtk) 18 else 0) - (if (battle.playerAnimHurt) 10 else 0)
            val fOffX = -(if (battle.foeAnimAtk) 18 else 0) + (if (battle.foeAnimHurt) 10 else 0)
            PixelSprite(playerSprite, Modifier.size(116.dp).align(Alignment.BottomStart).padding(start = 26.dp, bottom = 16.dp).offset(x = pOffX.dp))
            PixelSprite(foeSprite, Modifier.size(116.dp).align(Alignment.TopEnd).padding(top = 20.dp, end = 26.dp).offset(x = fOffX.dp))
        }

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${pet.name}  Lv.${battle.playerLevel}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TamaColors.InkDark)
                        BattleStatusBadge(battle.playerStatus)
                        if (battle.playerHeldItem > 0) {
                            Text(
                                TamaPokeEngine.HELD_NAMES.getOrElse(battle.playerHeldItem) { "" },
                                fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue,
                                modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(TamaColors.CreamBg).padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Charge", fontSize = 11.sp, color = TamaColors.InkMuted)
                        repeat(3) { i ->
                            Box(
                                Modifier.size(12.dp).clip(CircleShape)
                                    .background(if (i < battle.playerCharges) TamaColors.AmberWarn else TamaColors.TrackBeige)
                                    .border(1.5.dp, TamaColors.InkDark, CircleShape),
                            )
                        }
                    }
                }
                val pPct = if (battle.playerMaxHp > 0) battle.playerHp * 100 / battle.playerMaxHp else 0
                StatMeter("HP", battle.playerHp, battle.playerMaxHp, statusBarColor(pPct))
                val logColor = when {
                    battle.isVictory -> TamaColors.EmeraldOk
                    battle.isDefeat -> TamaColors.CrimsonBad
                    else -> TamaColors.InkDark
                }
                Text(battle.logLine, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = logColor)
            }
        }
        BattleControls(pet, battle, pType, effTag, onRefresh)
    }
}

@Composable
fun BattleStatusBadge(status: Int) {
    val tag = TamaPokeEngine.STATUS_TAGS.getOrElse(status) { "" }
    if (tag.isEmpty()) return
    val bg = when (status) {
        1 -> TamaColors.CrimsonBad
        2 -> TamaColors.AmberWarn
        3 -> Color(0xFF9A4EC4)
        4 -> Color(0xFF4CAEE3)
        else -> Color(0xFF6B5391)
    }
    val fg = if (status == 2) TamaColors.InkDark else Color.White
    Text(
        tag, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(bg).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

@Composable
private fun MiniPokeballIcon() {
    Canvas(Modifier.size(16.dp)) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color.White, r, c)
        drawArc(TamaColors.CrimsonBad, 180f, 180f, true, Offset.Zero, Size(size.width, size.height))
        drawLine(TamaColors.InkDark, Offset(0f, c.y), Offset(size.width, c.y), strokeWidth = 2.4f)
        drawCircle(TamaColors.InkDark, r, c, style = Stroke(2.2f))
        drawCircle(Color.White, r * 0.34f, c)
        drawCircle(TamaColors.InkDark, r * 0.34f, c, style = Stroke(2f))
    }
}

@Composable
private fun BattleControls(
    pet: PetSnapshot, battle: BattleSnapshot, pType: PokeTypeUi, effTag: String, onRefresh: () -> Unit
) {
    if (battle.isFinished) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (battle.canCatch) {
                if (battle.foeShiny) {
                    Button(
                        onClick = { TamaPokeEngine.catchBattleFoe(3); onRefresh() },
                        enabled = pet.shinyBalls > 0,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4527E)),
                    ) { Text("SHINY BALL x${pet.shinyBalls} (100% CATCH!)", fontWeight = FontWeight.ExtraBold, color = Color.White) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple(0, "Poké x${pet.pokeBalls}", battle.pokeCatchPct to TamaColors.CrimsonBad),
                        Triple(1, "Great x${pet.greatBalls}", battle.greatCatchPct to TamaColors.CobaltBlue),
                        Triple(2, "Ultra x${pet.ultraBalls}", battle.ultraCatchPct to TamaColors.AmberWarn),
                    ).forEach { (kind, lbl, pctColor) ->
                        val cnt = when (kind) { 0 -> pet.pokeBalls; 1 -> pet.greatBalls; else -> pet.ultraBalls }
                        val fg = if (kind == 2) TamaColors.InkDark else Color.White
                        Button(
                            onClick = { TamaPokeEngine.catchBattleFoe(kind); onRefresh() },
                            enabled = cnt > 0,
                            modifier = Modifier.weight(1f).height(46.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = pctColor.second),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = fg)
                                Text("${pctColor.first}%", fontSize = 10.sp, color = fg)
                            }
                        }
                    }
                }
            }
            val e4Next = battle.e4Region >= 0 && battle.isVictory && battle.e4Round < 4
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        when {
                            e4Next -> TamaPokeEngine.advanceEliteFour()
                            battle.e4Region >= 0 -> if (pet.energy >= 10) TamaPokeEngine.startEliteFour(battle.e4Region) else TamaPokeEngine.closeBattle()
                            pet.energy >= 10 -> if (battle.gymIndex >= 0) TamaPokeEngine.startGymBattle((battle.gymIndex + 1) % 24) else TamaPokeEngine.startBattle()
                            else -> TamaPokeEngine.closeBattle()
                        }
                        onRefresh()
                    },
                    modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (e4Next) Color(0xFF7D53B8) else TamaColors.EmeraldOk),
                ) {
                    val nextLbl = when {
                        e4Next -> "NEXT E4 (${battle.e4Round + 2}/5)"
                        battle.e4Region >= 0 -> "REMATCH E4"
                        battle.gymIndex >= 0 -> "NEXT GYM"
                        else -> "NEXT FIGHT"
                    }
                    Text(nextLbl, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = { TamaPokeEngine.closeBattle(); onRefresh() },
                    modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(14.dp),
                ) { Text("EXIT", fontWeight = FontWeight.Bold, color = TamaColors.InkDark) }
            }
        }
        return
    }
    val ready = battle.isInputReady
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { TamaPokeEngine.battleAction(TamaPokeEngine.ACTION_TACKLE); onRefresh() },
            enabled = ready, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(14.dp),
        ) { Text("TACKLE (+Chg)", fontWeight = FontWeight.Bold, color = TamaColors.InkDark) }
        Button(
            onClick = { TamaPokeEngine.battleAction(TamaPokeEngine.ACTION_SPECIAL); onRefresh() },
            enabled = ready && battle.playerCharges > 0, modifier = Modifier.weight(1f).height(54.dp),
            shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = pType.color),
        ) {
            val lbl = if (effTag.isNotEmpty()) "${pType.moveName} ($effTag)" else pType.moveName
            Text(lbl, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { TamaPokeEngine.battleAction(TamaPokeEngine.ACTION_GUARD); onRefresh() },
            enabled = ready, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TamaColors.AmberWarn),
        ) { Text("GUARD", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TamaColors.InkDark) }
        Button(
            onClick = { TamaPokeEngine.battleAction(TamaPokeEngine.ACTION_POTION); onRefresh() },
            enabled = ready && pet.potions > 0 && battle.playerHp < battle.playerMaxHp,
            modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
        ) { Text("POTION (${pet.potions})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        OutlinedButton(
            onClick = { TamaPokeEngine.closeBattle(); onRefresh() },
            modifier = Modifier.weight(0.8f).height(50.dp), shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 6.dp),
        ) { Text("RUN", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TamaColors.InkDark) }
    }
}

@Composable
fun BattleScreen(
    pet: PetSnapshot,
    battle: BattleSnapshot,
    linkState: LinkBattleUiState,
    tradeState: LinkTradeUiState,
    playerSprite: Bitmap?,
    foeSprite: Bitmap?,
    onOpenLink: (LinkMode) -> Unit,
    onOpenTrade: (LinkMode) -> Unit,
    onTradeSelectSlot: (Int) -> Unit,
    onTradeToggleAccept: () -> Unit,
    onTradeQuit: () -> Unit,
    onLinkAction: (Int) -> Unit,
    onLinkQuit: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onRefresh: () -> Unit,
) {
    when {
        tradeState.isActive -> LinkTradeArena(tradeState, onTradeSelectSlot, onTradeToggleAccept, onTradeQuit)
        linkState.isActive -> LinkBattleArena(linkState, pet, playerSprite, onLinkAction, onLinkQuit)
        battle.isOpen -> BattleArena(pet, battle, playerSprite, foeSprite, onRefresh)
        else -> BattleLobby(pet, playerSprite, onOpenLink, onOpenTrade, onOpenGuide, onRefresh)
    }
}

@Composable
private fun BattleLobby(
    pet: PetSnapshot,
    playerSprite: Bitmap?,
    onOpenLink: (LinkMode) -> Unit,
    onOpenTrade: (LinkMode) -> Unit,
    onOpenGuide: () -> Unit,
    onRefresh: () -> Unit,
) {
    val detail = remember(pet.speciesId) { TamaPokeEngine.readDexDetail(pet.speciesId) }
    val bossIn = 5 - (pet.battleStreak % 5)
    val canFight = !pet.isEgg && !pet.sleeping && pet.energy >= 10 && pet.ceremony == 0
    var showMart by remember { mutableStateOf(false) }

    if (showMart) {
        PokeMartSheet(pet = pet, onDismiss = { showMart = false }, onRefresh = onRefresh)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(TamaColors.CreamBg).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Battle Arena", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { showMart = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Mart • ₽${pet.money}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.CobaltBlue) }
                GuideInfoButton(onClick = onOpenGuide)
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PixelSprite(playerSprite, Modifier.size(84.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (pet.isEgg) "Egg" else "${pet.name} Lv.${pet.level}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
                        if (detail != null) { Spacer(Modifier.height(4.dp)); TypePairRow(detail.type1, detail.type2) }
                        Spacer(Modifier.height(6.dp))
                        Text("Wins: ${pet.battleWins}  •  Streak: ${pet.battleStreak}  •  Best: ${pet.battleBestStreak}", fontSize = 12.sp, color = TamaColors.InkMuted)
                        Text(if (bossIn == 1) "Next match: BOSS CHALLENGER!" else "Boss challenger in $bossIn wins", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.CrimsonBad)
                    }
                }
                val statCap = maxOf(60, pet.level.coerceIn(1, 100) * 3)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMeter("ATK", pet.atkStat, statCap, TamaColors.CrimsonBad, Modifier.weight(1f))
                    StatMeter("DEF", pet.defStat, statCap, TamaColors.CobaltBlue, Modifier.weight(1f))
                    StatMeter("SPD", pet.speStat, statCap, TamaColors.AmberWarn, Modifier.weight(1f))
                }
                Button(
                    onClick = { TamaPokeEngine.startBattle(); onRefresh() }, enabled = canFight,
                    modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                ) {
                    val lbl = when {
                        pet.isEgg -> "Hatch your egg first"
                        pet.sleeping -> "Wake your Pokémon first"
                        pet.energy < 10 -> "Need 10+ Energy to battle"
                        else -> "START WILD BATTLE"
                    }
                    Text(lbl, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    "Balls — Poké: ${pet.pokeBalls}/15  •  Great: ${pet.greatBalls}/10  •  Ultra: ${pet.ultraBalls}/5  •  Shiny: ${pet.shinyBalls}/3",
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.InkMuted,
                )
                Text(
                    "Held: ${TamaPokeEngine.HELD_NAMES.getOrElse(pet.heldItem) { "None" }}  •  Hyper Potions: ${pet.potions}/15",
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TamaColors.CobaltBlue,
                )
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            var gymRegion by remember { mutableIntStateOf(0) }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val badges = Integer.bitCount(pet.gymBadges and 0xFFFFFF)
                Text("League Gyms ($badges/24 Badges)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Kanto", "Johto", "Hoenn").forEachIndexed { rIdx, rName ->
                        FilterChip(selected = gymRegion == rIdx, onClick = { gymRegion = rIdx }, label = { Text(rName, fontSize = 12.sp) })
                    }
                }
                TamaPokeEngine.KANTO_GYMS.subList(gymRegion * 8, gymRegion * 8 + 8).forEach { gym ->
                    val won = (pet.gymBadges and (1 shl gym.index)) != 0
                    val aceBmp = remember(gym.speciesId) { TamaPokeEngine.renderDexBitmap(gym.speciesId, false, false, 64) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PixelSprite(aceBmp, Modifier.size(38.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${gym.leader} • ${gym.badge} Badge", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TamaColors.InkDark)
                            Text("Ace Lv.${gym.level}${if (won) "  •  EARNED" else ""}", fontSize = 11.sp, color = if (won) TamaColors.EmeraldOk else TamaColors.InkMuted)
                        }
                        Button(
                            onClick = { TamaPokeEngine.startGymBattle(gym.index); onRefresh() },
                            enabled = canFight,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (won) TamaColors.TrackBeige else TamaColors.CobaltBlue),
                        ) { Text(if (won) "Rematch" else "Challenge", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (won) TamaColors.InkDark else Color.White) }
                    }
                }
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val clearedRegions = Integer.bitCount(pet.e4Cleared and 0x7)
                Text("Elite Four & Champion ($clearedRegions/3)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF7D53B8))
                Text("5-round endurance gauntlet with HP/status carry-over. Beat a Champion for +₽2000, +1 Shiny Ball, +1 Rare Candy & the Champion Ribbon.", fontSize = 12.sp, color = TamaColors.InkMuted)
                listOf("Kanto", "Johto", "Hoenn").forEachIndexed { rIdx, rName ->
                    val regionBadges = (pet.gymBadges shr (rIdx * 8)) and 0xFF
                    val unlocked = regionBadges == 0xFF
                    val cleared = (pet.e4Cleared and (1 shl rIdx)) != 0
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("$rName League${if (cleared) "  •  CHAMPION" else ""}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (cleared) TamaColors.EmeraldOk else TamaColors.InkDark)
                            Text(
                                if (unlocked) TamaPokeEngine.E4_TRAINERS[rIdx].joinToString(" → ") else "Requires all 8 $rName Gym Badges (${Integer.bitCount(regionBadges)}/8)",
                                fontSize = 11.sp, color = TamaColors.InkMuted,
                            )
                        }
                        Button(
                            onClick = { TamaPokeEngine.startEliteFour(rIdx); onRefresh() },
                            enabled = canFight && unlocked,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (cleared) TamaColors.TrackBeige else Color(0xFF7D53B8)),
                        ) { Text(if (cleared) "Rematch" else "Enter", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (cleared) TamaColors.InkDark else Color.White) }
                    }
                }
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2-Player Link Battles", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                Text("Battle another phone nearby over the same Wi-Fi network or paired Bluetooth.", fontSize = 13.sp, color = TamaColors.InkMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onOpenLink(LinkMode.LAN) },
                        enabled = !pet.isEgg,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                    ) { Text("LAN Wi-Fi", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onOpenLink(LinkMode.BLUETOOTH) },
                        enabled = !pet.isEgg,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.AmberWarn),
                    ) { Text("Bluetooth", fontWeight = FontWeight.Bold, color = TamaColors.InkDark) }
                }
            }
        }
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val canTrade = (!pet.isEgg) || pet.boxCount > 0
                Text("2-Player Link Trade", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TamaColors.InkDark)
                Text("Trade your Active Pokémon or any Pokémon in your Box with a nearby friend.", fontSize = 13.sp, color = TamaColors.InkMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onOpenTrade(LinkMode.LAN) },
                        enabled = canTrade,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Trade Wi-Fi", fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue) }
                    OutlinedButton(
                        onClick = { onOpenTrade(LinkMode.BLUETOOTH) },
                        enabled = canTrade,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Trade BT", fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue) }
                }
            }
        }
    }
}
