#include "wear_bridge.h"

#include "Arduino.h"
#include "Arduino_GFX_Library.h"
#include "Preferences.h"
#include "TouchDrvCSTXXX.hpp"
#include "audio.h"
#include "rtcbat.h"
#include "sdmon.h"
#include "tamapoke_prototypes.h"

#include <algorithm>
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
void (*gToggleRequestCb)(int feature, bool enable) = nullptr;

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
  if (assetsDir) {
    extern void wearSetAssetsDir(const char *);
    wearSetAssetsDir(assetsDir);
  }
  setup();
  loadWearOptions();
  lastRender = millis() - 200u;
  gInitialized = true;
  gFirstResumePending = true;
}

bool wearCoreStep() {
  if (!gInitialized) return false;
  loop();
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
  else if (galleryDetail) { galleryDetail = 0; galleryPmd.unload(); galleryDirty = true; }
  else if (galleryOpen) { galleryOpen = false; galleryPmd.unload(); }
  else if (cardOpen) cardOpen = false;
  else if (gameOpen) gameOpen = false;
  else if (sackOpen) sackOpen = false;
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
  if (out->isActivePet && pet.speciesId >= 1 && pet.speciesId <= 151) {
    const char *nm = pet.nick[0] ? pet.nick : dexName(pet.speciesId);
    std::strncpy(out->petName, nm, sizeof(out->petName) - 1);
  } else {
    std::strncpy(out->petName, "TamaPoke", sizeof(out->petName) - 1);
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
