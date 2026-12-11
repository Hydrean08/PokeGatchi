package com.tamapoke.mobile.engine

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import com.tamapoke.mobile.platform.AudioSynthPlayer

object TamaPokeEngine {
    const val ACT_IDLE = 0
    const val ACT_WALKL = 1
    const val ACT_WALKR = 2
    const val ACT_SLEEP = 3
    const val ACT_EAT = 4
    const val ACT_HURT = 5
    const val ACT_ATTACK = 6
    const val ACT_POSE = 7
    const val ACT_NOD = 9
    const val ACT_BREATH = 10

    const val SFX_TAP = 0
    const val SFX_PLAY = 2
    const val SFX_MEDAL = 6
    const val SFX_LEVEL = 9

    const val ACTION_TACKLE = 0
    const val ACTION_SPECIAL = 1
    const val ACTION_GUARD = 2
    const val ACTION_POTION = 3

    val HELD_NAMES = listOf("None", "Leftovers", "Quick Claw", "Focus Sash", "Scope Lens", "Choice Band")
    val STATUS_TAGS = listOf("", "BRN", "PAR", "PSN", "FRZ", "SLP")
    val E4_TRAINERS = listOf(
        listOf("Lorelei", "Bruno", "Agatha", "Lance", "Champion Mewtwo"),
        listOf("Will", "Koga", "Bruno", "Karen", "Champion Tyranitar"),
        listOf("Sidney", "Phoebe", "Glacia", "Drake", "Champion Metagross"),
    )

    val LANG_LABELS = listOf("ES", "EN", "FR", "DE", "IT", "PT", "JA", "KO", "NL")
    val MEDAL_LABELS = listOf("Lv.10", "Lv.25", "Lv.50", "Fav Berry", "7d Streak", "Max Bond", "Final Form", "Fit")
    val KANTO_GYMS = listOf(
        KantoGymInfo(0, "Brock", "Boulder", 95, 14),
        KantoGymInfo(1, "Misty", "Cascade", 121, 21),
        KantoGymInfo(2, "Lt. Surge", "Thunder", 26, 24),
        KantoGymInfo(3, "Erika", "Rainbow", 45, 29),
        KantoGymInfo(4, "Koga", "Soul", 110, 43),
        KantoGymInfo(5, "Sabrina", "Marsh", 65, 43),
        KantoGymInfo(6, "Blaine", "Volcano", 59, 47),
        KantoGymInfo(7, "Giovanni", "Earth", 112, 50),
        KantoGymInfo(8, "Falkner", "Zephyr", 164, 15),
        KantoGymInfo(9, "Bugsy", "Hive", 212, 20),
        KantoGymInfo(10, "Whitney", "Plain", 241, 24),
        KantoGymInfo(11, "Morty", "Fog", 94, 28),
        KantoGymInfo(12, "Chuck", "Storm", 62, 33),
        KantoGymInfo(13, "Jasmine", "Mineral", 208, 38),
        KantoGymInfo(14, "Pryce", "Glacier", 221, 42),
        KantoGymInfo(15, "Clair", "Rising", 230, 48),
        KantoGymInfo(16, "Roxanne", "Stone", 299, 16),
        KantoGymInfo(17, "Brawly", "Knuckle", 297, 21),
        KantoGymInfo(18, "Wattson", "Dynamo", 310, 26),
        KantoGymInfo(19, "Flannery", "Heat", 324, 31),
        KantoGymInfo(20, "Norman", "Balance", 289, 36),
        KantoGymInfo(21, "Winona", "Feather", 334, 40),
        KantoGymInfo(22, "Tate & Liza", "Mind", 338, 45),
        KantoGymInfo(23, "Wallace", "Rain", 350, 52),
    )
    val TRAINER_ACHIEVEMENTS = listOf(
        TrainerAchievement(0, "First Victory", "Win 1 battle"),
        TrainerAchievement(1, "Challenger", "Win 5 battles"),
        TrainerAchievement(2, "Ace Battler", "Win 25 battles"),
        TrainerAchievement(3, "Battle Legend", "Win 50 battles"),
        TrainerAchievement(4, "Hot Streak", "Reach a 5-win streak"),
        TrainerAchievement(5, "Unstoppable", "Reach a 10-win streak"),
        TrainerAchievement(6, "First Catch", "Catch 1 wild Pokémon"),
        TrainerAchievement(7, "Collector", "Catch 10 wild Pokémon"),
        TrainerAchievement(8, "Ranger", "Catch 25 wild Pokémon"),
        TrainerAchievement(9, "Boulder Badge", "Defeat Brock"),
        TrainerAchievement(10, "Cascade Badge", "Defeat Misty"),
        TrainerAchievement(11, "Thunder Badge", "Defeat Lt. Surge"),
        TrainerAchievement(12, "Rainbow Badge", "Defeat Erika"),
        TrainerAchievement(13, "Soul Badge", "Defeat Koga"),
        TrainerAchievement(14, "Marsh Badge", "Defeat Sabrina"),
        TrainerAchievement(15, "Volcano Badge", "Defeat Blaine"),
        TrainerAchievement(16, "Earth Badge", "Defeat Giovanni"),
        TrainerAchievement(17, "Indigo Champ", "Earn all 8 Kanto Badges"),
        TrainerAchievement(18, "First Entry", "Register 1 species"),
        TrainerAchievement(19, "Research Aide", "Register 25 species"),
        TrainerAchievement(20, "Dex Scholar", "Register 50 species"),
        TrainerAchievement(21, "Kanto Expert", "Register 100 species"),
        TrainerAchievement(22, "Dex Master", "Complete all 151 species"),
        TrainerAchievement(23, "Shiny Hunter", "Register a Shiny Pokémon"),
        TrainerAchievement(24, "Warm Goodbye", "Complete 1 3-day Farewell"),
        TrainerAchievement(25, "Veteran Guide", "Complete 5 3-day Farewells"),
        TrainerAchievement(26, "Box Keeper", "Hold 5+ Pokémon in Box"),
        TrainerAchievement(27, "7-Day Carer", "Reach a 7-day care streak"),
        TrainerAchievement(28, "5K Walker", "Hit 5,000 steps in a day"),
        TrainerAchievement(29, "Arcade Star", "15+ Ball Juggle & 60+ Memory"),
    )

    private val audioPlayer = AudioSynthPlayer()
    private var initialized = false

    init {
        System.loadLibrary("tamapoke_mobile")
    }

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        nativeInit(context.assets, context.filesDir.absolutePath)
        initialized = true
    }

    fun releaseAudio() = audioPlayer.release()

    @Suppress("unused") // Called from JNI
    fun playPcmAudio(samples: ShortArray) {
        audioPlayer.play(samples)
    }

    fun pause() = nativePause()
    fun resume() = nativeResume()
    fun tick() = nativeTick()

    fun chooseStarter(dex: Int) = nativeChooseStarter(dex)
    fun eggTap() = nativeEggTap()
    fun feedBerry(color: Int) = nativeFeedBerry(color)
    fun feedCandy() = nativeFeedCandy()
    fun useVitamin(kind: Int): Boolean = nativeUseVitamin(kind)
    fun buyMartItem(id: Int): Boolean = nativeBuyMartItem(id)
    fun equipHeldItem(item: Int): Boolean = nativeEquipHeldItem(item)
    fun useEvoItem(item: Int): Boolean = nativeUseEvoItem(item)
    fun playQuick() = nativePlayQuick()
    fun playBallResult(score: Int) = nativePlayBallResult(score)
    fun memoryGameResult(matched: Int, cleared: Boolean) = nativeMemoryGameResult(matched, cleared)
    fun trainStrength(hits: Int): Int = nativeTrainStrength(hits)
    fun toggleSleep() = nativeToggleSleep()
    fun clean() = nativeClean()
    fun sweepPoop(): Boolean = nativeSweepPoop()
    fun toggleFavorite(dex: Int): Boolean = nativeToggleFavorite(dex)
    fun swapWithBox(idx: Int): Boolean = nativeSwapWithBox(idx)
    fun removeBoxSlot(idx: Int): Boolean = nativeRemoveBoxSlot(idx)
    fun applyTrade(slot: Int, mon: BoxMonEntry): Boolean = nativeApplyTrade(
        slot, mon.speciesId, mon.ageMinutes, mon.shiny,
        mon.geneAtk, mon.geneDef, mon.geneSpe, mon.trAtk, mon.trDef, mon.trSpe,
        mon.bond, mon.medals, mon.nick,
    )
    fun readBoxSlot(slot: Int): BoxMonEntry? {
        val a = nativeGetBoxSlot(slot) ?: return null
        if (a.size < 11) return null
        val nick = nativeGetBoxNick(slot)
        val spName = if (a[0] in 1..386) nativeGetSpeciesName(a[0]) else "PokeGatchi"
        val lv = (1 + a[1] / 60).coerceIn(1, 999)
        return BoxMonEntry(
            slot = slot, speciesId = a[0], level = lv, ageMinutes = a[1],
            geneAtk = a[2], geneDef = a[3], geneSpe = a[4],
            trAtk = a[5], trDef = a[6], trSpe = a[7],
            bond = a[8], shiny = a[9] != 0, medals = a[10],
            nick = nick, displayName = nick.ifBlank { spName },
        )
    }
    fun readAllBoxMons(): List<BoxMonEntry> {
        val cnt = nativeGetBoxCount().coerceIn(0, 36)
        return (0 until cnt).mapNotNull { readBoxSlot(it) }
    }
    fun caress() = nativeCaress()
    fun rename(nick: String) = nativeRename(nick)
    fun evolve() = nativeEvolve()
    fun declineEvolve() = nativeDeclineEvolve()
    fun farewell() = nativeFarewell()
    fun declineFarewell() = nativeDeclineFarewell()
    fun releasePet() = nativeRelease()
    fun runaway() = nativeRunaway()

    fun setOptions(stepsOn: Boolean, notifsOn: Boolean) = nativeSetOptions(stepsOn, notifsOn)
    fun getOptions(): Pair<Boolean, Boolean> {
        val arr = nativeGetOptions()
        return if (arr != null && arr.size >= 2) (arr[0] to arr[1]) else (false to false)
    }
    fun addSteps(delta: Int) = nativeAddSteps(delta)
    fun setAudio(enabled: Boolean, volume: Int) = nativeSetAudio(enabled, volume)
    fun setLang(langIndex: Int) = nativeSetLang(langIndex)
    fun setWeather(kind: Int, tempF: Int, sunriseMin: Int, sunsetMin: Int, epochSec: Long) =
        nativeSetWeather(kind, tempF, sunriseMin, sunsetMin, epochSec)
    fun setEggRegion(region: Int) = nativeSetEggRegion(region)
    fun getNotifSchedule(): IntArray = nativeGetNotifSchedule() ?: IntArray(6)

    fun startBattle(): Boolean = nativeStartBattle()
    fun startGymBattle(gymIdx: Int): Boolean = nativeStartGymBattle(gymIdx)
    fun startEliteFour(region: Int): Boolean = nativeStartEliteFour(region)
    fun advanceEliteFour(): Boolean = nativeAdvanceEliteFour()
    fun catchBattleFoe(ballKind: Int = 0): Boolean = nativeCatchBattleFoe(ballKind)
    fun battleAction(action: Int) = nativeBattleAction(action)
    fun closeBattle() = nativeCloseBattle()
    fun recordLinkBattleResult(won: Boolean) = nativeRecordLinkBattleResult(won)
    fun playSfx(id: Int) = nativePlaySfx(id)
    fun exportSave(): ByteArray? = nativeExportSave()
    fun getMutatedMs(): Long = nativeGetMutatedMs()
    fun reloadFromDisk() = nativeReloadFromDisk()
    fun mergeSave(data: ByteArray, remoteIsNewer: Boolean): Boolean =
        if (initialized) nativeMergeSave(data, remoteIsNewer) else false
    fun mergeSaveInDir(filesDir: String, data: ByteArray, remoteIsNewer: Boolean): Boolean =
        if (initialized) nativeMergeSave(data, remoteIsNewer) else nativeMergeSaveToDir(filesDir, data, remoteIsNewer)
    fun speciesName(dex: Int): String = nativeGetSpeciesName(dex)

    fun readPetSnapshot(): PetSnapshot {
        val a = nativeGetPetState() ?: return PetSnapshot()
        if (a.size < 82) return PetSnapshot()
        val f = a[43]
        return PetSnapshot(
            speciesId = a[0], level = a[1], fullness = a[2], joy = a[3], energy = a[4],
            hygiene = a[5], poops = a[6], weight = a[7], bond = a[8], streak = a[9],
            bestStreak = a[10], ageMinutes = a[11], careMistakes = a[12], atkStat = a[13],
            defStat = a[14], speStat = a[15], trAtk = a[16], trDef = a[17], trSpe = a[18],
            medalsMask = a[19], totalMedals = a[20], registeredCount = a[21], gameHi = a[22],
            strHi = a[23], battleWins = a[24], battleStreak = a[25], battleBestStreak = a[26],
            stepsToday = a[27], stepGoalMask = a[44], memHi = a[45],
            favDex = listOf(a[46], a[47], a[48]),
            boxCount = a[49], farewellCount = a[50],
            gymBadges = a[51], trainerMedals = a[52], catchCount = a[53],
            weatherKind = a[54], weatherTempF = a[55], sunriseMin = a[56],
            sunsetMin = a[57], weatherMood = a[58], holiday = a[59],
            eggRegion = a[60], installedRegionsMask = a[61],
            pokeBalls = a[62], greatBalls = a[63], ultraBalls = a[64], shinyBalls = a[65],
            protein = a[66], iron = a[67], carbos = a[68], rareCandy = a[69],
            money = a[70], potions = a[71],
            evoStones = List(6) { a[72 + it] },
            heldOwnedMask = a[78], heldItem = a[79], e4Cleared = a[80], usableEvoMask = a[81],
            eggCracks = a[28], eggRarity = a[29], ceremony = a[30],
            awaitingStarter = a[31] != 0, isEgg = a[32] != 0, sleeping = a[33] != 0,
            shiny = a[34] != 0, eating = a[35] != 0, showHeart = a[36] != 0,
            evolving = a[37] != 0, canEvolve = a[38] != 0, canFarewell = a[39] != 0,
            canRunaway = a[40] != 0, favBerry = a[41], biome = a[42],
            audioEnabled = (f and 1) != 0,
            audioVolume = (f ushr 1) and 3,
            langIndex = (f ushr 3) and 15,
            stepsEnabled = (f and (1 shl 7)) != 0,
            notifsEnabled = (f and (1 shl 8)) != 0,
            showMedalBanner = (f and (1 shl 9)) != 0,
            showMilestoneBanner = (f and (1 shl 10)) != 0,
            name = nativeGetPetName(),
            statusText = nativeGetStatusText(),
            newMedalName = nativeGetNewMedalName(),
        )
    }

    fun readBattleSnapshot(): BattleSnapshot {
        val a = nativeGetBattleState() ?: return BattleSnapshot()
        if (a.size < 38) return BattleSnapshot()
        return BattleSnapshot(
            phase = a[0], isBoss = a[1] != 0, playerSpeciesId = a[2], playerLevel = a[3],
            playerHp = a[4], playerMaxHp = a[5], playerType1 = a[6], playerType2 = a[7],
            playerCharges = a[8], playerShiny = a[9] != 0, foeSpeciesId = a[10],
            foeLevel = a[11], foeHp = a[12], foeMaxHp = a[13], foeType1 = a[14],
            foeType2 = a[15], foeCharges = a[16], foeShiny = a[17] != 0,
            playerAnimAtk = a[18] != 0, playerAnimHurt = a[19] != 0,
            foeAnimAtk = a[20] != 0, foeAnimHurt = a[21] != 0,
            specialEffX4 = a[22], gymIndex = a[23], canCatch = a[24] != 0, caught = a[25] != 0,
            pokeCatchPct = a[26], greatCatchPct = a[27], ultraCatchPct = a[28], shinyCatchPct = a[29],
            foeRegistered = a[30] != 0,
            playerStatus = a[31], foeStatus = a[32],
            playerHeldItem = a[33], foeHeldItem = a[34],
            e4Region = a[35], e4Round = a[36], foeBiome = a[37],
            foeName = if (a[10] in 1..386) nativeGetSpeciesName(a[10]) else "",
            logLine = nativeGetBattleLog(),
        )
    }

    fun readDexSummary(): List<DexSummaryEntry> {
        val raw = nativeGetDexSummary() ?: return emptyList()
        return List(minOf(386, raw.size)) { i ->
            val dex = i + 1
            val f = raw[i]
            DexSummaryEntry(
                dex = dex,
                name = nativeGetSpeciesName(dex),
                caught = (f and 1) != 0,
                shinyCaught = (f and 2) != 0,
                favorite = (f and 4) != 0,
                type1 = (f ushr 4) and 31,
                type2 = (f ushr 9) and 31,
            )
        }
    }

    fun readDexDetail(dex: Int): DexDetailEntry? {
        val a = nativeGetDexDetail(dex) ?: return null
        if (a.size < 12) return null
        return DexDetailEntry(
            dex = a[0], name = nativeGetSpeciesName(a[0]), caught = a[1] != 0,
            shinyCaught = a[2] != 0, type1 = a[3], type2 = a[4], hp = a[5],
            atk = a[6], def = a[7], spe = a[8], evolvesTo = a[9],
            evolvesToName = if (a[9] in 1..386) nativeGetSpeciesName(a[9]) else "",
            evolveLevel = a[10], rarity = a[11],
        )
    }

    fun renderActiveBitmap(actId: Int, timeMs: Int, size: Int = 96): Bitmap? =
        pixelsToBitmap(nativeRenderActiveSprite(actId, timeMs, size), size)

    fun renderFoeBitmap(actId: Int, timeMs: Int, size: Int = 96): Bitmap? =
        pixelsToBitmap(nativeRenderFoeSprite(actId, timeMs, size), size)

    fun renderDexBitmap(dex: Int, shiny: Boolean, silhouette: Boolean, size: Int = 64): Bitmap? =
        pixelsToBitmap(nativeRenderDexSprite(dex, shiny, silhouette, size), size)

    private fun pixelsToBitmap(pixels: IntArray?, size: Int): Bitmap? {
        if (pixels == null || pixels.size < size * size) return null
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private external fun nativeInit(assetManager: AssetManager, filesDir: String)
    private external fun nativePause()
    private external fun nativeResume()
    private external fun nativeTick()
    private external fun nativeChooseStarter(dex: Int)
    private external fun nativeEggTap()
    private external fun nativeFeedBerry(color: Int)
    private external fun nativeFeedCandy()
    private external fun nativeUseVitamin(kind: Int): Boolean
    private external fun nativePlayQuick()
    private external fun nativePlayBallResult(score: Int)
    private external fun nativeMemoryGameResult(matched: Int, cleared: Boolean)
    private external fun nativeTrainStrength(hits: Int): Int
    private external fun nativeToggleSleep()
    private external fun nativeClean()
    private external fun nativeSweepPoop(): Boolean
    private external fun nativeToggleFavorite(dex: Int): Boolean
    private external fun nativeSwapWithBox(idx: Int): Boolean
    private external fun nativeRemoveBoxSlot(idx: Int): Boolean
    private external fun nativeApplyTrade(
        slot: Int, speciesId: Int, ageMin: Int, shiny: Boolean,
        gAtk: Int, gDef: Int, gSpe: Int, tAtk: Int, tDef: Int, tSpe: Int,
        bond: Int, medals: Int, nick: String,
    ): Boolean
    private external fun nativeGetBoxCount(): Int
    private external fun nativeGetBoxSlot(slot: Int): IntArray?
    private external fun nativeGetBoxNick(slot: Int): String
    private external fun nativeCaress()
    private external fun nativeRename(nick: String)
    private external fun nativeEvolve()
    private external fun nativeDeclineEvolve()
    private external fun nativeFarewell()
    private external fun nativeDeclineFarewell()
    private external fun nativeRelease()
    private external fun nativeRunaway()
    private external fun nativeSetOptions(stepsOn: Boolean, notifsOn: Boolean)
    private external fun nativeGetOptions(): BooleanArray?
    private external fun nativeAddSteps(delta: Int)
    private external fun nativeSetAudio(enabled: Boolean, volume: Int)
    private external fun nativeSetLang(lang: Int)
    private external fun nativeSetWeather(kind: Int, tempF: Int, sunriseMin: Int, sunsetMin: Int, epochSec: Long)
    private external fun nativeSetEggRegion(region: Int)
    private external fun nativeGetNotifSchedule(): IntArray?
    private external fun nativeStartBattle(): Boolean
    private external fun nativeStartGymBattle(gymIdx: Int): Boolean
    private external fun nativeCatchBattleFoe(ballKind: Int): Boolean
    private external fun nativeBattleAction(act: Int)
    private external fun nativeCloseBattle()
    private external fun nativeGetPetState(): IntArray?
    private external fun nativeGetBattleState(): IntArray?
    private external fun nativeGetDexSummary(): IntArray?
    private external fun nativeGetDexDetail(dex: Int): IntArray?
    private external fun nativeGetPetName(): String
    private external fun nativeGetSpeciesName(dex: Int): String
    private external fun nativeGetStatusText(): String
    private external fun nativeGetBattleLog(): String
    private external fun nativeGetNewMedalName(): String
    private external fun nativeRenderActiveSprite(actId: Int, timeMs: Int, size: Int): IntArray?
    private external fun nativeRenderFoeSprite(actId: Int, timeMs: Int, size: Int): IntArray?
    private external fun nativeRenderDexSprite(dex: Int, shiny: Boolean, silhouette: Boolean, size: Int): IntArray?
    private external fun nativeRecordLinkBattleResult(won: Boolean)
    private external fun nativePlaySfx(id: Int)
    private external fun nativeExportSave(): ByteArray?
    private external fun nativeGetMutatedMs(): Long
    private external fun nativeReloadFromDisk()
    private external fun nativeMergeSave(data: ByteArray, remoteIsNewer: Boolean): Boolean
    private external fun nativeMergeSaveToDir(filesDir: String, data: ByteArray, remoteIsNewer: Boolean): Boolean
    private external fun nativeBuyMartItem(id: Int): Boolean
    private external fun nativeEquipHeldItem(item: Int): Boolean
    private external fun nativeUseEvoItem(item: Int): Boolean
    private external fun nativeStartEliteFour(region: Int): Boolean
    private external fun nativeAdvanceEliteFour(): Boolean
}
