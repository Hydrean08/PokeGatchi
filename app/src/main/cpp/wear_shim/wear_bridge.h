#pragma once

#include <cstdint>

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
