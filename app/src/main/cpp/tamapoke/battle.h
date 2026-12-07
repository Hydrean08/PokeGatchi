#pragma once

#include <cstdint>

class Pet;

enum BattlePhase : uint8_t {
  B_INACTIVE = 0,
  B_INPUT,
  B_FIRST_ACT,
  B_SECOND_ACT,
  B_VICTORY,
  B_DEFEAT
};

enum BattleAction : uint8_t {
  BACT_TACKLE = 0,
  BACT_SPECIAL,
  BACT_GUARD
};

struct BattleFighter {
  int16_t speciesId = 1;
  uint16_t level = 1;
  uint16_t hp = 50;
  uint16_t maxHp = 50;
  uint16_t atk = 50;
  uint16_t def = 50;
  uint16_t spe = 50;
  uint8_t type1 = 0;
  uint8_t type2 = 15;
  uint8_t charges = 2;
  bool shiny = false;
  bool guarding = false;
};

struct KantoGym {
  const char *leader;
  const char *badge;
  int16_t speciesId;
  uint8_t level;
};

constexpr int KANTO_GYM_COUNT = 24;
constexpr int TOTAL_GYM_COUNT = 24;
const KantoGym *getKantoGyms();

struct BattleState {
  BattlePhase phase = B_INACTIVE;
  BattleFighter player;
  BattleFighter foe;
  int8_t gymIndex = -1;
  bool isBoss = false;
  bool canCatch = false;
  bool caught = false;
  bool playerFirst = true;
  bool rewardApplied = false;
  uint8_t playerAct = BACT_TACKLE;
  uint8_t foeAct = BACT_TACKLE;
  bool playerAnimAtk = false;
  bool playerAnimHurt = false;
  bool foeAnimAtk = false;
  bool foeAnimHurt = false;
  uint32_t phaseUntil = 0;
  char logLine[48] = "";

  bool isOpen() const { return phase != B_INACTIVE; }
  void start(const Pet &pet, uint32_t nowMs);
  void startGym(const Pet &pet, int8_t gymIdx, uint32_t nowMs);
  uint8_t catchChancePct(const Pet &pet, uint8_t ballKind) const;
  bool tryCatchFoe(Pet &pet, uint8_t ballKind = 0);
  void chooseAction(BattleAction act, Pet &pet, uint32_t nowMs);
  void update(Pet &pet, uint32_t nowMs);
  void close();

 private:
  void executeTurnStep(bool actorIsPlayer, uint8_t act, uint32_t nowMs);
  uint8_t pickFoeAction() const;
  void finishBattle(bool won, Pet &pet);
};
