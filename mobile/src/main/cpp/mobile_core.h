#pragma once

#include <cstddef>
#include <cstdint>
#include <vector>

void mobileInit(const char *saveDir);
void mobilePause();
void mobileResume();
void mobileTick();

void mobileChooseStarter(int16_t dex);
void mobileEggTap();
void mobileFeedBerry(uint8_t color);
void mobileFeedCandy();
bool mobileUseVitamin(uint8_t kind);
bool mobileBuyMartItem(int itemId);
bool mobileEquipHeldItem(int item);
bool mobileUseEvoItem(int item);
void mobilePlayQuick();
void mobilePlayBallResult(uint16_t score);
void mobileMemoryGameResult(uint8_t pairsMatched, bool cleared);
uint8_t mobileTrainStrength(uint16_t hits);
void mobileToggleSleep();
void mobileClean();
bool mobileSweepPoop();
bool mobileToggleFavorite(int16_t dex);
bool mobileSwapWithBox(int idx);
bool mobileRemoveBoxSlot(int idx);
bool mobileApplyTrade(
    int slot, int16_t speciesId, uint32_t ageMin, bool shiny,
    uint8_t gAtk, uint8_t gDef, uint8_t gSpe,
    uint8_t tAtk, uint8_t tDef, uint8_t tSpe,
    uint8_t bond, uint16_t medals, const char *nick);
int mobileGetBoxCount();
bool mobileFillBoxSlot(int slot, int32_t out[11]);
const char *mobileGetBoxNick(int slot);
void mobileCaress();
void mobileRename(const char *nick);
void mobileEvolve();
void mobileDeclineEvolve();
void mobileFarewell();
void mobileDeclineFarewell();
void mobileRelease();
void mobileRunaway();

void mobileSetOptions(bool stepsEnabled, bool notifsEnabled);
bool mobileStepsEnabled();
bool mobileNotifsEnabled();
void mobileAddSteps(uint32_t delta);
void mobileSetAudio(bool enabled, uint8_t volume);
void mobileSetLang(uint8_t lang);
void mobileSetWeather(uint8_t kind, int16_t tempF, uint16_t sunriseMin, uint16_t sunsetMin, uint32_t epochSec);
void mobileSetEggRegion(uint8_t region);
void mobileGetNotifSchedule(int32_t out[6]);

bool mobileStartBattle();
bool mobileStartGymBattle(int gymIdx);
bool mobileStartEliteFour(int region);
bool mobileAdvanceEliteFour();
bool mobileCatchBattleFoe(int ballKind);
void mobileBattleAction(int act);
void mobileCloseBattle();
void mobileRecordLinkBattleResult(bool won);
void mobilePlaySfx(int id);
std::vector<uint8_t> mobileExportSave();
bool mobileMergeRemoteSave(const uint8_t *data, size_t len, bool remoteIsNewer);
uint64_t mobileGetMutatedMs();
void mobileReloadFromDisk();

void mobileFillPetState(int32_t out[82]);
void mobileFillBattleState(int32_t out[38]);
void mobileFillDexSummary(int32_t out[386]);
void mobileFillDexDetail(int16_t dex, int32_t out[12]);

const char *mobilePetDisplayName();
const char *mobileSpeciesDisplayName(int16_t dex);
const char *mobileStatusText();
const char *mobileBattleLog();
const char *mobileNewMedalName();
