package com.tamapoke.mobile.multiplayer

import com.tamapoke.mobile.engine.PokeTypeUi
import kotlin.math.roundToInt
import kotlin.random.Random

object PokeTypeChart {
    const val TYPE_COUNT = 18

    private val CHART = arrayOf(
        intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 0, 2, 2, 1, 2), // NORMAL
        intArrayOf(2, 1, 1, 4, 2, 4, 2, 2, 2, 2, 2, 4, 1, 2, 1, 2, 4, 2), // FIRE
        intArrayOf(2, 4, 1, 1, 2, 2, 2, 2, 4, 2, 2, 2, 4, 2, 1, 2, 2, 2), // WATER
        intArrayOf(2, 1, 4, 1, 2, 2, 2, 1, 4, 1, 2, 1, 4, 2, 1, 2, 1, 2), // GRASS
        intArrayOf(2, 2, 4, 1, 1, 2, 2, 2, 0, 4, 2, 2, 2, 2, 1, 2, 2, 2), // ELECTRIC
        intArrayOf(2, 1, 1, 4, 2, 1, 2, 2, 4, 4, 2, 2, 2, 2, 4, 2, 1, 2), // ICE
        intArrayOf(4, 2, 2, 2, 2, 4, 2, 1, 2, 1, 1, 1, 4, 0, 2, 4, 4, 1), // FIGHTING
        intArrayOf(2, 2, 2, 4, 2, 2, 2, 1, 1, 2, 2, 2, 1, 1, 2, 2, 0, 4), // POISON
        intArrayOf(2, 4, 2, 1, 4, 2, 2, 4, 2, 0, 2, 1, 4, 2, 2, 2, 4, 2), // GROUND
        intArrayOf(2, 2, 2, 4, 1, 2, 4, 2, 2, 2, 2, 4, 1, 2, 2, 2, 1, 2), // FLYING
        intArrayOf(2, 2, 2, 2, 2, 2, 4, 4, 2, 2, 1, 2, 2, 2, 2, 0, 1, 2), // PSYCHIC
        intArrayOf(2, 1, 2, 4, 2, 2, 1, 1, 2, 1, 4, 2, 2, 1, 2, 4, 1, 1), // BUG
        intArrayOf(2, 4, 2, 2, 2, 4, 1, 2, 1, 4, 2, 4, 2, 2, 2, 2, 1, 2), // ROCK
        intArrayOf(0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 4, 2, 1, 2, 2), // GHOST
        intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 1, 0), // DRAGON
        intArrayOf(2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 4, 2, 2, 4, 2, 1, 2, 1), // DARK
        intArrayOf(2, 1, 1, 2, 1, 4, 2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 1, 4), // STEEL
        intArrayOf(2, 1, 2, 2, 2, 2, 4, 1, 2, 2, 2, 2, 2, 2, 4, 4, 1, 2), // FAIRY
    )

    fun effectivenessX4(atkType: Int, defT1: Int, defT2: Int): Int {
        if (atkType !in 0 until TYPE_COUNT || defT1 !in 0 until TYPE_COUNT) return 4
        val m1 = CHART[atkType][defT1]
        val m2 = if (defT2 in 0 until TYPE_COUNT && defT2 != defT1) CHART[atkType][defT2] else 2
        return m1 * m2
    }

    fun bestSpecialType(atkT1: Int, atkT2: Int, defT1: Int, defT2: Int): Int {
        if (atkT2 in 0 until TYPE_COUNT && atkT2 != atkT1) {
            if (effectivenessX4(atkT2, defT1, defT2) > effectivenessX4(atkT1, defT1, defT2)) return atkT2
        }
        return atkT1
    }

    fun specialPower(level: Int): Int = when {
        level <= 15 -> 40
        level <= 35 -> 65
        else -> 85
    }

    fun calcStat(base: Int, gene: Int, level: Int, tr: Int): Int {
        val lv = level.coerceIn(1, 100)
        val iv = ((gene.coerceIn(90, 110) - 90) * 31) / 20
        val ev = (tr.coerceIn(0, 100) * 63) / 100
        return maxOf(5, ((2 * base + iv + ev) * lv) / 100 + 5)
    }

    fun calcMaxHp(baseHp: Int, level: Int): Int {
        val lv = level.coerceIn(1, 100)
        return ((2 * baseHp + 15) * lv) / 100 + lv + 10
    }

    data class HitResult(val dmg: Int, val effX4: Int, val crit: Boolean, val log: String)

    fun calcDamage(
        atkName: String,
        atkLevel: Int,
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
        val moveType = if (isSpecial) bestSpecialType(atkT1, atkT2, defT1, defT2) else 0
        val power = if (isSpecial) specialPower(atkLevel) else 40
        val moveName = if (isSpecial) (PokeTypeUi.fromId(moveType)?.moveName ?: "BLAST") else "TACKLE"
        val effX4 = effectivenessX4(moveType, defT1, defT2)
        if (effX4 == 0) return HitResult(0, 0, false, "$atkName's $moveName: NO EFFECT!")

        val lv = atkLevel.coerceIn(1, 100)
        val ratio = atkVal.toFloat() / maxOf(5, defVal).toFloat()
        var dmg = (((2f * lv / 5f + 2f) * power * ratio) / 50f) + 2f
        if (moveType == atkT1 || (atkT2 in 0 until TYPE_COUNT && moveType == atkT2)) dmg *= 1.5f
        dmg *= effX4 / 4f
        if (defGuarding) dmg *= 0.5f

        val crit = Random.nextInt(16) == 0
        if (crit) dmg *= 1.5f
        dmg *= (85f + Random.nextInt(16)) / 100f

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
