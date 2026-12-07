package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.theme.TamaColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedBottomSheet(pet: PetSnapshot, onDismiss: () -> Unit, onRefresh: () -> Unit) {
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
            ) {
                Text("Candy (+10 Food, +12 Joy, +12 Weight)", color = TamaColors.InkDark, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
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
    var mode by remember { mutableIntStateOf(0) } // 0=menu, 1=ball, 2=sack
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (mode) {
                0 -> {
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
                    ) { Text("Ball Tap (Trains SPD • Best: ${pet.gameHi})", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { mode = 2 },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CrimsonBad),
                    ) { Text("Punching Bag (Trains ATK • Best: ${pet.strHi})", fontWeight = FontWeight.Bold) }
                }
                1 -> BallTapMinigame { score ->
                    TamaPokeEngine.playBallResult(score); onRefresh(); onDismiss()
                }
                2 -> StrengthBagMinigame { hits ->
                    TamaPokeEngine.trainStrength(hits); onRefresh(); onDismiss()
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BallTapMinigame(onFinish: (Int) -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.5f) }
    var roundId by remember { mutableIntStateOf(0) }

    LaunchedEffect(roundId, misses) {
        if (misses >= 3) {
            onFinish(score)
            return@LaunchedEffect
        }
        val waitMs = maxOf(550L, 1250L - score * 22L)
        delay(waitMs)
        misses++
        ballX = 0.15f + Random.nextFloat() * 0.7f
        ballY = 0.15f + Random.nextFloat() * 0.7f
        roundId++
    }

    Text("Ball Tap — Score: $score  |  Lives: ${3 - misses}", fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(TamaColors.CardWhite)
            .border(2.dp, TamaColors.InkDark, RoundedCornerShape(16.dp)),
    ) {
        val density = LocalDensity.current
        val pxW = with(density) { (maxWidth - 52.dp).toPx() }
        val pxH = with(density) { (maxHeight - 52.dp).toPx() }
        Box(
            modifier = Modifier
                .offset { IntOffset((ballX * pxW).roundToInt(), (ballY * pxH).roundToInt()) }
                .size(52.dp)
                .clip(CircleShape)
                .background(TamaColors.CrimsonBad)
                .border(3.dp, TamaColors.InkDark, CircleShape)
                .clickable {
                    score++
                    ballX = 0.12f + Random.nextFloat() * 0.76f
                    ballY = 0.12f + Random.nextFloat() * 0.76f
                    roundId++
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White).border(2.dp, TamaColors.InkDark, CircleShape))
        }
    }
    OutlinedButton(onClick = { onFinish(score) }, modifier = Modifier.fillMaxWidth()) { Text("Finish Early") }
}

@Composable
private fun StrengthBagMinigame(onFinish: (Int) -> Unit) {
    var hits by remember { mutableIntStateOf(0) }
    var secLeft by remember { mutableIntStateOf(10) }
    val startedAt = remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (secLeft > 0) {
            delay(200)
            val elapsed = ((System.currentTimeMillis() - startedAt.longValue) / 1000L).toInt()
            secLeft = maxOf(0, 10 - elapsed)
        }
        onFinish(hits)
    }

    Text("Hit Fast!  ${secLeft}s left  •  Hits: $hits", fontWeight = FontWeight.Bold, color = TamaColors.InkDark)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(TamaColors.CrimsonBad)
            .border(3.dp, TamaColors.InkDark, RoundedCornerShape(18.dp))
            .clickable { hits++ },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TAP! TAP! TAP!", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("4 hits = +1 ATK training", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
        }
    }
    OutlinedButton(onClick = { onFinish(hits) }, modifier = Modifier.fillMaxWidth()) { Text("Stop & Claim") }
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
