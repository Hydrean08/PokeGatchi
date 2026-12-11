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

constexpr EliteFourFoe E4_ROSTER[3][5] = {
    {
        { "LORELEI", 131, 52 }, { "BRUNO", 68, 53 }, { "AGATHA", 94, 54 },
        { "LANCE", 149, 56 },   { "CHAMPION", 150, 60 },
    },
    {
        { "WILL", 178, 52 },    { "KOGA", 169, 53 }, { "BRUNO", 237, 54 },
        { "KAREN", 197, 56 },   { "CHAMPION", 248, 60 },
    },
    {
        { "SIDNEY", 359, 52 },  { "PHOEBE", 356, 53 }, { "GLACIA", 365, 54 },
        { "DRAKE", 373, 56 },   { "CHAMPION", 376, 60 },
    },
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
  uint16_t effAtk = (atkF.status == BST_BURN) ? std::max<uint16_t>(5, atkF.atk / 2U) : atkF.atk;
  float atkRatio = static_cast<float>(effAtk) / static_cast<float>(std::max<uint16_t>(5, defF.def));
  float dmg = (((2.0f * static_cast<float>(lv) / 5.0f + 2.0f) * static_cast<float>(power) * atkRatio) / 50.0f) + 2.0f;

  if (moveType == atkF.type1 || (atkF.type2 < T_COUNT && moveType == atkF.type2)) {
    dmg *= 1.5f;
  }
  dmg *= static_cast<float>(effX4) / 4.0f;
  if (atkF.heldItem == HELD_CHOICE_BAND) dmg *= 1.25f;
  if (defF.guarding) dmg *= 0.5f;

  int critDenom = (atkF.heldItem == HELD_SCOPE_LENS) ? 8 : 16;
  if (random(critDenom) == 0) {
    dmg *= 1.5f;
    *critOut = true;
  }

  dmg *= (85.0f + static_cast<float>(random(16))) / 100.0f;
  int finalDmg = static_cast<int>(dmg + 0.5f);
  return static_cast<uint16_t>(finalDmg < 1 ? 1 : finalDmg);
}

const char *statusShortName(uint8_t st) {
  switch (st) {
    case BST_BURN:     return "BRN";
    case BST_PARALYZE: return "PAR";
    case BST_POISON:   return "PSN";
    case BST_FREEZE:   return "FRZ";
    case BST_SLEEP:    return "SLP";
    default:           return "";
  }
}

uint8_t maybeInflictStatus(BattleFighter &defF, uint8_t moveType) {
  if (defF.hp == 0 || defF.status != BST_NONE || random(100) >= 20) return BST_NONE;
  uint8_t next = BST_NONE;
  if (moveType == T_FIRE && defF.type1 != T_FIRE && defF.type2 != T_FIRE) next = BST_BURN;
  else if (moveType == T_ELECTRIC && defF.type1 != T_ELECTRIC && defF.type2 != T_ELECTRIC &&
           defF.type1 != T_GROUND && defF.type2 != T_GROUND) next = BST_PARALYZE;
  else if (moveType == T_POISON && defF.type1 != T_POISON && defF.type2 != T_POISON &&
           defF.type1 != T_STEEL && defF.type2 != T_STEEL) next = BST_POISON;
  else if (moveType == T_ICE && defF.type1 != T_ICE && defF.type2 != T_ICE) next = BST_FREEZE;
  else if (moveType == T_GRASS && defF.type1 != T_GRASS && defF.type2 != T_GRASS) next = BST_SLEEP;
  if (next != BST_NONE) {
    defF.status = next;
    defF.sleepTurns = (next == BST_SLEEP) ? static_cast<uint8_t>(1 + random(2)) : 0;
  }
  return next;
}

void tickEndOfTurn(BattleFighter &f) {
  if (f.hp == 0) return;
  if (f.status == BST_BURN || f.status == BST_POISON) {
    uint16_t dot = std::max<uint16_t>(1, f.maxHp / 8U);
    f.hp = (dot >= f.hp) ? 0 : static_cast<uint16_t>(f.hp - dot);
  }
  if (f.hp > 0 && f.heldItem == HELD_LEFTOVERS && f.hp < f.maxHp) {
    uint16_t heal = std::max<uint16_t>(1, f.maxHp / 16U);
    f.hp = std::min<uint16_t>(f.maxHp, f.hp + heal);
  }
}
}  // namespace

const KantoGym *getKantoGyms() { return KANTO_GYMS; }

const EliteFourFoe *getEliteFourFoe(int8_t region, int8_t round) {
  if (region < 0 || region > 2 || round < 0 || round > 4) return nullptr;
  return &E4_ROSTER[region][round];
}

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
  player.heldItem = pet.heldItem;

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
  player.heldItem = pet.heldItem;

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

static void initE4Foe(BattleFighter &foe, const EliteFourFoe &e4, int8_t round) {
  foe = BattleFighter{};
  foe.speciesId = e4.speciesId;
  foe.level = e4.level;
  const DexEntry &fd = DEX_TBL[foe.speciesId];
  uint16_t scalePct = (round == 4) ? 112U : 108U;
  uint8_t tr = static_cast<uint8_t>(40 + round * 5);
  foe.maxHp = static_cast<uint16_t>(((2U * fd.bHp + 15U) * foe.level / 100U + foe.level + 10U) * scalePct / 100U);
  foe.hp = foe.maxHp;
  uint32_t lv = foe.level;
  uint32_t ev = (static_cast<uint32_t>(tr) * 63U) / 100U;
  foe.atk = static_cast<uint16_t>((((2U * fd.bAtk + 23U + ev) * lv) / 100U + 5U) * scalePct / 100U);
  foe.def = static_cast<uint16_t>((((2U * fd.bDef + 23U + ev) * lv) / 100U + 5U) * scalePct / 100U);
  foe.spe = static_cast<uint16_t>((((2U * fd.bSpe + 23U + ev) * lv) / 100U + 5U) * scalePct / 100U);
  TypePair ft = dexTypes(foe.speciesId);
  foe.type1 = ft.t1;
  foe.type2 = ft.t2;
  foe.charges = 2;
  foe.heldItem = (round == 4) ? HELD_LEFTOVERS : (round == 3 ? HELD_SCOPE_LENS : HELD_NONE);
}

bool BattleState::startEliteFour(const Pet &pet, int8_t region, uint32_t nowMs) {
  if (pet.isEgg() || pet.sleeping || pet.ceremony != CER_NONE || pet.energy < 10 || pet.speciesId < 1 || pet.speciesId > DEX_COUNT) return false;
  if (region < 0 || region > 2) return false;
  if (((pet.gymBadges >> (region * 8)) & 0xFFu) != 0xFFu) return false;
  *this = BattleState{};
  e4Region = region;
  e4Round = 0;
  isBoss = true;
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
  player.heldItem = pet.heldItem;

  const EliteFourFoe &e4 = E4_ROSTER[region][0];
  initE4Foe(foe, e4, 0);
  phase = B_INPUT;
  phaseUntil = nowMs;
  std::snprintf(logLine, sizeof(logLine), "E4 %s sends %s!", e4.trainer, dexName(foe.speciesId));
  return true;
}

bool BattleState::advanceEliteFour(const Pet &pet, uint32_t nowMs) {
  if (phase != B_VICTORY || e4Region < 0 || e4Round >= 4) return false;
  if (pet.isEgg() || pet.sleeping || pet.ceremony != CER_NONE) return false;
  e4Round++;
  rewardApplied = false;
  canCatch = false;
  caught = false;
  player.guarding = false;
  const EliteFourFoe &e4 = E4_ROSTER[e4Region][e4Round];
  initE4Foe(foe, e4, e4Round);
  phase = B_INPUT;
  phaseUntil = nowMs;
  std::snprintf(logLine, sizeof(logLine), "%s sends %s! (%d/5)", e4.trainer, dexName(foe.speciesId), e4Round + 1);
  return true;
}

uint8_t BattleState::catchChancePct(const Pet &pet, uint8_t ballKind) const {
  if (gymIndex >= 0 || e4Region >= 0 || foe.speciesId < 1 || foe.speciesId > DEX_COUNT) return 0;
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
  if (phase != B_VICTORY || gymIndex >= 0 || e4Region >= 0 || !canCatch || caught || ballKind >= BALL_COUNT) return false;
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
  if (act == BACT_POTION) {
    if (!pet.consumeBattlePotion()) {
      sfxPlay(SFX_DENY);
      std::snprintf(logLine, sizeof(logLine), "No Potions left!");
      return;
    }
  }
  playerAct = act;
  foeAct = pickFoeAction();
  player.guarding = (playerAct == BACT_GUARD);
  foe.guarding = (foeAct == BACT_GUARD);

  bool pPri = (playerAct == BACT_GUARD || playerAct == BACT_POTION);
  bool fPri = (foeAct == BACT_GUARD || foeAct == BACT_POTION);
  if (pPri != fPri) {
    playerFirst = pPri;
  } else {
    bool pQc = (player.heldItem == HELD_QUICK_CLAW) && (random(100) < 25);
    bool fQc = (foe.heldItem == HELD_QUICK_CLAW) && (random(100) < 25);
    if (pQc != fQc) {
      playerFirst = pQc;
    } else {
      uint16_t pSpe = (player.status == BST_PARALYZE) ? (player.spe / 2U) : player.spe;
      uint16_t fSpe = (foe.status == BST_PARALYZE) ? (foe.spe / 2U) : foe.spe;
      if (pSpe != fSpe) playerFirst = (pSpe > fSpe);
      else playerFirst = (random(2) == 0);
    }
  }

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

  if (act == BACT_POTION) {
    uint16_t heal = std::max<uint16_t>(20, atkF.maxHp / 2U);
    atkF.hp = std::min<uint16_t>(atkF.maxHp, atkF.hp + heal);
    atkF.status = BST_NONE;
    atkF.sleepTurns = 0;
    sfxPlay(SFX_MEDAL);
    std::snprintf(logLine, sizeof(logLine), "Potion! +%uHP cured", heal);
    return;
  }

  if (act == BACT_GUARD) {
    uint16_t heal = std::max<uint16_t>(5, atkF.maxHp / 10);
    atkF.hp = std::min<uint16_t>(atkF.maxHp, atkF.hp + heal);
    if (atkF.charges < MAX_CHARGES) atkF.charges++;
    sfxPlay(SFX_TAP);
    std::snprintf(logLine, sizeof(logLine), "%s guarded! +%uHP",
                  actorIsPlayer ? "You" : dexName(foe.speciesId), heal);
    return;
  }

  const char *who = actorIsPlayer ? "You" : dexName(foe.speciesId);
  if (atkF.status == BST_FREEZE) {
    if (random(4) == 0) atkF.status = BST_NONE;
    else {
      sfxPlay(SFX_DENY);
      std::snprintf(logLine, sizeof(logLine), "%s is frozen!", who);
      return;
    }
  } else if (atkF.status == BST_SLEEP) {
    if (atkF.sleepTurns > 0) {
      atkF.sleepTurns--;
      sfxPlay(SFX_DENY);
      std::snprintf(logLine, sizeof(logLine), "%s is asleep!", who);
      return;
    }
    atkF.status = BST_NONE;
  } else if (atkF.status == BST_PARALYZE && random(4) == 0) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "%s is paralyzed!", who);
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
  bool sashed = false;
  if (dmg >= defF.hp && defF.heldItem == HELD_FOCUS_SASH && !defF.sashUsed && defF.hp > 1) {
    dmg = static_cast<uint16_t>(defF.hp - 1);
    defF.sashUsed = true;
    sashed = true;
  }
  defF.hp = (dmg >= defF.hp) ? 0 : static_cast<uint16_t>(defF.hp - dmg);
  uint8_t newSt = (act == BACT_SPECIAL && dmg > 0) ? maybeInflictStatus(defF, moveType) : BST_NONE;

  if (actorIsPlayer) { playerAnimAtk = true; foeAnimHurt = (dmg > 0); }
  else { foeAnimAtk = true; playerAnimHurt = (dmg > 0); }

  const char *stTag = (newSt != BST_NONE) ? statusShortName(newSt) : "";
  if (effX4 == 0) {
    sfxPlay(SFX_DENY);
    std::snprintf(logLine, sizeof(logLine), "%s: NO EFFECT!", moveName);
  } else if (sashed) {
    sfxPlay(SFX_MEDAL);
    std::snprintf(logLine, sizeof(logLine), "%s -%u! Focus Sash!", moveName, dmg);
  } else if (effX4 >= 8) {
    sfxPlay(SFX_MEDAL);
    std::snprintf(logLine, sizeof(logLine), "%s SUPER! -%u%s %s", moveName, dmg, crit ? " CRIT" : "", stTag);
  } else if (effX4 <= 2) {
    sfxPlay(SFX_PLAY);
    std::snprintf(logLine, sizeof(logLine), "%s weak -%u %s", moveName, dmg, stTag);
  } else {
    sfxPlay(SFX_PLAY);
    std::snprintf(logLine, sizeof(logLine), "%s hits! -%u%s %s", moveName, dmg, crit ? " CRIT" : "", stTag);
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
    tickEndOfTurn(player);
    tickEndOfTurn(foe);
    if (player.hp == 0) finishBattle(false, pet);
    else if (foe.hp == 0) finishBattle(true, pet);
    else phase = B_INPUT;
  }
}

void BattleState::finishBattle(bool won, Pet &pet) {
  playerAnimAtk = playerAnimHurt = foeAnimAtk = foeAnimHurt = false;
  phase = won ? B_VICTORY : B_DEFEAT;
  bool firstBadge = (gymIndex >= 0) && ((pet.gymBadges & (1u << gymIndex)) == 0);
  if (!rewardApplied) {
    rewardApplied = true;
    if (e4Region < 0 || !won || e4Round == 4) {
      pet.battleResult(won, isBoss, gymIndex >= 0 || e4Region >= 0);
    }
    if (won && gymIndex >= 0) {
      pet.awardGymBadge(gymIndex);
    } else if (won && e4Region >= 0) {
      pet.recordE4Win(e4Region, e4Round == 4);
    }
  }
  if (won) {
    canCatch = (gymIndex < 0 && e4Region < 0 && pet.boxUsed < BOX_CAPACITY);
    sfxPlay(SFX_MEDAL);
    if (e4Region >= 0) {
      if (e4Round == 4) std::snprintf(logLine, sizeof(logLine), "CHAMPION! +2000P +Shiny");
      else std::snprintf(logLine, sizeof(logLine), "Beat %s! Next E4 (%d/5)", E4_ROSTER[e4Region][e4Round].trainer, e4Round + 2);
    } else if (gymIndex >= 0) {
      std::snprintf(logLine, sizeof(logLine),
                    firstBadge ? "%s Badge! +2 Ultra" : "%s Win! +1 Great",
                    KANTO_GYMS[gymIndex].badge);
    } else if (isBoss) {
      std::snprintf(logLine, sizeof(logLine), "BOSS WIN! +200P +1 Great");
    } else if (pet.battleWins % 3U == 0) {
      std::snprintf(logLine, sizeof(logLine), "WIN! +60P +1 Poke Ball");
    } else {
      std::snprintf(logLine, sizeof(logLine), "WIN! +60P +2ATK");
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
