package com.tamapoke.mobile.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.tamapoke.mobile.engine.PetSnapshot
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object WidgetStateStore {
    private const val PREFS_NAME = "tamapoke_phone_widget"
    private const val ICON_FILE = "widget_pet.png"
    private const val MAX_OFFLINE_MIN = 14L * 24L * 60L

    data class WidgetState(
        val valid: Boolean,
        val name: String,
        val level: Int,
        val statusText: String,
        val progress: Int,
        val stepsToday: Int,
        val stepsEnabled: Boolean,
    )

    fun saveSnapshot(context: Context, pet: PetSnapshot, sprite: Bitmap?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("valid", true)
            .putLong("saved_ms", System.currentTimeMillis())
            .putString("name", pet.name)
            .putInt("level", pet.level)
            .putInt("fullness", pet.fullness)
            .putInt("joy", pet.joy)
            .putInt("energy", pet.energy)
            .putInt("hygiene", pet.hygiene)
            .putInt("egg_cracks", pet.eggCracks)
            .putInt("age_min", pet.ageMinutes)
            .putInt("steps_today", pet.stepsToday)
            .putBoolean("steps_on", pet.stepsEnabled)
            .putBoolean("sleeping", pet.sleeping)
            .putBoolean("is_egg", pet.isEgg)
            .putBoolean("awaiting_starter", pet.awaitingStarter)
            .putBoolean("can_evolve", pet.canEvolve)
            .apply()

        val target = File(context.filesDir, ICON_FILE)
        if (sprite == null) {
            if (target.exists()) target.delete()
            return
        }
        val tmp = File(context.filesDir, "$ICON_FILE.tmp")
        try {
            FileOutputStream(tmp).use { out ->
                if (sprite.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    out.flush()
                    if (!tmp.renameTo(target)) tmp.delete()
                }
            }
        } catch (_: IOException) {
            tmp.delete()
        }
    }

    fun loadIcon(context: Context): Bitmap? {
        val file = File(context.filesDir, ICON_FILE)
        return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }

    fun loadProjected(context: Context): WidgetState {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!p.getBoolean("valid", false)) {
            return WidgetState(false, "PokeGatchi", 1, "Tap to choose starter", 100, 0, false)
        }
        val name = p.getString("name", "PokeGatchi") ?: "PokeGatchi"
        var full = p.getInt("fullness", 80)
        var joy = p.getInt("joy", 80)
        var ene = p.getInt("energy", 80)
        var hyg = p.getInt("hygiene", 100)
        val cracks = p.getInt("egg_cracks", 0)
        var ageMin = p.getInt("age_min", 0)
        val stepsToday = p.getInt("steps_today", 0)
        val stepsOn = p.getBoolean("steps_on", false)
        val sleeping = p.getBoolean("sleeping", false)
        val isEgg = p.getBoolean("is_egg", false)
        val awaiting = p.getBoolean("awaiting_starter", false)
        val canEvo = p.getBoolean("can_evolve", false)
        val savedMs = p.getLong("saved_ms", 0L)

        val elapsed = minOf(MAX_OFFLINE_MIN, if (savedMs > 0L) maxOf(0L, (System.currentTimeMillis() - savedMs) / 60_000L) else 0L)
        if (!awaiting && elapsed >= 2L) {
            ageMin += elapsed.toInt()
            if (!isEgg) {
                if (sleeping) {
                    ene = minOf(100, ene + minOf(100L, elapsed * 6L).toInt())
                    full = dropTo(full, (elapsed / 2L).toInt(), 30)
                    joy = dropTo(joy, (elapsed / 2L).toInt(), 35)
                    hyg = dropTo(hyg, (elapsed / 3L).toInt(), 45)
                } else {
                    full = dropTo(full, minOf(200L, elapsed * 2L).toInt(), 15)
                    ene = dropTo(ene, minOf(100L, elapsed).toInt(), 15)
                    hyg = dropTo(hyg, minOf(100L, elapsed).toInt(), 15)
                    joy = dropTo(joy, minOf(100L, elapsed).toInt(), 15)
                }
            }
        }
        val level = minOf(999, 1 + ageMin / 60)
        val low = minOf(full, joy, ene, hyg)
        val status = when {
            awaiting -> "Choose your starter"
            isEgg -> "Egg ($cracks/3 cracks)"
            canEvo -> "Ready to evolve!"
            sleeping -> "Sleeping • Energy $ene%"
            low <= 30 -> "Needs care ($low%)"
            else -> "Feeling good • $low%"
        }
        val prog = when {
            awaiting -> 0
            isEgg -> minOf(100, cracks * 100 / 3)
            sleeping -> ene
            else -> low
        }
        return WidgetState(true, name, level, status, prog, stepsToday, stepsOn)
    }

    private fun dropTo(v: Int, d: Int, floor: Int): Int =
        if (v <= floor || d <= 0) v else maxOf(floor, v - d)
}
