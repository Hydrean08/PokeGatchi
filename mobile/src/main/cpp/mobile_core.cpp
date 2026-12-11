#include "mobile_core.h"

#include "Arduino.h"
#include "Preferences.h"
#include "prefs_sync_merge.h"
#include "audio.h"
#include "battle.h"
#include "dex.h"
#include "i18n.h"
#include "pet.h"
#include "rtcbat.h"
#include "sdmon.h"
#include "sdmon_asset_wear.h"
#include "types_gen1.h"

#include <algorithm>
#include <chrono>
#include <cstdio>
#include <cstring>

Pet gPet;
BattleState gBattle;
PmdMon gActivePmd;
PmdMon gFoePmd;

namespace {
constexpr uint8_t CARE_ALERT_THRESHOLD = 30;
constexpr int32_t MIN_CARE_ALERT_MIN = 15;
constexpr int32_t MIN_RESTED_ALERT_MIN = 10;

bool gInit = false;
bool gFirstResume = true;
bool gStepsOn = false;
bool gNotifsOn = false;
int16_t gMonFor = -999;
bool gShinyFor = false;
char gStatusBuf[64] = "";
char gMedalNameBuf[48] = "";

void ensureActiveMon() {
  if (gPet.speciesId == gMonFor && gPet.shiny == gShinyFor) return;
  gMonFor = gPet.speciesId;
  gShinyFor = gPet.shiny;
  gActivePmd.unload();
  if (gPet.speciesId >= 1 && gPet.speciesId <= DEX_COUNT) {
    gActivePmd.load(static_cast<uint16_t>(gPet.speciesId), gPet.shiny);
  }
}

void saveWearOpts() {
  Preferences p;
  p.begin("tamapoke", false);
  p.putBool("wstep", gStepsOn);
  p.putBool("wntf", gNotifsOn);
  p.end();
  wearPrefsFlush();
}

uint64_t wallClockMs() {
  using namespace std::chrono;
  return static_cast<uint64_t>(duration_cast<milliseconds>(system_clock::now().time_since_epoch()).count());
}

void markLocalMutation() {
  wearPrefsMarkMutated(wallClockMs());
}
}  // namespace

void mobileInit(const char *saveDir) {
  if (gInit) return;
  wearClockReset();
  wearPrefsSetDir(saveDir);
  wearSetExternalFilesDir(saveDir);
  loadLang();
  gPet.begin();
  sdBegin();
  thumbs.load();
  rtcBegin();

  uint32_t e = rtcEpoch();
  if (e == 0) {
    uint32_t seed = 1767225600UL;
    uint32_t seen = gPet.savedEpoch();
    if (seen > seed) seed = seen;
    rtcSetEpoch(seed);
    e = rtcEpoch();
  }
  gPet.syncClock(e);
  audioBegin();

  Preferences p;
  p.begin("tamapoke", true);
  gStepsOn = p.getBool("wstep", false);
  gNotifsOn = p.getBool("wntf", false);
  p.end();

  ensureActiveMon();
  gInit = true;
  gFirstResume = true;
}

void mobilePause() {
  if (!gInit) return;
  wearClockSetPaused(true);
  gPet.setClock(rtcEpoch());
  wearPrefsFlush();
}

void mobileResume() {
  if (!gInit) return;
  wearClockSetPaused(false);
  if (gFirstResume) gFirstResume = false;
  else gPet.syncClock(rtcEpoch());
  ensureActiveMon();
}

void mobileTick() {
  if (!gInit) return;
  uint32_t now = millis();
  BattlePhase prevPhase = gBattle.phase;
  gPet.update(now);
  gBattle.update(gPet, now);
  if (prevPhase != gBattle.phase && (gBattle.phase == B_VICTORY || gBattle.phase == B_DEFEAT)) {
    markLocalMutation();
  }
  audioSetSleeping(gPet.sleeping);
  if (gPet.savePending()) {
    gPet.flushSave();
    markLocalMutation();
  }
  ensureActiveMon();
  wearPrefsFlush();
}

void mobileChooseStarter(int16_t dex) {
  gPet.chooseStarter(dex);
  markLocalMutation();
  sfxPlay(SFX_TAP);
  wearPrefsFlush();
}

void mobileEggTap() {
  gPet.eggTap();
  markLocalMutation();
  sfxPlay(SFX_TAP);
  ensureActiveMon();
  wearPrefsFlush();
}

void mobileFeedBerry(uint8_t color) {
  gPet.feedBerry(color);
  markLocalMutation();
  sfxPlay(SFX_EAT);
  wearPrefsFlush();
}

void mobileFeedCandy() {
  gPet.feedCandy();
  markLocalMutation();
  sfxPlay(SFX_EAT);
  wearPrefsFlush();
}

bool mobileUseVitamin(uint8_t kind) {
  bool ok = gPet.useVitamin(kind);
  if (ok) {
    markLocalMutation();
    wearPrefsFlush();
  } else {
    sfxPlay(SFX_DENY);
  }
  return ok;
}

bool mobileBuyMartItem(int itemId) {
  if (!gInit || itemId < 0) return false;
  bool ok = gPet.buyMartItem(static_cast<uint8_t>(itemId));
  if (ok) {
    markLocalMutation();
    wearPrefsFlush();
  } else {
    sfxPlay(SFX_DENY);
  }
  return ok;
}

bool mobileEquipHeldItem(int item) {
  if (!gInit || item < 0) return false;
  bool ok = gPet.equipHeldItem(static_cast<uint8_t>(item));
  if (ok) {
    markLocalMutation();
    wearPrefsFlush();
  }
  return ok;
}

bool mobileUseEvoItem(int item) {
  if (!gInit || item < 0) return false;
  bool ok = gPet.useEvoItem(static_cast<uint8_t>(item));
  if (ok) {
    ensureActiveMon();
    markLocalMutation();
    wearPrefsFlush();
  } else {
    sfxPlay(SFX_DENY);
  }
  return ok;
}

void mobilePlayQuick() {
  gPet.play();
  markLocalMutation();
  sfxPlay(SFX_PLAY);
  wearPrefsFlush();
}

void mobilePlayBallResult(uint16_t score) {
  gPet.playResult(score);
  markLocalMutation();
  sfxPlay(score >= 5 ? SFX_MEDAL : SFX_LEVEL);
  wearPrefsFlush();
}

void mobileMemoryGameResult(uint8_t pairsMatched, bool cleared) {
  gPet.memoryGameResult(pairsMatched, cleared);
  markLocalMutation();
  sfxPlay(cleared ? SFX_MEDAL : SFX_LEVEL);
  wearPrefsFlush();
}

uint8_t mobileTrainStrength(uint16_t hits) {
  uint8_t gain = gPet.trainStrength(hits);
  markLocalMutation();
  sfxPlay(gain > 0 ? SFX_MEDAL : SFX_PLAY);
  wearPrefsFlush();
  return gain;
}

void mobileToggleSleep() {
  gPet.toggleLight();
  markLocalMutation();
  sfxPlay(SFX_TAP);
  wearPrefsFlush();
}

void mobileClean() {
  gPet.clean();
  markLocalMutation();
  sfxPlay(SFX_HEART);
  wearPrefsFlush();
}

bool mobileSweepPoop() {
  bool ok = gPet.sweepPoop();
  if (ok) {
    markLocalMutation();
    sfxPlay(SFX_TAP);
    wearPrefsFlush();
  }
  return ok;
}

bool mobileToggleFavorite(int16_t dex) {
  bool added = gPet.toggleFavorite(dex);
  markLocalMutation();
  sfxPlay(SFX_TAP);
  wearPrefsFlush();
  return added;
}

bool mobileSwapWithBox(int idx) {
  if (!gInit || idx < 0) return false;
  bool ok = gPet.swapWithBox(static_cast<uint8_t>(idx));
  if (ok) {
    markLocalMutation();
    ensureActiveMon();
    wearPrefsFlush();
  }
  return ok;
}

bool mobileRemoveBoxSlot(int idx) {
  if (!gInit || idx < 0) return false;
  bool ok = gPet.removeBoxSlot(static_cast<uint8_t>(idx));
  if (ok) {
    markLocalMutation();
    sfxPlay(SFX_TAP);
    wearPrefsFlush();
  }
  return ok;
}

bool mobileApplyTrade(
    int slot, int16_t speciesId, uint32_t ageMin, bool shiny,
    uint8_t gAtk, uint8_t gDef, uint8_t gSpe,
    uint8_t tAtk, uint8_t tDef, uint8_t tSpe,
    uint8_t bond, uint16_t medals, const char *nick) {
  if (!gInit) return false;
  BoxMon m;
  m.speciesId = speciesId;
  m.ageMinutes = ageMin;
  m.geneAtk = gAtk;
  m.geneDef = gDef;
  m.geneSpe = gSpe;
  m.trAtk = tAtk;
  m.trDef = tDef;
  m.trSpe = tSpe;
  m.bond = bond;
  m.shiny = shiny ? 1 : 0;
  m.medals = medals;
  std::memset(m.nick, 0, sizeof(m.nick));
  if (nick) std::strncpy(m.nick, nick, sizeof(m.nick) - 1);
  bool ok = gPet.applyTrade(slot, m);
  if (ok) {
    markLocalMutation();
    ensureActiveMon();
    wearPrefsFlush();
  }
  return ok;
}

int mobileGetBoxCount() {
  return gInit ? static_cast<int>(gPet.boxUsed) : 0;
}

bool mobileFillBoxSlot(int slot, int32_t out[11]) {
  if (!gInit || !out) return false;
  if (slot < 0) {
    if (gPet.isEgg() || gPet.speciesId < 1 || gPet.speciesId > DEX_COUNT) return false;
    out[0] = gPet.speciesId;
    out[1] = static_cast<int32_t>(gPet.ageMinutes);
    out[2] = gPet.geneAtk;
    out[3] = gPet.geneDef;
    out[4] = gPet.geneSpe;
    out[5] = gPet.trAtk;
    out[6] = gPet.trDef;
    out[7] = gPet.trSpe;
    out[8] = gPet.bond;
    out[9] = gPet.shiny ? 1 : 0;
    out[10] = gPet.medals;
    return true;
  }
  if (slot >= static_cast<int>(gPet.boxUsed)) return false;
  const BoxMon &m = gPet.box[slot];
  out[0] = m.speciesId;
  out[1] = static_cast<int32_t>(m.ageMinutes);
  out[2] = m.geneAtk;
  out[3] = m.geneDef;
  out[4] = m.geneSpe;
  out[5] = m.trAtk;
  out[6] = m.trDef;
  out[7] = m.trSpe;
  out[8] = m.bond;
  out[9] = m.shiny ? 1 : 0;
  out[10] = m.medals;
  return true;
}

const char *mobileGetBoxNick(int slot) {
  if (!gInit) return "";
  if (slot < 0) return gPet.nick;
  if (slot >= static_cast<int>(gPet.boxUsed)) return "";
  return gPet.box[slot].nick;
}

void mobileCaress() {
  gPet.caress();
  markLocalMutation();
  if (!gPet.sleeping) sfxPlay(SFX_HEART);
  wearPrefsFlush();
}

void mobileRename(const char *nick) {
  gPet.rename(nick ? nick : "");
  markLocalMutation();
  sfxPlay(SFX_TAP);
  wearPrefsFlush();
}

void mobileEvolve() {
  gPet.evolve();
  markLocalMutation();
  ensureActiveMon();
  wearPrefsFlush();
}

void mobileDeclineEvolve() {
  gPet.declineEvolve();
  markLocalMutation();
  sfxPlay(SFX_TAP);
}

void mobileFarewell() {
  gPet.startFarewell();
  markLocalMutation();
  wearPrefsFlush();
}

void mobileDeclineFarewell() {
  gPet.declineFarewell();
  markLocalMutation();
  sfxPlay(SFX_TAP);
}

void mobileRelease() {
  gPet.release();
  markLocalMutation();
  wearPrefsFlush();
}

void mobileRunaway() {
  gPet.startRunaway();
  markLocalMutation();
  wearPrefsFlush();
}

void mobileSetOptions(bool stepsEnabled, bool notifsEnabled) {
  gStepsOn = stepsEnabled;
  gNotifsOn = notifsEnabled;
  if (gInit) saveWearOpts();
}

bool mobileStepsEnabled() { return gStepsOn; }
bool mobileNotifsEnabled() { return gNotifsOn; }

void mobileAddSteps(uint32_t delta) {
  if (!gInit || !gStepsOn || delta == 0) return;
  gPet.addSteps(delta);
  markLocalMutation();
  ensureActiveMon();
  wearPrefsFlush();
}

void mobileSetAudio(bool enabled, uint8_t volume) {
  audioSetVolume(volume);
  audioSetEnabled(enabled);
  if (enabled) sfxPlay(SFX_TAP);
  wearPrefsFlush();
}

void mobileSetLang(uint8_t lang) {
  if (lang < LANG_COUNT) setLang(static_cast<Lang>(lang));
  sfxPlay(SFX_TAP);
  wearPrefsFlush();
}

void mobileSetWeather(uint8_t kind, int16_t tempF, uint16_t sunriseMin, uint16_t sunsetMin, uint32_t epochSec) {
  if (!gInit) return;
  gPet.setWeather(kind, tempF, sunriseMin, sunsetMin, epochSec);
  wearPrefsFlush();
}

void mobileSetEggRegion(uint8_t region) {
  if (!gInit) return;
  gPet.setEggRegion(region);
  markLocalMutation();
  sfxPlay(SFX_TAP);
  wearPrefsFlush();
}

void mobileGetNotifSchedule(int32_t out[6]) {
  if (!out) return;
  for (int i = 0; i < 6; i++) out[i] = -1;
  out[0] = gNotifsOn ? 1 : 0;
  if (!gInit) return;

  if (gPet.isEgg() && !gPet.awaitingStarter() && gPet.ceremony == CER_NONE && gPet.ageMinutes < 3) {
    out[5] = static_cast<int32_t>(3 - gPet.ageMinutes);
    return;
  }
  if (gPet.isEgg() || gPet.awaitingStarter() || gPet.ceremony != CER_NONE) return;

  if (gPet.sleeping) {
    if (gPet.energy < 100) {
      int32_t mins = static_cast<int32_t>((100 - gPet.energy + 5) / 6);
      out[2] = std::max(mins, MIN_RESTED_ALERT_MIN);
    }
  } else {
    int32_t mFull = gPet.fullness > CARE_ALERT_THRESHOLD
                        ? static_cast<int32_t>((gPet.fullness - CARE_ALERT_THRESHOLD + 1) / 2)
                        : 0;
    uint8_t otherMin = std::min(gPet.joy, std::min(gPet.energy, gPet.hygiene));
    int32_t mOther = otherMin > CARE_ALERT_THRESHOLD
                         ? static_cast<int32_t>(otherMin - CARE_ALERT_THRESHOLD)
                         : 0;
    out[1] = std::max(std::min(mFull, mOther), MIN_CARE_ALERT_MIN);
  }

  const DexEntry &d = DEX_TBL[gPet.speciesId];
  if (d.evolvesTo != 0) {
    uint32_t neededLv = static_cast<uint32_t>(d.evolveLevel) + gPet.careMistakes;
    uint32_t targetAge = neededLv > 1U ? (neededLv - 1U) * MINUTES_PER_LEVEL : 0U;
    if (gPet.ageMinutes < targetAge) out[3] = static_cast<int32_t>(targetAge - gPet.ageMinutes);
  } else if (gPet.ageMinutes < FAREWELL_AGE_MIN) {
    out[4] = static_cast<int32_t>(FAREWELL_AGE_MIN - gPet.ageMinutes);
  }
}

bool mobileStartBattle() {
  if (!gInit || gPet.isEgg() || gPet.sleeping || gPet.ceremony != CER_NONE || gPet.energy < 10) {
    sfxPlay(SFX_DENY);
    return false;
  }
  ensureActiveMon();
  gBattle.start(gPet, millis());
  if (!gBattle.isOpen()) return false;
  gFoePmd.unload();
  gFoePmd.load(static_cast<uint16_t>(gBattle.foe.speciesId), gBattle.foe.shiny);
  sfxPlay(SFX_TAP);
  return true;
}

bool mobileStartGymBattle(int gymIdx) {
  if (!gInit || gPet.isEgg() || gPet.sleeping || gPet.ceremony != CER_NONE || gPet.energy < 10) {
    sfxPlay(SFX_DENY);
    return false;
  }
  ensureActiveMon();
  gBattle.startGym(gPet, static_cast<int8_t>(gymIdx), millis());
  if (!gBattle.isOpen()) return false;
  gFoePmd.unload();
  gFoePmd.load(static_cast<uint16_t>(gBattle.foe.speciesId), false);
  sfxPlay(SFX_TAP);
  return true;
}

bool mobileStartEliteFour(int region) {
  if (!gInit || gPet.isEgg() || gPet.sleeping || gPet.ceremony != CER_NONE || gPet.energy < 10) {
    sfxPlay(SFX_DENY);
    return false;
  }
  ensureActiveMon();
  if (!gBattle.startEliteFour(gPet, static_cast<int8_t>(region), millis())) {
    sfxPlay(SFX_DENY);
    return false;
  }
  gFoePmd.unload();
  gFoePmd.load(static_cast<uint16_t>(gBattle.foe.speciesId), false);
  sfxPlay(SFX_TAP);
  return true;
}

bool mobileAdvanceEliteFour() {
  if (!gInit || !gBattle.isOpen()) return false;
  if (!gBattle.advanceEliteFour(gPet, millis())) return false;
  gFoePmd.unload();
  gFoePmd.load(static_cast<uint16_t>(gBattle.foe.speciesId), false);
  sfxPlay(SFX_TAP);
  return true;
}

bool mobileCatchBattleFoe(int ballKind) {
  if (!gInit || !gBattle.isOpen()) return false;
  bool ok = gBattle.tryCatchFoe(gPet, static_cast<uint8_t>(ballKind < 0 ? 0 : ballKind));
  markLocalMutation();
  wearPrefsFlush();
  return ok;
}

void mobileBattleAction(int act) {
  if (!gBattle.isOpen()) return;
  if (act < 0 || act > 3) return;
  gBattle.chooseAction(static_cast<BattleAction>(act), gPet, millis());
  if (gPet.savePending() || gBattle.phase == B_VICTORY || gBattle.phase == B_DEFEAT) {
    gPet.flushSave();
    markLocalMutation();
  }
  wearPrefsFlush();
}

void mobileCloseBattle() {
  gBattle.close();
  gFoePmd.unload();
}

void mobileFillPetState(int32_t out[82]) {
  if (!out) return;
  std::memset(out, 0, 82 * sizeof(int32_t));
  if (!gInit) return;

  out[0] = gPet.speciesId;
  out[1] = gPet.level();
  out[2] = gPet.fullness;
  out[3] = gPet.joy;
  out[4] = gPet.energy;
  out[5] = gPet.hygiene;
  out[6] = gPet.poops;
  out[7] = gPet.weight;
  out[8] = gPet.bond;
  out[9] = gPet.streak;
  out[10] = gPet.bestStreak;
  out[11] = static_cast<int32_t>(gPet.ageMinutes);
  out[12] = gPet.careMistakes;
  out[13] = gPet.atkStat();
  out[14] = gPet.defStat();
  out[15] = gPet.speStat();
  out[16] = gPet.trAtk;
  out[17] = gPet.trDef;
  out[18] = gPet.trSpe;
  out[19] = gPet.medals;
  out[20] = gPet.totalMedals;
  out[21] = gPet.registeredCount();
  out[22] = gPet.gameHi;
  out[23] = gPet.strHi;
  out[24] = gPet.battleWins;
  out[25] = gPet.battleStreak;
  out[26] = gPet.battleBestStreak;
  out[27] = static_cast<int32_t>(gPet.stepsToday);
  out[28] = gPet.eggCracks();
  out[29] = gPet.eggRarity();
  out[30] = gPet.ceremony;
  out[31] = gPet.awaitingStarter() ? 1 : 0;
  out[32] = gPet.isEgg() ? 1 : 0;
  out[33] = gPet.sleeping ? 1 : 0;
  out[34] = gPet.shiny ? 1 : 0;
  out[35] = gPet.eating() ? 1 : 0;
  out[36] = gPet.showHeart() ? 1 : 0;
  out[37] = gPet.evolving() ? 1 : 0;
  out[38] = gPet.wantEvolveButton() ? 1 : 0;
  out[39] = gPet.wantFarewellButton() ? 1 : 0;
  out[40] = gPet.canRunawayNow() ? 1 : 0;
  out[41] = gPet.berryKnown ? (gPet.speciesId % 3) : -1;
  out[42] = (gPet.speciesId >= 1 && gPet.speciesId <= DEX_COUNT) ? DEX_TBL[gPet.speciesId].biome : 0;
  out[43] = (audioEnabled() ? 1 : 0) | ((audioVolume() & 3) << 1) | ((static_cast<int>(gLang) & 15) << 3) |
            (gStepsOn ? (1 << 7) : 0) | (gNotifsOn ? (1 << 8) : 0) |
            (gPet.showMedal() ? (1 << 9) : 0) | (gPet.showMilestone() ? (1 << 10) : 0);
  out[44] = gPet.stepGoalMask;
  out[45] = gPet.memHi;
  out[46] = gPet.favDex[0];
  out[47] = gPet.favDex[1];
  out[48] = gPet.favDex[2];
  out[49] = gPet.boxUsed;
  out[50] = gPet.farewellCount;
  out[51] = static_cast<int32_t>(gPet.gymBadges);
  out[52] = static_cast<int32_t>(gPet.trainerMedals);
  out[53] = gPet.catchCount;
  uint32_t nowEp = gPet.lastSeenEpoch ? gPet.lastSeenEpoch : rtcEpoch();
  bool freshW = gPet.hasFreshWeather(nowEp);
  out[54] = freshW ? gPet.weatherKind : WTH_NONE;
  out[55] = gPet.weatherTempF;
  out[56] = gPet.sunriseMin;
  out[57] = gPet.sunsetMin;
  out[58] = freshW ? gPet.weatherMood() : 0;
  out[59] = Pet::activeHoliday(nowEp);
  out[60] = gPet.eggRegion;
  out[61] = wearInstalledRegionsMask();
  out[62] = gPet.balls[BALL_POKE];
  out[63] = gPet.balls[BALL_GREAT];
  out[64] = gPet.balls[BALL_ULTRA];
  out[65] = gPet.balls[BALL_SHINY];
  out[66] = gPet.vitamins[VIT_PROTEIN];
  out[67] = gPet.vitamins[VIT_IRON];
  out[68] = gPet.vitamins[VIT_CARBOS];
  out[69] = gPet.vitamins[VIT_RARECANDY];
  out[70] = static_cast<int32_t>(gPet.money);
  out[71] = gPet.potions;
  for (int i = 0; i < EVO_COUNT; i++) out[72 + i] = gPet.evoStones[i];
  out[78] = gPet.heldOwnedMask;
  out[79] = gPet.heldItem;
  out[80] = gPet.e4Cleared;
  int32_t usableEvoMask = 0;
  for (int i = 0; i < EVO_COUNT; i++) {
    if (gPet.evoTargetForItem(static_cast<uint8_t>(i)) > 0) usableEvoMask |= (1 << i);
  }
  out[81] = usableEvoMask;
}

void mobileFillBattleState(int32_t out[38]) {
  if (!out) return;
  std::memset(out, 0, 38 * sizeof(int32_t));
  out[0] = gBattle.phase;
  out[23] = -1;
  out[35] = -1;
  if (!gBattle.isOpen()) return;
  out[1] = gBattle.isBoss ? 1 : 0;
  out[2] = gBattle.player.speciesId;
  out[3] = gBattle.player.level;
  out[4] = gBattle.player.hp;
  out[5] = gBattle.player.maxHp;
  out[6] = gBattle.player.type1;
  out[7] = gBattle.player.type2;
  out[8] = gBattle.player.charges;
  out[9] = gBattle.player.shiny ? 1 : 0;
  out[10] = gBattle.foe.speciesId;
  out[11] = gBattle.foe.level;
  out[12] = gBattle.foe.hp;
  out[13] = gBattle.foe.maxHp;
  out[14] = gBattle.foe.type1;
  out[15] = gBattle.foe.type2;
  out[16] = gBattle.foe.charges;
  out[17] = gBattle.foe.shiny ? 1 : 0;
  out[18] = gBattle.playerAnimAtk ? 1 : 0;
  out[19] = gBattle.playerAnimHurt ? 1 : 0;
  out[20] = gBattle.foeAnimAtk ? 1 : 0;
  out[21] = gBattle.foeAnimHurt ? 1 : 0;
  uint8_t specType = bestSpecialType(gBattle.player.type1, gBattle.player.type2, gBattle.foe.type1, gBattle.foe.type2);
  out[22] = typeEffectivenessX4(specType, gBattle.foe.type1, gBattle.foe.type2);
  out[23] = gBattle.gymIndex;
  out[24] = gBattle.canCatch ? 1 : 0;
  out[25] = gBattle.caught ? 1 : 0;
  out[26] = gBattle.catchChancePct(gPet, BALL_POKE);
  out[27] = gBattle.catchChancePct(gPet, BALL_GREAT);
  out[28] = gBattle.catchChancePct(gPet, BALL_ULTRA);
  out[29] = gBattle.catchChancePct(gPet, BALL_SHINY);
  out[30] = (gBattle.gymIndex < 0 && gBattle.e4Region < 0 && gPet.isRegistered(gBattle.foe.speciesId)) ? 1 : 0;
  out[31] = gBattle.player.status;
  out[32] = gBattle.foe.status;
  out[33] = gBattle.player.heldItem;
  out[34] = gBattle.foe.heldItem;
  out[35] = gBattle.e4Region;
  out[36] = gBattle.e4Round;
  out[37] = (gBattle.foe.speciesId >= 1 && gBattle.foe.speciesId <= DEX_COUNT) ? DEX_TBL[gBattle.foe.speciesId].biome : 0;
}

void mobileFillDexSummary(int32_t out[386]) {
  if (!out) return;
  for (int i = 1; i <= DEX_COUNT; i++) {
    int32_t flags = 0;
    if (gPet.isRegistered(i)) flags |= 1;
    if (gPet.isShinyRegistered(i)) flags |= 2;
    if (gPet.isFavorite(i)) flags |= 4;
    TypePair tp = dexTypes(i);
    flags |= (tp.t1 & 31) << 4;
    flags |= (tp.t2 & 31) << 9;
    out[i - 1] = flags;
  }
}

void mobileFillDexDetail(int16_t dex, int32_t out[12]) {
  if (!out) return;
  std::memset(out, 0, 12 * sizeof(int32_t));
  if (dex < 1 || dex > DEX_COUNT) return;
  const DexEntry &d = DEX_TBL[dex];
  TypePair tp = dexTypes(dex);
  out[0] = dex;
  out[1] = gPet.isRegistered(dex) ? 1 : 0;
  out[2] = gPet.isShinyRegistered(dex) ? 1 : 0;
  out[3] = tp.t1;
  out[4] = tp.t2;
  out[5] = d.bHp;
  out[6] = d.bAtk;
  out[7] = d.bDef;
  out[8] = d.bSpe;
  out[9] = d.evolvesTo;
  out[10] = d.evolveLevel;
  out[11] = d.rarity;
}

const char *mobilePetDisplayName() {
  if (gPet.nick[0]) return gPet.nick;
  if (gPet.speciesId >= 1 && gPet.speciesId <= DEX_COUNT) return dexName(gPet.speciesId);
  return "PokeGatchi";
}

const char *mobileSpeciesDisplayName(int16_t dex) {
  return (dex >= 1 && dex <= DEX_COUNT) ? dexName(dex) : "?";
}

const char *mobileStatusText() {
  if (gPet.isEgg()) {
    uint8_t c = gPet.eggCracks();
    return T(c == 0 ? S_EGG_TOUCH : c == 1 ? S_EGG_MOVES : S_EGG_ALMOST);
  }
  if (gPet.evolving()) return T(S_EVOLVING);
  if (gPet.eating()) return T(S_EATING);
  if (gPet.showHeart()) return T(S_LIKES);
  if (gPet.sleeping) return "Zzz...";
  if (gPet.fullness < 25) return T(S_HUNGRY);
  if (gPet.hygiene < 25) return T(S_NEEDS_BATH);
  if (gPet.energy < 25) return T(S_EXHAUSTED);
  if (gPet.joy < 25) return T(S_SAD);
  if (gPet.weight > 60) return T(S_CHUBBY);
  if (gPet.shiny && gPet.ageMinutes < 15) return T(S_IS_SHINY);
  int8_t wm = gPet.weatherMood();
  if (wm > 0) return "Loves this weather!";
  if (wm < 0) return "Dislikes this weather";
  return T(S_HAPPY);
}

const char *mobileBattleLog() { return gBattle.logLine; }

const char *mobileNewMedalName() {
  gMedalNameBuf[0] = 0;
  for (int i = 0; i < MED_COUNT; i++) {
    if (gPet.newMedal & (1 << i)) {
      std::strncpy(gMedalNameBuf, medalName(i), sizeof(gMedalNameBuf) - 1);
      break;
    }
  }
  return gMedalNameBuf;
}

void mobileRecordLinkBattleResult(bool won) {
  if (!gInit || gPet.isEgg() || gPet.ceremony != CER_NONE) return;
  gPet.battleResult(won, false);
  markLocalMutation();
  sfxPlay(won ? SFX_MEDAL : SFX_DENY);
  wearPrefsFlush();
}

void mobilePlaySfx(int id) {
  if (id >= 0 && id < SFX_COUNT) sfxPlay(static_cast<uint8_t>(id));
}

std::vector<uint8_t> mobileExportSave() {
  if (gInit) wearPrefsFlush();
  return wearPrefsExportBlob();
}

void mobileReloadFromDisk() {
  if (!gInit) return;
  gPet.begin();
  gMonFor = -999;
  ensureActiveMon();
}

bool mobileMergeRemoteSave(const uint8_t *data, size_t len, bool remoteIsNewer) {
  if (!wearPrefsMergeBlob(data, len, remoteIsNewer)) return false;
  mobileReloadFromDisk();
  return true;
}

uint64_t mobileGetMutatedMs() {
  return wearPrefsGetMutatedMs();
}
