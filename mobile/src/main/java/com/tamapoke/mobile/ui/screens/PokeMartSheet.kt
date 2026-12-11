package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

private data class MartStockRow(
    val martId: Int,
    val title: String,
    val desc: String,
    val price: Int,
    val count: Int,
    val cap: Int,
)

private data class HeldGearSpec(val heldId: Int, val martId: Int, val title: String, val desc: String)

private val HELD_SPECS = listOf(
    HeldGearSpec(1, 14, "Leftovers", "Restores +1/16 max HP at end of every turn"),
    HeldGearSpec(2, 15, "Quick Claw", "25% chance to strike first regardless of Speed"),
    HeldGearSpec(3, 16, "Focus Sash", "Survive 1 lethal hit from >1 HP at 1 HP per battle"),
    HeldGearSpec(4, 17, "Scope Lens", "Doubles critical hit chance (1/8 instead of 1/16)"),
    HeldGearSpec(5, 18, "Choice Band", "Boosts physical & special attack damage by +25%"),
)

private val EVO_STONE_DESCS = listOf(
    "Evolves Vulpix, Growlithe & Eevee (Flareon)",
    "Evolves Poliwhirl, Shellder, Staryu, Eevee & Lombre",
    "Evolves Pikachu & Eevee (Jolteon)",
    "Evolves Gloom, Weepinbell, Exeggcute & Nuzleaf",
    "Evolves Nidorina/o, Clefairy, Jigglypuff, Gloom (Bellossom), Sunkern & Skitty",
    "Solo Trade Evo: Kadabra, Machoke, Graveler, Haunter, Onix, Scyther, Seadra, Porygon, Poliwhirl & Slowpoke",
)

private val EVO_STONE_NAMES = listOf("Fire Stone", "Water Stone", "Thunder Stone", "Leaf Stone", "Moon/Sun Stone", "Link Cable")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokeMartSheet(pet: PetSnapshot, onDismiss: () -> Unit, onRefresh: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var statusMsg by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Poké Mart", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "₽ ${pet.money}",
                        fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(TamaColors.AmberWarn).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.Bold) }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Balls & Heal", "Boosts", "Evo Items", "Held Gear").forEachIndexed { idx, lbl ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx; statusMsg = "" }, label = { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold) })
                }
            }
            if (statusMsg.isNotEmpty()) Text(statusMsg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.EmeraldOk)
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> MartStockList(
                        pet.money,
                        listOf(
                            MartStockRow(0, "Poké Ball", "1.0× catch rate", 100, pet.pokeBalls, 15),
                            MartStockRow(1, "Great Ball", "1.6× catch rate", 250, pet.greatBalls, 10),
                            MartStockRow(2, "Ultra Ball", "2.3× catch rate", 500, pet.ultraBalls, 5),
                            MartStockRow(3, "Hyper Potion", "Battle: +50% HP & cure status", 150, pet.potions, 15),
                        ),
                        onBuy = { id, name ->
                            if (TamaPokeEngine.buyMartItem(id)) { statusMsg = "Bought $name!"; onRefresh() }
                            else statusMsg = "Need more ₽ or bag is full"
                        },
                    )
                    1 -> MartStockList(
                        pet.money,
                        listOf(
                            MartStockRow(4, "Protein", "+10 ATK EV in Feed", 400, pet.protein, 10),
                            MartStockRow(5, "Iron", "+10 DEF EV in Feed", 400, pet.iron, 10),
                            MartStockRow(6, "Carbos", "+10 SPD EV in Feed", 400, pet.carbos, 10),
                            MartStockRow(7, "Rare Candy", "+1 Level in Feed", 1200, pet.rareCandy, 5),
                        ),
                        onBuy = { id, name ->
                            if (TamaPokeEngine.buyMartItem(id)) { statusMsg = "Bought $name!"; onRefresh() }
                            else statusMsg = "Need more ₽ or bag is full"
                        },
                    )
                    2 -> EvoItemsList(pet) { msg -> statusMsg = msg; onRefresh() }
                    else -> HeldGearList(pet) { msg -> statusMsg = msg; onRefresh() }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun MartStockList(money: Int, rows: List<MartStockRow>, onBuy: (Int, String) -> Unit) {
    rows.forEach { r ->
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("${r.title} (${r.count}/${r.cap})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TamaColors.InkDark)
                    Text(r.desc, fontSize = 11.sp, color = TamaColors.InkMuted)
                }
                val can = money >= r.price && r.count < r.cap
                Button(
                    onClick = { onBuy(r.martId, r.title) }, enabled = can,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                ) { Text(if (r.count >= r.cap) "MAX" else "₽${r.price}", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun EvoItemsList(pet: PetSnapshot, onMsg: (String) -> Unit) {
    for (i in 0..5) {
        val cnt = pet.evoStones.getOrElse(i) { 0 }
        val usable = !pet.isEgg && !pet.sleeping && cnt > 0 && (pet.usableEvoMask and (1 shl i)) != 0
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${EVO_STONE_NAMES[i]} ($cnt/5)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TamaColors.InkDark)
                Text(EVO_STONE_DESCS[i], fontSize = 11.sp, color = TamaColors.InkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (TamaPokeEngine.buyMartItem(8 + i)) onMsg("Bought ${EVO_STONE_NAMES[i]}!")
                            else onMsg("Need ₽600 or bag is full")
                        },
                        enabled = pet.money >= 600 && cnt < 5,
                        modifier = Modifier.weight(1f).height(38.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                    ) { Text(if (cnt >= 5) "MAX" else "Buy ₽600", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            if (TamaPokeEngine.useEvoItem(i)) onMsg("${pet.name} evolved!")
                            else onMsg("Cannot use on ${pet.name}")
                        },
                        enabled = usable,
                        modifier = Modifier.weight(1f).height(38.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                    ) { Text(if (usable) "Use Now!" else "Use", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun HeldGearList(pet: PetSnapshot, onMsg: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        val eq = TamaPokeEngine.HELD_NAMES.getOrElse(pet.heldItem) { "None" }
        Text("Equipped on ${pet.name}: $eq", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue)
        if (pet.heldItem > 0) {
            OutlinedButton(onClick = { TamaPokeEngine.equipHeldItem(0); onMsg("Unequipped $eq") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("Unequip", fontSize = 11.sp)
            }
        }
    }
    HELD_SPECS.forEach { g ->
        val owned = (pet.heldOwnedMask and (1 shl g.heldId)) != 0
        val equipped = pet.heldItem == g.heldId
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(g.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TamaColors.InkDark)
                    Text(g.desc, fontSize = 11.sp, color = TamaColors.InkMuted)
                }
                if (owned) {
                    Button(
                        onClick = { TamaPokeEngine.equipHeldItem(g.heldId); onMsg("Equipped ${g.title}!") },
                        enabled = !equipped,
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.EmeraldOk),
                    ) { Text(if (equipped) "Equipped" else "Equip", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                } else {
                    Button(
                        onClick = {
                            if (TamaPokeEngine.buyMartItem(g.martId)) onMsg("Bought & equipped ${g.title}!")
                            else onMsg("Need ₽1500")
                        },
                        enabled = pet.money >= 1500,
                        colors = ButtonDefaults.buttonColors(containerColor = TamaColors.CobaltBlue),
                    ) { Text("₽1500", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
