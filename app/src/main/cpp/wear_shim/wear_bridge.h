#pragma once

#include <cstdint>
#include <vector>

enum WearFeature : int {
  WEAR_FEATURE_STEPS = 0,
  WEAR_FEATURE_NOTIFS = 1,
};

struct WearNotifSnapshot {
  bool notifsEnabled;
  bool isActivePet;
  bool isEgg;
  bool sleeping;
  int32_t minutesToCare;
  int32_t minutesToRested;
  int32_t minutesToEvolve;
  int32_t minutesToFarewell;
  int32_t minutesToHatch;
  char petName[32];
};

struct WearComplicationSnapshot {
  int32_t speciesId;
  int32_t level;
  int32_t fullness;
  int32_t joy;
  int32_t energy;
  int32_t hygiene;
  int32_t eggCracks;
  int32_t flags;  // bit0:sleeping, bit1:isEgg, bit2:awaitingStarter, bit3:shiny, bit4:canEvolve, bit5:canFarewell, bit6:stepsEnabled, bit7:evolvesPossible
  int32_t ageMinutes;
  int32_t evolveTargetAgeMin;
  int32_t stepsToday;
  char petName[32];
};

void wearCoreInit(const char *saveDir, const char *assetsDir);
bool wearCoreStep();
void wearCoreTouch(int action, int16_t x, int16_t y);
bool wearCoreBackPressed();
void wearCoreRotary(int delta);
void wearCorePause();
void wearCoreResume();
const uint16_t *wearCoreFramebuffer();
int wearCoreWidth();
int wearCoreHeight();

bool wearStepsEnabled();
bool wearNotifsEnabled();
void wearCoreSetOptions(bool stepsEnabled, bool notifsEnabled);
void wearCoreRequestToggle(int feature, bool enable);
void wearSetToggleRequestCallback(void (*fn)(int feature, bool enable));
void wearCoreAddSteps(uint32_t delta);
uint32_t wearCoreStepsToday();
void wearCoreGetNotifSnapshot(WearNotifSnapshot *out);
void wearCoreGetComplicationSnapshot(WearComplicationSnapshot *out);
bool wearCoreRenderPetIcon(uint32_t *argbOut, int size);
std::vector<uint8_t> wearCoreExportSave();
bool wearCoreMergeRemoteSave(const uint8_t *data, size_t len, bool remoteIsNewer);
void wearCoreReloadFromDisk();
uint64_t wearCoreGetMutatedMs();
