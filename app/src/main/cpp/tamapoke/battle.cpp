#include "battle.h"

#include "audio.h"
#include "dex.h"
#include "pet.h"
#include "rtcbat.h"
#include "sdmon_asset_wear.h"
#include "types_gen1.h"

#include <algorithm>
#include <cstdio>
#include <cstring>

namespace {
constexpr uint32_t TURN_ANIM_MS = 700U;
constexpr uint8_t MAX_CHARGES = 3;
constexpr uint8_t BOSS_INTERVAL = 5;

constexpr int16_t BOSS_POOL[] = {
    3, 6, 9, 59, 65, 68, 94, 130, 131, 135, 143, 144, 145, 146, 149, 150,
    154, 157, 160, 181, 196, 212, 248, 249, 250,
    254, 257, 260, 282, 306, 330, 350, 373, 376, 382, 383, 384
};

constexpr KantoGym KANTO_GYMS[KANTO_GYM_COUNT] = {
    { "BROCK",    "Boulder",  95,  14 },
    { "MISTY",    "Cascade",  121, 21 },
    { "SURGE",    "Thunder",  26,  24 },
    { "ERIKA",    "Rainbow",  45,  29 },
    { "KOGA",     "Soul",     110, 43 },
    { "SABRINA",  "Marsh",    65,  43 },
    { "BLAINE",   "Volcano",  59,  47 },
    { "GIOVANNI", "Earth",    112, 50 },
    { "FALKNER",  "Zephyr",   164, 15 },
    { "BUGSY",    "Hive",     212, 20 },
    { "WHITNEY",  "Plain",    241, 24 },
    { "MORTY",    "Fog",      94,  28 },
    { "CHUCK",    "Storm",    62,  33 },
    { "JASMINE",  "Mineral",  208, 38 },
    { "PRYCE",    "Glacier",  221, 42 },
    { "CLAIR",    "Rising",   230, 48 },
    { "ROXANNE",  "Stone",    299, 16 },
    { "BRAWLY",   "Knuckle",  297, 21 },
    { "WATTSON",  "Dynamo",   310, 26 },
    { "FLANNERY", "Heat",     324, 31 },
    { "NORMAN",   "Balance",  289, 36 },
    { "WINONA",   "Feather",  334, 40 },
    { "LIZA",     "Mind",     338, 45 },
    { "WALLACE",  "Rain",     350, 52 },
};

static bool regionAllowedForMask(int16_t d, uint8_t mask) {
  if (d <= 151) return true;
  if (d <= 251) return (mask & 2) != 0;
  return (mask & 4) != 0;
}

uint16_t calcMaxHp(int16_t speciesId, uint16_t level) {
  const DexEntry &d = DEX_TBL[speciesId];
  uint32_t lv = level < 1U ? 1U : (level > 100U ? 100U : level);
  return static_cast<uint16_t>(((2U * d.bHp + 15U) * lv) / 100U + lv + 10U);
}

uint16_t calcFoeStat(uint8_t base, uint8_t gene, uint16_t level, uint8_t tr, uint16_t scalePct) {
  uint32_t lv = level < 1U ? 1U : (level > 100U ? 100U : level);
  uint32_t g = gene < 90U ? 90U : (gene > 110U ? 110U : gene);
  uint32_t iv = ((g - 90U) * 31U) / 20U;
  uint32_t ev = (static_cast<uint32_t>(tr > 100U ? 100U : tr) * 63U) / 100U;
  uint32_t val = (((2U * base + iv + ev) * lv) / 100U + 5U) * scalePct / 100U;
  return static_cast<uint16_t>(val < 5U ? 5U : val);
}

uint8_t specialPower(uint16_t level) {
  if (level <= 15U) return 40U;
  if (level <= 35U) return 65U;
  return 85U;
}

static uint8_t wildTimePhase(const Pet &pet) {
  uint32_t ep = pet.lastSeenEpoch ? pet.lastSeenEpoch : rtcEpoch();
  if (ep == 0) return 0;
  if (pet.hasFreshWeather(ep)) {
    uint16_t m = static_cast<uint16_t>((ep / 60U) % 1440U);
    if (m < pet.sunriseMin || m >= pet.sunsetMin + 45U) return 2;
    if (m < pet.sunriseMin + 75U || m >= pet.sunsetMin - 15U) return 1;
    return 0;
  }
  uint16_t h = static_cast<uint16_t>((ep / 3600U) % 24U);
  if (h < 6 || h >= 19) return 2;
  if (h < 8 || h >= 17) return 1;
  return 0;
}

static bool hasAnyType(TypePair tp, uint8_t t1, uint8_t t2 = 255, uint8_t t3 = 255, uint8_t t4 = 255) {
  return tp.t1 == t1 || tp.t2 == t1 || tp.t1 == t2 || tp.t2 == t2 ||
         tp.t1 == t3 || tp.t2 == t3 || tp.t1 == t4 || tp.t2 == t4;
}

static bool matchesSpawnFlavor(TypePair tp, uint8_t phase, uint8_t wKind) {
  bool timeMatch = (phase == 2) ? hasAnyType(tp, T_GHOST, T_DARK, T_POISON, T_PSYCHIC)
                 : (phase == 1) ? hasAnyType(tp, T_FIRE, T_DRAGON, T_FAIRY, T_PSYCHIC)
                 : hasAnyType(tp, T_GRASS, T_BUG, T_FLYING, T_NORMAL) || hasAnyType(tp, T_ROCK, T_WATER, T_GROUND);
  bool wthMatch = false;
  if (wKind == WTH_CLEAR) wthMatch = hasAnyType(tp, T_FIRE, T_GRASS, T_GROUND, T_NORMAL);
  else if (wKind == WTH_CLOUDY) wthMatch = hasAnyType(tp, T_FAIRY, T_FIGHTING, T_POISON, T_NORMAL);
  else if (wKind == WTH_RAIN) wthMatch = hasAnyType(tp, T_WATER, T_GRASS, T_BUG);
  else if (wKind == WTH_SNOW) wthMatch = hasAnyType(tp, T_ICE, T_STEEL);
  else if (wKind == WTH_FOG) wthMatch = hasAnyType(tp, T_GHOST, T_PSYCHIC, T_DARK);
  else if (wKind == WTH_STORM) wthMatch = hasAnyType(tp, T_ELECTRIC, T_WATER, T_DRAGON);
  return timeMatch || wthMatch;
}

int16_t pickFoeSpecies(const Pet &pet, bool isBoss, int16_t avoidDex) {
  uint8_t mask = wearInstalledRegionsMask();
  uint16_t playerLevel = pet.level();
  if (isBoss) {
    constexpr int count = static_cast<int>(sizeof(BOSS_POOL) / sizeof(BOSS_POOL[0]));
    for (int t = 0; t < 16; t++) {
      int16_t cand = BOSS_POOL[random(count)];
      if (regionAllowedForMask(cand, mask)) return cand;
    }
    return BOSS_POOL[random(16)];
  }
  uint8_t phase = wildTimePhase(pet);
  uint32_t ep = pet.lastSeenEpoch ? pet.lastSeenEpoch : rtcEpoch();
  uint8_t wKind = pet.hasFreshWeather(ep) ? pet.weatherKind : WTH_NONE;
  bool allowNocturnal = (phase == 2 || wKind == WTH_FOG);
  bool preferBoosted = (random(100) < 70);
  int16_t maxDex = (mask & 4) ? 386 : ((mask & 2) ? 251 : 151);

  for (int pass = 0; pass < 3; pass++) {
    for (int tries = 0; tries < 36; tries++) {
      int16_t dex = static_cast<int16_t>(1 + random(maxDex));
      if (!regionAllowedForMask(dex, mask) || dex == avoidDex) continue;
      const DexEntry &d = DEX_TBL[dex];
      if (d.rarity == R_LEGENDARIO && playerLevel < 25) continue;
      if (playerLevel < 14 && d.evolvesTo == 0 && d.bAtk + d.bDef + d.bHp > 210) continue;
      TypePair tp = dexTypes(dex);
      if (pass < 2 && !allowNocturnal && hasAnyType(tp, T_GHOST, T_DARK)) continue;
      if (pass == 0 && preferBoosted && !matchesSpawnFlavor(tp, phase, wKind)) continue;
      return dex;
    }
  }
  return (avoidDex == 25) ? 133 : 25;
}

uint16_t calcDamage(const BattleFighter &atkF, const BattleFighter &defF,
                    uint8_t moveType, uint8_t power, uint8_t *effOut, bool *critOut) {
  uint8_t effX4 = typeEffectivenessX4(moveType, defF.type1, defF.type2);
  *effOut = effX4;
  *critOut = false;
  if (effX4 == 0) return 0;

  uint16_t lv = atkF.level < 1U ? 1U : (atkF.level > 100U ? 100U : atkF.level);
  float atkRatio = static_cast<float>(atkF.atk) / static_cast<float>(std::max<uint16_t>(5, defF.def));
  float dmg = (((2.0f * static_cast<float>(lv) / 5.0f + 2.0f) * static_cast<float>(power) * atkRatio) / 50.0f) + 2.0f;

  if (moveType == atkF.type1 || (atkF.type2 < T_COUNT && moveType == atkF.type2)) {
    dmg *= 1.5f;
  }
  dmg *= static_cast<float>(effX4) / 4.0f;

  if (defF.guarding) dmg *= 0.5f;

  if (random(16) == 0) {
    dmg *= 1.5f;
    *critOut = true;
  }

  dmg *= (85.0f + static_cast<float>(random(16))) / 100.0f;
  int finalDmg = static_cast<int>(dmg + 0.5f);
  return static_cast<uint16_t>(finalDmg < 1 ? 1 : finalDmg);
}
}  // namespace

const KantoGym *getKantoGyms() { return KANTO_GYMS; }

void BattleState::start(const Pet &pet, uint32_t nowMs) {
  *this = BattleState{};
  if (pet.isEgg() || pet.speciesId < 1 || pet.speciesId > DEX_COUNT) return;

  gymIndex = -1;
  canCatch = false;
  caught = false;
  isBoss = ((pet.battleStreak + 1U) % BOSS_INTERVAL) == 0;
  player.speciesId = pet.speciesId;
  player.level = pet.level();
  player.maxHp = calcMaxHp(player.speciesId, player.level);
  player.hp = player.maxHp;
  player.atk = std::max<uint16_t>(5, pet.atkStat());
  player.def = std::max<uint16_t>(5, pet.defStat());
  player.spe = std::max<uint16_t>(5, pet.speStat());
  TypePair pt = dexTypes(player.speciesId);
  player.type1 = pt.t1;
  player.type2 = pt.t2;
  player.charges = 2;
  player.shiny = pet.shiny;

  foe.speciesId = pickFoeSpecies(pet, isBoss, player.speciesId);
  int lvlOffset = isBoss ? 2 : static_cast<int>(random(4)) - 2;
  int fLvl = static_cast<int>(player.level) + lvlOffset;
  foe.level = static_cast<uint16_t>(fLvl < 1 ? 1 : fLvl);
  const DexEntry &fd = DEX_TBL[foe.speciesId];
  uint16_t scalePct = isBoss ? 105 : 95;
  uint8_t foeTr = isBoss ? 25 : 0;
  foe.maxHp = static_cast<uint16_t>(calcMaxHp(foe.speciesId, foe.level) * scalePct / 100U);
  foe.hp = foe.maxHp;
  foe.atk = calcFoeStat(fd.bAtk, 100, foe.level, foeTr, scalePct);
  foe.def = calcFoeStat(fd.bDef, 100, foe.level, foeTr, scalePct);
  foe.spe = calcFoeStat(fd.bSpe, 100, foe.level, foeTr, scalePct);
  TypePair ft = dexTypes(foe.speciesId);
  foe.type1 = ft.t1;
  foe.type2 = ft.t2;
  foe.charges = 2;
  foe.shiny = isBoss ? (random(32) == 0) : (random(128) == 0);

  phase = B_INPUT;
  phaseUntil = nowMs;
  std::snprintf(logLine, sizeof(logLine), isBoss ? "BOSS %s appeared!" : "Wild %s appeared!",
                dexName(foe.speciesId));
}

void BattleState::startGym(const Pet &pet, int8_t gIdx, uint32_t nowMs) {
  *this = BattleState{};
  if (pet.isEgg() || pet.speciesId < 1 || pet.speciesId > DEX_COUNT) return;
  if (gIdx < 0 || gIdx >= KANTO_GYM_COUNT) return;

  gymIndex = gIdx;
  isBoss = true;
  canCatch = false;
  caught = false;
  const KantoGym &gym = KANTO_GYMS[gIdx];

  player.speciesId = pet.speciesId;
  player.level = pet.level();
  player.maxHp = calcMaxHp(player.speciesId, player.level);
  player.hp = player.maxHp;
  player.atk = std::max<uint16_t>(5, pet.atkStat());
  player.def = std::max<uint16_t>(5, pet.defStat());
  player.spe = std::max<uint16_t>(5, pet.speStat());
  TypePair pt = dexTypes(player.speciesId);
  player.type1 = pt.t1;
  player.type2 = pt.t2;
  player.charges = 2;
  player.shiny = pet.shiny;

  foe.speciesId = gym.speciesId;
  foe.level = gym.level;
  const DexEntry &fd = DEX_TBL[foe.speciesId];
  uint16_t scalePct = 108;
  foe.maxHp = static_cast<uint16_t>(calcMaxHp(foe.speciesId, foe.level) * scalePct / 100U);
  foe.hp = foe.maxHp;
  foe.atk = calcFoeStat(fd.bAtk, 105, foe.level, 35, scalePct);
  foe.def = calcFoeStat(fd.bDef, 105, foe.level, 35, scalePct);
  foe.spe = calcFoeStat(fd.bSpe, 105, foe.level, 35, scalePct);
  TypePair ft = dexTypes(foe.speciesId);
  foe.type1 = ft.t1;
  foe.type2 = ft.t2;
  foe.charges = 2;
  foe.shiny = false;

  phase = B_INPUT;
  phaseUntil = nowMs;
  std::snprintf(logLine, sizeof(logLine), "GYM %s sends %s!", gym.leader, dexName(foe.speciesId));
}

uint8_t BattleState::catchChancePct(const Pet &pet, uint8_t ballKind) const {
  if (gymIndex >= 0 || foe.speciesId < 1 || foe.speciesId > DEX_COUNT) return 0;
  if (ballKind == BALL_SHINY) return foe.shiny ? 100 : 0;
  const DexEntry &fd = DEX_TBL[foe.speciesId];
  int base = 55;
  if (fd.rarity == R_LEGENDARIO || isBoss) base = 5;
  else if (fd.evolvesTo == 0) base = 12;
  else if (fd.rarity == R_RARO || fd.rarity == R_EVO) base = 28;
  int mult = (ballKind == BALL_ULTRA) ? 230 : (ballKind == BALL_GREAT ? 160 : 100);
  int badgeCnt = 0;
  for (int i = 0; i < 24; i++) if (pet.gymBadges & (1u << i)) badgeCnt++;
  int pct = (base * mult) / 100 + std::min(5, badgeCnt / 4);
  if (pct < 1) pct = 1;
  if (pct > 90) pct = 90;
  return static_cast<uint8_t>(pct);
}

bool BattleState::tryCatchFoe(Pet &pet, uint8_t ballKind) {
  if (phase != B_VICTORY || gymIndex >= 0 || !canCatch || caught || ballKind >= BALL_COUNT) return false;
  if (pet.boxUsed >= BOX_CAPACITY) { canCatch = false; return false; }
  if (ballKind == BALL_SHINY && !foe.shiny) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "Shiny Ball: Shinies only!");
    return false;
  }
  static const char *const BNAMES[BALL_COUNT] = { "Poke", "Great", "Ultra", "Shiny" };
  if (pet.balls[ballKind] == 0) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "No %s Balls left!", BNAMES[ballKind]);
    return false;
  }
  uint8_t pct = catchChancePct(pet, ballKind);
  if (!pet.consumeBall(ballKind)) return false;
  canCatch = false;
  if (pct < 100 && random(100) >= pct) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "%s broke free (%u%%)!", dexName(foe.speciesId), pct);
    return false;
  }
  BoxMon m;
  m.speciesId = foe.speciesId;
  m.ageMinutes = (foe.level > 1 ? static_cast<uint32_t>(foe.level - 1) : 0U) * MINUTES_PER_LEVEL;
  m.geneAtk = static_cast<uint8_t>(90 + random(21));
  m.geneDef = static_cast<uint8_t>(90 + random(21));
  m.geneSpe = static_cast<uint8_t>(90 + random(21));
  m.bond = 5;
  m.shiny = foe.shiny ? 1 : 0;
  if (!pet.registerCaughtMon(m)) return false;
  caught = true;
  sfxPlay(SFX_MEDAL);
  std::snprintf(logLine, sizeof(logLine), "Caught %s (%u%%)!", dexName(foe.speciesId), pct);
  return true;
}

uint8_t BattleState::pickFoeAction() const {
  if (foe.hp * 4 < foe.maxHp && random(100) < 30) return BACT_GUARD;
  if (foe.charges > 0) {
    uint8_t specType = bestSpecialType(foe.type1, foe.type2, player.type1, player.type2);
    uint8_t eff = typeEffectivenessX4(specType, player.type1, player.type2);
    int chance = (eff >= 8) ? 75 : (eff <= 2) ? 20 : 50;
    if (random(100) < chance) return BACT_SPECIAL;
  }
  return BACT_TACKLE;
}

void BattleState::chooseAction(BattleAction act, Pet &pet, uint32_t nowMs) {
  if (phase != B_INPUT) return;
  if (act == BACT_SPECIAL && player.charges == 0) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "Need charge! Use TACKLE/GUARD");
    return;
  }
  playerAct = act;
  foeAct = pickFoeAction();
  player.guarding = (playerAct == BACT_GUARD);
  foe.guarding = (foeAct == BACT_GUARD);

  if (playerAct == BACT_GUARD && foeAct != BACT_GUARD) playerFirst = true;
  else if (foeAct == BACT_GUARD && playerAct != BACT_GUARD) playerFirst = false;
  else if (player.spe != foe.spe) playerFirst = (player.spe > foe.spe);
  else playerFirst = (random(2) == 0);

  phase = B_FIRST_ACT;
  executeTurnStep(playerFirst, playerFirst ? playerAct : foeAct, nowMs);
  if (player.hp == 0) finishBattle(false, pet);
  else if (foe.hp == 0) finishBattle(true, pet);
}

void BattleState::executeTurnStep(bool actorIsPlayer, uint8_t act, uint32_t nowMs) {
  BattleFighter &atkF = actorIsPlayer ? player : foe;
  BattleFighter &defF = actorIsPlayer ? foe : player;
  playerAnimAtk = playerAnimHurt = foeAnimAtk = foeAnimHurt = false;
  phaseUntil = nowMs + TURN_ANIM_MS;

  if (act == BACT_GUARD) {
    uint16_t heal = std::max<uint16_t>(5, atkF.maxHp / 10);
    atkF.hp = std::min<uint16_t>(atkF.maxHp, atkF.hp + heal);
    if (atkF.charges < MAX_CHARGES) atkF.charges++;
    sfxPlay(SFX_TAP);
    std::snprintf(logLine, sizeof(logLine), "%s guarded! +%uHP",
                  actorIsPlayer ? "You" : dexName(foe.speciesId), heal);
    return;
  }

  uint8_t moveType = (act == BACT_SPECIAL)
                         ? bestSpecialType(atkF.type1, atkF.type2, defF.type1, defF.type2)
                         : static_cast<uint8_t>(T_NORMAL);
  uint8_t power = (act == BACT_SPECIAL) ? specialPower(atkF.level) : 40U;
  const char *moveName = (act == BACT_SPECIAL) ? TYPE_MOVES[moveType] : "TACKLE";
  if (act == BACT_SPECIAL) {
    if (atkF.charges > 0) atkF.charges--;
  } else if (atkF.charges < MAX_CHARGES) {
    atkF.charges++;
  }

  uint8_t effX4 = 4;
  bool crit = false;
  uint16_t dmg = calcDamage(atkF, defF, moveType, power, &effX4, &crit);
  defF.hp = (dmg >= defF.hp) ? 0 : static_cast<uint16_t>(defF.hp - dmg);

  if (actorIsPlayer) { playerAnimAtk = true; foeAnimHurt = (dmg > 0); }
  else { foeAnimAtk = true; playerAnimHurt = (dmg > 0); }

  if (effX4 == 0) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "%s: NO EFFECT!", moveName);
  } else if (effX4 >= 8) {
    sfxPlay(SFX_MEDAL);
    std::snprintf(logLine, sizeof(logLine), "%s SUPER! -%u%s", moveName, dmg, crit ? " CRIT" : "");
  } else if (effX4 <= 2) {
    sfxPlay(SFX_PLAY);
    std::snprintf(logLine, sizeof(logLine), "%s weak... -%u", moveName, dmg);
  } else {
    sfxPlay(SFX_PLAY);
    std::snprintf(logLine, sizeof(logLine), "%s hits! -%u%s", moveName, dmg, crit ? " CRIT" : "");
  }
}

void BattleState::update(Pet &pet, uint32_t nowMs) {
  if (phase != B_FIRST_ACT && phase != B_SECOND_ACT) return;
  if (static_cast<int32_t>(phaseUntil - nowMs) > 0) return;

  if (phase == B_FIRST_ACT) {
    phase = B_SECOND_ACT;
    executeTurnStep(!playerFirst, playerFirst ? foeAct : playerAct, nowMs);
    if (player.hp == 0) finishBattle(false, pet);
    else if (foe.hp == 0) finishBattle(true, pet);
  } else {
    playerAnimAtk = playerAnimHurt = foeAnimAtk = foeAnimHurt = false;
    player.guarding = foe.guarding = false;
    phase = B_INPUT;
  }
}

void BattleState::finishBattle(bool won, Pet &pet) {
  playerAnimAtk = playerAnimHurt = foeAnimAtk = foeAnimHurt = false;
  phase = won ? B_VICTORY : B_DEFEAT;
  bool firstBadge = (gymIndex >= 0) && ((pet.gymBadges & (1u << gymIndex)) == 0);
  if (!rewardApplied) {
    rewardApplied = true;
    pet.battleResult(won, isBoss, gymIndex >= 0);
    if (won && gymIndex >= 0) {
      pet.awardGymBadge(gymIndex);
    }
  }
  if (won) {
    canCatch = (gymIndex < 0 && pet.boxUsed < BOX_CAPACITY);
    sfxPlay(SFX_MEDAL);
    if (gymIndex >= 0) {
      std::snprintf(logLine, sizeof(logLine),
                    firstBadge ? "%s Badge! +2 Ultra" : "%s Win! +1 Great",
                    KANTO_GYMS[gymIndex].badge);
    } else if (isBoss) {
      std::snprintf(logLine, sizeof(logLine), "BOSS WIN! +1 Great Ball");
    } else if (pet.battleWins % 3U == 0) {
      std::snprintf(logLine, sizeof(logLine), "WIN! +10XP +1 Poke Ball");
    } else {
      std::snprintf(logLine, sizeof(logLine), "WIN! +10XP +2ATK");
    }
  } else {
    canCatch = false;
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "Fainted! +4XP +1DEF");
  }
}

void BattleState::close() {
  phase = B_INACTIVE;
  playerAnimAtk = playerAnimHurt = foeAnimAtk = foeAnimHurt = false;
}
