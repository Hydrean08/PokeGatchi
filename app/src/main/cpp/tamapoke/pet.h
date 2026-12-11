#pragma once
#include <Arduino.h>
#include <Preferences.h>

// 1 tick = 1 minuto de juego. Baja este valor para probar mas rapido
// (p. ej. 5000UL = las estadisticas caen 12x mas rapido).
#define PET_TICK_MS 60000UL
// Minutos de juego por nivel. Con 60, CHARMANDER evoluciona a las ~16 h
// de juego con cuidado perfecto. Baja a 1 para ver evoluciones al momento.
#define MINUTES_PER_LEVEL 60
#define EAT_ANIM_MS 2500UL
#define HEART_MS 1500UL
#define EVOLVE_ANIM_MS 5200UL              // animacion de evolucion (mas larga = mas epica)
#define CEREMONY_MS 10000UL                // duracion de la despedida en pantalla
#define FAREWELL_AGE_MIN (3UL * 24 * 60)   // se despide a los 3 dias de juego (en forma final)
#define RUNAWAY_TICKS 60                   // se escapa tras 1 h con TODO a cero
#define STEPS_PER_REWARD 100U              // 100 steps = 1 egg crack, or walk reward tick
#define STEPS_PER_SPEED_TRAIN 500U         // 500 steps = +1 SPD training & +1 bond
#define MAX_STEPS_BATCH 50000U             // guard against bogus sensor spikes
#define MAX_FAV_DEX 3
#define BOX_CAPACITY 36
#define POOP_SWEEP_HYGIENE 20
#define MEMORY_GAME_ENERGY_COST 5
enum : uint8_t {
  STEP_GOAL_500 = 1 << 0,
  STEP_GOAL_2K  = 1 << 1,
  STEP_GOAL_5K  = 1 << 2,
};

enum WeatherKind : uint8_t {
  WTH_NONE = 0,
  WTH_CLEAR = 1,
  WTH_CLOUDY = 2,
  WTH_RAIN = 3,
  WTH_SNOW = 4,
  WTH_FOG = 5,
  WTH_STORM = 6,
};

enum HolidayKind : uint8_t {
  HOL_NONE = 0,
  HOL_NEWYEAR = 1,
  HOL_VALENTINE = 2,
  HOL_STPAT = 3,
  HOL_EASTER = 4,
  HOL_JULY4 = 5,
  HOL_HALLOWEEN = 6,
  HOL_THANKSGIVING = 7,
  HOL_CHRISTMAS = 8,
};
#define WEATHER_STALE_SEC 21600U

enum BallKind : uint8_t {
  BALL_POKE = 0,
  BALL_GREAT = 1,
  BALL_ULTRA = 2,
  BALL_SHINY = 3,
  BALL_COUNT = 4,
};
static constexpr uint8_t BALL_CAPS[BALL_COUNT] = { 15, 10, 5, 3 };

enum VitaminKind : uint8_t {
  VIT_PROTEIN = 0,
  VIT_IRON = 1,
  VIT_CARBOS = 2,
  VIT_RARECANDY = 3,
  VIT_COUNT = 4,
};
static constexpr uint8_t VIT_CAPS[VIT_COUNT] = { 10, 10, 10, 5 };

enum EvoItemKind : uint8_t {
  EVO_FIRE = 0,
  EVO_WATER = 1,
  EVO_THUNDER = 2,
  EVO_LEAF = 3,
  EVO_MOON = 4,
  EVO_LINK = 5,
  EVO_COUNT = 6,
};
static constexpr uint8_t EVO_ITEM_CAP = 5;
static constexpr uint8_t POTION_CAP = 15;

enum HeldItemKind : uint8_t {
  HELD_NONE = 0,
  HELD_LEFTOVERS = 1,
  HELD_QUICK_CLAW = 2,
  HELD_FOCUS_SASH = 3,
  HELD_SCOPE_LENS = 4,
  HELD_CHOICE_BAND = 5,
  HELD_COUNT = 6,
};

enum MartItemKind : uint8_t {
  MART_POKE = 0, MART_GREAT = 1, MART_ULTRA = 2, MART_POTION = 3,
  MART_PROTEIN = 4, MART_IRON = 5, MART_CARBOS = 6, MART_RARECANDY = 7,
  MART_FIRE_STONE = 8, MART_WATER_STONE = 9, MART_THUNDER_STONE = 10,
  MART_LEAF_STONE = 11, MART_MOON_STONE = 12, MART_LINK_CABLE = 13,
  MART_LEFTOVERS = 14, MART_QUICK_CLAW = 15, MART_FOCUS_SASH = 16,
  MART_SCOPE_LENS = 17, MART_CHOICE_BAND = 18,
  MART_COUNT = 19,
};

// milisegundos que faltan hasta `deadline` (0 si ya paso, o si deadline==0:
// "temporizador inactivo"). Todos los temporizadores del juego (dialogos,
// animaciones) se guardan como un instante absoluto "deadline = millis() +
// duracion" y se comparaban con millis() < deadline / millis() > deadline;
// eso se rompe cuando millis() da la vuelta a los ~49,7 dias de uptime. La
// resta sin signo, reinterpretada como con signo, es segura frente a esa
// vuelta mientras el intervalo real sea muy inferior a ~24,8 dias (aqui el
// temporizador mas largo son ~12 s), sin cambiar como se guarda el deadline.
static inline uint32_t timeLeft(uint32_t deadline) {
  if (!deadline) return 0;
  int32_t left = (int32_t)(deadline - millis());
  return left > 0 ? (uint32_t)left : 0;
}

// ceremonias de fin de ciclo
enum : uint8_t { CER_NONE = 0, CER_FAREWELL, CER_RUNAWAY, CER_RELEASE };

enum PetMood : uint8_t { MOOD_HAPPY, MOOD_SAD, MOOD_EATING, MOOD_SLEEPING };

#pragma pack(push, 1)
struct BoxMon {
  int16_t speciesId = 0;
  uint32_t ageMinutes = 0;
  uint8_t geneAtk = 100;
  uint8_t geneDef = 100;
  uint8_t geneSpe = 100;
  uint8_t trAtk = 0;
  uint8_t trDef = 0;
  uint8_t trSpe = 0;
  uint8_t bond = 0;
  uint8_t shiny = 0;
  uint16_t medals = 0;
  char nick[12] = "";
};
#pragma pack(pop)

// medallas del individuo (bitmask)
enum : uint16_t {
  MED_LV10 = 1 << 0, MED_LV25 = 1 << 1, MED_LV50 = 1 << 2,
  MED_BERRY = 1 << 3, MED_STREAK7 = 1 << 4, MED_BOND = 1 << 5,
  MED_FINAL = 1 << 6, MED_FIT = 1 << 7,
  MED_CHAMPION = 1 << 8,
};
#define MED_COUNT 8

class Pet {
public:
  // Estadisticas 0..100
  uint8_t fullness = 80;  // comida
  uint8_t joy = 80;       // felicidad
  uint8_t energy = 80;    // energia
  uint8_t hygiene = 100;  // limpieza
  uint8_t poops = 0;      // cacas en pantalla (max 3)
  uint8_t weight = 0;     // 0-100: las chuches engordan, el minijuego quema
  // genes (90-110%, se tiran al eclosionar) y entrenamiento (0-100)
  uint8_t geneAtk = 100, geneDef = 100, geneSpe = 100;
  uint8_t trAtk = 0, trDef = 0, trSpe = 0;
  bool berryKnown = false;  // ya descubrio su baya favorita
  bool shiny = false;       // variante de color rara (se sortea en el huevo)
  uint32_t ageMinutes = 0;
  int16_t speciesId = -1;      // numero de Pokedex (1-151), -1 = huevo
  int16_t prevSpeciesId = -1;  // para la animacion de evolucion
  uint8_t careMistakes = 0;   // descuidos: cada uno retrasa la evolucion 1 nivel
  bool sleeping = false;
  uint32_t lastSeenEpoch = 0;   // ultima hora RTC vista (para progresion offline)
  uint8_t ceremony = CER_NONE;  // despedida/escapada/liberacion en curso
  uint8_t lastEnd = CER_NONE;   // como acabo la anterior (afecta al huevo)
  uint8_t dexReg[49] = { 0 };       // pokedex de criados (bitmap 386 bits)
  uint8_t dexShinyReg[49] = { 0 };  // criados en version shiny
  uint8_t eggRegion = 0;            // 0=Kanto, 1=Johto, 2=Hoenn, 3=All
  // racha de cuidado diario (del jugador: persiste entre crianzas)
  uint16_t streak = 0, bestStreak = 0;
  uint32_t lastCareDay = 0;
  // vinculo (del bicho: sube lento con cuidado, se resetea al nacer otro)
  uint8_t bond = 0;
  char nick[12] = "";    // apodo (vacio = nombre de especie)
  // medallas: del individuo + contador acumulado entre todas las crianzas
  uint16_t medals = 0, totalMedals = 0;
  uint16_t newMedal = 0;   // recien conseguida(s), para celebrar
  uint16_t lastMilestone = 0;  // hito de racha ya celebrado
  uint16_t gameHi = 0;     // record del minijuego (del jugador)
  uint16_t memHi = 0;      // best score in Memory Pairs minigame
  uint16_t strHi = 0;      // record de golpes al saco
  uint16_t battleWins = 0;
  uint16_t battleStreak = 0;
  uint16_t battleBestStreak = 0;
  uint32_t stepsToday = 0;
  uint32_t totalSteps = 0;
  uint32_t lastStepDay = 0;
  uint8_t stepGoalMask = 0;
  int16_t favDex[MAX_FAV_DEX] = { 0, 0, 0 };
  BoxMon box[BOX_CAPACITY] = {};
  uint8_t boxUsed = 0;
  uint16_t farewellCount = 0;
  uint32_t gymBadges = 0;
  uint32_t trainerMedals = 0;
  uint16_t catchCount = 0;
  uint8_t balls[BALL_COUNT] = { 5, 2, 1, 1 };
  uint8_t vitamins[VIT_COUNT] = { 1, 1, 1, 0 };
  uint32_t money = 500;
  uint8_t potions = 2;
  uint8_t evoStones[EVO_COUNT] = { 0, 0, 0, 0, 0, 0 };
  uint8_t heldOwnedMask = 0;
  uint8_t heldItem = HELD_NONE;
  uint8_t e4Cleared = 0;
  uint8_t weatherKind = WTH_NONE;
  int16_t weatherTempF = 70;
  uint16_t sunriseMin = 360;
  uint16_t sunsetMin = 1140;
  uint32_t weatherEpoch = 0;

  void begin();                 // carga estado de NVS (o crea el primer huevo)
  void update(uint32_t nowMs);  // llamar en cada loop()

  // Acciones (botones tactiles)
  void feed();              // baya roja (compatibilidad)
  void feedBerry(uint8_t color);  // 0 roja, 1 azul, 2 verde
  void feedCandy();
  bool lovesBerry(uint8_t color) const {
    return !isEgg() && (speciesId % 3) == color;  // gusto oculto por especie
  }
  void playResult(uint16_t fullScore);  // recompensa del minijuego (entrena VEL)
  void memoryGameResult(uint8_t pairsMatched, bool cleared);
  uint8_t trainStrength(uint16_t hits);  // saco de entrenamiento (entrena FUE)
  void battleResult(bool won, bool isBoss, bool isGym = false);
  void addSteps(uint32_t delta);         // Wear OS hardware pedometer progress
  bool isFavorite(int16_t dex) const;
  bool toggleFavorite(int16_t dex);
  bool archiveCurrentToBox();
  bool addMonToBox(const BoxMon &mon);
  bool removeBoxSlot(uint8_t idx);
  bool swapWithBox(uint8_t idx);
  bool applyTrade(int slot, const BoxMon &incoming);
  bool registerCaughtMon(const BoxMon &mon);
  void addBalls(uint8_t kind, uint8_t count);
  bool consumeBall(uint8_t kind);
  void addVitamins(uint8_t kind, uint8_t count);
  bool useVitamin(uint8_t kind);
  void addMoney(uint32_t amt);
  bool buyMartItem(uint8_t itemId);
  bool equipHeldItem(uint8_t item);
  bool consumeBattlePotion();
  int16_t evoTargetForItem(uint8_t item) const;
  bool useEvoItem(uint8_t item);
  static int16_t tradeEvoTarget(int16_t dex, bool gorebyssHint = false);
  void awardGymBadge(int8_t gymIdx);
  void recordE4Win(int8_t region, bool champion);
  void checkTrainerMedals();
  void setWeather(uint8_t kind, int16_t tempF, uint16_t sunriseM, uint16_t sunsetM, uint32_t epochSec);
  void setEggRegion(uint8_t reg);
  bool hasFreshWeather(uint32_t nowEpoch) const;
  int8_t weatherMood() const;
  static uint8_t activeHoliday(uint32_t epochSec);

  // stats de combate: base real de gen 1 x genes + nivel + entrenamiento
  uint16_t atkStat() const;
  uint16_t defStat() const;
  uint16_t speStat() const;
  void play();
  void toggleLight();  // dormir / despertar
  void clean();
  bool sweepPoop();
  void caress();  // tocar al bicho
  void eggTap();  // tocar el huevo: 3 toques y eclosiona
  void newEgg();   // empezar de cero con un inicial aleatorio
  void release();  // soltar (pulsacion larga + confirmar)
  void syncClock(uint32_t nowEpoch);  // aplica el tiempo transcurrido apagado
  void setClock(uint32_t nowEpoch);   // fija la hora sin aplicar progresion
  void startFarewell();  // tambien usable desde la consola serie (BYE)
  void startRunaway();   // tambien usable desde la consola serie (RUN)

  bool isEgg() const { return speciesId < 0; }
  uint8_t eggCracks() const { return eggTaps; }
  bool eating() const { return timeLeft(eatUntil) > 0; }
  bool showHeart() const { return timeLeft(heartUntil) > 0; }
  bool evolving() const { return timeLeft(evolveUntil) > 0; }
  float evolveT() const {     // progreso de la animacion de evolucion 0..1
    return 1.0f - (float)timeLeft(evolveUntil) / (float)EVOLVE_ANIM_MS;
  }
  bool canEvolveNow() const;  // condiciones de evolucion cumplidas (lista)
  void evolve();              // dispara la transformacion (la llama un toque del usuario)
  bool canFarewellNow() const;  // forma final + 7 dias: lista para despedirse (boton)
  bool canRunawayNow() const;   // abandono total 1h: lista para escaparse (boton triste)
  // el usuario decide en un dialogo; "mantener/quedaros" pospone y re-ofrece luego
  bool wantEvolveButton() const { return canEvolveNow() && level() > evoDeclinedLv; }
  bool wantFarewellButton() const { return canFarewellNow() && ageMinutes >= farDeclinedAge; }
  void declineEvolve() { evoDeclinedLv = level(); }              // re-ofrece al subir de nivel
  void declineFarewell() { farDeclinedAge = ageMinutes + 1440; } // re-ofrece dentro de 1 dia
  // primera partida: el jugador elige inicial (Bulbasaur/Charmander/Squirtle)
  bool awaitingStarter() const { return starterPick; }
  void chooseStarter(int16_t dex) { eggTarget = dex; starterPick = false; save(); }
  void factoryReset() { prefs.clear(); }  // borra la NVS (test: comando serie WIPE)
  void dbgRunawayReady() { fullness = joy = energy = hygiene = 0; neglectTicks = RUNAWAY_TICKS; }  // test
  // uint16_t, no uint8_t: con MINUTES_PER_LEVEL=60 el nivel son las horas, asi
  // que un uint8_t da la vuelta a 0 en el nivel 256, a los ~10,6 dias. Y eso se
  // alcanza jugando normal, porque "quedaros juntos" permite posponer la
  // despedida indefinidamente. Se topa en 999 en vez de desbordar.
  uint16_t level() const {
    uint32_t lv = 1 + ageMinutes / MINUTES_PER_LEVEL;
    return lv > 999 ? 999 : (uint16_t)lv;
  }
  bool isRegistered(int16_t dex) const {
    return dex >= 1 && dex <= 386 && (dexReg[(dex - 1) >> 3] & (1 << ((dex - 1) & 7)));
  }
  bool isShinyRegistered(int16_t dex) const {
    return dex >= 1 && dex <= 386 && (dexShinyReg[(dex - 1) >> 3] & (1 << ((dex - 1) & 7)));
  }
  uint16_t registeredCount() const;
  bool lineHasUnregistered(int16_t base) const;
  uint8_t eggRarity() const;       // rareza del huevo actual (sin revelar especie)
  int16_t pickEggSpecies();        // publica para poder simular tiradas (EGGS)
  int16_t pickEggSpeciesForRegion(uint8_t reg);
  uint8_t lowestStat() const { return min(min(fullness, joy), min(energy, hygiene)); }
  PetMood mood() const;
  // progreso de la ceremonia de despedida/escapada, 0..1 (para animarla)
  float ceremonyT() const {
    if (ceremony == CER_NONE) return 0.0f;
    return 1.0f - (float)timeLeft(ceremonyUntil) / (float)CEREMONY_MS;
  }

  // racha / vinculo / medallas / nombre
  void rename(const char *name);
  bool hasMedal(uint16_t m) const { return medals & m; }
  bool showMedal() const { return timeLeft(medalUntil) > 0; }
  bool showMilestone() const { return timeLeft(milestoneUntil) > 0; }
  int careBonus() const;  // mejora del huevo por racha + vinculo

  // guardado periodico diferido: tick() marca pendiente y el loop lo vuelca
  // cuando la pantalla esta atenuada/apagada (la escritura a flash congela
  // ~1s ambos cores: asi no se ve ni corta el tactil)
  bool savePending() const { return pendingSave; }
  // ultima hora real persistida; sirve para resembrar un RTC que perdio la hora
  uint32_t savedEpoch() { return prefs.getUInt("seen", 0); }
  void flushSave();

private:
  Preferences prefs;
  uint32_t lastTick = 0;
  uint32_t eatUntil = 0;
  uint32_t heartUntil = 0;
  uint32_t evolveUntil = 0;
  int16_t eggTarget = 1;       // dex oculto que saldra del huevo
  int16_t eggRegionTargets[4] = { 0, 0, 0, 0 };
  bool eggShiny = false;       // sorpresa sorteada al crear el huevo
  uint8_t eggTaps = 0;
  uint8_t mistakeCooldown = 0;
  uint8_t ticksSinceSave = 0;
  bool pendingSave = false;     // guardado periodico pendiente de volcar
  uint16_t evoDeclinedLv = 0;   // "mantener forma": no ofrecer evolucion hasta subir de nivel
  uint32_t farDeclinedAge = 0;  // "quedaros juntos": no ofrecer despedida hasta esta edad
  bool starterPick = false;     // primera partida: esperando que el jugador elija inicial
  uint8_t neglectTicks = 0;
  uint16_t goodTicks = 0;  // racha bien cuidado: forja la DEF
  uint32_t ceremonyUntil = 0;
  uint8_t bondToday = 0;       // tope diario de subida de vinculo
  uint32_t medalUntil = 0;     // celebracion de medalla en pantalla
  uint32_t milestoneUntil = 0; // celebracion de hito de racha
  uint16_t stepRemainder = 0;
  uint16_t speedStepRemainder = 0;

  uint32_t today() const { return lastSeenEpoch ? lastSeenEpoch / 86400 : 0; }
  void registerCare();   // primer cuidado del dia: racha + vinculo
  void addBond(uint8_t amt);
  void checkMedals();
  void tick();
  void hatch();
  void registerSpecies(int16_t dex);
  void save();
  void load();
  static uint8_t clamp100(int v) { return v < 0 ? 0 : (v > 100 ? 100 : v); }
};
