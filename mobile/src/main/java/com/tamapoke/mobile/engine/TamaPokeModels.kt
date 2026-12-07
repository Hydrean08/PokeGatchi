package com.tamapoke.mobile.engine

import androidx.compose.ui.graphics.Color

enum class PokeTypeUi(val label: String, val moveName: String, val color: Color) {
    NORMAL("NORM", "SLAM", Color(0xFF9E9E9E)),
    FIRE("FIRE", "FLAME", Color(0xFFE8503A)),
    WATER("WATR", "WAVE", Color(0xFF4A90D9)),
    GRASS("GRAS", "VINE", Color(0xFF4FB864)),
    ELECTRIC("ELEC", "SPARK", Color(0xFFE5B82E)),
    ICE("ICE", "FROST", Color(0xFF6CD3E8)),
    FIGHTING("FGHT", "STRIKE", Color(0xFFC24632)),
    POISON("POIS", "VENOM", Color(0xFF9A4EC4)),
    GROUND("GRND", "QUAKE", Color(0xFFC49E52)),
    FLYING("FLY", "GUST", Color(0xFF839BE8)),
    PSYCHIC("PSYC", "PSI", Color(0xFFE35C91)),
    BUG("BUG", "STING", Color(0xFF8DA626)),
    ROCK("ROCK", "SLIDE", Color(0xFFA48C44)),
    GHOST("GHST", "SHADOW", Color(0xFF6B5391)),
    DRAGON("DRGN", "CLAW", Color(0xFF624CE8));

    companion object {
        fun fromId(id: Int): PokeTypeUi? = entries.getOrNull(id)
    }
}

data class PetSnapshot(
    val speciesId: Int = -1,
    val level: Int = 1,
    val fullness: Int = 80,
    val joy: Int = 80,
    val energy: Int = 80,
    val hygiene: Int = 100,
    val poops: Int = 0,
    val weight: Int = 0,
    val bond: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val ageMinutes: Int = 0,
    val careMistakes: Int = 0,
    val atkStat: Int = 0,
    val defStat: Int = 0,
    val speStat: Int = 0,
    val trAtk: Int = 0,
    val trDef: Int = 0,
    val trSpe: Int = 0,
    val medalsMask: Int = 0,
    val totalMedals: Int = 0,
    val registeredCount: Int = 0,
    val gameHi: Int = 0,
    val strHi: Int = 0,
    val battleWins: Int = 0,
    val battleStreak: Int = 0,
    val battleBestStreak: Int = 0,
    val stepsToday: Int = 0,
    val stepGoalMask: Int = 0,
    val memHi: Int = 0,
    val favDex: List<Int> = listOf(0, 0, 0),
    val boxCount: Int = 0,
    val farewellCount: Int = 0,
    val gymBadges: Int = 0,
    val trainerMedals: Int = 0,
    val catchCount: Int = 0,
    val weatherKind: Int = 0,
    val weatherTempF: Int = 70,
    val sunriseMin: Int = 360,
    val sunsetMin: Int = 1140,
    val weatherMood: Int = 0,
    val holiday: Int = 0,
    val eggCracks: Int = 0,
    val eggRarity: Int = 1,
    val ceremony: Int = 0,
    val awaitingStarter: Boolean = true,
    val isEgg: Boolean = true,
    val sleeping: Boolean = false,
    val shiny: Boolean = false,
    val eating: Boolean = false,
    val showHeart: Boolean = false,
    val evolving: Boolean = false,
    val canEvolve: Boolean = false,
    val canFarewell: Boolean = false,
    val canRunaway: Boolean = false,
    val favBerry: Int = -1,
    val biome: Int = 0,
    val audioEnabled: Boolean = true,
    val audioVolume: Int = 0,
    val langIndex: Int = 1,
    val stepsEnabled: Boolean = false,
    val notifsEnabled: Boolean = false,
    val showMedalBanner: Boolean = false,
    val showMilestoneBanner: Boolean = false,
    val name: String = "PokeGatchi",
    val statusText: String = "",
    val newMedalName: String = "",
)

data class BattleSnapshot(
    val phase: Int = 0,
    val isBoss: Boolean = false,
    val playerSpeciesId: Int = 1,
    val playerLevel: Int = 1,
    val playerHp: Int = 50,
    val playerMaxHp: Int = 50,
    val playerType1: Int = 0,
    val playerType2: Int = 15,
    val playerCharges: Int = 2,
    val playerShiny: Boolean = false,
    val foeSpeciesId: Int = 1,
    val foeLevel: Int = 1,
    val foeHp: Int = 50,
    val foeMaxHp: Int = 50,
    val foeType1: Int = 0,
    val foeType2: Int = 15,
    val foeCharges: Int = 2,
    val foeShiny: Boolean = false,
    val playerAnimAtk: Boolean = false,
    val playerAnimHurt: Boolean = false,
    val foeAnimAtk: Boolean = false,
    val foeAnimHurt: Boolean = false,
    val specialEffX4: Int = 4,
    val gymIndex: Int = -1,
    val canCatch: Boolean = false,
    val caught: Boolean = false,
    val foeName: String = "",
    val logLine: String = "",
) {
    val isOpen: Boolean get() = phase != 0
    val isInputReady: Boolean get() = phase == 1
    val isVictory: Boolean get() = phase == 4
    val isDefeat: Boolean get() = phase == 5
    val isFinished: Boolean get() = isVictory || isDefeat
}

data class DexSummaryEntry(
    val dex: Int,
    val name: String,
    val caught: Boolean,
    val shinyCaught: Boolean,
    val favorite: Boolean = false,
    val type1: Int,
    val type2: Int,
)

data class DexDetailEntry(
    val dex: Int,
    val name: String,
    val caught: Boolean,
    val shinyCaught: Boolean,
    val favorite: Boolean = false,
    val type1: Int,
    val type2: Int,
    val hp: Int,
    val atk: Int,
    val def: Int,
    val spe: Int,
    val evolvesTo: Int,
    val evolvesToName: String,
    val evolveLevel: Int,
    val rarity: Int,
)

data class BoxMonEntry(
    val slot: Int,
    val speciesId: Int,
    val level: Int,
    val ageMinutes: Int,
    val geneAtk: Int,
    val geneDef: Int,
    val geneSpe: Int,
    val trAtk: Int,
    val trDef: Int,
    val trSpe: Int,
    val bond: Int,
    val shiny: Boolean,
    val medals: Int,
    val nick: String,
    val displayName: String,
)

data class KantoGymInfo(
    val index: Int,
    val leader: String,
    val badge: String,
    val speciesId: Int,
    val level: Int,
)

data class TrainerAchievement(
    val bit: Int,
    val title: String,
    val desc: String,
)
