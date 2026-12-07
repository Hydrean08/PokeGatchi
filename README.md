# PokeGatchi for Wear OS & Android Phone

Standalone Wear OS & Android Phone virtual-pet companion based on **[socquique/TamaPoke](https://github.com/socquique/TamaPoke)** — raise, evolve, catch, trade, and battle **386 Pokémon across Kanto, Johto, and Hoenn** (plus shinies) on your Wear OS smartwatch or Android phone.

Runs the C++17 game engine, bundled Kanto + optional Johto/Hoenn animated sprite packs from [PMD SpriteCollab](https://github.com/PMDCollab/SpriteCollab), 9 languages, 18-type matchup battles & 24 League Gyms, 2-player LAN/Bluetooth battles & trading, live weather/seasonal holidays, and 16 kHz square-wave sound synth natively via Android NDK.

- **Wear OS (`:app`):** Tested on Samsung Galaxy Watch 7 (44mm, Wear OS 6 / Android 16) · Wear OS 3.0+ (`minSdk 30`)
- **Android Phone (`:mobile`):** Full portrait Jetpack Compose UI, Home Screen Widget, Wear Data Layer watch sync, and 2-player LAN / Bluetooth battles · Android 8.0+ (`minSdk 26`)

---

## Install on Android Phone

1. Download **`PokeGatchi-Phone-*.apk`** from the **[Releases](../../releases)** page onto your Android phone.
2. Tap the APK to install (allow **Install unknown apps** if prompted), or via ADB: `adb install -r PokeGatchi-Phone-*.apk`.
3. **Home Screen Widget:** Long-press your phone home screen → **Widgets** → **PokeGatchi Partner** to display your Pokémon's sprite, level, status bar, and daily steps.

### Phone App Features
- **Home, Weather & Holidays:** Real-time day/night & sunrise/sunset habitat synced with Open-Meteo **Live Weather** (rain/snow/fog/thunderstorms, temperature badge, type weather moods), **Seasonal Holidays** (8 calendar events), tap-to-sweep poop with broom FX, Egg Region Picker (`Kanto`/`Johto`/`Hoenn`/`All`), Daily Step Goals (`500`/`2K`/`5K`), **Memory Match** + Ball Juggle + Punching Bag minigames, **Pokémon Box (36 slots)** with 3-day Farewell archiving & partner swap, and **Trainer Profile (30 Medals & 24 Badges)**.
- **Battle, Catch & Link Trade:** 18-type matchup arena (`Dark`/`Steel`/`Fairy` included), Wild Battle **Catch to Box**, **24 League Gyms** (Kanto, Johto, Hoenn), plus **LAN Wi-Fi** and **Bluetooth** 2-player link battles and **2-Player Link Trading**.
- **Pokédex (386 Species):** Filterable Kanto/Johto/Hoenn grid with Up to 3 **Favorite** eggshelf pins, thumbnails, silhouettes, stats, and shiny toggle.
- **Settings, Region Packs & Watch Sync:** Live Weather city picker, on-demand **Johto & Hoenn Sprite Pack** downloads + Wear transfer to Watch, Step Counter, Care Alerts, Sound, 9 languages, Wear Data Layer sync, and in-app Phone & Watch APK updates.

---

## Install on Your Watch (No Coding Required)

Download the latest `.apk` from the **[Releases](../../releases)** page, then install it using either your Android phone or a PC.

### Option A: From Your Android Phone (Easiest)

1. Download the APK (`PokeGatchi-WearOS-*.apk`) onto your phone.
2. On your watch, enable **Developer options**:
   - **Settings → About watch → Software information** → tap **Software version** 7 times until Developer mode turns on.
3. On your watch, enable **ADB debugging** and **Wireless debugging**:
   - **Settings → Developer options → ADB debugging** (ON)
   - **Settings → Developer options → Wireless debugging** (ON, make sure watch is on the same Wi-Fi as your phone)
38. 4. Use a Wear OS sideloading app on your phone (such as **Wear Installer 2** or **Bugjaeger**) to pair with your watch's Wireless debugging IP/port/code and send the APK.
39.    - *(Optional, recommended)* If using **Bugjaeger**, open its **Shell** tab while still connected and run once so future phone-to-watch updates work without ADB:
40.      ```bash
41.      appops set com.pokegatchi.app REQUEST_INSTALL_PACKAGES allow
42.      ```
43. 5. Turn off **Wireless debugging** afterward to save battery.
44.
45. ### Option B: From a PC / Mac / Linux via ADB
46.
47. 1. Install [Android Platform Tools (`adb`)](https://developer.android.com/tools/releases/platform-tools).
48. 2. Enable **Developer options → ADB debugging → Wireless debugging** on your watch (on the same Wi-Fi network as your computer).
49. 3. Tap **Pair new device** on the watch, then run:
50.    ```bash
51.    adb pair <watch-ip>:<pairing-port> <6-digit-code>
52.    adb connect <watch-ip>:<wireless-debugging-port>
53.    adb install -r PokeGatchi-WearOS-*.apk
54.    adb shell appops set com.pokegatchi.app REQUEST_INSTALL_PACKAGES allow
55.    ```
56.    *(Use the port shown on the main **Wireless debugging** screen for `adb connect`, which differs from the pairing port. The `appops` line grants one-time install permission so future releases can be pushed straight from the phone app without turning ADB back on.)*
57. 4. Turn off **Wireless debugging** on the watch afterward to save battery.
58.
59. ### Updating the Watch from Your Phone
60.
61. After installing once on both your phone and watch, future releases can be pushed over Wear Data Layer Bluetooth without ADB:
62. 1. On your phone, open **Settings → App Update → Check**, then tap **Push Latest Update to Watch** (keeps phone and watch nearby for the ~4–5 min Bluetooth transfer).
63. 2. On your watch, tap the **PokeGatchi update ready** notification (or open PokeGatchi on the watch) to confirm the update prompt.
64.    - *(Note: If your watch did not get the one-time `appops` command above and hides the "Install unknown apps" setting, run `adb shell appops set com.pokegatchi.app REQUEST_INSTALL_PACKAGES allow` once and retry.)*

---

## Controls

| Input | Action |
|---|---|
| **Tap** | Hatch egg, pet creature, press bottom icons (Feed / Play / Sleep Light / Bath), navigate menus |
| **Swipe left / right** | Open Pokédex gallery; flip pages in gallery & stat card |
| **Swipe up** | Open Stat Card (Profile / Battle / Medals / Progress & Steps; tap name on Profile to rename) |
| **Swipe down** | Open Settings (Clock, Sound, Brightness, 9 UI languages, **Steps** toggle, **Alerts** toggle) |
| **Long press (3s)** on creature | Release dialog |
| **Watch Back button** | Close active overlay/minigame/gallery, or save & exit from main screen |
| **Touch / rotary bezel** | Flip pages in Pokédex gallery and Stat Card |

> **Battery & offline progress:** Closing the app or letting the watch screen sleep pauses active decay and saves your timestamp. When you reopen PokeGatchi, `syncClock()` catches up age, energy recovery during sleep, and gentle offline decay (up to 2 weeks, floored so your Pokémon won't run away while the app is closed).

---

## Steps & Notifications (Optional Wear OS Extras)

Both features are **off by default** and can be toggled independently in **Settings** (swipe down from the main screen → tap **STEPS** or **ALERTS**). Turning a toggle on prompts for its Wear OS permission (`Physical activity` for Steps, `Notifications` for Alerts). Turning it off immediately stops tracking or cancels scheduled alerts.

### Step Counter
- **How it works:** Reads the watch's hardware step counter (`Sensor.TYPE_STEP_COUNTER`) whenever you open PokeGatchi and while the app is on screen, then unregisters when you leave — **no background sensor drain**. Steps walked while the app is closed are applied automatically the next time you open it (reboot-safe, and leftover partial steps carry over between opens).
- **How steps affect your Pokémon:**
  - **Eggs:** Every **100 steps** cracks the egg (**300 steps** hatches it; any leftover steps carry over to the hatched Pokémon).
  - **Every 100 steps (awake):** Burns **−2 Weight**, adds **+2 Joy**, and grants **+2 minutes of bonus XP/age** (3,000 steps = +1 bonus level).
  - **Every 500 steps (awake):** Grants **+1 Speed (`SPD`) training**, **+1 Bond** (respecting the daily cap), and counts toward your **daily care streak**.
  - **While sleeping:** Steps are still added to your daily total without waking your Pokémon or draining Energy.
  - **Where to see them:** Today's step count is displayed on **Stat Card → Page 4 (Progress)**.

### Notifications (Alerts)
- **How it works:** Instead of running a battery-draining background service, PokeGatchi calculates upcoming milestones from your Pokémon's saved state when you close or minimize the app and schedules lightweight local watch notifications via `AlarmManager` (`setAndAllowWhileIdle`). Pending alerts automatically survive a watch reboot and are cleared as soon as you reopen the app.
- **What triggers a notification:**
  - **Needs care:** When Hunger, Joy, Energy, or Hygiene is projected to drop to `30` or below while awake (minimum 15-minute cooldown after closing).
  - **Fully rested:** When a sleeping Pokémon recovers Energy to `100` (minimum 10-minute delay).
  - **Ready to evolve:** When your Pokémon reaches its required evolution level (including any delay from care slip-ups).
  - **Ready for farewell:** When a final-form Pokémon reaches 3 days of age.
  - **Egg ready to hatch:** When an unhatched egg reaches 3 minutes.
- **Note:** Because alerts use battery-friendly Doze-safe alarms, delivery may shift by a few minutes when the watch is idle. Offline care rules remain forgiving (stats floor at 15 while closed so your Pokémon will not run away).

### Watch Face Complications
- **How to add them:** Long-press your regular watch face → **Customize** → tap any complication slot → choose under **PokeGatchi**:
  - **PokeGatchi Sprite (`SMALL_IMAGE`):** Displays your active Pokémon's full-color pixel-art sprite (or egg) front and center inside any circle or icon slot, switching to a monochrome Pokéball in Always-On Display (Ambient) mode.
  - **PokeGatchi Partner (`RANGED_VALUE`, `SHORT_TEXT`, `LONG_TEXT`, `SMALL_IMAGE`):** Shows your Pokémon's icon + level/status (`Lv.12`, `ZZZ`, `EVO!`, `EGG`, or `!20%` when hungry) with a stat/energy gauge on ranged slots, or a full status line with daily steps on wide `LONG_TEXT` slots.
- **Tap action:** Tapping either complication opens PokeGatchi directly.
- **How they stay updated:** Saves a lightweight snapshot and 64×64 sprite icon whenever you leave PokeGatchi (and triggers an immediate refresh), then projects offline stat changes every 15 minutes without waking the game engine or draining battery.

### Solo Battles (Gen-1 Type Matchups)
- **How to battle:** Swipe up to open the **Stat Card** → swipe to **Page 2 (Battle)** → tap **BATTLE!** (requires your Pokémon to be awake with at least 10 Energy).
- **Moves & Strategy:** Uses your Pokémon's real trained `ATK`, `DEF`, `SPD`, and authentic **Gen-1 dual types** for all 151 species (15 types, `0×` / `0.5×` / `1×` / `2×` / `4×` effectiveness + `1.5×` STAB + Speed-based turn order & crits):
  - **TACKLE:** Reliable Normal attack that builds **+1 Charge** (up to 3).
  - **Type Move** (e.g., `FLAME`, `WAVE`, `SPARK`, `VINE`): Powerful primary-type signature attack with STAB and full type matchups (costs 1 Charge; you start with 2).
  - **GUARD:** Halves incoming damage for the turn, restores **+10% HP**, and builds **+1 Charge**.
  - **RUN:** Exit battle cleanly anytime (Watch Back button also exits).
- **Boss Challengers & Rewards:** Every **5th win in a streak** spawns a tougher **BOSS** challenger (with boosted shiny odds). Winning grants **+10 XP** (`+25 XP` Boss), **+2 ATK** (`+3 ATK` Boss), **+1 DEF**, **+15 Joy**, **+2 Bond** (`+4` Boss), burns Weight, and tracks your total wins and best win streak. Losing resets your streak but still awards consolation `+4 XP` and `+1 DEF` — your Pokémon is never lost.

### Watch ↔ Phone Sync (Wear Data Layer)
- Install matching **`com.pokegatchi.app`** builds on both your Wear OS watch (`:app`) and Android phone (`:mobile`).
- Both apps sync `/pokegatchi/save` automatically on pause/resume and in the background via `WearableListenerService`, or on demand from Phone **Settings → Sync Now**.
- Merging preserves unlocked Pokédex/shiny flags (`OR`), lifetime records and step high-scores (`max()`), adopts whichever side has the newer active Pokémon state, and keeps device-local audio/step/notification preferences separate.

### 2-Player Link Battles (Phone LAN Wi-Fi & Bluetooth)
- Open **Battle** on two phones and choose **LAN Wi-Fi** (same local network via `NsdManager` + TCP, with manual IP fallback) or **Bluetooth** (paired devices via RFCOMM).
- One player taps **Host** and the other taps **Scan & Join**. Turns resolve authoritatively on the host using real stats, charges, and Gen-1 dual-type matchups, then record wins/losses and XP directly to your save and sync back to your watch.

---

## Build from Source

Requires JDK 17 and Android SDK (`platforms;android-35`, `ndk;27.1.12297006`, `cmake;3.22.1`):

```bash
./gradlew :app:assembleDebug :mobile:assembleDebug
# Watch APK: app/build/outputs/apk/debug/app-debug.apk
# Phone APK: mobile/build/outputs/apk/debug/mobile-debug.apk
```

Host shim tests (runs on Linux/macOS with `g++`):

```bash
make -C tests_host
```

---

## Credits & License

- **Original project:** [socquique/TamaPoke](https://github.com/socquique/TamaPoke)
- **Sprites:** [PMDCollab/SpriteCollab](https://github.com/PMDCollab/SpriteCollab) (CC BY-NC 4.0)
- **Stats & localized names:** [PokéAPI](https://pokeapi.co)
- **Font table:** Classic 5×7 CP437 font from [moononournation/Arduino_GFX](https://github.com/moononournation/Arduino_GFX)

Source code is licensed under **[CC BY-NC-SA 4.0](LICENSE)** (personal, non-commercial use only; forks must keep the same license). Pokémon names and sprites are © Nintendo / Game Freak / The Pokémon Company. This is an unofficial non-commercial fan project.
