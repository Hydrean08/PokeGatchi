# PokeGatchi for Wear OS & Android Phone

Standalone Wear OS & Android Phone virtual-pet companion based on **[socquique/TamaPoke](https://github.com/socquique/TamaPoke)** — raise, evolve, catch, trade, and battle **386 Pokémon across Kanto, Johto, and Hoenn** (plus shinies) on your Wear OS smartwatch or Android phone.

Runs the C++17 game engine, bundled Kanto + optional Johto/Hoenn animated sprite packs from [PMD SpriteCollab](https://github.com/PMDCollab/SpriteCollab), 9 languages, 18-type matchup battles & 24 League Gyms, Poké/Great/Ultra/Shiny Ball wild catching with time/weather spawns, 2-player LAN/Bluetooth battles & trading, live weather/seasonal holidays, and 16 kHz square-wave sound synth natively via Android NDK.

- **Wear OS (`:app`):** Tested on Samsung Galaxy Watch 7 (44mm, Wear OS 6 / Android 16) · Wear OS 3.0+ (`minSdk 30`)
- **Android Phone (`:mobile`):** Full portrait Jetpack Compose UI, Home Screen Widget, Wear Data Layer watch sync, and 2-player LAN / Bluetooth battles & trading · Android 8.0+ (`minSdk 26`)

---

## Install on Android Phone

1. Download **`PokeGatchi-Phone-*.apk`** from the **[Releases](../../releases)** page onto your Android phone.
2. Tap the APK to install (allow **Install unknown apps** if prompted), or via ADB: `adb install -r PokeGatchi-Phone-*.apk`.
3. **Home Screen Widget:** Long-press your phone home screen → **Widgets** → **PokeGatchi Partner** to display your Pokémon's sprite, level, status bar, and daily steps.
4. **In-App Updates:** Open **Settings → App Update → Check Update** anytime to pull the latest Phone and Watch releases directly inside the app.

---

## Install on Your Watch (No Coding Required)

Download `PokeGatchi-WearOS-*.apk` from the **[Releases](../../releases)** page, then install it using either your Android phone or a PC.

### Option A: From Your Android Phone (Easiest)

1. Download **`PokeGatchi-WearOS-*.apk`** onto your phone.
2. On your watch, enable **Developer options**: **Settings → About watch → Software information** → tap **Software version** 7 times.
3. On your watch, enable **ADB debugging** and **Wireless debugging** under **Settings → Developer options** (same Wi-Fi as your phone).
4. Use a Wear OS sideloading app on your phone (such as **Wear Installer 2** or **Bugjaeger**) to pair with your watch and send the APK.
   - *(Optional, recommended)* In **Bugjaeger → Shell**, run once so future phone-to-watch updates install without ADB:
     ```bash
     appops set com.pokegatchi.app REQUEST_INSTALL_PACKAGES allow
     ```
5. Turn off **Wireless debugging** afterward to save battery.

### Option B: From a PC / Mac / Linux via ADB

```bash
adb pair <watch-ip>:<pairing-port> <6-digit-code>
adb connect <watch-ip>:<wireless-debugging-port>
adb install -r PokeGatchi-WearOS-*.apk
adb shell appops set com.pokegatchi.app REQUEST_INSTALL_PACKAGES allow
```

### Updating the Watch from Your Phone

After installing once on both your phone and watch:
1. Open Phone **Settings → App Update → Check Update**, then tap **Push Latest Update to Watch** (keeps phone and watch nearby during transfer).
2. On your watch, tap the **PokeGatchi update ready** notification (or open PokeGatchi) and confirm install.

---

## How PokeGatchi Works

### 1. Lifecycle, Hatching & Daily Care
- **First Partner & Eggs:** Your very first egg lets you choose a classic Kanto starter (`Bulbasaur`, `Charmander`, or `Squirtle`). Every egg afterward is rolled across **Common**, **Rare**, and **Legendary** tiers (Legendaries unlock once you register 25+ Pokédex entries; **Favorite** up to 3 species in the Pokédex for a **25% egg roll chance** toward those lines).
- **Egg Region Picker:** Before tapping an egg open, pick **Kanto (#1–151)**, **Johto (#152–251)**, **Hoenn (#252–386)**, or **All** (from the Egg view on Phone or Watch).
- **Hatching:** Tap the egg **3 times**, walk **300 steps**, or wait **3 minutes**. Base shiny egg odds are **1/48** (`1/24` after a 3-day Farewell), improving with care streak and bond down to **1/8**.
- **Needs (`0–100`):** Keep **Food**, **Joy**, **Energy**, and **Hygiene** healthy. Each species also has a hidden **Favorite Berry** (Red, Blue, or Green) that restores extra Food + Joy and reveals itself on the profile once found.
- **Poop Sweep & Sleep:** Tap pixel poop piles directly to sweep them with a broom (`+20` Hygiene, `+1` Bond) or hit **Clean** for a full bath. Putting your partner to **Sleep** recovers Energy fast and slows stat decay ~4×.
- **Care Slip-ups & Offline Grace:** Letting any stat hit `≤ 10` logs a care slip-up (delaying evolution by `+1` level per slip-up); all four stats at `0` for 1 hour triggers a sad **Runaway** CTA. When the app is closed, stats gently floor at `15` so your Pokémon will never run away offline.
- **Evolution, Stones, Trade Evos & 3-Day Farewell:** Once your Pokémon reaches its evolution level (`+ care slip-ups`) with all stats `≥ 40`, tap **EVOLVE!** (or **Keep form** to postpone). Stone-based lines (`Pikachu`, `Growlithe`, `Vulpix`, `Poliwhirl`, `Gloom`, `Eevee`, etc.) can also evolve anytime using **Fire, Water, Thunder, Leaf, or Moon/Sun Stones** from the Poké Mart, while trade-evolution species (`Kadabra`, `Machoke`, `Graveler`, `Haunter`, `Onix`, `Scyther`, `Seadra`, `Porygon`, `Poliwhirl`, `Slowpoke`) evolve automatically after a **2P Link Trade** (or solo with a **Link Cable**). Final-form Pokémon aged **3+ days** can trigger a **Farewell** (sending them into your **Box**, blessing your next egg, and awarding `+1` Shiny Ball) — or choose **Stay together** to raise them indefinitely.

### 2. Minigames, Training & Step Goals
- **Ball Juggle (`Play → Ball`):** Physics-based juggling minigame that burns Weight, boosts **Joy**, raises **Bond**, and trains **SPD EVs** (`+score/5`, max `100`).
- **Memory Match (`Play → Match`):** 12-card (6-pair), 60-second Pokédex card-matching game that boosts **Joy**, raises **Bond**, and trains **DEF EVs** (`+pairs +2` on clear).
- **Punching Bag (`TRAIN`):** 10-second tap blitz that trains **ATK EVs** (`+hits/4`, up to `+18`/session) and burns Weight. *(12 consecutive well-cared hours also grant `+1 DEF EV` automatically.)*
- **Vitamins & Rare Candy (`Feed`):** Earnable stat boosters capped in your bag — **Protein** (`+10 ATK EV`, cap `10`), **Iron** (`+10 DEF EV`, cap `10`), **Carbos** (`+10 SPD EV`, cap `10`), and **Rare Candy** (`+1 Level`, cap `5`) — awarded from Gym wins, Boss streaks, 7-day care streaks, and `2K`/`5K` daily step goals. EVs (`0–100`) scale into live battle stats (`0–63` bonus at Lv.100).
- **Poké Dollars (`₽`) & Poké Mart (`Home` / `Battle`):** Earn **Poké Dollars** from daily care (`+₽150`), minigames, wild wins (`+₽60`), Bosses (`+₽200`), Gyms (`+₽250–500`), Elite Four Champions (`+₽2,000`), and step milestones. Spend `₽` in the 4-tab **Poké Mart** on Poké/Great/Ultra Balls, **Hyper Potions**, Vitamins, Rare Candy, **Evolution Stones**, **Link Cables**, and **Held Gear** (**Leftovers**, **Quick Claw**, **Focus Sash**, **Scope Lens**, **Choice Band**).
- **Step Counter & Daily Step Goals (`500` / `2K` / `5K`):** Uses `Sensor.TYPE_STEP_COUNTER` only when opened/foregrounded (zero background battery drain). Every **100 steps** cracks eggs (`300` hatches) or burns `-2` Weight, `+2` Joy, `+2m` age; every **500 steps** grants `+1 SPD` + `+1 Bond`. Crossing **500 / 2,000 / 5,000** daily steps unlocks milestone Joy, Bond, XP, and Poké/Great/Ultra Balls.

### 3. Battle Arena, 24 Gyms, Poké Balls & Wild Catching
- **18-Type Matchup Arena, Statuses & Held Gear:** Mainline level-scaled `HP / ATK / DEF / SPD` stats and damage math (`(2*Lv/5 + 2) * Power`), tiered Special power by level (`40`/`65`/`85`), automatic best-STAB type pick, `0×`–`4×` effectiveness across all 18 types, ~20% status procs on Specials (**Burn**, **Paralyze**, **Poison**, **Freeze**, **Sleep** with type immunities), **Held Gear** (**Leftovers**, **Quick Claw**, **Focus Sash**, **Scope Lens**, **Choice Band**), and **Hyper Potions** alongside `TACKLE` / `GUARD`.
- **Dynamic Biomes & Live Weather Wild Spawns:** Phone solo and 2P Link battle arenas render animated habitat biomes matching the foe/partner species, local clock, live Open-Meteo weather, and seasonal holidays. Wild spawns weight ~70% toward matching weather/time types (non-Boss `Ghost`/`Dark` only appear at Night or in Fog). Boss challengers appear every **5-win streak**.
- **Wild Shiny Odds:** **1/128** in normal wild battles and **1/32** on Boss encounters.
- **Poké Ball Inventory & Catch Rates (1 throw per wild victory; breaks out = flees; a small Pokéball icon marks wild species already in your Pokédex; tap the top Info button on Phone anytime for the full in-app guide):**

| Ball | Bag Cap | Effect | How to Earn |
|---|---|---|---|
| **Poké Ball** | 15 | **1.0×** (`55%` Common / `28%` Rare-Mid / `12%` Final / `5%` Boss-Leg) | `+3` Daily first care, `+1` every 3 wild wins, minigames (`10+` Juggle / `Match` clear / `25+` Bag hits), `+1` at `500` steps |
| **Great Ball** | 10 | **1.6×** catch multiplier (`~88%` Common / `~44%` Mid / `~19%` Final) | `+1` Wild Boss win, `+1` Gym rematch, `+1` at `2,000` steps |
| **Ultra Ball** | 5 | **2.3×** catch multiplier (`90%` cap / `~64%` Mid / `~27%` Final) | `+2` New Gym Badge, `+1` at `5,000` steps |
| **Shiny Ball** | 3 | **100% guaranteed catch** on Shiny Pokémon *(Shiny-only)* | `+1` 3-Day Farewell, `+1` every 7-day Streak, `+1` completing any 8-Badge League |

*(Gym Badges also grant up to `+5%` bonus catch rate; regular catches cap at `90%`.)*
- **24 League Gyms, Elite Four & Champion Ribbon:** Challenge **Brock → Giovanni (Kanto)**, **Falkner → Clair (Johto)**, and **Roxanne → Wallace (Hoenn)** for all **24 Badges**. Clearing all 8 Badges in a region unlocks its **5-round Elite Four & Champion** endurance gauntlet (with HP/status carry-over) awarding the **Champion Ribbon**, `+₽2,000`, `+1 Shiny Ball`, and `+1 Rare Candy`. Track 30 lifetime achievements in **Trainer Profile** (and Watch Stat Card Page 3).

### 4. Pokémon Box, Partner Swap & 2-Player Link Play
- **Pokémon Box (36 Slots):** Stores caught wild Pokémon and 3-day Farewell graduates with their full IVs, training stats, ribbons, Shiny state, and nicknames. Swap any Box Pokémon into the active slot anytime from Watch (`BOX` on Stat Card Page 0) or Phone (**Box**), or release duplicates.
- **2-Player Link Battles & Link Trades (Phone):** Over the same Wi-Fi LAN (`NsdManager` + TCP or manual IP) or paired **Bluetooth** RFCOMM, host or join a friend for turn-based PvP battles (with status effects, Held Gear, and optional **Flat Lv.50 Rules**) or trade any of all **386** active/Box Pokémon directly across devices (triggering automatic **Trade Evolutions**).

### 5. Live Weather, Seasonal Holidays & 386 Region Sprite Packs
- **Live Weather & Type Moods:** Enter any City/ZIP under **Phone Settings → Live Weather** (powered by keyless Open-Meteo). Syncs real sunrise/sunset times, rain/snow/fog/thunderstorm visuals, temperature pill, and weather moods to your Watch (`Fire` loves warm sun, `Water`/`Grass` love rain, `Ice` loves snow, `Electric` loves storms — loved weather halves Joy drain!).
- **8 Seasonal Holidays:** Calendar habitat decorations automatically appear around **New Year**, **Valentine's**, **St. Patrick's**, **Easter**, **July 4**, **Halloween**, **Thanksgiving**, and **Christmas**.
- **386 Pokémon & On-Demand Region Sprite Packs:** Kanto (**#1–151**) animated sprites + all **386** Pokédex thumbnails are bundled inside the ~53 MB APKs. Download optional **Johto (#152–251, 28 MB)** and **Hoenn (#252–386, 39 MB)** animated sprite packs in **Phone Settings** and push them straight to your Watch over Bluetooth (`ChannelClient`).

---

## Watch Controls & Extras

| Input | Action |
|---|---|
| **Tap** | Hatch egg / change Egg Region, caress partner, sweep poop, use Feed / Play / Sleep / Clean dock |
| **Swipe left / right** | Open Pokédex gallery (25 pages); flip gallery pages & Stat Card tabs |
| **Swipe up** | Open Stat Card (Profile + Box / Battle + Balls / Trainer / Progress + Step Goals; tap name to rename) |
| **Swipe down** | Open Settings (Clock, Sound, Brightness, 9 languages, **Steps**, **Alerts**) |
| **Long press (3s)** | Release active Pokémon dialog |
| **Back button / Rotary bezel** | Close overlays/minigames or exit cleanly; bezel flips pages |

- **Watch ↔ Phone Sync (`/pokegatchi/save`):** Automatically merges saves via Wear Data Layer (Pokédex bitmasks OR-merged, records `max()`-merged, weather synced by timestamp, live partner taken from most recently mutated device).
- **Watch Face Complications:** Supports **PokeGatchi Sprite** (`SMALL_IMAGE` with Pokéball AOD) and **PokeGatchi Partner** (`RANGED_VALUE`, `SHORT_TEXT`, `LONG_TEXT`).
- **Notifications (Alerts):** Offline battery-safe `AlarmManager` alerts for Care needed, Energy 100%, Ready to evolve, 3-day Farewell ready, and Egg hatching.

---

## Build from Source & Credits

Requires JDK 17 and Android SDK (`platforms;android-35`, `ndk;27.1.12297006`, `cmake;3.22.1`):

```bash
./gradlew :app:assembleDebug :mobile:assembleDebug
make -C tests_host clean all   # host C++ unit & Wear shim tests
```

- **Original project:** [socquique/TamaPoke](https://github.com/socquique/TamaPoke) (with mechanics inspired by `DylanPDao/TamaPoke`, `ShadowEnemyx`, `Dctemy/TamaPoke-Plus`, `LivesAtHome`, `Spocky2024`, and `Mu-Muu`)
- **Sprites:** [PMDCollab/SpriteCollab](https://github.com/PMDCollab/SpriteCollab) (CC BY-NC 4.0)
- **Stats & localized names:** [PokéAPI](https://pokeapi.co) · **Weather:** [Open-Meteo](https://open-meteo.com)
- **Font table:** Classic 5×7 CP437 font from [moononournation/Arduino_GFX](https://github.com/moononournation/Arduino_GFX)

Source code is licensed under **[CC BY-NC-SA 4.0](LICENSE)** (personal, non-commercial use only; forks must keep the same license). Pokémon names and sprites are © Nintendo / Game Freak / The Pokémon Company. This is an unofficial non-commercial fan project.
