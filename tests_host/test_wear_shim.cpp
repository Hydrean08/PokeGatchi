#include "wear_bridge.h"
#include "prefs_sync_merge.h"
#include "Arduino.h"
#include "Preferences.h"
#include "battle.h"
#include "dex.h"
#include "pet.h"
#include "sdmon.h"
#include "types_gen1.h"

extern Pet pet;
extern BattleState battle;

#include <cassert>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <sys/stat.h>
#include <unistd.h>

extern void wearSetAssetsDir(const char *);
extern void startGymBattle(int8_t gymIdx);

namespace {
bool hasNonBlackCenter(const uint16_t *fb, int w, int h) {
  int count = 0;
  for (int y = h / 4; y < (h * 3) / 4; y++) {
    for (int x = w / 4; x < (w * 3) / 4; x++) {
      if (fb[y * w + x] != 0) count++;
    }
  }
  return count > 1000;
}

void writePpm(const char *path, const uint16_t *fb, int w, int h) {
  FILE *f = std::fopen(path, "wb");
  if (!f) return;
  std::fprintf(f, "P6\n%d %d\n255\n", w, h);
  for (int i = 0; i < w * h; i++) {
    uint16_t c = fb[i];
    uint8_t rgb[3] = {
        static_cast<uint8_t>(((c >> 11) & 31) * 255 / 31),
        static_cast<uint8_t>(((c >> 5) & 63) * 255 / 63),
        static_cast<uint8_t>((c & 31) * 255 / 31),
    };
    std::fwrite(rgb, 1, 3, f);
  }
  std::fclose(f);
}

void stepMs(int totalMs, int step = 25) {
  for (int t = 0; t < totalMs; t += step) {
    delay(static_cast<uint32_t>(step));
    wearCoreStep();
  }
}
}  // namespace

int main() {
  char tmpTemplate[] = "./tamapoke_wear_test_XXXXXX";
  char *tmpDir = ::mkdtemp(tmpTemplate);
  assert(tmpDir != nullptr);

  wearCoreInit(tmpDir, "../app/src/main/assets");
  assert(wearCoreWidth() == 466 && wearCoreHeight() == 466);
  assert(wearCoreStep());
  const uint16_t *fb = wearCoreFramebuffer();
  assert(fb != nullptr && hasNonBlackCenter(fb, 466, 466));
  writePpm((std::string(tmpDir) + "/starter.ppm").c_str(), fb, 466, 466);

  // Tap Charmander (second starter row: y around 110 + 78 + 35 = 223, x = 233)
  wearCoreTouch(0, 233, 223);
  stepMs(30);
  wearCoreTouch(1, 233, 223);
  stepMs(150);

  // Tap egg 3 times to hatch Charmander
  for (int i = 0; i < 3; i++) {
    wearCoreTouch(0, 233, 202);
    stepMs(30);
    wearCoreTouch(1, 233, 202);
    stepMs(150);
  }
  writePpm((std::string(tmpDir) + "/hatched.ppm").c_str(), fb, 466, 466);

  // Fast swipe right to open Gallery, then Back button closes Gallery
  wearCoreTouch(0, 80, 233);
  wearCoreTouch(2, 220, 233);
  wearCoreTouch(1, 260, 233);
  stepMs(150);
  assert(wearCoreBackPressed() == true);   // closed Gallery
  assert(wearCoreBackPressed() == false);  // back on main screen -> save & allow exit

  // Swipe down to open Settings, verify toggles start OFF
  assert(!wearStepsEnabled());
  assert(!wearNotifsEnabled());
  wearCoreTouch(0, 233, 80);
  wearCoreTouch(2, 233, 220);
  wearCoreTouch(1, 233, 280);
  stepMs(150);

  // Steps while OFF must be ignored
  wearCoreAddSteps(500);
  assert(wearCoreStepsToday() == 0);

  // Tap STEPS pill (x=140, y=298) and ALERTS pill (x=320, y=298)
  wearCoreTouch(0, 140, 298);
  stepMs(30);
  wearCoreTouch(1, 140, 298);
  stepMs(150);
  assert(wearStepsEnabled());
  assert(!wearNotifsEnabled());

  wearCoreTouch(0, 320, 298);
  stepMs(30);
  wearCoreTouch(1, 320, 298);
  stepMs(150);
  assert(wearStepsEnabled());
  assert(wearNotifsEnabled());
  writePpm((std::string(tmpDir) + "/settings.ppm").c_str(), fb, 466, 466);

  // Close Settings via Back
  assert(wearCoreBackPressed() == true);

  // Steps while ON advance stepsToday and reward stats
  wearCoreAddSteps(500);
  assert(wearCoreStepsToday() == 500);
  wearCoreAddSteps(1500);
  assert(wearCoreStepsToday() == 2000);
  wearCoreAddSteps(3000);
  assert(wearCoreStepsToday() == 5000);

  // Verify notification schedule snapshot for awake Charmander
  WearNotifSnapshot snap{};
  wearCoreGetNotifSnapshot(&snap);
  assert(snap.notifsEnabled == true);
  assert(snap.isActivePet == true);
  assert(snap.minutesToCare >= 15);
  assert(snap.minutesToEvolve > 0);
  assert(std::strcmp(snap.petName, "CHARMANDER") == 0);

  // Verify watch face complication snapshot and 64x64 sprite icon rendering
  WearComplicationSnapshot comp{};
  wearCoreGetComplicationSnapshot(&comp);
  assert(comp.speciesId == 4);
  assert(comp.level >= 1);
  assert(comp.stepsToday == 5000);
  assert((comp.flags & (1 << 6)) != 0);  // stepsEnabled
  assert((comp.flags & (1 << 7)) != 0);  // evolvesPossible
  assert(std::strcmp(comp.petName, "CHARMANDER") == 0);
  uint32_t iconBuf[64 * 64];
  assert(wearCoreRenderPetIcon(iconBuf, 64) == true);
  int opaquePixels = 0;
  for (int i = 0; i < 64 * 64; i++) {
    if ((iconBuf[i] >> 24) == 0xFF) opaquePixels++;
  }
  assert(opaquePixels > 200);

  // Verify Gen-1 type effectiveness chart
  assert(typeEffectivenessX4(T_FIRE, T_GRASS, T_POISON) == 8);       // 2x vs Bulbasaur
  assert(typeEffectivenessX4(T_WATER, T_ROCK, T_GROUND) == 16);      // 4x vs Geodude/Onix
  assert(typeEffectivenessX4(T_ICE, T_DRAGON, T_FLYING) == 16);      // 4x vs Dragonite
  assert(typeEffectivenessX4(T_ELECTRIC, T_GROUND, T_NONE) == 0);    // 0x vs Ground
  assert(typeEffectivenessX4(T_NORMAL, T_GHOST, T_POISON) == 0);     // 0x vs Gengar
  assert(typeEffectivenessX4(T_FIRE, T_WATER, T_NONE) == 2);         // 0.5x vs Squirtle
  assert(typeEffectivenessX4(T_DARK, T_PSYCHIC, T_NONE) == 8);       // 2x vs Psychic
  assert(typeEffectivenessX4(T_DRAGON, T_FAIRY, T_NONE) == 0);       // 0x vs Fairy
  assert(typeEffectivenessX4(T_PSYCHIC, T_DARK, T_NONE) == 0);       // 0x vs Dark
  assert(DEX_COUNT == 386);
  assert(thumbs.get(152) != nullptr && thumbs.get(386) != nullptr);

  // Open Stat Card -> Page 1 (Stats) -> Tap WILD (x=233, y=320) -> Execute Special + Guard -> Back closes Battle
  wearCoreTouch(0, 233, 340);
  wearCoreTouch(2, 233, 180);
  wearCoreTouch(1, 233, 100);
  stepMs(150);
  wearCoreRotary(1);  // Page 1: Battle
  stepMs(150);
  wearCoreTouch(0, 233, 320);  // WILD button
  stepMs(30);
  wearCoreTouch(1, 233, 320);
  stepMs(150);
  assert(battle.gymIndex == -1);
  // Tap Special move (FLAME, x=320, y=334) and advance turn animations
  wearCoreTouch(0, 320, 334);
  stepMs(30);
  wearCoreTouch(1, 320, 334);
  stepMs(1600);
  // Render registered wild foe so drawMiniPokeball executes on Watch framebuffer
  battle.foe.speciesId = 4;  // Charmander (registered starter)
  assert(pet.isRegistered(4));
  stepMs(150);
  // Back button closes Battle cleanly
  assert(wearCoreBackPressed() == true);
  assert(wearCoreBackPressed() == false);

  // Verify Hoenn Gym #17 (Hariyama #297) renders cleanly without Hoenn .bin via thumbs.get(297)
  assert(thumbs.get(297) != nullptr);
  startGymBattle(17);
  assert(battle.gymIndex == 17 && battle.foe.speciesId == 297);
  stepMs(150);
  int hariyamaPixels = 0;
  for (int y = 115; y < 205; y++) {
    for (int x = 290; x < 395; x++) {
      if (fb[y * 466 + x] != 0) hariyamaPixels++;
    }
  }
  assert(hariyamaPixels > 100);
  assert(wearCoreBackPressed() == true);
  assert(wearCoreBackPressed() == false);

  // Test Kanto Gym + Badge + Catch into Box + Trainer Medals
  BoxMon caught{};
  caught.speciesId = 16;
  caught.ageMinutes = 600;
  caught.shiny = 1;
  assert(pet.registerCaughtMon(caught));
  assert(pet.catchCount == 1);
  assert(pet.boxUsed == 1);
  pet.awardGymBadge(0);
  pet.awardGymBadge(23);
  assert((pet.gymBadges & 1u) != 0);
  assert((pet.gymBadges & (1u << 23)) != 0);
  assert((pet.trainerMedals & (1u << 6)) != 0);  // First Catch
  assert((pet.trainerMedals & (1u << 9)) != 0);  // Boulder Badge
  pet.setEggRegion(2);
  assert(pet.eggRegion == 2);
  pet.setEggRegion(0);
  assert(pet.removeBoxSlot(0));

  // Test Ball inventory caps & catch rates + Shiny Ball
  pet.addBalls(BALL_SHINY, 10);
  assert(pet.balls[BALL_SHINY] == BALL_CAPS[BALL_SHINY]);  // capped at 3
  pet.addBalls(BALL_POKE, 50);
  assert(pet.balls[BALL_POKE] == BALL_CAPS[BALL_POKE]);    // capped at 15
  battle.phase = B_VICTORY;
  battle.gymIndex = -1;
  battle.isBoss = false;
  battle.foe.speciesId = 65;  // Alakazam (final evo)
  battle.foe.level = 30;
  battle.foe.shiny = false;
  battle.canCatch = true;
  battle.caught = false;
  assert(battle.catchChancePct(pet, BALL_POKE) <= 15);
  assert(battle.catchChancePct(pet, BALL_SHINY) == 0);
  uint8_t shBefore = pet.balls[BALL_SHINY];
  assert(!battle.tryCatchFoe(pet, BALL_SHINY));            // rejected without consuming
  assert(pet.balls[BALL_SHINY] == shBefore);
  assert(battle.canCatch == true);
  battle.foe.shiny = true;
  assert(battle.catchChancePct(pet, BALL_SHINY) == 100);
  assert(battle.tryCatchFoe(pet, BALL_SHINY));             // 100% guaranteed on shiny
  assert(pet.balls[BALL_SHINY] == shBefore - 1);
  assert(battle.caught && !battle.canCatch);
  assert(pet.removeBoxSlot(pet.boxUsed - 1));
  battle.close();

  // Verify daytime Clear wild encounters exclude Ghost/Dark non-boss spawns
  pet.lastSeenEpoch = 1778414400U;  // noon
  pet.setWeather(WTH_CLEAR, 74, 360, 1140, 1778414400U);
  for (int i = 0; i < 12; i++) {
    pet.battleStreak = 0;
    battle.start(pet, 1000);
    TypePair ftp = dexTypes(battle.foe.speciesId);
    assert(ftp.t1 != T_GHOST && ftp.t2 != T_GHOST && ftp.t1 != T_DARK && ftp.t2 != T_DARK);
    battle.close();
  }

  // Test Box archive, swap, and remove on live pet
  assert(pet.speciesId == 4);
  BoxMon stored{};
  stored.speciesId = 25;
  stored.ageMinutes = 300;
  stored.bond = 20;
  stored.shiny = 1;
  std::strcpy(stored.nick, "Spark");
  assert(pet.addMonToBox(stored));
  assert(pet.boxUsed == 1);
  assert(pet.swapWithBox(0));
  assert(pet.speciesId == 25);
  assert(pet.shiny == true);
  assert(pet.box[0].speciesId == 4);
  assert(pet.swapWithBox(0));  // swap back to Charmander before downstream assertions
  assert(pet.speciesId == 4);
  assert(pet.removeBoxSlot(0));
  assert(pet.boxUsed == 0);

  // Test weather moods & seasonal holidays
  uint32_t nowEp = pet.lastSeenEpoch ? pet.lastSeenEpoch : 1767225600U;
  pet.setWeather(WTH_RAIN, 62, 360, 1140, nowEp);
  assert(pet.hasFreshWeather(nowEp));
  assert(pet.weatherMood() == -1);  // Charmander (Fire) dislikes rain
  pet.setWeather(WTH_CLEAR, 75, 360, 1140, nowEp);
  assert(pet.weatherMood() == 1);   // Charmander loves warm sun
  assert(!pet.hasFreshWeather(nowEp + 22000U));
  assert(Pet::activeHoliday(1798156800U) == HOL_CHRISTMAS);  // 2026-12-25 UTC
  assert(Pet::activeHoliday(1793404800U) == HOL_HALLOWEEN);  // 2026-10-31 UTC
  assert(Pet::activeHoliday(1778371200U) == HOL_NONE);       // 2026-05-10 UTC
  pet.setWeather(WTH_NONE, 70, 360, 1140, 0);

  // Verify Preferences persisted Charmander speciesId=4 and Wear toggles to disk
  wearPrefsResetMemory();
  wearPrefsSetDir(tmpDir);
  Preferences p;
  assert(p.begin("tamapoke", true));
  assert(p.getShort("dexn", -1) == 4);
  assert(p.getBool("wstep", false) == true);
  assert(p.getBool("wntf", false) == true);
  assert(p.getUInt("stpd", 0) == 5000);
  assert(p.getUChar("stpgm", 0) == 0x07);
  assert(p.getUChar("tspe", 0) >= 1);
  p.end();

  wearPrefsResetMemory();
  wearPrefsSetDir(tmpDir);
  uint64_t baseMut = wearPrefsGetMutatedMs();
  if (baseMut == 0) {
    wearPrefsMarkMutated(1000);
    baseMut = 1000;
  }
  {
    Preferences lp;
    assert(lp.begin("tamapoke", false));
    lp.putBool("stpk", false);
    lp.end();
  }

  // Test Wear/Phone save merge via prefs_sync_merge
  char remoteDir[] = "/tmp/tamapoke_remote_XXXXXX";
  assert(::mkdtemp(remoteDir) != nullptr);
  wearPrefsResetMemory();
  wearPrefsSetDir(remoteDir);
  {
    Preferences rp;
    assert(rp.begin("tamapoke", false));
    rp.putUChar("init", 1);
    rp.putBool("stpk", false);
    rp.putShort("dexn", 25);
    rp.putUShort("bwin", 7);
    rp.putUShort("ghi", 42);
    rp.putUShort("mhi", 100);
    rp.putUShort("farcnt", 2);
    rp.putUShort("ctch", 4);
    rp.putUInt("gbdg", 0x05u);
    rp.putUInt("tmed", (1u << 10));
    rp.putUChar("boxcnt", 1);
    BoxMon rb{};
    rb.speciesId = 133;
    rb.ageMinutes = 600;
    rb.bond = 12;
    std::strcpy(rb.nick, "Fluffy");
    rp.putBytes("boxbin", &rb, sizeof(BoxMon));
    rp.putUChar("stpgm", 0x03);
    int16_t rFav[3] = { 25, 133, 0 };
    rp.putBytes("favd", rFav, sizeof(rFav));
    rp.putBool("wstep", false);
    rp.putBool("wntf", false);
    uint8_t rDex[19] = {};
    uint8_t rSh[19] = {};
    rDex[(25 - 1) >> 3] |= static_cast<uint8_t>(1u << ((25 - 1) & 7));
    rSh[(25 - 1) >> 3] |= static_cast<uint8_t>(1u << ((25 - 1) & 7));
    rp.putBytes("dexreg", rDex, sizeof(rDex));
    rp.putBytes("dexsh", rSh, sizeof(rSh));
    uint8_t rVits[4] = { 3, 2, 4, 1 };
    rp.putBytes("vits", rVits, sizeof(rVits));
    rp.putUChar("e4clr", 0x01);
    rp.putUChar("hown", 0x06);
    rp.putUShort("money", 1350);
    rp.putUChar("pots", 4);
    uint8_t rEv[6] = { 1, 0, 2, 0, 0, 1 };
    rp.putBytes("evst", rEv, sizeof(rEv));
    rp.putUChar("held", HELD_QUICK_CLAW);
    rp.end();
  }
  wearPrefsMarkMutated(baseMut + 1000);
  std::vector<uint8_t> remoteBlob = wearPrefsExportBlob();
  assert(!remoteBlob.empty());

  wearPrefsResetMemory();
  wearPrefsSetDir(tmpDir);
  assert(wearPrefsMergeBlob(remoteBlob.data(), remoteBlob.size(), true));

  {
    Preferences mp;
    assert(mp.begin("tamapoke", true));
    assert(mp.getShort("dexn", -1) == 25);
    assert(mp.getUShort("bwin", 0) == 7);
    assert(mp.getUShort("ghi", 0) == 42);
    assert(mp.getUShort("mhi", 0) == 100);
    assert(mp.getUShort("farcnt", 0) == 2);
    assert(mp.getUShort("ctch", 0) == 4);
    assert((mp.getUInt("gbdg", 0) & 0x05u) == 0x05u);
    assert((mp.getUInt("tmed", 0) & (1u << 10)) != 0);
    assert(mp.getUChar("boxcnt", 0) == 1);
    BoxMon mb{};
    assert(mp.getBytes("boxbin", &mb, sizeof(BoxMon)) == sizeof(BoxMon));
    assert(mb.speciesId == 133 && std::strcmp(mb.nick, "Fluffy") == 0);
    assert(mp.getUChar("stpgm", 0) == 0x07);
    int16_t mFav[3] = {};
    assert(mp.getBytes("favd", mFav, sizeof(mFav)) == sizeof(mFav));
    assert(mFav[0] == 25 && mFav[1] == 133);
    assert(mp.getBool("wstep", false) == true);
    assert(mp.getBool("wntf", false) == true);
    uint8_t mDex[49] = {};
    uint8_t mSh[49] = {};
    assert(mp.getBytes("dexreg", mDex, sizeof(mDex)) >= 19);
    assert(mp.getBytes("dexsh", mSh, sizeof(mSh)) >= 19);
    assert((mDex[(4 - 1) >> 3] & (1u << ((4 - 1) & 7))) != 0);
    assert((mDex[(25 - 1) >> 3] & (1u << ((25 - 1) & 7))) != 0);
    assert((mSh[(25 - 1) >> 3] & (1u << ((25 - 1) & 7))) != 0);
    uint8_t mVits[4] = {};
    assert(mp.getBytes("vits", mVits, sizeof(mVits)) == sizeof(mVits));
    assert(mVits[0] == 3 && mVits[1] == 2 && mVits[2] == 4 && mVits[3] == 1);
    assert((mp.getUChar("e4clr", 0) & 0x01) != 0);
    assert((mp.getUChar("hown", 0) & 0x06) == 0x06);
    assert(mp.getUShort("money", 0) == 1350);
    assert(mp.getUChar("pots", 0) == 4);
    uint8_t mEv[6] = {};
    assert(mp.getBytes("evst", mEv, sizeof(mEv)) == sizeof(mEv));
    assert(mEv[0] == 1 && mEv[2] == 2 && mEv[5] == 1);
    assert(mp.getUChar("held", 0) == HELD_QUICK_CLAW);
    mp.end();
  }
  assert(wearPrefsGetMutatedMs() == baseMut + 1000);

  // Older mutms remote (baseMut + 500) must NOT overwrite newer mutms local (baseMut + 1000), even if remoteIsNewer=true
  char olderDir[] = "/tmp/tamapoke_older_XXXXXX";
  assert(::mkdtemp(olderDir) != nullptr);
  wearPrefsResetMemory();
  wearPrefsSetDir(olderDir);
  {
    Preferences op;
    assert(op.begin("tamapoke", false));
    op.putUChar("init", 1);
    op.putBool("stpk", false);
    op.putShort("dexn", 7);
    op.putUShort("bwin", 11);
    op.putUChar("wthk", WTH_SNOW);
    op.putShort("wtht", 28);
    op.putUInt("wthts", 9999999U);
    op.end();
  }
  wearPrefsMarkMutated(baseMut + 500);
  std::vector<uint8_t> olderBlob = wearPrefsExportBlob();

  wearPrefsResetMemory();
  wearPrefsSetDir(tmpDir);
  assert(wearPrefsMergeBlob(olderBlob.data(), olderBlob.size(), true));
  {
    Preferences mp2;
    assert(mp2.begin("tamapoke", true));
    assert(mp2.getShort("dexn", -1) == 25);
    assert(mp2.getUShort("bwin", 0) == 11);
    assert(mp2.getUChar("wthk", 0) == WTH_SNOW);
    assert(mp2.getShort("wtht", 0) == 28);
    assert(mp2.getUInt("wthts", 0) == 9999999U);
    mp2.end();
  }
  assert(wearPrefsGetMutatedMs() == baseMut + 1000);

  // Starter-select (stpk=true) remote must NEVER overwrite active local
  wearPrefsResetMemory();
  wearPrefsSetDir(olderDir);
  {
    Preferences sp;
    assert(sp.begin("tamapoke", false));
    sp.putBool("stpk", true);
    sp.putShort("dexn", -1);
    sp.end();
  }
  wearPrefsMarkMutated(baseMut + 99999);
  std::vector<uint8_t> starterBlob = wearPrefsExportBlob();

  wearPrefsResetMemory();
  wearPrefsSetDir(tmpDir);
  assert(wearPrefsMergeBlob(starterBlob.data(), starterBlob.size(), true));
  {
    Preferences mp3;
    assert(mp3.begin("tamapoke", true));
    assert(mp3.getShort("dexn", -1) == 25);
    assert(mp3.getBool("stpk", true) == false);
    mp3.end();
  }

  // Active remote overwrites starter-select local even when remoteIsNewer=false
  wearPrefsResetMemory();
  wearPrefsSetDir(olderDir);
  assert(wearPrefsMergeBlob(remoteBlob.data(), remoteBlob.size(), false));
  {
    Preferences mp4;
    assert(mp4.begin("tamapoke", true));
    assert(mp4.getShort("dexn", -1) == 25);
    assert(mp4.getBool("stpk", true) == false);
    mp4.end();
  }

  // Battle scaling regressions: bestSpecialType, Lv.29 vs trained Lv.9, and Lv.10 vs Lv.50 Giovanni
  assert(bestSpecialType(T_GRASS, T_POISON, T_FIRE, T_NONE) == T_POISON);
  assert(bestSpecialType(T_GRASS, T_POISON, T_WATER, T_NONE) == T_GRASS);
  wearPrefsResetMemory();
  wearPrefsSetDir(tmpDir);
  {
    Pet ivy;
    ivy.speciesId = 2;
    ivy.ageMinutes = 28U * MINUTES_PER_LEVEL;
    ivy.geneAtk = ivy.geneDef = ivy.geneSpe = 100;
    ivy.trAtk = ivy.trDef = ivy.trSpe = 0;
    assert(ivy.level() == 29 && ivy.atkStat() < 70);

    Pet charm;
    charm.speciesId = 4;
    charm.ageMinutes = 8U * MINUTES_PER_LEVEL;
    charm.geneAtk = charm.geneDef = charm.geneSpe = 100;
    charm.trAtk = 52;
    charm.trDef = 46;
    charm.trSpe = 0;
    assert(charm.level() == 9 && charm.atkStat() < 25);

    for (int trial = 0; trial < 5; trial++) {
      BattleState sim;
      sim.start(ivy, 1000);
      sim.foe.speciesId = 4;
      sim.foe.level = 9;
      sim.foe.maxHp = 27;
      sim.foe.hp = 27;
      sim.foe.atk = charm.atkStat();
      sim.foe.def = charm.defStat();
      sim.foe.spe = charm.speStat();
      sim.foe.type1 = T_FIRE;
      sim.foe.type2 = T_NONE;
      sim.foe.charges = 2;
      uint32_t now = 2000;
      for (int turn = 0; turn < 20 && sim.phase != B_VICTORY && sim.phase != B_DEFEAT; turn++) {
        if (sim.phase == B_INPUT) {
          BattleAction act = (sim.player.charges > 0) ? BACT_SPECIAL : BACT_TACKLE;
          sim.chooseAction(act, ivy, now);
        }
        now += 800;
        sim.update(ivy, now);
        now += 800;
        sim.update(ivy, now);
      }
      assert(sim.phase == B_VICTORY);
      assert(sim.player.hp > (sim.player.maxHp * 55) / 100);
    }

    Pet lowMaxTr;
    lowMaxTr.speciesId = 4;
    lowMaxTr.ageMinutes = 9U * MINUTES_PER_LEVEL;
    lowMaxTr.geneAtk = lowMaxTr.geneDef = lowMaxTr.geneSpe = 110;
    lowMaxTr.trAtk = lowMaxTr.trDef = lowMaxTr.trSpe = 100;
    assert(lowMaxTr.level() == 10);
    BattleState gymSim;
    gymSim.startGym(lowMaxTr, 7, 1000);  // Lv.50 Giovanni
    uint32_t gNow = 2000;
    for (int turn = 0; turn < 20 && gymSim.phase != B_VICTORY && gymSim.phase != B_DEFEAT; turn++) {
      if (gymSim.phase == B_INPUT) {
        BattleAction act = (gymSim.player.charges > 0) ? BACT_SPECIAL : BACT_TACKLE;
        gymSim.chooseAction(act, lowMaxTr, gNow);
      }
      gNow += 800;
      gymSim.update(lowMaxTr, gNow);
      gNow += 800;
      gymSim.update(lowMaxTr, gNow);
    }
    assert(gymSim.phase == B_DEFEAT);

    // Vitamins & Memory Match DEF EV training regressions
    Pet vitMon;
    vitMon.speciesId = 4;
    vitMon.ageMinutes = 9U * MINUTES_PER_LEVEL;
    vitMon.vitamins[VIT_PROTEIN] = 2;
    vitMon.vitamins[VIT_IRON] = 1;
    vitMon.vitamins[VIT_CARBOS] = 1;
    vitMon.vitamins[VIT_RARECANDY] = 1;
    vitMon.addVitamins(VIT_PROTEIN, 20);
    assert(vitMon.vitamins[VIT_PROTEIN] == VIT_CAPS[VIT_PROTEIN]);
    assert(vitMon.useVitamin(VIT_PROTEIN) && vitMon.trAtk == 10);
    assert(vitMon.useVitamin(VIT_IRON) && vitMon.trDef == 10 && vitMon.vitamins[VIT_IRON] == 0);
    assert(!vitMon.useVitamin(VIT_IRON));  // empty -> refuses
    assert(vitMon.useVitamin(VIT_CARBOS) && vitMon.trSpe == 10);
    vitMon.trAtk = 100;
    uint8_t proBefore = vitMon.vitamins[VIT_PROTEIN];
    assert(!vitMon.useVitamin(VIT_PROTEIN));  // EV capped -> refuses without consuming
    assert(vitMon.vitamins[VIT_PROTEIN] == proBefore);
    uint16_t lvBefore = vitMon.level();
    assert(vitMon.useVitamin(VIT_RARECANDY) && vitMon.level() == lvBefore + 1);
    uint8_t defBefore = vitMon.trDef;
    vitMon.memoryGameResult(6, true);
    assert(vitMon.trDef == defBefore + 8);

    // Ball drop regressions: daily care (+3), wild 3rd win (+1 Poke), Boss (+1 Great), minigames (+1 Poke)
    Pet ballMon;
    ballMon.speciesId = 4;
    ballMon.ageMinutes = 600U;
    ballMon.lastSeenEpoch = 1767225600U;
    ballMon.lastCareDay = 0;
    ballMon.balls[BALL_POKE] = 0;
    ballMon.balls[BALL_GREAT] = 0;
    ballMon.feedBerry(0);  // triggers registerCare() -> +3 Poke Balls
    assert(ballMon.balls[BALL_POKE] == 3);
    ballMon.battleWins = 2;
    ballMon.battleResult(true, false, false);  // 3rd win -> +1 Poke Ball
    assert(ballMon.balls[BALL_POKE] == 4);
    ballMon.battleResult(true, true, false);   // wild Boss -> +1 Great Ball
    assert(ballMon.balls[BALL_GREAT] == 1);
    ballMon.playResult(10);
    assert(ballMon.balls[BALL_POKE] == 5);
    ballMon.memoryGameResult(6, true);
    assert(ballMon.balls[BALL_POKE] == 6);
    ballMon.trainStrength(25);
    assert(ballMon.balls[BALL_POKE] == 7);

    // v1.24.0 regressions: Poke Mart, Evo Stones, Held Gear, Trade Evos, Potions, Elite Four
    Pet v24;
    v24.speciesId = 25;  // Pikachu
    v24.ageMinutes = 6000U;  // Lv.101 -> Lv.100 combat cap
    v24.money = 2200;
    assert(v24.buyMartItem(MART_THUNDER_STONE));
    assert(v24.money == 1600 && v24.evoStones[EVO_THUNDER] == 1);
    assert(v24.buyMartItem(MART_LEFTOVERS));
    assert(v24.money == 100 && (v24.heldOwnedMask & (1U << HELD_LEFTOVERS)) != 0);
    assert(v24.heldItem == HELD_LEFTOVERS);
    assert(!v24.buyMartItem(MART_LEFTOVERS));  // unique held gear / broke -> refuses
    assert(v24.buyMartItem(MART_POKE));        // money 100 -> buys 1 Poke Ball
    assert(v24.money == 0 && !v24.buyMartItem(MART_POKE));  // now broke -> refuses
    assert(!v24.equipHeldItem(HELD_CHOICE_BAND));  // unowned -> refuses
    assert(v24.useEvoItem(EVO_THUNDER) && v24.speciesId == 26 && v24.evoStones[EVO_THUNDER] == 0);
    assert(v24.isRegistered(26));

    // Trade evolution in Box via applyTrade (Haunter 93 -> Gengar 94)
    BoxMon tradeIn{};
    tradeIn.speciesId = 93;
    tradeIn.ageMinutes = 600U;
    v24.boxUsed = 1;
    v24.box[0].speciesId = 1;
    assert(v24.applyTrade(0, tradeIn));
    assert(v24.box[0].speciesId == 94 && v24.isRegistered(94));

    // Elite Four requires all 8 regional badges; clearing 5 rounds grants Champion rewards
    BattleState e4Sim;
    assert(!e4Sim.startEliteFour(v24, 0, 1000U));  // no Kanto badges -> refused
    v24.gymBadges = 0xFFu;
    v24.trAtk = 100;
    v24.trDef = 100;
    v24.trSpe = 100;
    v24.energy = 9;
    assert(!e4Sim.startEliteFour(v24, 0, 1000U));  // <10 energy -> refused
    v24.energy = 80;
    v24.sleeping = true;
    assert(!e4Sim.startEliteFour(v24, 0, 1000U));  // sleeping -> refused
    v24.sleeping = false;
    assert(e4Sim.startEliteFour(v24, 0, 1000U) && e4Sim.e4Region == 0 && e4Sim.e4Round == 0);
    assert(e4Sim.catchChancePct(v24, BALL_POKE) == 0);
    uint32_t moneyBefore = v24.money;
    uint8_t shinyBefore = v24.balls[BALL_SHINY];
    uint8_t candyBefore = v24.vitamins[VIT_RARECANDY];
    e4Sim.player.hp = 10;
    e4Sim.player.status = BST_BURN;
    v24.potions = 10;
    e4Sim.chooseAction(BACT_POTION, v24, 1000U);
    assert(e4Sim.player.hp >= 10U + e4Sim.player.maxHp / 2U && e4Sim.player.status == BST_NONE && v24.potions == 9);
    for (int r = 0; r < 5; r++) {
      uint32_t t = 2000U + static_cast<uint32_t>(r) * 20000U;
      while (e4Sim.phase != B_VICTORY && e4Sim.phase != B_DEFEAT) {
        if (e4Sim.phase == B_INPUT) {
          BattleAction act = (e4Sim.player.hp < e4Sim.player.maxHp / 2U && v24.potions > 0) ? BACT_POTION
                           : (e4Sim.player.charges > 0 ? BACT_SPECIAL : BACT_TACKLE);
          e4Sim.chooseAction(act, v24, t);
        }
        t += 1500U;
        e4Sim.update(v24, t);
      }
      assert(e4Sim.phase == B_VICTORY);
      assert(!e4Sim.canCatch);
      if (r < 4) assert(e4Sim.advanceEliteFour(v24, t + 100U));
    }
    assert((v24.e4Cleared & 1U) != 0);
    assert((v24.medals & MED_CHAMPION) != 0);
    assert(v24.money == moneyBefore + 3600U);  // 4*400 + 2000
    assert(v24.balls[BALL_SHINY] == shinyBefore + 1);
    assert(v24.vitamins[VIT_RARECANDY] == candyBefore + 1);
    assert(v24.energy == 72);  // 1 E4 run drains 1 battle's energy (-8), not 5x

    // 1-turn Sleep must skip the very next attack, then wake cleanly on the following turn
    BattleState slpSim;
    slpSim.start(v24, 100U);
    slpSim.foe.spe = 1;
    slpSim.player.status = BST_SLEEP;
    slpSim.player.sleepTurns = 1;
    uint16_t foeHpBefore = slpSim.foe.hp;
    slpSim.chooseAction(BACT_TACKLE, v24, 100U);
    assert(slpSim.playerFirst);
    assert(slpSim.player.sleepTurns == 0 && slpSim.player.status == BST_SLEEP);
    assert(slpSim.foe.hp == foeHpBefore && std::strstr(slpSim.logLine, "asleep") != nullptr);
    slpSim.update(v24, 2000U);
    slpSim.update(v24, 4000U);
    assert(slpSim.phase == B_INPUT);
    slpSim.chooseAction(BACT_TACKLE, v24, 4100U);
    assert(slpSim.player.status == BST_NONE && slpSim.foe.hp < foeHpBefore);
  }

  std::remove((std::string(olderDir) + "/tamapoke_nvs.bin").c_str());
  ::rmdir(olderDir);

  std::remove((std::string(remoteDir) + "/tamapoke_nvs.bin").c_str());
  ::rmdir(remoteDir);

  std::remove((std::string(tmpDir) + "/starter.ppm").c_str());
  std::remove((std::string(tmpDir) + "/hatched.ppm").c_str());
  std::remove((std::string(tmpDir) + "/settings.ppm").c_str());
  std::remove((std::string(tmpDir) + "/tamapoke_nvs.bin").c_str());
  ::rmdir(tmpDir);
  std::printf("wear_shim host tests PASSED\n");
  return 0;
}
