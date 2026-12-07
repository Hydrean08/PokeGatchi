package com.tamapoke.mobile.multiplayer

import com.tamapoke.mobile.engine.PokeTypeUi
import kotlin.math.roundToInt
import kotlin.random.Random

object PokeTypeChart {
    private val CHART = arrayOf(
        intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 0, 2), // NORMAL
        intArrayOf(2, 1, 1, 4, 2, 4, 2, 2, 2, 2, 2, 4, 1, 2, 1), // FIRE
        intArrayOf(2, 4, 1, 1, 2, 2, 2, 2, 4, 2, 2, 2, 4, 2, 1), // WATER
        intArrayOf(2, 1, 4, 1, 2, 2, 2, 1, 4, 1, 2, 1, 4, 2, 1), // GRASS
        intArrayOf(2, 2, 4, 1, 1, 2, 2, 2, 0, 4, 2, 2, 2, 2, 1), // ELECTRIC
        intArrayOf(2, 2, 1, 4, 2, 1, 2, 2, 4, 4, 2, 2, 2, 2, 4), // ICE
        intArrayOf(4, 2, 2, 2, 2, 4, 2, 1, 2, 1, 1, 1, 4, 0, 2), // FIGHTING
        intArrayOf(2, 2, 2, 4, 2, 2, 2, 1, 1, 2, 2, 4, 1, 1, 2), // POISON
        intArrayOf(2, 4, 2, 1, 4, 2, 2, 4, 2, 0, 2, 1, 4, 2, 2), // GROUND
        intArrayOf(2, 2, 2, 4, 1, 2, 4, 2, 2, 2, 2, 4, 1, 2, 2), // FLYING
        intArrayOf(2, 2, 2, 2, 2, 2, 4, 4, 2, 2, 1, 2, 2, 2, 2), // PSYCHIC
        intArrayOf(2, 1, 2, 4, 2, 2, 1, 4, 2, 1, 4, 2, 2, 1, 2), // BUG
        intArrayOf(2, 4, 2, 2, 2, 4, 1, 2, 1, 4, 2, 4, 2, 2, 2), // ROCK
        intArrayOf(0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 4, 2), // GHOST
        intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4), // DRAGON
    )

    fun effectivenessX4(atkType: Int, defT1: Int, defT2: Int): Int {
        if (atkType !in 0..14 || defT1 !in 0..14) return 4
        val m1 = CHART[atkType][defT1]
        val m2 = if (defT2 in 0..14 && defT2 != defT1) CHART[atkType][defT2] else 2
        return m1 * m2
    }

    data class HitResult(val dmg: Int, val effX4: Int, val crit: Boolean, val log: String)

    fun calcDamage(
        atkName: String,
        atkVal: Int,
        atkSpe: Int,
        atkT1: Int,
        atkT2: Int,
        defVal: Int,
        defT1: Int,
        defT2: Int,
        defGuarding: Boolean,
        isSpecial: Boolean,
    ): HitResult {
        val moveType = if (isSpecial) atkT1 else 0
        val power = if (isSpecial) 65f else 42f
        val moveName = if (isSpecial) (PokeTypeUi.fromId(moveType)?.moveName ?: "BLAST") else "TACKLE"
        val effX4 = effectivenessX4(moveType, defT1, defT2)
        if (effX4 == 0) return HitResult(0, 0, false, "$atkName's $moveName: NO EFFECT!")

        val ratio = atkVal.toFloat() / maxOf(20, defVal).toFloat()
        var dmg = (power * 0.24f) * ratio + 4f
        if (moveType == atkT1 || (atkT2 in 0..14 && moveType == atkT2)) dmg *= 1.5f
        dmg *= effX4 / 4f
        if (defGuarding) dmg *= 0.5f

        val critChance = 12 - minOf(4, atkSpe / 45)
        val crit = Random.nextInt(maxOf(2, critChance)) == 0
        if (crit) dmg *= 1.5f
        dmg *= (90f + Random.nextInt(21)) / 100f

        val finalDmg = maxOf(1, dmg.roundToInt())
        val critTxt = if (crit) " CRIT!" else ""
        val log = when {
            effX4 >= 8 -> "$atkName $moveName SUPER! -$finalDmg$critTxt"
            effX4 <= 2 -> "$atkName $moveName weak... -$finalDmg"
            else -> "$atkName $moveName! -$finalDmg$critTxt"
        }
        return HitResult(finalDmg, effX4, crit, log)
    }
}
