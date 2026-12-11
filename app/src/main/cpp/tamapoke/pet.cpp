#include "pet.h"
#include "dex.h"
#include "audio.h"
#include "rtcbat.h"
#include "sdmon_asset_wear.h"
#include "types_gen1.h"
#include <ctime>

void Pet::begin() {
  prefs.begin("tamapoke", false);
  if (!prefs.getBool("init", false)) {
    prefs.putBool("init", true);
    newEgg();
  } else {
    load();
  }
  lastTick = millis();
}

void Pet::newEgg() {
  ceremony = CER_NONE;
  neglectTicks = 0;
  weight = 0;
  speciesId = -1;
  prevSpeciesId = -1;
  for (int i = 0; i < 4; i++) eggRegionTargets[i] = 0;
  eggTarget = pickEggSpecies();  // especie oculta segun rareza y pokedex
  starterPick = (registeredCount() == 0);  // primera partida: el jugador elige inicial
  // sorteo shiny: 1/48 base, mejor con despedida y con racha/vinculo altos
  int shinyBase = (lastEnd == CER_FAREWELL ? 24 : 48) - careBonus();
  if (shinyBase < 8) shinyBase = 8;
  eggShiny = (random(shinyBase) == 0);
  eggTaps = 0;
  fullness = 80;
  joy = 80;
  energy = 80;
  hygiene = 100;
  poops = 0;
  ageMinutes = 0;
  careMistakes = 0;
  mistakeCooldown = 0;
  sleeping = false;
  totalSteps = 0;
  stepRemainder = 0;
  speedStepRemainder = 0;
  save();
}

// progresion offline: el tiempo paso aunque estuviera apagado, pero con
// piedad — las barras bajan con suelo en 15 (vuelve hambriento, no muerto),
// sin descuidos ni escapadas en ausencia
static uint8_t dropTo(uint8_t v, uint8_t d, uint8_t fl) {
  if (v <= fl) return v;
  return (v - fl > d) ? v - d : fl;
}

void Pet::setClock(uint32_t nowEpoch) {
  lastSeenEpoch = nowEpoch;
  if (nowEpoch) save();  // persiste ya: un corte de luz no pierde la referencia
}

void Pet::syncClock(uint32_t nowEpoch) {
  uint32_t seen = prefs.getUInt("seen", 0);
  lastSeenEpoch = nowEpoch;
  if (nowEpoch == 0) return;
  uint32_t mins = (seen && nowEpoch > seen) ? (nowEpoch - seen) / 60 : 0;
  if (mins < 2 || ceremony != CER_NONE || starterPick) {
    save();  // primera vez, sin tiempo que aplicar o aun eligiendo inicial
    return;
  }
  if (mins > 14UL * 24 * 60) mins = 14UL * 24 * 60;  // tope: 2 semanas

  for (uint32_t i = 0; i < mins; i++) {
    ageMinutes++;
    if (isEgg()) {
      if (ageMinutes >= 3) hatch();  // eclosiona en tu ausencia
      continue;
    }
    if (sleeping) {  // descanso: baja lento y con suelo, igual que en vivo
      energy = clamp100(energy + 6);
      if (ageMinutes % 2 == 0) {
        fullness = dropTo(fullness, 1, 30);
        joy = dropTo(joy, 1, 35);
      }
      if (ageMinutes % 3 == 0) hygiene = dropTo(hygiene, 1, 45);
      continue;
    }
    fullness = dropTo(fullness, 2, 15);
    energy = dropTo(energy, 1, 15);
    hygiene = dropTo(hygiene, 1, 15);
    joy = dropTo(joy, 1, 15);
  }
  if (!isEgg()) {
    if (!sleeping) {  // durmiendo no ensucia
      uint8_t p = poops + mins / 240;
      poops = p > 3 ? 3 : p;
    }
    // la evolucion NO se aplica offline: queda lista y la dispara el usuario
    // tocando al bicho cuando vuelve (para que vea la transformacion)
  }
  Serial.printf("offline: %u min aplicados (nv.%u)\n", mins, level());
  save();
}

void Pet::update(uint32_t nowMs) {
  // fin de ceremonia: la criatura se va y queda un huevo nuevo
  if (ceremony != CER_NONE && !timeLeft(ceremonyUntil)) {
    if (ceremony == CER_FAREWELL) {
      farewellCount++;
      addBalls(BALL_SHINY, 1);
      archiveCurrentToBox();
    }
    newEgg();
    return;
  }
  while (nowMs - lastTick >= PET_TICK_MS) {
    lastTick += PET_TICK_MS;
    tick();
  }
}

void Pet::tick() {
  if (ceremony != CER_NONE) return;  // el tiempo se detiene en la despedida
  if (starterPick) return;  // la partida no empieza hasta elegir inicial: si el
                            // tiempo corriera aqui, el huevo eclosionaria solo a
                            // los 3 min con la especie sorteada y se perderia la
                            // eleccion del jugador
  uint32_t e = rtcEpoch();
  if (e > lastSeenEpoch) lastSeenEpoch = e;
  ageMinutes++;

  if (isEgg()) {
    if (ageMinutes >= 3) hatch();  // si no lo tocas, eclosiona solo a los 3 min
    return;
  }

  // el sueño es descanso: la energia se recupera y las necesidades bajan MUCHO
  // mas lento que despierto y con suelo (amanece pidiendo algo de mimo, no a
  // cero, sin descuidos ni escapadas). despierto: comida -2/min, hig/joy -1/min.
  // El peso aun se quema; la racha de buen cuidado (goodTicks) queda en pausa.
  if (sleeping) {
    energy = clamp100(energy + 6);
    if (weight > 0 && ageMinutes % 3 == 0) weight--;
    if (ageMinutes % 2 == 0) {                 // ~4x mas lento que despierto
      fullness = dropTo(fullness, 1, 30);
      joy = dropTo(joy, 1, 35);
    }
    if (ageMinutes % 3 == 0) hygiene = dropTo(hygiene, 1, 45);
    checkMedals();  // aun puede cruzar un nivel por edad mientras duerme
    if (++ticksSinceSave >= 5) pendingSave = true;
    return;
  }

  if (ageMinutes % MINUTES_PER_LEVEL == 0) sfxPlay(SFX_LEVEL);  // subio de nivel (despierto)

  fullness = clamp100(fullness - 2);
  energy = clamp100(energy - 1);
  if (fullness > 40 && poops < 3 && random(100) < 15) poops++;

  hygiene = clamp100(hygiene - 1 - 4 * poops);
  // el sobrepeso da pereza: la energia cae el doble
  if (weight > 50) energy = clamp100(energy - 1);
  if (weight > 0 && ageMinutes % 3 == 0) weight--;

  // la disciplina forja la defensa: 12 h seguidas bien cuidado = +1 DEF
  if (lowestStat() >= 40) {
    if (++goodTicks >= 720) {
      goodTicks = 0;
      if (trDef < 100) trDef++;
    }
  } else {
    goodTicks = 0;
  }

  int dJoy = (weatherMood() > 0 && (ageMinutes % 2U == 1U)) ? 0 : -1;
  if (fullness < 30) dJoy -= 2;
  if (hygiene < 30) dJoy -= 2;
  joy = clamp100(joy + dJoy);

  // Descuido: dejar una estadistica por los suelos cuenta como error de
  // cuidado (con enfriamiento para no contar el mismo descuido cada minuto)
  if (mistakeCooldown > 0) mistakeCooldown--;
  if (lowestStat() <= 10 && mistakeCooldown == 0) {
    if (careMistakes < 255) careMistakes++;
    mistakeCooldown = 60;
    if (bond > 1) bond--;  // el descuido enfria el vinculo, pero sin arrasarlo:
                           // a -3 cada 30 min se perdia mucho mas de lo que se
                           // podia ganar en todo un dia y el vinculo se atascaba
  }

  checkMedals();  // la evolucion la dispara el usuario (canEvolveNow + tap), no el tick

  // abandono total: con TODO a cero durante una hora queda lista para escaparse;
  // NO se va sola, la dispara el usuario con el boton (final triste, lo presencia)
  if (fullness == 0 && joy == 0 && energy == 0 && hygiene == 0) {
    if (neglectTicks < RUNAWAY_TICKS) neglectTicks++;
  } else {
    neglectTicks = 0;  // un solo cuidado la salva
  }

  // ciclo completo (forma final + 7 dias): la despedida NO salta sola; queda
  // lista (canFarewellNow) y la dispara el usuario con el boton, para que la vea

  // autoguardado periodico: NO escribir a flash aqui (corre dentro del loop,
  // mientras se anima); solo marcar y dejar que el loop lo vuelque al atenuar
  if (++ticksSinceSave >= 5) pendingSave = true;
}

// vuelca el guardado periodico pendiente (lo llama el loop en un momento sin
// animacion para que el paron de la escritura a flash no se vea)
void Pet::flushSave() {
  if (pendingSave) save();
}

// quedan miembros sin registrar en la linea evolutiva de esta base?
bool Pet::lineHasUnregistered(int16_t base) const {
  int16_t cur = base;
  for (int guard = 0; cur >= 1 && cur <= DEX_COUNT && guard < 6; guard++) {
    if (!isRegistered(cur)) return true;
    if (cur == DEX_EEVEE) {
      int ec = (wearInstalledRegionsMask() & 2) ? EEVEE_EVO_COUNT : 3;
      for (int i = 0; i < ec; i++)
        if (!isRegistered(EEVEE_EVOS[i])) return true;
      return false;
    }
    cur = DEX_TBL[cur].evolvesTo;
  }
  return false;
}

uint8_t Pet::eggRarity() const {
  return (eggTarget >= 1 && eggTarget <= DEX_COUNT) ? DEX_TBL[eggTarget].rarity : R_COMUN;
}

static int16_t baseFormFor(int16_t target) {
  if (target < 1 || target > DEX_COUNT) return 0;
  for (int i = 0; i < EEVEE_EVO_COUNT; i++) {
    if (target == EEVEE_EVOS[i]) return DEX_EEVEE;
  }
  for (int16_t d = 1; d <= DEX_COUNT; d++) {
    if (DEX_TBL[d].rarity == R_EVO) continue;
    int16_t cur = d;
    for (int g = 0; cur >= 1 && cur <= DEX_COUNT && g < 6; g++) {
      if (cur == target) return d;
      cur = DEX_TBL[cur].evolvesTo;
    }
  }
  return DEX_TBL[target].rarity > R_EVO ? target : 0;
}

bool Pet::isFavorite(int16_t dex) const {
  if (dex < 1 || dex > DEX_COUNT) return false;
  for (int i = 0; i < MAX_FAV_DEX; i++) {
    if (favDex[i] == dex) return true;
  }
  return false;
}

bool Pet::toggleFavorite(int16_t dex) {
  if (dex < 1 || dex > DEX_COUNT) return false;
  for (int i = 0; i < MAX_FAV_DEX; i++) {
    if (favDex[i] == dex) {
      favDex[i] = 0;
      save();
      return false;
    }
  }
  for (int i = 0; i < MAX_FAV_DEX; i++) {
    if (favDex[i] == 0) {
      favDex[i] = dex;
      save();
      return true;
    }
  }
  return false;
}

static bool inEggRegion(int16_t d, uint8_t reg, uint8_t mask) {
  if (reg == 0) return d >= 1 && d <= 151;
  if (reg == 1) return d >= 152 && d <= 251;
  if (reg == 2) return d >= 252 && d <= DEX_COUNT;
  if (d <= 151) return true;
  if (d <= 251) return (mask & 2) != 0;
  return (mask & 4) != 0;
}

int16_t Pet::pickEggSpeciesForRegion(uint8_t reg) {
  uint8_t rClamp = reg <= 3 ? reg : 0;
  if (rClamp == 0 && registeredCount() == 0) {
    return CLASSIC_DEX[random(NUM_CLASSIC_DEX)];
  }
  uint8_t mask = wearInstalledRegionsMask();
  if (lastEnd != CER_RUNAWAY && random(100) < 25) {
    int16_t favCand[MAX_FAV_DEX];
    int fn = 0;
    for (int i = 0; i < MAX_FAV_DEX; i++) {
      int16_t base = baseFormFor(favDex[i]);
      if (base < 1 || base > DEX_COUNT || !inEggRegion(base, rClamp, mask)) continue;
      if (DEX_TBL[base].rarity == R_LEGENDARIO && registeredCount() < 25) continue;
      favCand[fn++] = base;
    }
    if (fn > 0) return favCand[random(fn)];
  }
  uint8_t tier = R_COMUN;
  if (lastEnd != CER_RUNAWAY) {
    bool blessed = (lastEnd == CER_FAREWELL);
    int rare = (blessed ? 45 : 27) + careBonus();
    int leg = (registeredCount() >= 25) ? (blessed ? 10 : 3) + careBonus() / 3 : 0;
    int r = random(100);
    if (r < leg) tier = R_LEGENDARIO;
    else if (r < leg + rare) tier = R_RARO;
  }
  for (int pass = 0; pass < 2; pass++) {
    for (int t = tier; t >= R_COMUN; t--) {
      int16_t cand[256];
      int n = 0;
      for (int16_t d = 1; d <= DEX_COUNT && n < 256; d++) {
        if (!inEggRegion(d, rClamp, mask) || DEX_TBL[d].rarity != t) continue;
        if (pass == 0 && !lineHasUnregistered(d)) continue;
        cand[n++] = d;
      }
      if (n > 0) return cand[random(n)];
    }
  }
  return rClamp == 1 ? 152 : (rClamp == 2 ? 252 : CLASSIC_DEX[random(NUM_CLASSIC_DEX)]);
}

int16_t Pet::pickEggSpecies() {
  int16_t picked = pickEggSpeciesForRegion(eggRegion);
  if (eggRegion <= 3) eggRegionTargets[eggRegion] = picked;
  return picked;
}

void Pet::setEggRegion(uint8_t reg) {
  uint8_t next = reg <= 3 ? reg : 0;
  eggRegion = next;
  if (isEgg() && !starterPick) {
    if (eggRegionTargets[next] < 1 || eggRegionTargets[next] > DEX_COUNT) {
      eggRegionTargets[next] = pickEggSpeciesForRegion(next);
    }
    eggTarget = eggRegionTargets[next];
  }
  save();
}

void Pet::registerSpecies(int16_t dex) {
  if (dex < 1 || dex > DEX_COUNT) return;
  dexReg[(dex - 1) >> 3] |= (1 << ((dex - 1) & 7));
  if (shiny) dexShinyReg[(dex - 1) >> 3] |= (1 << ((dex - 1) & 7));
  checkTrainerMedals();
}

// la racha y el vinculo mejoran el sorteo del huevo (0..~14)
int Pet::careBonus() const {
  int s = streak > 30 ? 30 : streak;
  return s / 3 + bond / 25;
}

// primer cuidado del dia: avanza la racha y afianza el vinculo
void Pet::registerCare() {
  if (isEgg() || ceremony != CER_NONE) return;
  uint32_t d = today();
  if (d == 0 || d <= lastCareDay) return;  // ignore unset/rolled-back clocks or same day
  if (d == lastCareDay + 1 || lastCareDay == 0) {
    streak++;
  } else {
    streak = 1;        // hubo un hueco de dias
    lastMilestone = 0;
  }
  lastCareDay = d;
  bondToday = 0;
  if (streak > bestStreak) bestStreak = streak;
  bond = clamp100(bond + 4);
  addBalls(BALL_POKE, 3);
  addMoney(150);
  if (streak > 0 && streak % 7 == 0) {
    addBalls(BALL_SHINY, 1);
    addVitamins(VIT_RARECANDY, 1);
  }
  uint16_t ms = (streak >= 100) ? 100 : (streak >= 30) ? 30
              : (streak >= 7)   ? 7   : (streak >= 3)  ? 3 : 0;
  if (ms > lastMilestone) {
    lastMilestone = ms;
    milestoneUntil = millis() + 4500;
  }
  checkMedals();
  save();
}

void Pet::addBond(uint8_t amt) {
  if (bondToday >= 20) return;  // tope diario: el vinculo no se farmea
  bond = clamp100(bond + amt);
  bondToday += amt;
}

void Pet::checkMedals() {
  if (isEgg()) return;
  uint16_t before = medals;
  if (level() >= 10) medals |= MED_LV10;
  if (level() >= 25) medals |= MED_LV25;
  if (level() >= 50) medals |= MED_LV50;
  if (berryKnown) medals |= MED_BERRY;
  if (streak >= 7) medals |= MED_STREAK7;
  if (bond >= 100) medals |= MED_BOND;
  if (DEX_TBL[speciesId].evolvesTo == 0) medals |= MED_FINAL;
  if (weight == 0 && level() >= 5 && careMistakes == 0) medals |= MED_FIT;
  uint16_t gained = medals & ~before;
  if (gained) {
    for (uint16_t m = gained; m; m &= (m - 1)) totalMedals++;
    newMedal = gained;
    medalUntil = millis() + 4000;
    if (!sleeping) sfxPlay(SFX_MEDAL);
    checkTrainerMedals();
    save();
  } else {
    checkTrainerMedals();
  }
}

void Pet::rename(const char *name) {
  strncpy(nick, name, sizeof(nick) - 1);
  nick[sizeof(nick) - 1] = 0;
  save();
}

static uint16_t calcStat(uint8_t base, uint8_t gene, uint16_t lvl, uint8_t tr) {
  uint32_t lv = lvl < 1U ? 1U : (lvl > 100U ? 100U : lvl);
  uint32_t g = gene < 90U ? 90U : (gene > 110U ? 110U : gene);
  uint32_t iv = ((g - 90U) * 31U) / 20U;
  uint32_t ev = (static_cast<uint32_t>(tr > 100U ? 100U : tr) * 63U) / 100U;
  uint32_t val = ((2U * base + iv + ev) * lv) / 100U + 5U;
  return static_cast<uint16_t>(val < 5U ? 5U : val);
}

uint16_t Pet::atkStat() const {
  return isEgg() ? 0 : calcStat(DEX_TBL[speciesId].bAtk, geneAtk, level(), trAtk);
}
uint16_t Pet::defStat() const {
  return isEgg() ? 0 : calcStat(DEX_TBL[speciesId].bDef, geneDef, level(), trDef);
}
uint16_t Pet::speStat() const {
  return isEgg() ? 0 : calcStat(DEX_TBL[speciesId].bSpe, geneSpe, level(), trSpe);
}

uint16_t Pet::registeredCount() const {
  uint16_t n = 0;
  for (int i = 1; i <= DEX_COUNT; i++)
    if (isRegistered(i)) n++;
  return n;
}

// forma final que ya cumplio su ciclo (7 dias): lista para despedirse. La
// despedida la dispara el usuario con el boton (no salta sola, para que la vea)
bool Pet::canFarewellNow() const {
  return !isEgg() && !sleeping && ceremony == CER_NONE &&
         DEX_TBL[speciesId].evolvesTo == 0 && ageMinutes >= FAREWELL_AGE_MIN;
}

// abandono total durante 1h: lista para escaparse. La dispara el usuario con el
// boton (final triste); cuidarla un solo tick la salva (neglectTicks se resetea)
bool Pet::canRunawayNow() const {
  return !isEgg() && !sleeping && ceremony == CER_NONE && neglectTicks >= RUNAWAY_TICKS;
}

void Pet::startFarewell() {
  if (isEgg() || ceremony != CER_NONE) return;
  lastEnd = CER_FAREWELL;
  ceremony = CER_FAREWELL;
  ceremonyUntil = millis() + CEREMONY_MS;
  heartUntil = ceremonyUntil;  // corazones durante toda la despedida
  sfxPlay(SFX_BYE);
  save();
}

bool Pet::archiveCurrentToBox() {
  if (isEgg() || speciesId < 1 || speciesId > DEX_COUNT) return false;
  BoxMon m;
  m.speciesId = speciesId;
  m.ageMinutes = ageMinutes;
  m.geneAtk = geneAtk;
  m.geneDef = geneDef;
  m.geneSpe = geneSpe;
  m.trAtk = trAtk;
  m.trDef = trDef;
  m.trSpe = trSpe;
  m.bond = bond;
  m.shiny = shiny ? 1 : 0;
  m.medals = medals;
  std::memcpy(m.nick, nick, sizeof(m.nick));
  return addMonToBox(m);
}

bool Pet::addMonToBox(const BoxMon &mon) {
  if (boxUsed >= BOX_CAPACITY || mon.speciesId < 1 || mon.speciesId > DEX_COUNT) return false;
  box[boxUsed++] = mon;
  checkTrainerMedals();
  save();
  return true;
}

bool Pet::removeBoxSlot(uint8_t idx) {
  if (idx >= boxUsed) return false;
  for (uint8_t i = idx; i + 1 < boxUsed; i++) box[i] = box[i + 1];
  box[boxUsed - 1] = BoxMon{};
  boxUsed--;
  save();
  return true;
}

bool Pet::swapWithBox(uint8_t idx) {
  if (idx >= boxUsed || isEgg() || ceremony != CER_NONE || starterPick) return false;
  BoxMon incoming = box[idx];
  if (incoming.speciesId < 1 || incoming.speciesId > DEX_COUNT) return false;
  BoxMon outgoing;
  outgoing.speciesId = speciesId;
  outgoing.ageMinutes = ageMinutes;
  outgoing.geneAtk = geneAtk;
  outgoing.geneDef = geneDef;
  outgoing.geneSpe = geneSpe;
  outgoing.trAtk = trAtk;
  outgoing.trDef = trDef;
  outgoing.trSpe = trSpe;
  outgoing.bond = bond;
  outgoing.shiny = shiny ? 1 : 0;
  outgoing.medals = medals;
  std::memcpy(outgoing.nick, nick, sizeof(outgoing.nick));
  box[idx] = outgoing;

  speciesId = incoming.speciesId;
  prevSpeciesId = -1;
  ageMinutes = incoming.ageMinutes;
  geneAtk = incoming.geneAtk ? incoming.geneAtk : 100;
  geneDef = incoming.geneDef ? incoming.geneDef : 100;
  geneSpe = incoming.geneSpe ? incoming.geneSpe : 100;
  trAtk = incoming.trAtk;
  trDef = incoming.trDef;
  trSpe = incoming.trSpe;
  bond = incoming.bond;
  shiny = incoming.shiny != 0;
  medals = incoming.medals;
  std::memcpy(nick, incoming.nick, sizeof(nick));
  nick[sizeof(nick) - 1] = 0;
  fullness = 80;
  joy = 85;
  energy = 80;
  hygiene = 100;
  poops = 0;
  sleeping = false;
  careMistakes = 0;
  mistakeCooldown = 0;
  neglectTicks = 0;
  evoDeclinedLv = 0;
  farDeclinedAge = 0;
  registerSpecies(speciesId);
  checkMedals();
  sfxPlay(SFX_EVOLVE);
  save();
  return true;
}

bool Pet::applyTrade(int slot, const BoxMon &incoming) {
  if (incoming.speciesId < 1 || incoming.speciesId > DEX_COUNT) return false;
  int16_t evolved = tradeEvoTarget(incoming.speciesId, isRegistered(367) && !isRegistered(368));
  int16_t finalDex = evolved > 0 ? evolved : incoming.speciesId;
  if (slot < 0) {
    if (isEgg() || ceremony != CER_NONE || starterPick) return false;
    speciesId = finalDex;
    prevSpeciesId = (evolved > 0) ? incoming.speciesId : -1;
    ageMinutes = incoming.ageMinutes;
    geneAtk = incoming.geneAtk ? incoming.geneAtk : 100;
    geneDef = incoming.geneDef ? incoming.geneDef : 100;
    geneSpe = incoming.geneSpe ? incoming.geneSpe : 100;
    trAtk = incoming.trAtk;
    trDef = incoming.trDef;
    trSpe = incoming.trSpe;
    bond = incoming.bond;
    shiny = incoming.shiny != 0;
    medals = incoming.medals;
    std::memcpy(nick, incoming.nick, sizeof(nick));
    nick[sizeof(nick) - 1] = 0;
    fullness = 80;
    joy = 90;
    energy = 80;
    hygiene = 100;
    poops = 0;
    sleeping = false;
    careMistakes = 0;
    evoDeclinedLv = 0;
    farDeclinedAge = 0;
    registerSpecies(incoming.speciesId);
    registerSpecies(finalDex);
    checkMedals();
    if (evolved > 0) {
      sfxPlay(SFX_EVOLVE);
      evolveUntil = millis() + EVOLVE_ANIM_MS;
    }
  } else {
    if (slot >= static_cast<int>(boxUsed)) return false;
    box[slot] = incoming;
    box[slot].speciesId = finalDex;
    box[slot].nick[sizeof(box[slot].nick) - 1] = 0;
    bool prevShiny = shiny;
    shiny = incoming.shiny != 0;
    registerSpecies(incoming.speciesId);
    registerSpecies(finalDex);
    shiny = prevShiny;
  }
  sfxPlay(SFX_MEDAL);
  save();
  return true;
}

void Pet::checkTrainerMedals() {
  uint32_t tm = trainerMedals;
  uint16_t reg = registeredCount();
  if (battleWins >= 1) tm |= (1u << 0);
  if (battleWins >= 5) tm |= (1u << 1);
  if (battleWins >= 25) tm |= (1u << 2);
  if (battleWins >= 50) tm |= (1u << 3);
  if (battleBestStreak >= 5) tm |= (1u << 4);
  if (battleBestStreak >= 10) tm |= (1u << 5);
  if (catchCount >= 1) tm |= (1u << 6);
  if (catchCount >= 10) tm |= (1u << 7);
  if (catchCount >= 25) tm |= (1u << 8);
  for (int i = 0; i < 8; i++) {
    if (gymBadges & (1u << i)) tm |= (1u << (9 + i));
  }
  if ((gymBadges & 0xFFu) == 0xFFu) tm |= (1u << 17);
  if (reg >= 1) tm |= (1u << 18);
  if (reg >= 25) tm |= (1u << 19);
  if (reg >= 50) tm |= (1u << 20);
  if (reg >= 100) tm |= (1u << 21);
  if (reg >= 151) tm |= (1u << 22);
  for (int i = 1; i <= DEX_COUNT; i++) {
    if (isShinyRegistered(i)) { tm |= (1u << 23); break; }
  }
  if (farewellCount >= 1) tm |= (1u << 24);
  if (farewellCount >= 5) tm |= (1u << 25);
  if (boxUsed >= 5) tm |= (1u << 26);
  if (bestStreak >= 7) tm |= (1u << 27);
  if ((stepGoalMask & STEP_GOAL_5K) != 0 || stepsToday >= 5000) tm |= (1u << 28);
  if (gameHi >= 15 && memHi >= 60) tm |= (1u << 29);
  trainerMedals = tm;
}

bool Pet::registerCaughtMon(const BoxMon &mon) {
  if (mon.speciesId < 1 || mon.speciesId > DEX_COUNT) return false;
  if (!addMonToBox(mon)) return false;
  bool prevShiny = shiny;
  shiny = (mon.shiny != 0);
  registerSpecies(mon.speciesId);
  shiny = prevShiny;
  catchCount++;
  checkTrainerMedals();
  save();
  return true;
}

void Pet::addBalls(uint8_t kind, uint8_t count) {
  if (kind >= BALL_COUNT || count == 0) return;
  uint16_t next = static_cast<uint16_t>(balls[kind]) + count;
  balls[kind] = next > BALL_CAPS[kind] ? BALL_CAPS[kind] : static_cast<uint8_t>(next);
}

bool Pet::consumeBall(uint8_t kind) {
  if (kind >= BALL_COUNT || balls[kind] == 0) return false;
  balls[kind]--;
  save();
  return true;
}

void Pet::addVitamins(uint8_t kind, uint8_t count) {
  if (kind >= VIT_COUNT || count == 0) return;
  uint16_t next = static_cast<uint16_t>(vitamins[kind]) + count;
  vitamins[kind] = next > VIT_CAPS[kind] ? VIT_CAPS[kind] : static_cast<uint8_t>(next);
}

bool Pet::useVitamin(uint8_t kind) {
  if (ceremony != CER_NONE || isEgg() || sleeping || kind >= VIT_COUNT || vitamins[kind] == 0) return false;
  if (kind == VIT_PROTEIN) {
    if (trAtk >= 100) return false;
    trAtk = (trAtk + 10 > 100) ? 100 : static_cast<uint8_t>(trAtk + 10);
    addBond(2);
    sfxPlay(SFX_EAT);
  } else if (kind == VIT_IRON) {
    if (trDef >= 100) return false;
    trDef = (trDef + 10 > 100) ? 100 : static_cast<uint8_t>(trDef + 10);
    addBond(2);
    sfxPlay(SFX_EAT);
  } else if (kind == VIT_CARBOS) {
    if (trSpe >= 100) return false;
    trSpe = (trSpe + 10 > 100) ? 100 : static_cast<uint8_t>(trSpe + 10);
    addBond(2);
    sfxPlay(SFX_EAT);
  } else {
    if (level() >= 999) return false;
    ageMinutes += MINUTES_PER_LEVEL;
    addBond(3);
    checkMedals();
    sfxPlay(SFX_LEVEL);
  }
  vitamins[kind]--;
  eatUntil = millis() + EAT_ANIM_MS;
  heartUntil = millis() + HEART_MS;
  registerCare();
  save();
  return true;
}

void Pet::addMoney(uint32_t amt) {
  uint64_t next = static_cast<uint64_t>(money) + amt;
  money = next > 999999ULL ? 999999U : static_cast<uint32_t>(next);
}

bool Pet::buyMartItem(uint8_t itemId) {
  if (itemId >= MART_COUNT) return false;
  static const uint16_t PRICES[MART_COUNT] = {
    100, 250, 500, 150, 400, 400, 400, 1200,
    600, 600, 600, 600, 600, 600,
    1500, 1500, 1500, 1500, 1500,
  };
  uint16_t cost = PRICES[itemId];
  if (money < cost) return false;
  if (itemId <= MART_ULTRA) {
    if (balls[itemId] >= BALL_CAPS[itemId]) return false;
    balls[itemId]++;
  } else if (itemId == MART_POTION) {
    if (potions >= POTION_CAP) return false;
    potions++;
  } else if (itemId <= MART_RARECANDY) {
    uint8_t vk = static_cast<uint8_t>(itemId - MART_PROTEIN);
    if (vitamins[vk] >= VIT_CAPS[vk]) return false;
    vitamins[vk]++;
  } else if (itemId <= MART_LINK_CABLE) {
    uint8_t ek = static_cast<uint8_t>(itemId - MART_FIRE_STONE);
    if (evoStones[ek] >= EVO_ITEM_CAP) return false;
    evoStones[ek]++;
  } else {
    uint8_t hk = static_cast<uint8_t>((itemId - MART_LEFTOVERS) + HELD_LEFTOVERS);
    uint8_t bit = static_cast<uint8_t>(1U << hk);
    if ((heldOwnedMask & bit) != 0) return false;
    heldOwnedMask |= bit;
    if (heldItem == HELD_NONE) heldItem = hk;
  }
  money -= cost;
  sfxPlay(SFX_MEDAL);
  save();
  return true;
}

bool Pet::equipHeldItem(uint8_t item) {
  if (item >= HELD_COUNT) return false;
  if (item != HELD_NONE && (heldOwnedMask & (1U << item)) == 0) return false;
  heldItem = item;
  sfxPlay(SFX_TAP);
  save();
  return true;
}

bool Pet::consumeBattlePotion() {
  if (potions == 0) return false;
  potions--;
  save();
  return true;
}

int16_t Pet::tradeEvoTarget(int16_t dex, bool gorebyssHint) {
  switch (dex) {
    case 61:  return 186;  // Poliwhirl -> Politoed
    case 64:  return 65;   // Kadabra -> Alakazam
    case 67:  return 68;   // Machoke -> Machamp
    case 75:  return 76;   // Graveler -> Golem
    case 79:  return 199;  // Slowpoke -> Slowking
    case 93:  return 94;   // Haunter -> Gengar
    case 95:  return 208;  // Onix -> Steelix
    case 117: return 230;  // Seadra -> Kingdra
    case 123: return 212;  // Scyther -> Scizor
    case 137: return 233;  // Porygon -> Porygon2
    case 366: return gorebyssHint ? 368 : 367;  // Clamperl -> Huntail/Gorebyss
    default:  return 0;
  }
}

int16_t Pet::evoTargetForItem(uint8_t item) const {
  if (isEgg() || item >= EVO_COUNT) return 0;
  switch (item) {
    case EVO_FIRE:
      if (speciesId == 37) return 38;
      if (speciesId == 58) return 59;
      if (speciesId == 133) return 136;
      return 0;
    case EVO_WATER:
      if (speciesId == 61) return 62;
      if (speciesId == 90) return 91;
      if (speciesId == 120) return 121;
      if (speciesId == 133) return 134;
      if (speciesId == 271) return 272;
      return 0;
    case EVO_THUNDER:
      if (speciesId == 25) return 26;
      if (speciesId == 133) return 135;
      return 0;
    case EVO_LEAF:
      if (speciesId == 44) return 45;
      if (speciesId == 70) return 71;
      if (speciesId == 102) return 103;
      if (speciesId == 274) return 275;
      return 0;
    case EVO_MOON:
      if (speciesId == 30) return 31;
      if (speciesId == 33) return 34;
      if (speciesId == 35) return 36;
      if (speciesId == 39) return 40;
      if (speciesId == 44) return 182;
      if (speciesId == 191) return 192;
      if (speciesId == 300) return 301;
      return 0;
    case EVO_LINK:
      return tradeEvoTarget(speciesId, isRegistered(367) && !isRegistered(368));
    default:
      return 0;
  }
}

bool Pet::useEvoItem(uint8_t item) {
  if (ceremony != CER_NONE || isEgg() || sleeping || item >= EVO_COUNT || evoStones[item] == 0) return false;
  int16_t target = evoTargetForItem(item);
  if (target < 1 || target > DEX_COUNT) return false;
  evoStones[item]--;
  prevSpeciesId = speciesId;
  speciesId = target;
  registerSpecies(speciesId);
  checkMedals();
  sfxPlay(SFX_EVOLVE);
  evolveUntil = millis() + EVOLVE_ANIM_MS;
  save();
  return true;
}

void Pet::awardGymBadge(int8_t gymIdx) {
  if (gymIdx < 0 || gymIdx >= 24) return;
  uint32_t bit = (1u << gymIdx);
  bool firstWin = (gymBadges & bit) == 0;
  gymBadges |= bit;
  if (firstWin) {
    addBalls(BALL_ULTRA, 2);
    addVitamins(VIT_RARECANDY, 1);
    addVitamins(static_cast<uint8_t>(gymIdx % 3), 1);
    addMoney(500);
    uint32_t regMask = 0xFFu << ((gymIdx / 8) * 8);
    if ((gymBadges & regMask) == regMask) addBalls(BALL_SHINY, 1);
  } else {
    addBalls(BALL_GREAT, 1);
    addVitamins(static_cast<uint8_t>(gymIdx % 3), 1);
    addMoney(250);
  }
  if (trAtk < 100) trAtk++;
  if (trDef < 100) trDef++;
  checkTrainerMedals();
  save();
}

void Pet::recordE4Win(int8_t region, bool champion) {
  if (region < 0 || region > 2) return;
  if (champion) {
    e4Cleared |= static_cast<uint8_t>(1U << region);
    medals |= MED_CHAMPION;
    addMoney(2000);
    addBalls(BALL_SHINY, 1);
    addVitamins(VIT_RARECANDY, 1);
  } else {
    addMoney(400);
  }
  checkMedals();
  checkTrainerMedals();
  save();
}

void Pet::setWeather(uint8_t kind, int16_t tempF, uint16_t sunriseM, uint16_t sunsetM, uint32_t epochSec) {
  weatherKind = kind > WTH_STORM ? WTH_CLEAR : kind;
  weatherTempF = tempF < -60 ? -60 : (tempF > 140 ? 140 : tempF);
  sunriseMin = sunriseM < 1440 ? sunriseM : 360;
  sunsetMin = sunsetM < 1440 ? sunsetM : 1140;
  weatherEpoch = epochSec;
  save();
}

bool Pet::hasFreshWeather(uint32_t nowEpoch) const {
  if (weatherKind == WTH_NONE || weatherEpoch == 0) return false;
  if (nowEpoch == 0) return true;
  if (nowEpoch < weatherEpoch) return (weatherEpoch - nowEpoch) <= 3600U;
  return (nowEpoch - weatherEpoch) <= WEATHER_STALE_SEC;
}

int8_t Pet::weatherMood() const {
  if (isEgg() || !hasFreshWeather(lastSeenEpoch)) return 0;
  TypePair tp = dexTypes(speciesId);
  auto hasT = [&](uint8_t t) { return tp.t1 == t || tp.t2 == t; };
  switch (weatherKind) {
    case WTH_RAIN:
      if (hasT(T_WATER) || hasT(T_GRASS)) return 1;
      if (hasT(T_FIRE) || hasT(T_ROCK) || hasT(T_GROUND)) return -1;
      return 0;
    case WTH_SNOW:
      if (hasT(T_ICE)) return 1;
      if (hasT(T_GRASS) || hasT(T_DRAGON)) return -1;
      return 0;
    case WTH_STORM:
      if (hasT(T_ELECTRIC)) return 1;
      if (hasT(T_FLYING)) return -1;
      return 0;
    case WTH_CLEAR:
      return (weatherTempF >= 68 && (hasT(T_FIRE) || hasT(T_GRASS))) ? 1 : 0;
    case WTH_FOG:
      return (hasT(T_GHOST) || hasT(T_PSYCHIC)) ? 1 : 0;
    default:
      return 0;
  }
}

uint8_t Pet::activeHoliday(uint32_t epochSec) {
  if (epochSec == 0) return HOL_NONE;
  std::time_t raw = static_cast<std::time_t>(epochSec);
  std::tm *lt = std::gmtime(&raw);
  if (!lt) return HOL_NONE;
  int m = lt->tm_mon + 1;
  int d = lt->tm_mday;
  if ((m == 12 && d >= 26) || (m == 1 && d <= 2)) return HOL_NEWYEAR;
  if (m == 2 && d >= 8 && d <= 15) return HOL_VALENTINE;
  if (m == 3 && d >= 11 && d <= 18) return HOL_STPAT;
  if (m == 4 && d >= 1 && d <= 10) return HOL_EASTER;
  if ((m == 6 && d >= 28) || (m == 7 && d <= 5)) return HOL_JULY4;
  if ((m == 10 && d >= 24) || (m == 11 && d == 1)) return HOL_HALLOWEEN;
  if (m == 11 && d >= 20 && d <= 28) return HOL_THANKSGIVING;
  if (m == 12 && d >= 18 && d <= 25) return HOL_CHRISTMAS;
  return HOL_NONE;
}

void Pet::startRunaway() {
  if (isEgg() || ceremony != CER_NONE) return;
  lastEnd = CER_RUNAWAY;
  ceremony = CER_RUNAWAY;
  ceremonyUntil = millis() + CEREMONY_MS;
  sfxPlay(SFX_BYE);
  save();
}

void Pet::release() {
  if (isEgg() || ceremony != CER_NONE) return;
  lastEnd = CER_RELEASE;
  ceremony = CER_RELEASE;
  ceremonyUntil = millis() + CEREMONY_MS;
  heartUntil = ceremonyUntil;
  sfxPlay(SFX_BYE);
  save();
}

void Pet::hatch() {
  speciesId = eggTarget;
  shiny = eggShiny;
  // genes del individuo: 90-110% por stat (cada crianza es unica)
  geneAtk = 90 + random(21);
  geneDef = 90 + random(21);
  geneSpe = 90 + random(21);
  trAtk = trDef = trSpe = 0;
  berryKnown = false;
  bond = 0;          // vinculo, medallas y nombre son del individuo
  bondToday = 0;
  medals = 0;
  newMedal = 0;
  nick[0] = 0;
  registerSpecies(speciesId);  // criado = registrado en la pokedex
  checkMedals();     // por si nace ya en forma final (legendario)
  sfxPlay(SFX_HATCH);
  save();
}

// ¿se dan ya las condiciones para evolucionar? Cada descuido retrasa la
// evolucion 1 nivel, y ademas tiene que estar bien cuidado en ese momento
// (ninguna estadistica por debajo de 40). NO evoluciona sola: la dispara el
// usuario tocando al bicho (evolve()), para que vea la transformacion.
bool Pet::canEvolveNow() const {
  if (isEgg() || sleeping || ceremony != CER_NONE) return false;
  const DexEntry &d = DEX_TBL[speciesId];
  if (d.evolvesTo == 0) return false;
  return level() >= (uint16_t)d.evolveLevel + careMistakes && lowestStat() >= 40;
}

void Pet::evolve() {
  if (!canEvolveNow()) return;
  const DexEntry &d = DEX_TBL[speciesId];
  prevSpeciesId = speciesId;
  int16_t next = d.evolvesTo;
  if (speciesId == DEX_EEVEE) {
    int ec = (wearInstalledRegionsMask() & 2) ? EEVEE_EVO_COUNT : 3;
    int16_t opts[EEVEE_EVO_COUNT];
    int n = 0;
    for (int i = 0; i < ec; i++)
      if (!isRegistered(EEVEE_EVOS[i])) opts[n++] = EEVEE_EVOS[i];
    next = n > 0 ? opts[random(n)] : EEVEE_EVOS[random(ec)];
  }
  speciesId = next;
  registerSpecies(speciesId);
  sfxPlay(SFX_EVOLVE);
  evolveUntil = millis() + EVOLVE_ANIM_MS;
  save();
}

void Pet::feed() {
  feedBerry(0);
}

void Pet::feedBerry(uint8_t color) {
  if (ceremony != CER_NONE) return;
  if (isEgg() || sleeping) return;
  if (lovesBerry(color)) {
    fullness = clamp100(fullness + 35);
    joy = clamp100(joy + 10);
    heartUntil = millis() + HEART_MS;  // "le encanta!"
    berryKnown = true;                 // descubierto: se muestra en la ficha
    addBond(2);
  } else {
    fullness = clamp100(fullness + 25);
  }
  eatUntil = millis() + EAT_ANIM_MS;
  registerCare();
  save();
}

void Pet::feedCandy() {
  if (ceremony != CER_NONE) return;
  if (isEgg() || sleeping) return;
  fullness = clamp100(fullness + 10);
  joy = clamp100(joy + 12);
  weight = clamp100(weight + 12);  // las chuches pasan factura
  eatUntil = millis() + EAT_ANIM_MS;
  registerCare();
  save();
}

void Pet::playResult(uint16_t fullScore) {
  if (ceremony != CER_NONE || isEgg()) return;
  // el record guarda la puntuacion entera; las recompensas, topadas a 255 como antes (#48)
  uint8_t score = fullScore > 255 ? 255 : (uint8_t)fullScore;
  uint8_t v = trSpe + score / 5;  // jugar entrena la velocidad
  trSpe = v > 100 ? 100 : v;
  joy = clamp100(joy + 5 + (score > 15 ? 30 : score * 2));
  energy = dropTo(energy, 10 + score / 2, 5);
  fullness = dropTo(fullness, 5, 5);
  int burn = (int)weight - score * 2;  // el ejercicio quema peso
  weight = burn > 0 ? burn : 0;
  if (score >= 5) heartUntil = millis() + HEART_MS;
  if (fullScore >= 10) addBalls(BALL_POKE, 1);
  uint32_t earn = static_cast<uint32_t>(score) * 6U;
  addMoney(earn > 150U ? 150U : earn);
  if (fullScore > gameHi) gameHi = fullScore;  // nuevo record
  addBond(2);
  registerCare();
  checkTrainerMedals();
  save();
}

void Pet::memoryGameResult(uint8_t pairsMatched, bool cleared) {
  if (ceremony != CER_NONE || isEgg() || sleeping) return;
  uint8_t matched = pairsMatched > 6 ? 6 : pairsMatched;
  uint16_t score = static_cast<uint16_t>(matched) * 10U + (cleared ? 40U : 0U);
  uint16_t nextDef = static_cast<uint16_t>(trDef) + matched + (cleared ? 2U : 0U);
  trDef = nextDef > 100U ? 100 : static_cast<uint8_t>(nextDef);
  energy = dropTo(energy, MEMORY_GAME_ENERGY_COST, 5);
  joy = clamp100(joy + 10 + matched * 3 + (cleared ? 8 : 0));
  if (cleared) {
    heartUntil = millis() + HEART_MS;
    addBalls(BALL_POKE, 1);
  }
  addMoney(static_cast<uint32_t>(matched) * 12U + (cleared ? 60U : 0U));
  if (score > memHi) memHi = score;
  if (matched > 0) addBond(cleared ? 3 : 2);
  registerCare();
  checkTrainerMedals();
  save();
}

// saco de entrenamiento: los golpes entrenan la fuerza. Devuelve la subida.
uint8_t Pet::trainStrength(uint16_t hits) {
  if (ceremony != CER_NONE || isEgg()) return 0;
  uint8_t gain = hits / 4;          // ~4 golpes = 1 punto de entrenamiento
  if (gain > 18) gain = 18;         // tope por sesion: la FUE se forja a fuego lento
  uint8_t antes = trAtk;
  uint16_t v = (uint16_t)trAtk + gain;
  trAtk = v > 100 ? 100 : (uint8_t)v;
  gain = trAtk - antes;             // lo que de verdad entro: al topar en 100 la
                                    // pantalla anunciaba +18 aunque cupieran menos
  energy = dropTo(energy, 12, 5);   // cansa
  fullness = dropTo(fullness, 5, 5);
  int burn = (int)weight - hits / 3;  // tambien quema peso
  weight = burn > 0 ? burn : 0;
  joy = clamp100(joy + 6);
  if (hits >= 20) heartUntil = millis() + HEART_MS;
  if (hits >= 25) addBalls(BALL_POKE, 1);
  uint32_t sEarn = static_cast<uint32_t>(hits) * 2U;
  addMoney(sEarn > 120U ? 120U : sEarn);
  if (hits > strHi) strHi = hits;   // record de golpes
  addBond(2);
  registerCare();
  save();
  return gain;
}

void Pet::battleResult(bool won, bool isBoss, bool isGym) {
  if (ceremony != CER_NONE || isEgg()) return;
  energy = dropTo(energy, 8, 5);
  fullness = dropTo(fullness, 4, 5);
  weight = weight > 4 ? static_cast<uint8_t>(weight - 4) : 0;

  if (won) {
    battleWins++;
    battleStreak++;
    if (battleStreak > battleBestStreak) battleBestStreak = battleStreak;
    joy = clamp100(joy + 15);
    ageMinutes += isBoss ? 25U : 10U;
    uint16_t nextAtk = static_cast<uint16_t>(trAtk) + (isBoss ? 3U : 2U);
    uint16_t nextDef = static_cast<uint16_t>(trDef) + 1U;
    trAtk = nextAtk > 100U ? 100 : static_cast<uint8_t>(nextAtk);
    trDef = nextDef > 100U ? 100 : static_cast<uint8_t>(nextDef);
    if (!isGym) {
      if (isBoss) { addBalls(BALL_GREAT, 1); addMoney(200); }
      else {
        addMoney(60);
        if (battleWins % 3U == 0) addBalls(BALL_POKE, 1);
      }
    }
    if (isBoss) {
      addVitamins(static_cast<uint8_t>((battleWins / 5U) % 3U), 1);
      if (battleStreak % 10U == 0) addVitamins(VIT_RARECANDY, 1);
    }
    heartUntil = millis() + HEART_MS;
    addBond(isBoss ? 4 : 2);
  } else {
    battleStreak = 0;
    ageMinutes += 4U;
    if (trDef < 100) trDef++;
  }

  registerCare();
  checkMedals();
  save();
}

void Pet::play() {
  if (ceremony != CER_NONE) return;
  if (isEgg() || sleeping) return;
  joy = clamp100(joy + 25);
  energy = clamp100(energy - 10);
  fullness = clamp100(fullness - 5);
  heartUntil = millis() + HEART_MS;
  addBond(2);
  registerCare();
  save();
}

void Pet::toggleLight() {
  if (ceremony != CER_NONE) return;
  if (isEgg()) return;
  sleeping = !sleeping;
  save();
}

void Pet::clean() {
  if (ceremony != CER_NONE) return;
  poops = 0;
  hygiene = 100;
  addBond(1);
  registerCare();
  save();
}

bool Pet::sweepPoop() {
  if (ceremony != CER_NONE || isEgg() || sleeping || poops == 0) return false;
  poops--;
  hygiene = clamp100(hygiene + POOP_SWEEP_HYGIENE);
  addBond(1);
  registerCare();
  save();
  return true;
}

void Pet::caress() {
  if (ceremony != CER_NONE) return;
  if (isEgg() || sleeping) return;
  joy = clamp100(joy + 5);
  heartUntil = millis() + HEART_MS;
  addBond(1);
  registerCare();
}

void Pet::eggTap() {
  if (!isEgg()) return;
  if (++eggTaps >= 3) hatch();
  else save();
}

void Pet::addSteps(uint32_t delta) {
  if (delta == 0 || ceremony != CER_NONE || starterPick) return;
  if (delta > MAX_STEPS_BATCH) delta = MAX_STEPS_BATCH;

  uint32_t day = today();
  if (day != 0 && day != lastStepDay) {
    stepsToday = 0;
    stepGoalMask = 0;
    lastStepDay = day;
  }
  stepsToday += delta;
  totalSteps += delta;

  bool hitGoal = false;
  struct GoalTier { uint32_t req; uint8_t bit; uint8_t joy; uint8_t bond; uint16_t ageMin; };
  static const GoalTier GOALS[3] = {
    { 500U,  STEP_GOAL_500, 10, 2, 5 },
    { 2000U, STEP_GOAL_2K,  15, 4, 15 },
    { 5000U, STEP_GOAL_5K,  25, 6, 30 },
  };
  for (int gi = 0; gi < 3; gi++) {
    const auto &g = GOALS[gi];
    if (stepsToday >= g.req && !(stepGoalMask & g.bit)) {
      stepGoalMask |= g.bit;
      addBalls(static_cast<uint8_t>(gi), 1);
      if (g.bit == STEP_GOAL_500) addMoney(100);
      if (g.bit == STEP_GOAL_2K) { addVitamins(VIT_CARBOS, 1); addMoney(250); }
      if (g.bit == STEP_GOAL_5K) { addVitamins(VIT_RARECANDY, 1); addMoney(500); }
      if (!isEgg()) {
        joy = clamp100(joy + g.joy);
        addBond(g.bond);
        ageMinutes += g.ageMin;
      }
      hitGoal = true;
    }
  }
  if (hitGoal) sfxPlay(SFX_MEDAL);
  checkTrainerMedals();

  uint32_t remaining = delta;
  if (isEgg()) {
    uint32_t pending = static_cast<uint32_t>(stepRemainder) + remaining;
    while (isEgg() && pending >= STEPS_PER_REWARD) {
      pending -= STEPS_PER_REWARD;
      eggTap();
    }
    if (isEgg()) {
      stepRemainder = static_cast<uint16_t>(pending);
      save();
      return;
    }
    // Carry only leftover steps past hatching into the newly hatched pet.
    stepRemainder = 0;
    remaining = pending;
  }

  if (sleeping || remaining == 0) {
    save();
    return;
  }

  uint32_t pending = static_cast<uint32_t>(stepRemainder) + remaining;
  uint32_t rewardTicks = pending / STEPS_PER_REWARD;
  stepRemainder = static_cast<uint16_t>(pending % STEPS_PER_REWARD);
  if (rewardTicks > 0) {
    uint32_t burn = rewardTicks * 2U;
    weight = burn >= weight ? 0 : static_cast<uint8_t>(weight - burn);
    uint32_t joyGain = rewardTicks * 2U;
    joy = clamp100(static_cast<int>(joy) + static_cast<int>(joyGain > 100U ? 100U : joyGain));
    ageMinutes += rewardTicks * 2U;
  }

  uint32_t speedPending = static_cast<uint32_t>(speedStepRemainder) + remaining;
  uint32_t speedTicks = speedPending / STEPS_PER_SPEED_TRAIN;
  speedStepRemainder = static_cast<uint16_t>(speedPending % STEPS_PER_SPEED_TRAIN);
  if (speedTicks > 0) {
    uint32_t nextSpe = static_cast<uint32_t>(trSpe) + speedTicks;
    trSpe = nextSpe > 100U ? 100 : static_cast<uint8_t>(nextSpe);
    uint8_t bondGain = speedTicks > 8U ? 8 : static_cast<uint8_t>(speedTicks);
    addBond(bondGain);
    registerCare();
  }

  checkMedals();
  save();
}

PetMood Pet::mood() const {
  if (sleeping) return MOOD_SLEEPING;
  if (eating()) return MOOD_EATING;
  if (lowestStat() < 25) return MOOD_SAD;
  return MOOD_HAPPY;
}

void Pet::save() {
  ticksSinceSave = 0;
  pendingSave = false;
  prefs.putUChar("full", fullness);
  prefs.putUChar("joy", joy);
  prefs.putUChar("ene", energy);
  prefs.putUChar("hyg", hygiene);
  prefs.putUChar("poop", poops);
  prefs.putUChar("wgt", weight);
  prefs.putUChar("gatk", geneAtk);
  prefs.putUChar("gdef", geneDef);
  prefs.putUChar("gspe", geneSpe);
  prefs.putUChar("tatk", trAtk);
  prefs.putUChar("tdef", trDef);
  prefs.putUChar("tspe", trSpe);
  prefs.putBool("bk", berryKnown);
  prefs.putBool("shy", shiny);
  prefs.putBool("eshy", eggShiny);
  prefs.putBool("stpk", starterPick);
  prefs.putBytes("dexsh", dexShinyReg, sizeof(dexShinyReg));
  prefs.putUInt("age", ageMinutes);
  prefs.putShort("dexn", speciesId);
  prefs.putShort("eggT2", eggTarget);
  prefs.putUChar("eggr", eggRegion);
  prefs.putUChar("crack", eggTaps);
  prefs.putUChar("mist", careMistakes);
  prefs.putBool("sleep", sleeping);
  prefs.putUChar("lend", lastEnd);
  if (lastSeenEpoch) prefs.putUInt("seen", lastSeenEpoch);
  prefs.putBytes("dexreg", dexReg, sizeof(dexReg));
  prefs.putUShort("strk", streak);
  prefs.putUShort("bstrk", bestStreak);
  prefs.putUInt("cday", lastCareDay);
  prefs.putUChar("bond", bond);
  prefs.putUShort("medal", medals);
  prefs.putUShort("tmedal", totalMedals);
  prefs.putUShort("mstone", lastMilestone);
  prefs.putUShort("ghi", gameHi);
  prefs.putUShort("mhi", memHi);
  prefs.putUShort("shi", strHi);
  prefs.putUShort("bwin", battleWins);
  prefs.putUShort("bstr", battleStreak);
  prefs.putUShort("bbst", battleBestStreak);
  prefs.putUInt("stpd", stepsToday);
  prefs.putUInt("stpt", totalSteps);
  prefs.putUInt("stpday", lastStepDay);
  prefs.putUChar("stpgm", stepGoalMask);
  prefs.putBytes("favd", favDex, sizeof(favDex));
  prefs.putUShort("farcnt", farewellCount);
  prefs.putUChar("boxcnt", boxUsed);
  if (boxUsed > 0) prefs.putBytes("boxbin", box, static_cast<size_t>(boxUsed) * sizeof(BoxMon));
  prefs.putUInt("gbdg", gymBadges);
  prefs.putUInt("tmed", trainerMedals);
  prefs.putUShort("ctch", catchCount);
  prefs.putBytes("balls", balls, sizeof(balls));
  prefs.putBytes("vits", vitamins, sizeof(vitamins));
  prefs.putUInt("money", money);
  prefs.putUChar("pots", potions);
  prefs.putBytes("evst", evoStones, sizeof(evoStones));
  prefs.putUChar("hown", heldOwnedMask);
  prefs.putUChar("held", heldItem);
  prefs.putUChar("e4clr", e4Cleared);
  prefs.putUChar("wthk", weatherKind);
  prefs.putShort("wtht", weatherTempF);
  prefs.putUShort("wsr", sunriseMin);
  prefs.putUShort("wss", sunsetMin);
  prefs.putUInt("wthts", weatherEpoch);
  prefs.putUShort("stpr", stepRemainder);
  prefs.putUShort("stps", speedStepRemainder);
  prefs.putString("nick", nick);
}

void Pet::load() {
  fullness = prefs.getUChar("full", 80);
  joy = prefs.getUChar("joy", 80);
  energy = prefs.getUChar("ene", 80);
  hygiene = prefs.getUChar("hyg", 100);
  poops = prefs.getUChar("poop", 0);
  weight = prefs.getUChar("wgt", 0);
  geneAtk = prefs.getUChar("gatk", 0);
  geneDef = prefs.getUChar("gdef", 0);
  geneSpe = prefs.getUChar("gspe", 0);
  if (geneAtk == 0) {  // mascota anterior a los genes: tirada unica ahora
    geneAtk = 90 + random(21);
    geneDef = 90 + random(21);
    geneSpe = 90 + random(21);
  }
  trAtk = prefs.getUChar("tatk", 0);
  trDef = prefs.getUChar("tdef", 0);
  trSpe = prefs.getUChar("tspe", 0);
  berryKnown = prefs.getBool("bk", false);
  shiny = prefs.getBool("shy", false);
  eggShiny = prefs.getBool("eshy", false);
  starterPick = prefs.getBool("stpk", false);
  std::memset(dexShinyReg, 0, sizeof(dexShinyReg));
  prefs.getBytes("dexsh", dexShinyReg, sizeof(dexShinyReg));
  ageMinutes = prefs.getUInt("age", 0);
  if (prefs.isKey("dexn")) {
    speciesId = prefs.getShort("dexn", -1);
    eggTarget = prefs.getShort("eggT2", 4);
  } else {
    static const uint8_t OLD2DEX[9] = { 4, 5, 6, 1, 2, 3, 7, 8, 9 };
    int8_t old = prefs.getChar("spec", -1);
    speciesId = (old >= 0 && old < 9) ? OLD2DEX[old] : -1;
    int8_t oldT = prefs.getChar("eggT", 0);
    eggTarget = (oldT >= 0 && oldT < 9) ? OLD2DEX[oldT] : 4;
  }
  eggRegion = prefs.getUChar("eggr", 0);
  if (eggRegion > 3) eggRegion = 0;
  eggTaps = prefs.getUChar("crack", 0);
  careMistakes = prefs.getUChar("mist", 0);
  sleeping = prefs.getBool("sleep", false);
  lastEnd = prefs.getUChar("lend", CER_NONE);
  std::memset(dexReg, 0, sizeof(dexReg));
  prefs.getBytes("dexreg", dexReg, sizeof(dexReg));
  streak = prefs.getUShort("strk", 0);
  bestStreak = prefs.getUShort("bstrk", 0);
  lastCareDay = prefs.getUInt("cday", 0);
  bond = prefs.getUChar("bond", 0);
  medals = prefs.getUShort("medal", 0);
  totalMedals = prefs.getUShort("tmedal", 0);
  lastMilestone = prefs.getUShort("mstone", 0);
  gameHi = prefs.getUShort("ghi", 0);
  memHi = prefs.getUShort("mhi", 0);
  strHi = prefs.getUShort("shi", 0);
  battleWins = prefs.getUShort("bwin", 0);
  battleStreak = prefs.getUShort("bstr", 0);
  battleBestStreak = prefs.getUShort("bbst", 0);
  stepsToday = prefs.getUInt("stpd", 0);
  totalSteps = prefs.getUInt("stpt", 0);
  lastStepDay = prefs.getUInt("stpday", 0);
  stepGoalMask = prefs.getUChar("stpgm", 0);
  prefs.getBytes("favd", favDex, sizeof(favDex));
  farewellCount = prefs.getUShort("farcnt", 0);
  boxUsed = prefs.getUChar("boxcnt", 0);
  if (boxUsed > BOX_CAPACITY) boxUsed = BOX_CAPACITY;
  for (auto &b : box) b = BoxMon{};
  if (boxUsed > 0) {
    size_t got = prefs.getBytes("boxbin", box, static_cast<size_t>(boxUsed) * sizeof(BoxMon));
    if (got < static_cast<size_t>(boxUsed) * sizeof(BoxMon)) {
      boxUsed = static_cast<uint8_t>(got / sizeof(BoxMon));
    }
  }
  gymBadges = prefs.getUInt("gbdg", 0);
  trainerMedals = prefs.getUInt("tmed", 0);
  catchCount = prefs.getUShort("ctch", 0);
  if (prefs.isKey("balls")) {
    std::memset(balls, 0, sizeof(balls));
    prefs.getBytes("balls", balls, sizeof(balls));
    for (int i = 0; i < BALL_COUNT; i++) {
      if (balls[i] > BALL_CAPS[i]) balls[i] = BALL_CAPS[i];
    }
  } else {
    balls[BALL_POKE] = 5; balls[BALL_GREAT] = 2; balls[BALL_ULTRA] = 1; balls[BALL_SHINY] = 1;
  }
  if (prefs.isKey("vits")) {
    std::memset(vitamins, 0, sizeof(vitamins));
    prefs.getBytes("vits", vitamins, sizeof(vitamins));
    for (int i = 0; i < VIT_COUNT; i++) {
      if (vitamins[i] > VIT_CAPS[i]) vitamins[i] = VIT_CAPS[i];
    }
  } else {
    vitamins[VIT_PROTEIN] = 1; vitamins[VIT_IRON] = 1; vitamins[VIT_CARBOS] = 1; vitamins[VIT_RARECANDY] = 0;
  }
  money = prefs.getUInt("money", 500U);
  potions = prefs.getUChar("pots", 2);
  if (potions > POTION_CAP) potions = POTION_CAP;
  std::memset(evoStones, 0, sizeof(evoStones));
  prefs.getBytes("evst", evoStones, sizeof(evoStones));
  for (int i = 0; i < EVO_COUNT; i++) if (evoStones[i] > EVO_ITEM_CAP) evoStones[i] = EVO_ITEM_CAP;
  heldOwnedMask = prefs.getUChar("hown", 0);
  heldItem = prefs.getUChar("held", HELD_NONE);
  if (heldItem >= HELD_COUNT || (heldItem != HELD_NONE && (heldOwnedMask & (1U << heldItem)) == 0)) {
    heldItem = HELD_NONE;
  }
  e4Cleared = prefs.getUChar("e4clr", 0);
  weatherKind = prefs.getUChar("wthk", WTH_NONE);
  weatherTempF = prefs.getShort("wtht", 70);
  sunriseMin = prefs.getUShort("wsr", 360);
  sunsetMin = prefs.getUShort("wss", 1140);
  weatherEpoch = prefs.getUInt("wthts", 0);
  stepRemainder = prefs.getUShort("stpr", 0);
  speedStepRemainder = prefs.getUShort("stps", 0);
  prefs.getString("nick", nick, sizeof(nick));
  // siembra: la mascota actual cuenta como criada (guardados antiguos)
  if (speciesId >= 1) registerSpecies(speciesId);
  checkTrainerMedals();
}
