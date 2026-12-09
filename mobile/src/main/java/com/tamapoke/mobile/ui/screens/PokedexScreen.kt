package com.tamapoke.mobile.ui.screens

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamapoke.mobile.engine.DexSummaryEntry
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.ui.components.PixelSprite
import com.tamapoke.mobile.ui.components.StatMeter
import com.tamapoke.mobile.ui.components.TypePairRow
import com.tamapoke.mobile.ui.theme.TamaColors

private val thumbCache = LruCache<String, Bitmap>(200)

private fun getCachedDexThumb(dex: Int, shiny: Boolean, silhouette: Boolean): Bitmap? {
    val key = "$dex:$shiny:$silhouette"
    thumbCache.get(key)?.let { return it }
    val bmp = TamaPokeEngine.renderDexBitmap(dex, shiny, silhouette, 64)
    if (bmp != null) thumbCache.put(key, bmp)
    return bmp
}

@Composable
fun PokedexScreen(pet: PetSnapshot, onOpenGuide: () -> Unit = {}, onRefresh: () -> Unit = {}) {
    val entries = remember(pet.registeredCount, pet.langIndex, pet.favDex) { TamaPokeEngine.readDexSummary() }
    var filter by remember { mutableIntStateOf(0) } // 0=All, 1=Caught, 2=Missing, 3=Shiny, 4=Favs
    var region by remember { mutableIntStateOf(0) } // 0=All, 1=Kanto, 2=Johto, 3=Hoenn
    var query by remember { mutableStateOf("") }
    var selectedDex by remember { mutableStateOf<Int?>(null) }
    var showBox by remember { mutableStateOf(false) }

    val filtered = remember(entries, filter, region, query) {
        val q = query.trim().lowercase()
        entries.filter { e ->
            val okRegion = when (region) {
                1 -> e.dex in 1..151
                2 -> e.dex in 152..251
                3 -> e.dex in 252..386
                else -> true
            }
            val okFilter = when (filter) {
                1 -> e.caught
                2 -> !e.caught
                3 -> e.shinyCaught
                4 -> e.favorite
                else -> true
            }
            val okQuery = q.isEmpty() || (e.caught && e.name.lowercase().contains(q)) || e.dex.toString() == q
            okRegion && okFilter && okQuery
        }
    }
    val shinyCount = remember(entries) { entries.count { it.shinyCaught } }

    Column(modifier = Modifier.fillMaxSize().background(TamaColors.CreamBg).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Pokédex", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${pet.registeredCount}/386 • ★$shinyCount", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TamaColors.EmeraldOk)
                OutlinedButton(
                    onClick = { showBox = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp),
                ) { Text("Box (${pet.boxCount})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                GuideInfoButton(onClick = onOpenGuide, compact = true)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text("Search name or #") }, modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Kanto", "Johto", "Hoenn").forEachIndexed { idx, lbl ->
                FilterChip(selected = region == idx, onClick = { region = idx }, label = { Text(lbl, fontSize = 11.sp) })
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Caught", "Missing", "Shiny", "Favs").forEachIndexed { idx, lbl ->
                FilterChip(selected = filter == idx, onClick = { filter = idx }, label = { Text(lbl, fontSize = 12.sp) })
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.dex }) { item ->
                DexTile(item) { selectedDex = item.dex }
            }
        }
    }
    if (showBox) BoxSheet(pet = pet, onDismiss = { showBox = false }, onRefresh = onRefresh)
    selectedDex?.let { dex ->
        DexDetailSheet(dex = dex, favDex = pet.favDex, onToggleFavorite = {
            TamaPokeEngine.toggleFavorite(dex)
            onRefresh()
        }, onDismiss = { selectedDex = null })
    }
}

@Composable
private fun DexTile(entry: DexSummaryEntry, onClick: () -> Unit) {
    val bmp = remember(entry.dex, entry.caught, entry.shinyCaught) {
        getCachedDexThumb(entry.dex, entry.shinyCaught && entry.caught, !entry.caught)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (entry.caught) TamaColors.EmeraldOk.copy(alpha = 0.5f) else TamaColors.TrackBeige, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = TamaColors.CardWhite),
    ) {
        Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                PixelSprite(bmp, Modifier.size(54.dp))
                if (entry.favorite) {
                    Text("♥", fontSize = 12.sp, color = TamaColors.BerryPink, modifier = Modifier.align(Alignment.TopEnd))
                }
            }
            Text("#${entry.dex}", fontSize = 10.sp, color = TamaColors.InkMuted)
            Text(
                if (entry.caught) "${if (entry.shinyCaught) "*" else ""}${entry.name}" else "???",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TamaColors.InkDark,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DexDetailSheet(dex: Int, favDex: List<Int>, onToggleFavorite: () -> Unit, onDismiss: () -> Unit) {
    val detail = remember(dex) { TamaPokeEngine.readDexDetail(dex) } ?: return
    var showShiny by remember(dex) { mutableStateOf(detail.shinyCaught) }
    val isFav = dex in favDex
    val favCount = favDex.count { it > 0 }
    val bmp = remember(dex, showShiny, detail.caught) {
        TamaPokeEngine.renderDexBitmap(dex, showShiny, !detail.caught, 128)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TamaColors.CreamBg) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PixelSprite(bmp, Modifier.size(96.dp))
                Column(Modifier.weight(1f)) {
                    Text("#${detail.dex} ${if (detail.caught) detail.name else "???"}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TamaColors.InkDark)
                    Spacer(Modifier.height(4.dp))
                    TypePairRow(detail.type1, detail.type2)
                    if (detail.evolvesTo > 0) {
                        Spacer(Modifier.height(4.dp))
                        val evoTarget = if (detail.caught) detail.evolvesToName else "???"
                        Text("Evolves to $evoTarget at Lv.${detail.evolveLevel}", fontSize = 12.sp, color = TamaColors.InkMuted)
                    }
                }
            }
            if (detail.shinyCaught) {
                OutlinedButton(onClick = { showShiny = !showShiny }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showShiny) "Show Normal Sprite" else "Show Shiny Sprite")
                }
            }
            OutlinedButton(
                onClick = onToggleFavorite,
                enabled = isFav || favCount < 3,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isFav) "Unpin Egg Favorite ($favCount/3)" else "Pin to Egg Favorites ($favCount/3)")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMeter("Base HP", detail.hp, 255, TamaColors.EmeraldOk, Modifier.weight(1f))
                StatMeter("Base ATK", detail.atk, 190, TamaColors.CrimsonBad, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMeter("Base DEF", detail.def, 230, TamaColors.CobaltBlue, Modifier.weight(1f))
                StatMeter("Base SPD", detail.spe, 190, TamaColors.AmberWarn, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
