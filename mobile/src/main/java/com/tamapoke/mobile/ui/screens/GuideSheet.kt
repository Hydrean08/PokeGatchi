package com.tamapoke.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.ui.theme.TamaColors

@Composable
fun GuideInfoButton(onClick: () -> Unit, compact: Boolean = false) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = TamaColors.CardWhite,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Default.Info, contentDescription = "How PokeGatchi Works", tint = TamaColors.CobaltBlue, modifier = Modifier.size(16.dp))
            if (!compact) Text("Guide", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.CobaltBlue)
        }
    }
}

private data class GuideItem(val title: String, val body: String)

private data class GuideSection(val tab: String, val items: List<GuideItem>)

private val GUIDE_SECTIONS = listOf(
    GuideSection(
        "Eggs & Care",
        listOf(
            GuideItem(
                "First Partner, Eggs & Regions",
                "First egg picks Bulbasaur, Charmander, or Squirtle. Later eggs roll Common, Rare, or Legendary (Legendaries unlock at 25+ Pokédex entries; Star up to 3 Pokédex species for a 25% roll toward those lines). Pick Kanto, Johto, Hoenn, or All on the Egg card.",
            ),
            GuideItem(
                "Hatching & Shiny Odds",
                "Tap the egg 3 times, walk 300 steps, or wait 3 minutes. Base egg Shiny odds are 1/48 (1/24 after a 3-day Farewell), improving with Care Streak + Bond down to 1/8.",
            ),
            GuideItem(
                "Daily Needs, Berries & Poop",
                "Keep Food, Joy, Energy, and Hygiene healthy (0–100). Each species loves 1 Favorite Berry (Red, Blue, or Green: +35 Food, +10 Joy, +2 Bond). Tap pixel poop piles to sweep (+20 Hygiene, +1 Bond) or tap Clean. Sleep speeds Energy recovery.",
            ),
            GuideItem(
                "Evolution Stones & Trade Evolutions",
                "Evolve branch/stone species (Eevee → Flareon/Vaporeon/Jolteon, Pikachu, Growlithe, Poliwhirl, Gloom, etc.) using Fire, Water, Thunder, Leaf, or Moon/Sun Stones from the Poké Mart. Trade-evolution species (Kadabra, Machoke, Graveler, Haunter, Onix, Scyther, Seadra, Porygon, Poliwhirl, Slowpoke) evolve automatically on 2P Link Trade—or solo with a Link Cable from the Mart.",
            ),
            GuideItem(
                "Evolution & 3-Day Farewell",
                "Care slip-ups (stats ≤10) delay evolution by +1 Lv each; evolving requires all 4 stats ≥40. Final-form Pokémon aged 3+ days can take a Farewell (stored in Box, blesses next egg, +1 Shiny Ball) or Stay together forever.",
            ),
        ),
    ),
    GuideSection(
        "Poké Balls & Catching",
        listOf(
            GuideItem(
                "Already-Caught Pokéball Icon",
                "In Wild Battles (Phone & Watch), a tiny Pokéball next to the wild Pokémon's name means that species is already registered in your Pokédex.",
            ),
            GuideItem(
                "One Throw Per Wild Victory",
                "Defeating a non-Gym wild Pokémon lets you pick 1 Ball (provided Box has <36 Pokémon). If it breaks out, the wild Pokémon flees.",
            ),
            GuideItem(
                "Poké Ball (Cap 15 • 1.0×)",
                "Base catch odds: 55% Common, 28% Rare/Mid, 12% Final Evo, 5% Boss/Legendary. Earned from +3 daily first care, +1 every 3 wild wins, strong minigames (Juggle 10+, Match clear, Bag 25+ hits), and +1 at 500 daily steps.",
            ),
            GuideItem(
                "Great Ball (Cap 10 • 1.6×)",
                "Boosts catch odds to ~88% Common, ~44% Mid, ~19% Final. Earned from +1 on wild Boss wins (every 5-win streak), +1 Gym rematch win, and +1 at 2,000 daily steps.",
            ),
            GuideItem(
                "Ultra Ball (Cap 5 • 2.3×)",
                "Best regular ball (up to 90% cap, ~64% Mid, ~27% Final). Earned from +2 first-time Gym Badge wins and +1 at 5,000 daily steps.",
            ),
            GuideItem(
                "Shiny Ball (Cap 3 • 100% Shiny-Only)",
                "Guaranteed 100% catch on Wild Shinies (1/128 wild, 1/32 Boss) and refuses non-Shinies without wasting a ball. Earned (+1) from 3-Day Farewell, every 7-day Streak, and completing an 8-Badge League. Gym Badges also add up to +5% regular catch bonus.",
            ),
        ),
    ),
    GuideSection(
        "Battles & Gyms",
        listOf(
            GuideItem(
                "Mainline Level & Stat Scaling",
                "Battle stats and damage scale with Level (up to Lv.100 math), Attack/Defense ratio, 18-type effectiveness (0×–4×), 1.5× STAB, and 1/16 crits. Dual-type Pokémon auto-use whichever type hits harder for their Special move.",
            ),
            GuideItem(
                "Turns, Charges & Hyper Potions",
                "TACKLE builds +1 Charge (max 3, Power 40). Signature Type Special spends 1 Charge (Power 40 / 65 / 85 by level) and has a ~20% chance to inflict Burn, Paralyze, Poison, Freeze, or Sleep. GUARD heals +10% HP & +1 Charge. Hyper Potion heals 60 HP (or half Max HP) in solo battles.",
            ),
            GuideItem(
                "Status Effects & Held Gear",
                "Burn halves ATK and drains HP; Poison drains HP each turn; Paralyze can stun (25%); Freeze thaws or blocks moves; Sleep skips 1–2 turns (types like Fire/Ice/Electric/Poison/Steel resist their own status). Equip Leftovers, Quick Claw, Focus Sash, Scope Lens, or Choice Band from the Poké Mart for solo & 2P Link battles.",
            ),
            GuideItem(
                "24 League Gyms & Elite Four",
                "Challenge Brock→Giovanni (Kanto), Falkner→Clair (Johto), and Roxanne→Wallace (Hoenn). Earning all 8 badges in a region unlocks its 5-round Elite Four & Champion gauntlet (HP & status carry over between rounds!) for the Champion Ribbon, +₽2,000, +1 Shiny Ball, and +1 Rare Candy.",
            ),
            GuideItem(
                "Time-of-Day, Biomes & Weather",
                "Set City/ZIP in Settings for keyless Open-Meteo weather. Battle arenas adapt dynamically to the foe/partner's natural biome, real clock, and live weather. Non-Boss Ghost/Dark Pokémon only appear at Night or in Fog; loved weather halves Joy drain.",
            ),
        ),
    ),
    GuideSection(
        "Training & Vitamins",
        listOf(
            GuideItem(
                "Minigames Train EVs (0–100)",
                "Punching Bag trains ATK EVs (+hits/4, max 18/run). Memory Match trains DEF EVs (+pairs +2 on clear). Ball Juggle trains SPD EVs (+score/5). At Lv.100, 100 EVs add +63 stat points; lower levels scale proportionally.",
            ),
            GuideItem(
                "Vitamins & Rare Candy (Feed Menu)",
                "Protein (+10 ATK EV, cap 10), Iron (+10 DEF EV, cap 10), Carbos (+10 SPD EV, cap 10), and Rare Candy (+1 Level, cap 5). Earned from Gym Badges/rematches, Boss wins (Rare Candy on 10-win streaks), 7-day Streaks, and 2K/5K daily steps.",
            ),
            GuideItem(
                "Poké Dollars (₽) & Poké Mart",
                "Earn Poké Dollars from daily first care (+₽150), minigames, battles (+₽60 wild, +₽200 Boss), Gym wins (+₽250–500), Elite Four (+₽2,000 Champion), and step milestones. Spend ₽ in the Poké Mart (Home banner or Battle Lobby) on Poké Balls, Hyper Potions, Vitamins, Rare Candy, Evolution Stones, Link Cables, and Held Gear.",
            ),
            GuideItem(
                "Steps & Daily Goals",
                "Every 100 steps cracks eggs or burns Weight and adds +2m age; every 500 steps adds +1 SPD EV and +1 Bond. Hit 500 / 2,000 / 5,000 steps daily for Joy, Bond, XP, Poké/Great/Ultra Balls, Carbos (2K), and Rare Candy (5K).",
            ),
        ),
    ),
    GuideSection(
        "Box, Link & Sync",
        listOf(
            GuideItem(
                "Pokémon Box (36 Slots)",
                "Stores caught wild Pokémon and 3-Day Farewell graduates with their genes, EVs, medals, Shiny state, and nicknames. Swap any Box Pokémon into your active slot anytime.",
            ),
            GuideItem(
                "2P Link Battle & Trading",
                "Connect two phones/tablets over the same Wi-Fi LAN or paired Bluetooth in Battle to PvP (complete with status effects, Held Gear, and optional Flat Lv.50 Rules) or trade across all 386 species. Trade-evolution Pokémon evolve right after a Link Trade!",
            ),
            GuideItem(
                "Watch Sync & Sprite Packs",
                "Watch ↔ Phone merges saves automatically over Wear Data Layer. Download optional Johto (#152–251) and Hoenn (#252–386) sprite packs in Settings and push them straight to your Watch.",
            ),
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideSheet(onDismiss: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("How PokeGatchi Works", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.Bold) }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GUIDE_SECTIONS.forEachIndexed { idx, sec ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(sec.tab, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GUIDE_SECTIONS[selectedTab].items.forEach { item ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.CobaltBlue)
                            Text(item.body, fontSize = 12.sp, lineHeight = 17.sp, color = TamaColors.InkDark)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
