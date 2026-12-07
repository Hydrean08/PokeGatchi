package com.tamapoke.watch;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public final class ComplicationStateStore {
    private static final String PREFS_NAME = "tamapoke_complication";
    private static final String ICON_FILENAME = "complication_pet.png";
    private static final long MAX_OFFLINE_MIN = 14L * 24L * 60L;
    private static final int MINUTES_PER_LEVEL = 60;
    private static final int FAREWELL_AGE_MIN = 3 * 24 * 60;

    public static final int FLAG_SLEEPING = 1 << 0;
    public static final int FLAG_IS_EGG = 1 << 1;
    public static final int FLAG_AWAITING_STARTER = 1 << 2;
    public static final int FLAG_SHINY = 1 << 3;
    public static final int FLAG_CAN_EVOLVE = 1 << 4;
    public static final int FLAG_CAN_FAREWELL = 1 << 5;
    public static final int FLAG_STEPS_ENABLED = 1 << 6;
    public static final int FLAG_EVOLVES_POSSIBLE = 1 << 7;

    public static final class State {
        public final boolean valid;
        public final String petName;
        public final int level;
        public final int fullness;
        public final int joy;
        public final int energy;
        public final int hygiene;
        public final int eggCracks;
        public final int stepsToday;
        public final boolean sleeping;
        public final boolean isEgg;
        public final boolean awaitingStarter;
        public final boolean shiny;
        public final boolean evolveReady;
        public final boolean farewellReady;
        public final boolean stepsEnabled;

        public State(boolean valid, String petName, int level, int fullness, int joy, int energy,
                     int hygiene, int eggCracks, int stepsToday, boolean sleeping, boolean isEgg,
                     boolean awaitingStarter, boolean shiny, boolean evolveReady,
                     boolean farewellReady, boolean stepsEnabled) {
            this.valid = valid;
            this.petName = petName;
            this.level = level;
            this.fullness = fullness;
            this.joy = joy;
            this.energy = energy;
            this.hygiene = hygiene;
            this.eggCracks = eggCracks;
            this.stepsToday = stepsToday;
            this.sleeping = sleeping;
            this.isEgg = isEgg;
            this.awaitingStarter = awaitingStarter;
            this.shiny = shiny;
            this.evolveReady = evolveReady;
            this.farewellReady = farewellReady;
            this.stepsEnabled = stepsEnabled;
        }

        public int lowestStat() {
            return Math.min(Math.min(fullness, joy), Math.min(energy, hygiene));
        }

        public int gaugePercent() {
            if (awaitingStarter) return 0;
            if (isEgg) return Math.min(100, (eggCracks * 100) / 3);
            return sleeping ? energy : lowestStat();
        }
    }

    private ComplicationStateStore() {
    }

    public static void saveSnapshot(Context context, int[] snap, String petName) {
        if (snap == null || snap.length < 11) return;
        String safeName = (petName != null && !petName.isEmpty()) ? petName : "PokeGatchi";
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean("valid", true)
                .putLong("saved_ms", System.currentTimeMillis())
                .putString("name", safeName)
                .putInt("species_id", snap[0])
                .putInt("level", snap[1])
                .putInt("fullness", snap[2])
                .putInt("joy", snap[3])
                .putInt("energy", snap[4])
                .putInt("hygiene", snap[5])
                .putInt("egg_cracks", snap[6])
                .putInt("flags", snap[7])
                .putInt("age_min", snap[8])
                .putInt("evo_target_min", snap[9])
                .putInt("steps_today", snap[10])
                .apply();
    }

    public static void savePetIcon(Context context, int[] argbPixels, int size) {
        File target = new File(context.getFilesDir(), ICON_FILENAME);
        if (argbPixels == null || size <= 0 || argbPixels.length < size * size) {
            if (target.exists()) target.delete();
            return;
        }
        Bitmap bmp = Bitmap.createBitmap(argbPixels, size, size, Bitmap.Config.ARGB_8888);
        File tmp = new File(context.getFilesDir(), ICON_FILENAME + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            if (bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                out.flush();
                if (!tmp.renameTo(target)) tmp.delete();
            }
        } catch (IOException ignored) {
            tmp.delete();
        } finally {
            bmp.recycle();
        }
    }

    public static Bitmap loadPetIcon(Context context) {
        File file = new File(context.getFilesDir(), ICON_FILENAME);
        if (!file.exists()) return null;
        return BitmapFactory.decodeFile(file.getAbsolutePath());
    }

    public static State loadProjectedState(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!p.getBoolean("valid", false)) {
            return new State(false, "PokeGatchi", 1, 80, 80, 80, 100, 0, 0,
                    false, false, true, false, false, false, false);
        }
        String name = p.getString("name", "PokeGatchi");
        int fullness = p.getInt("fullness", 80);
        int joy = p.getInt("joy", 80);
        int energy = p.getInt("energy", 80);
        int hygiene = p.getInt("hygiene", 100);
        int eggCracks = p.getInt("egg_cracks", 0);
        int flags = p.getInt("flags", 0);
        int ageMin = p.getInt("age_min", 0);
        int evoTargetMin = p.getInt("evo_target_min", -1);
        int stepsToday = p.getInt("steps_today", 0);
        long savedMs = p.getLong("saved_ms", 0L);

        boolean sleeping = (flags & FLAG_SLEEPING) != 0;
        boolean isEgg = (flags & FLAG_IS_EGG) != 0;
        boolean awaitingStarter = (flags & FLAG_AWAITING_STARTER) != 0;
        boolean shiny = (flags & FLAG_SHINY) != 0;
        boolean canEvo = (flags & FLAG_CAN_EVOLVE) != 0;
        boolean canFar = (flags & FLAG_CAN_FAREWELL) != 0;
        boolean stepsOn = (flags & FLAG_STEPS_ENABLED) != 0;
        boolean evolvesPossible = (flags & FLAG_EVOLVES_POSSIBLE) != 0;

        long elapsedMin = savedMs > 0 ? Math.max(0L, (System.currentTimeMillis() - savedMs) / 60_000L) : 0L;
        if (elapsedMin > MAX_OFFLINE_MIN) elapsedMin = MAX_OFFLINE_MIN;

        if (!awaitingStarter && elapsedMin >= 2L) {
            ageMin += (int) elapsedMin;
            if (!isEgg) {
                if (sleeping) {
                    energy = Math.min(100, energy + (int) Math.min(100L, elapsedMin * 6L));
                    fullness = dropTo(fullness, (int) (elapsedMin / 2L), 30);
                    joy = dropTo(joy, (int) (elapsedMin / 2L), 35);
                    hygiene = dropTo(hygiene, (int) (elapsedMin / 3L), 45);
                } else {
                    fullness = dropTo(fullness, (int) Math.min(200L, elapsedMin * 2L), 15);
                    energy = dropTo(energy, (int) Math.min(100L, elapsedMin), 15);
                    hygiene = dropTo(hygiene, (int) Math.min(100L, elapsedMin), 15);
                    joy = dropTo(joy, (int) Math.min(100L, elapsedMin), 15);
                }
            }
        }

        int level = Math.min(999, 1 + ageMin / MINUTES_PER_LEVEL);
        int lowest = Math.min(Math.min(fullness, joy), Math.min(energy, hygiene));
        boolean evolveReady = canEvo || (!isEgg && !sleeping && evolvesPossible
                && evoTargetMin >= 0 && ageMin >= evoTargetMin && lowest >= 40);
        boolean farewellReady = canFar || (!isEgg && !sleeping && !evolvesPossible
                && ageMin >= FAREWELL_AGE_MIN);

        return new State(true, name, level, fullness, joy, energy, hygiene, eggCracks, stepsToday,
                sleeping, isEgg, awaitingStarter, shiny, evolveReady, farewellReady, stepsOn);
    }

    private static int dropTo(int value, int delta, int floor) {
        if (value <= floor || delta <= 0) return value;
        return Math.max(floor, value - delta);
    }
}
