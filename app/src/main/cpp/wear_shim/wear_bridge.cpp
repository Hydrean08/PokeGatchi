#include "wear_bridge.h"

#include "Arduino.h"
#include "Arduino_GFX_Library.h"
#include "Preferences.h"
#include "prefs_sync_merge.h"
#include "sdmon_asset_wear.h"
#include "TouchDrvCSTXXX.hpp"
#include "audio.h"
#include "rtcbat.h"
#include "sdmon.h"
#include "tamapoke_prototypes.h"

#include <algorithm>
#include <chrono>
#include <cstring>

#include "TamaPoke.ino"

namespace {
constexpr uint8_t CARE_ALERT_THRESHOLD = 30;
constexpr int32_t MIN_CARE_ALERT_MIN = 15;
constexpr int32_t MIN_RESTED_ALERT_MIN = 10;

bool gInitialized = false;
bool gFirstResumePending = true;
bool gStepsEnabled = false;
bool gNotifsEnabled = false;
uint64_t gLastFingerprint = 0;
void (*gToggleRequestCb)(int feature, bool enable) = nullptr;

uint64_t wallClockMs() {
  using namespace std::chrono;
  return static_cast<uint64_t>(duration_cast<milliseconds>(system_clock::now().time_since_epoch()).count());
}

uint64_t petFingerprint() {
  uint64_t h = 14695981039346656037ULL;
  auto mix = [&](uint64_t v) { h ^= v; h *= 1099511628211ULL; };
  mix(static_cast<uint64_t>(pet.speciesId));
  mix(static_cast<uint64_t>(pet.awaitingStarter() ? 1 : 0));
  mix(static_cast<uint64_t>(pet.ageMinutes));
  mix(static_cast<uint64_t>(pet.fullness));
  mix(static_cast<uint64_t>(pet.joy));
  mix(static_cast<uint64_t>(pet.energy));
  mix(static_cast<uint64_t>(pet.hygiene));
  mix(static_cast<uint64_t>(pet.poops));
  mix(static_cast<uint64_t>(pet.weight));
  mix(static_cast<uint64_t>(pet.bond));
  mix(static_cast<uint64_t>(pet.trAtk));
  mix(static_cast<uint64_t>(pet.trDef));
  mix(static_cast<uint64_t>(pet.trSpe));
  mix(static_cast<uint64_t>(pet.battleWins));
  mix(static_cast<uint64_t>(pet.stepsToday));
  mix(static_cast<uint64_t>(pet.eggCracks()));
  mix(static_cast<uint64_t>(pet.sleeping ? 1 : 0));
  mix(static_cast<uint64_t>(pet.careMistakes));
  mix(static_cast<uint64_t>(pet.ceremony));
  mix(static_cast<uint64_t>(pet.memHi));
  mix(static_cast<uint64_t>(pet.stepGoalMask));
  mix(static_cast<uint64_t>(pet.boxUsed));
  mix(static_cast<uint64_t>(pet.farewellCount));
  mix(static_cast<uint64_t>(pet.gymBadges));
  mix(static_cast<uint64_t>(pet.trainerMedals));
  mix(static_cast<uint64_t>(pet.catchCount));
  for (int i = 0; i < BALL_COUNT; i++) mix(static_cast<uint64_t>(pet.balls[i]));
  for (int i = 0; i < MAX_FAV_DEX; i++) mix(static_cast<uint64_t>(pet.favDex[i]));
  for (int i = 0; i < 12 && pet.nick[i]; i++) mix(static_cast<uint8_t>(pet.nick[i]));
  return h;
}

void syncMutationIfChanged() {
  uint64_t fp = petFingerprint();
  if (fp != gLastFingerprint) {
    gLastFingerprint = fp;
    wearPrefsMarkMutated(wallClockMs());
  }
}

void loadWearOptions() {
  Preferences p;
  p.begin("tamapoke", true);
  gStepsEnabled = p.getBool("wstep", false);
  gNotifsEnabled = p.getBool("wntf", false);
  p.end();
}

void saveWearOptions() {
  Preferences p;
  p.begin("tamapoke", false);
  p.putBool("wstep", gStepsEnabled);
  p.putBool("wntf", gNotifsEnabled);
  p.end();
  wearPrefsFlush();
}
}  // namespace

void wearCoreInit(const char *saveDir, const char *assetsDir) {
  if (gInitialized) return;
  wearClockReset();
  wearTouchReset();
  wearPrefsSetDir(saveDir);
  wearSetExternalFilesDir(saveDir);
  if (assetsDir) {
    extern void wearSetAssetsDir(const char *);
    wearSetAssetsDir(assetsDir);
  }
  setup();
  loadWearOptions();
  lastRender = millis() - 200u;
  gInitialized = true;
  gFirstResumePending = true;
  gLastFingerprint = petFingerprint();
}

bool wearCoreStep() {
  if (!gInitialized) return false;
  loop();
  syncMutationIfChanged();
  wearPrefsFlush();
  return gfx->takeFrameDirty();
}

void wearCoreTouch(int action, int16_t x, int16_t y) {
  if (!gInitialized) return;
  wearTouchPush(action, x, y);
}

bool wearCoreBackPressed() {
  if (!gInitialized) return false;
  bool handled = true;
  if (kbOpen) kbOpen = false;
  else if (clockOpen) clockOpen = false;
  else if (choiceKind) choiceKind = 0;
  else if (confirmUntil) confirmUntil = 0;
  else if (feedMenuUntil) feedMenuUntil = 0;
  else if (playMenuUntil) playMenuUntil = 0;
  else if (galleryDetail) { galleryDetail = 0; galleryPmd.unload(); galleryDirty = true; }
  else if (galleryOpen) { galleryOpen = false; galleryPmd.unload(); }
  else if (cardOpen) cardOpen = false;
  else if (boxOpen) boxOpen = false;
  else if (memOpen) memOpen = false;
  else if (gameOpen) gameOpen = false;
  else if (sackOpen) sackOpen = false;
  else if (battle.isOpen()) closeBattle();
  else handled = false;
  if (handled) {
    screenKeyValid = false;
    lastRender = millis() - 200u;
    return true;
  }
  pet.setClock(rtcEpoch());
  wearPrefsFlush();
  return false;
}

void wearCoreRotary(int delta) {
  if (!gInitialized || delta == 0) return;
  int dir = delta > 0 ? -1 : 1;
  if (galleryOpen && !galleryDetail) onSwipe(dir);
  else if (cardOpen) onSwipe(dir);
  screenKeyValid = false;
  lastRender = millis() - 200u;
}

void wearCorePause() {
  if (!gInitialized) return;
  wearClockSetPaused(true);
  pet.setClock(rtcEpoch());
  wearPrefsFlush();
}

void wearCoreResume() {
  if (!gInitialized) return;
  wearClockSetPaused(false);
  if (gFirstResumePending) {
    gFirstResumePending = false;
  } else {
    pet.syncClock(rtcEpoch());
  }
  lastInteract = millis();
  dimStage = 0;
  screenOff = false;
  screenKeyValid = false;
  galleryDirty = true;
  gLastFingerprint = petFingerprint();
}

const uint16_t *wearCoreFramebuffer() { return gfx->frontBuffer(); }
int wearCoreWidth() { return gfx->width(); }
int wearCoreHeight() { return gfx->height(); }

bool wearStepsEnabled() { return gStepsEnabled; }
bool wearNotifsEnabled() { return gNotifsEnabled; }

void wearCoreSetOptions(bool stepsEnabled, bool notifsEnabled) {
  gStepsEnabled = stepsEnabled;
  gNotifsEnabled = notifsEnabled;
  if (gInitialized) {
    saveWearOptions();
    screenKeyValid = false;
    lastRender = millis() - 200u;
  }
}

void wearCoreRequestToggle(int feature, bool enable) {
  if (gToggleRequestCb) {
    gToggleRequestCb(feature, enable);
    return;
  }
  bool nextSteps = (feature == WEAR_FEATURE_STEPS) ? enable : gStepsEnabled;
  bool nextNotifs = (feature == WEAR_FEATURE_NOTIFS) ? enable : gNotifsEnabled;
  wearCoreSetOptions(nextSteps, nextNotifs);
}

void wearSetToggleRequestCallback(void (*fn)(int feature, bool enable)) {
  gToggleRequestCb = fn;
}

void wearCoreAddSteps(uint32_t delta) {
  if (!gInitialized || !gStepsEnabled || delta == 0) return;
  pet.addSteps(delta);
  syncMutationIfChanged();
  wearPrefsFlush();
  screenKeyValid = false;
  lastRender = millis() - 200u;
}

uint32_t wearCoreStepsToday() {
  return gInitialized ? pet.stepsToday : 0u;
}

void wearCoreGetNotifSnapshot(WearNotifSnapshot *out) {
  if (!out) return;
  std::memset(out, 0, sizeof(*out));
  out->notifsEnabled = gNotifsEnabled;
  out->minutesToCare = -1;
  out->minutesToRested = -1;
  out->minutesToEvolve = -1;
  out->minutesToFarewell = -1;
  out->minutesToHatch = -1;
  if (!gInitialized) return;

  out->isEgg = pet.isEgg();
  out->sleeping = pet.sleeping;
  out->isActivePet = !pet.isEgg() && !pet.awaitingStarter() && pet.ceremony == CER_NONE;
  if (out->isActivePet && pet.speciesId >= 1 && pet.speciesId <= DEX_COUNT) {
    const char *nm = pet.nick[0] ? pet.nick : dexName(pet.speciesId);
    std::strncpy(out->petName, nm, sizeof(out->petName) - 1);
  } else {
    std::strncpy(out->petName, "PokeGatchi", sizeof(out->petName) - 1);
  }

  if (pet.isEgg() && !pet.awaitingStarter() && pet.ceremony == CER_NONE && pet.ageMinutes < 3) {
    out->minutesToHatch = static_cast<int32_t>(3 - pet.ageMinutes);
    return;
  }
  if (!out->isActivePet) return;

  if (pet.sleeping) {
    if (pet.energy < 100) {
      int32_t minsRested = static_cast<int32_t>((100 - pet.energy + 5) / 6);
      out->minutesToRested = std::max(minsRested, MIN_RESTED_ALERT_MIN);
    }
  } else {
    int32_t minsFull = pet.fullness > CARE_ALERT_THRESHOLD
                           ? static_cast<int32_t>((pet.fullness - CARE_ALERT_THRESHOLD + 1) / 2)
                           : 0;
    uint8_t otherMin = std::min(pet.joy, std::min(pet.energy, pet.hygiene));
    int32_t minsOther = otherMin > CARE_ALERT_THRESHOLD
                            ? static_cast<int32_t>(otherMin - CARE_ALERT_THRESHOLD)
                            : 0;
    out->minutesToCare = std::max(std::min(minsFull, minsOther), MIN_CARE_ALERT_MIN);
  }

  const DexEntry &d = DEX_TBL[pet.speciesId];
  if (d.evolvesTo != 0) {
    uint32_t neededLv = static_cast<uint32_t>(d.evolveLevel) + pet.careMistakes;
    uint32_t targetAgeMin = neededLv > 1U ? (neededLv - 1U) * MINUTES_PER_LEVEL : 0U;
    if (pet.ageMinutes < targetAgeMin) {
      out->minutesToEvolve = static_cast<int32_t>(targetAgeMin - pet.ageMinutes);
    }
  } else if (pet.ageMinutes < FAREWELL_AGE_MIN) {
    out->minutesToFarewell = static_cast<int32_t>(FAREWELL_AGE_MIN - pet.ageMinutes);
  }
}

void wearCoreGetComplicationSnapshot(WearComplicationSnapshot *out) {
  if (!out) return;
  std::memset(out, 0, sizeof(*out));
  out->speciesId = -1;
  out->evolveTargetAgeMin = -1;
  if (!gInitialized) return;

  out->speciesId = pet.speciesId;
  out->level = pet.level();
  out->fullness = pet.fullness;
  out->joy = pet.joy;
  out->energy = pet.energy;
  out->hygiene = pet.hygiene;
  out->eggCracks = pet.eggCracks();
  out->ageMinutes = static_cast<int32_t>(pet.ageMinutes);
  out->stepsToday = static_cast<int32_t>(pet.stepsToday);

  int32_t flags = 0;
  if (pet.sleeping) flags |= (1 << 0);
  if (pet.isEgg()) flags |= (1 << 1);
  if (pet.awaitingStarter()) flags |= (1 << 2);
  if (pet.shiny) flags |= (1 << 3);
  if (pet.wantEvolveButton()) flags |= (1 << 4);
  if (pet.wantFarewellButton()) flags |= (1 << 5);
  if (gStepsEnabled) flags |= (1 << 6);

  if (!pet.isEgg() && !pet.awaitingStarter() && pet.speciesId >= 1 && pet.speciesId <= DEX_COUNT) {
    const DexEntry &d = DEX_TBL[pet.speciesId];
    if (d.evolvesTo != 0) {
      flags |= (1 << 7);
      uint32_t neededLv = static_cast<uint32_t>(d.evolveLevel) + pet.careMistakes;
      out->evolveTargetAgeMin = static_cast<int32_t>(neededLv > 1U ? (neededLv - 1U) * MINUTES_PER_LEVEL : 0U);
    }
    const char *nm = pet.nick[0] ? pet.nick : dexName(pet.speciesId);
    std::strncpy(out->petName, nm, sizeof(out->petName) - 1);
  } else {
    std::strncpy(out->petName, "PokeGatchi", sizeof(out->petName) - 1);
  }
  out->flags = flags;
}

static uint32_t rgb565ToArgb(uint16_t c) {
  uint32_t r = ((c >> 11) & 31u) * 255u / 31u;
  uint32_t g = ((c >> 5) & 63u) * 255u / 63u;
  uint32_t b = (c & 31u) * 255u / 31u;
  return 0xFF000000u | (r << 16) | (g << 8) | b;
}

static void renderEggIcon(uint32_t *argbOut, int size) {
  int cx = size / 2, cy = size / 2 + 2;
  int rx = size / 3, ry = (size * 2) / 5;
  uint32_t spot = (pet.eggRarity() == R_LEGENDARIO) ? 0xFFE8A23Cu
                : (pet.eggRarity() == R_RARO)       ? 0xFF568CE8u
                                                    : 0xFF4FB864u;
  for (int y = 0; y < size; y++) {
    for (int x = 0; x < size; x++) {
      float dx = static_cast<float>(x - cx) / static_cast<float>(rx);
      float dy = static_cast<float>(y - cy) / static_cast<float>(ry);
      float narrow = dy < 0.0f ? (1.0f + (-dy) * 0.22f) : 1.0f;
      float dist = (dx * narrow) * (dx * narrow) + dy * dy;
      if (dist > 1.0f) continue;
      uint32_t col = dist >= 0.78f ? 0xFF2A2A36u : 0xFFF2EFE1u;
      int s1x = x - (cx - rx / 3), s1y = y - (cy - ry / 5);
      int s2x = x - (cx + rx / 3), s2y = y - (cy + ry / 5);
      if (dist < 0.78f && (s1x * s1x + s1y * s1y <= 18 || s2x * s2x + s2y * s2y <= 22)) col = spot;
      argbOut[y * size + x] = col;
    }
  }
}

bool wearCoreRenderPetIcon(uint32_t *argbOut, int size) {
  if (!gInitialized || !argbOut || size <= 8) return false;
  std::memset(argbOut, 0, static_cast<size_t>(size) * size * sizeof(uint32_t));
  if (pet.awaitingStarter()) return false;
  if (pet.isEgg()) { renderEggIcon(argbOut, size); return true; }
  ensureMon();
  if (!pmd.loaded || !pmd.has(PMD_IDLE)) return false;

  const PmdAct &a = pmd.acts[PMD_IDLE];
  if (!a.data || a.w == 0 || a.h == 0) return false;
  int minX = a.w, maxX = -1, minY = a.h, maxY = -1;
  for (int y = 0; y < a.h; y++) {
    for (int x = 0; x < a.w; x++) {
      if (a.data[y * a.w + x] != 0xFF) {
        minX = std::min(minX, x); maxX = std::max(maxX, x);
        minY = std::min(minY, y); maxY = std::max(maxY, y);
      }
    }
  }
  if (maxX < minX || maxY < minY) return false;

  int bw = maxX - minX + 1, bh = maxY - minY + 1;
  int scale = std::max(1, std::min((size - 6) / bw, (size - 6) / bh));
  int ox = (size - bw * scale) / 2, oy = (size - bh * scale) / 2;
  for (int y = 0; y < bh; y++) {
    for (int x = 0; x < bw; x++) {
      uint8_t idx = a.data[(minY + y) * a.w + (minX + x)];
      if (idx == 0xFF || idx >= pmd.palCount) continue;
      uint32_t col = rgb565ToArgb(pmd.pal[idx]);
      for (int sy = 0; sy < scale; sy++) {
        int py = oy + y * scale + sy;
        if (py < 0 || py >= size) continue;
        for (int sx = 0; sx < scale; sx++) {
          int px = ox + x * scale + sx;
          if (px >= 0 && px < size) argbOut[py * size + px] = col;
        }
      }
    }
  }
  return true;
}

std::vector<uint8_t> wearCoreExportSave() {
  if (gInitialized) wearPrefsFlush();
  return wearPrefsExportBlob();
}

bool wearCoreMergeRemoteSave(const uint8_t *data, size_t len, bool remoteIsNewer) {
  if (!wearPrefsMergeBlob(data, len, remoteIsNewer)) return false;
  if (gInitialized) wearCoreReloadFromDisk();
  return true;
}

void wearCoreReloadFromDisk() {
  if (!gInitialized) return;
  pet.begin();
  loadWearOptions();
  ensureMon();
  gLastFingerprint = petFingerprint();
  screenKeyValid = false;
  galleryDirty = true;
  lastRender = millis() - 200u;
}

uint64_t wearCoreGetMutatedMs() {
  return wearPrefsGetMutatedMs();
}
