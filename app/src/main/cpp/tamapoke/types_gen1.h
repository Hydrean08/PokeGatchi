#pragma once

#include <cstdint>

enum PokeType : uint8_t {
  T_NORMAL = 0,
  T_FIRE,
  T_WATER,
  T_GRASS,
  T_ELECTRIC,
  T_ICE,
  T_FIGHTING,
  T_POISON,
  T_GROUND,
  T_FLYING,
  T_PSYCHIC,
  T_BUG,
  T_ROCK,
  T_GHOST,
  T_DRAGON,
  T_NONE = 15,
  T_COUNT = 15
};

struct TypePair {
  uint8_t t1;
  uint8_t t2;
};

static const char *const TYPE_NAMES[T_COUNT] = {
    "NORM", "FIRE", "WATR", "GRAS", "ELEC",
    "ICE",  "FGHT", "POIS", "GRND", "FLY",
    "PSYC", "BUG",  "ROCK", "GHST", "DRGN"
};

static const char *const TYPE_MOVES[T_COUNT] = {
    "SLAM",   "FLAME",  "WAVE",   "VINE",   "SPARK",
    "FROST",  "STRIKE", "VENOM",  "QUAKE",  "GUST",
    "PSI",    "STING",  "SLIDE",  "SHADOW", "CLAW"
};

// Vibrant RGB565 type badge colors matching TamaPoke UI palette
static const uint16_t TYPE_COLORS[T_COUNT] = {
    0x9CD3,  // Normal
    0xEA87,  // Fire
    0x4C98,  // Water
    0x3C49,  // Grass
    0xE6A4,  // Electric
    0x6EBD,  // Ice
    0xC246,  // Fighting
    0x9A73,  // Poison
    0xC4EA,  // Ground
    0x859E,  // Flying
    0xE311,  // Psychic
    0x8D24,  // Bug
    0xA488,  // Rock
    0x6A91,  // Ghost
    0x627D,  // Dragon
};

// Gen-1 effectiveness chart in halves: 0 = 0x, 1 = 0.5x, 2 = 1x, 4 = 2x
static const uint8_t TYPE_CHART[T_COUNT][T_COUNT] = {
    // NOR FIR WAT GRA ELE ICE FIG POI GRD FLY PSY BUG ROC GHO DRA
    { 2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  1,  0,  2 },  // NORMAL
    { 2,  1,  1,  4,  2,  4,  2,  2,  2,  2,  2,  4,  1,  2,  1 },  // FIRE
    { 2,  4,  1,  1,  2,  2,  2,  2,  4,  2,  2,  2,  4,  2,  1 },  // WATER
    { 2,  1,  4,  1,  2,  2,  2,  1,  4,  1,  2,  1,  4,  2,  1 },  // GRASS
    { 2,  2,  4,  1,  1,  2,  2,  2,  0,  4,  2,  2,  2,  2,  1 },  // ELECTRIC
    { 2,  2,  1,  4,  2,  1,  2,  2,  4,  4,  2,  2,  2,  2,  4 },  // ICE
    { 4,  2,  2,  2,  2,  4,  2,  1,  2,  1,  1,  1,  4,  0,  2 },  // FIGHTING
    { 2,  2,  2,  4,  2,  2,  2,  1,  1,  2,  2,  4,  1,  1,  2 },  // POISON
    { 2,  4,  2,  1,  4,  2,  2,  4,  2,  0,  2,  1,  4,  2,  2 },  // GROUND
    { 2,  2,  2,  4,  1,  2,  4,  2,  2,  2,  2,  4,  1,  2,  2 },  // FLYING
    { 2,  2,  2,  2,  2,  2,  4,  4,  2,  2,  1,  2,  2,  2,  2 },  // PSYCHIC
    { 2,  1,  2,  4,  2,  2,  1,  4,  2,  1,  4,  2,  2,  1,  2 },  // BUG
    { 2,  4,  2,  2,  2,  4,  1,  2,  1,  4,  2,  4,  2,  2,  2 },  // ROCK
    { 0,  2,  2,  2,  2,  2,  2,  2,  2,  2,  4,  2,  2,  4,  2 },  // GHOST
    { 2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  2,  4 },  // DRAGON
};

// Returns multiplier in quarters: 0=0x, 1=0.25x, 2=0.5x, 4=1x, 8=2x, 16=4x
static inline uint8_t typeEffectivenessX4(uint8_t atkType, uint8_t defT1, uint8_t defT2) {
  if (atkType >= T_COUNT || defT1 >= T_COUNT) return 4;
  uint8_t m1 = TYPE_CHART[atkType][defT1];
  uint8_t m2 = (defT2 < T_COUNT && defT2 != defT1) ? TYPE_CHART[atkType][defT2] : 2;
  return static_cast<uint8_t>(m1 * m2);
}

// Exact Gen-1 primary/secondary types for Dex #1..#151
static const TypePair DEX_TYPES[152] = {
    {T_NORMAL, T_NONE},     // 0 unused
    {T_GRASS, T_POISON},    // 1 Bulbasaur
    {T_GRASS, T_POISON},    // 2 Ivysaur
    {T_GRASS, T_POISON},    // 3 Venusaur
    {T_FIRE, T_NONE},       // 4 Charmander
    {T_FIRE, T_NONE},       // 5 Charmeleon
    {T_FIRE, T_FLYING},     // 6 Charizard
    {T_WATER, T_NONE},      // 7 Squirtle
    {T_WATER, T_NONE},      // 8 Wartortle
    {T_WATER, T_NONE},      // 9 Blastoise
    {T_BUG, T_NONE},        // 10 Caterpie
    {T_BUG, T_NONE},        // 11 Metapod
    {T_BUG, T_FLYING},      // 12 Butterfree
    {T_BUG, T_POISON},      // 13 Weedle
    {T_BUG, T_POISON},      // 14 Kakuna
    {T_BUG, T_POISON},      // 15 Beedrill
    {T_NORMAL, T_FLYING},   // 16 Pidgey
    {T_NORMAL, T_FLYING},   // 17 Pidgeotto
    {T_NORMAL, T_FLYING},   // 18 Pidgeot
    {T_NORMAL, T_NONE},     // 19 Rattata
    {T_NORMAL, T_NONE},     // 20 Raticate
    {T_NORMAL, T_FLYING},   // 21 Spearow
    {T_NORMAL, T_FLYING},   // 22 Fearow
    {T_POISON, T_NONE},     // 23 Ekans
    {T_POISON, T_NONE},     // 24 Arbok
    {T_ELECTRIC, T_NONE},   // 25 Pikachu
    {T_ELECTRIC, T_NONE},   // 26 Raichu
    {T_GROUND, T_NONE},     // 27 Sandshrew
    {T_GROUND, T_NONE},     // 28 Sandslash
    {T_POISON, T_NONE},     // 29 NidoranF
    {T_POISON, T_NONE},     // 30 Nidorina
    {T_POISON, T_GROUND},   // 31 Nidoqueen
    {T_POISON, T_NONE},     // 32 NidoranM
    {T_POISON, T_NONE},     // 33 Nidorino
    {T_POISON, T_GROUND},   // 34 Nidoking
    {T_NORMAL, T_NONE},     // 35 Clefairy
    {T_NORMAL, T_NONE},     // 36 Clefable
    {T_FIRE, T_NONE},       // 37 Vulpix
    {T_FIRE, T_NONE},       // 38 Ninetales
    {T_NORMAL, T_NONE},     // 39 Jigglypuff
    {T_NORMAL, T_NONE},     // 40 Wigglytuff
    {T_POISON, T_FLYING},   // 41 Zubat
    {T_POISON, T_FLYING},   // 42 Golbat
    {T_GRASS, T_POISON},    // 43 Oddish
    {T_GRASS, T_POISON},    // 44 Gloom
    {T_GRASS, T_POISON},    // 45 Vileplume
    {T_BUG, T_GRASS},       // 46 Paras
    {T_BUG, T_GRASS},       // 47 Parasect
    {T_BUG, T_POISON},      // 48 Venonat
    {T_BUG, T_POISON},      // 49 Venomoth
    {T_GROUND, T_NONE},     // 50 Diglett
    {T_GROUND, T_NONE},     // 51 Dugtrio
    {T_NORMAL, T_NONE},     // 52 Meowth
    {T_NORMAL, T_NONE},     // 53 Persian
    {T_WATER, T_NONE},      // 54 Psyduck
    {T_WATER, T_NONE},      // 55 Golduck
    {T_FIGHTING, T_NONE},   // 56 Mankey
    {T_FIGHTING, T_NONE},   // 57 Primeape
    {T_FIRE, T_NONE},       // 58 Growlithe
    {T_FIRE, T_NONE},       // 59 Arcanine
    {T_WATER, T_NONE},      // 60 Poliwag
    {T_WATER, T_NONE},      // 61 Poliwhirl
    {T_WATER, T_FIGHTING},  // 62 Poliwrath
    {T_PSYCHIC, T_NONE},    // 63 Abra
    {T_PSYCHIC, T_NONE},    // 64 Kadabra
    {T_PSYCHIC, T_NONE},    // 65 Alakazam
    {T_FIGHTING, T_NONE},   // 66 Machop
    {T_FIGHTING, T_NONE},   // 67 Machoke
    {T_FIGHTING, T_NONE},   // 68 Machamp
    {T_GRASS, T_POISON},    // 69 Bellsprout
    {T_GRASS, T_POISON},    // 70 Weepinbell
    {T_GRASS, T_POISON},    // 71 Victreebel
    {T_WATER, T_POISON},    // 72 Tentacool
    {T_WATER, T_POISON},    // 73 Tentacruel
    {T_ROCK, T_GROUND},     // 74 Geodude
    {T_ROCK, T_GROUND},     // 75 Graveler
    {T_ROCK, T_GROUND},     // 76 Golem
    {T_FIRE, T_NONE},       // 77 Ponyta
    {T_FIRE, T_NONE},       // 78 Rapidash
    {T_WATER, T_PSYCHIC},   // 79 Slowpoke
    {T_WATER, T_PSYCHIC},   // 80 Slowbro
    {T_ELECTRIC, T_NONE},   // 81 Magnemite
    {T_ELECTRIC, T_NONE},   // 82 Magneton
    {T_NORMAL, T_FLYING},   // 83 Farfetch'd
    {T_NORMAL, T_FLYING},   // 84 Doduo
    {T_NORMAL, T_FLYING},   // 85 Dodrio
    {T_WATER, T_NONE},      // 86 Seel
    {T_WATER, T_ICE},       // 87 Dewgong
    {T_POISON, T_NONE},     // 88 Grimer
    {T_POISON, T_NONE},     // 89 Muk
    {T_WATER, T_NONE},      // 90 Shellder
    {T_WATER, T_ICE},       // 91 Cloyster
    {T_GHOST, T_POISON},    // 92 Gastly
    {T_GHOST, T_POISON},    // 93 Haunter
    {T_GHOST, T_POISON},    // 94 Gengar
    {T_ROCK, T_GROUND},     // 95 Onix
    {T_PSYCHIC, T_NONE},    // 96 Drowzee
    {T_PSYCHIC, T_NONE},    // 97 Hypno
    {T_WATER, T_NONE},      // 98 Krabby
    {T_WATER, T_NONE},      // 99 Kingler
    {T_ELECTRIC, T_NONE},   // 100 Voltorb
    {T_ELECTRIC, T_NONE},   // 101 Electrode
    {T_GRASS, T_PSYCHIC},   // 102 Exeggcute
    {T_GRASS, T_PSYCHIC},   // 103 Exeggutor
    {T_GROUND, T_NONE},     // 104 Cubone
    {T_GROUND, T_NONE},     // 105 Marowak
    {T_FIGHTING, T_NONE},   // 106 Hitmonlee
    {T_FIGHTING, T_NONE},   // 107 Hitmonchan
    {T_NORMAL, T_NONE},     // 108 Lickitung
    {T_POISON, T_NONE},     // 109 Koffing
    {T_POISON, T_NONE},     // 110 Weezing
    {T_GROUND, T_ROCK},     // 111 Rhyhorn
    {T_GROUND, T_ROCK},     // 112 Rhydon
    {T_NORMAL, T_NONE},     // 113 Chansey
    {T_GRASS, T_NONE},      // 114 Tangela
    {T_NORMAL, T_NONE},     // 115 Kangaskhan
    {T_WATER, T_NONE},      // 116 Horsea
    {T_WATER, T_NONE},      // 117 Seadra
    {T_WATER, T_NONE},      // 118 Goldeen
    {T_WATER, T_NONE},      // 119 Seaking
    {T_WATER, T_NONE},      // 120 Staryu
    {T_WATER, T_PSYCHIC},   // 121 Starmie
    {T_PSYCHIC, T_NONE},    // 122 Mr. Mime
    {T_BUG, T_FLYING},      // 123 Scyther
    {T_ICE, T_PSYCHIC},     // 124 Jynx
    {T_ELECTRIC, T_NONE},   // 125 Electabuzz
    {T_FIRE, T_NONE},       // 126 Magmar
    {T_BUG, T_NONE},        // 127 Pinsir
    {T_NORMAL, T_NONE},     // 128 Tauros
    {T_WATER, T_NONE},      // 129 Magikarp
    {T_WATER, T_FLYING},    // 130 Gyarados
    {T_WATER, T_ICE},       // 131 Lapras
    {T_NORMAL, T_NONE},     // 132 Ditto
    {T_NORMAL, T_NONE},     // 133 Eevee
    {T_WATER, T_NONE},      // 134 Vaporeon
    {T_ELECTRIC, T_NONE},   // 135 Jolteon
    {T_FIRE, T_NONE},       // 136 Flareon
    {T_NORMAL, T_NONE},     // 137 Porygon
    {T_ROCK, T_WATER},      // 138 Omanyte
    {T_ROCK, T_WATER},      // 139 Omastar
    {T_ROCK, T_WATER},      // 140 Kabuto
    {T_ROCK, T_WATER},      // 141 Kabutops
    {T_ROCK, T_FLYING},     // 142 Aerodactyl
    {T_NORMAL, T_NONE},     // 143 Snorlax
    {T_ICE, T_FLYING},      // 144 Articuno
    {T_ELECTRIC, T_FLYING}, // 145 Zapdos
    {T_FIRE, T_FLYING},     // 146 Moltres
    {T_DRAGON, T_NONE},     // 147 Dratini
    {T_DRAGON, T_NONE},     // 148 Dragonair
    {T_DRAGON, T_FLYING},   // 149 Dragonite
    {T_PSYCHIC, T_NONE},    // 150 Mewtwo
    {T_PSYCHIC, T_NONE},    // 151 Mew
};

static inline TypePair dexTypes(int16_t dex) {
  if (dex < 1 || dex > 151) return {T_NORMAL, T_NONE};
  return DEX_TYPES[dex];
}
