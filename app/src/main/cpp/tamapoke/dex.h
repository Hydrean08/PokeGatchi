#pragma once
#include <stdint.h>
#include "i18n.h"

#define DEX_COUNT 386
#define DEX_EEVEE 133
#define EEVEE_EVO_COUNT 5
static const int16_t EEVEE_EVOS[EEVEE_EVO_COUNT] = { 134, 135, 136, 196, 197 };

enum : uint8_t { R_EVO = 0, R_COMUN, R_RARO, R_LEGENDARIO };

struct DexEntry {
  const char *name;
  uint16_t evolvesTo;
  uint8_t evolveLevel;
  uint8_t rarity;
  uint16_t accent;
  uint8_t bHp, bAtk, bDef, bSpe;
  uint8_t biome;
};

static const DexEntry DEX_TBL[DEX_COUNT + 1] = {
  { "?", 0, 0, 0, 0x2946, 50, 50, 50, 50, 0 },
  { "BULBASAUR", 2, 16, R_COMUN, 0x3C49, 45, 49, 49, 45, 2 }, // 1
  { "IVYSAUR", 3, 32, R_EVO, 0x3C49, 60, 62, 63, 60, 2 }, // 2
  { "VENUSAUR", 0, 0, R_EVO, 0x3C49, 80, 82, 83, 80, 2 }, // 3
  { "CHARMANDER", 5, 16, R_COMUN, 0xEA87, 39, 52, 43, 65, 3 }, // 4
  { "CHARMELEON", 6, 36, R_EVO, 0xEA87, 58, 64, 58, 80, 3 }, // 5
  { "CHARIZARD", 0, 0, R_EVO, 0xEA87, 78, 84, 78, 100, 3 }, // 6
  { "SQUIRTLE", 8, 16, R_COMUN, 0x4C98, 44, 48, 65, 43, 1 }, // 7
  { "WARTORTLE", 9, 36, R_EVO, 0x4C98, 59, 63, 80, 58, 1 }, // 8
  { "BLASTOISE", 0, 0, R_EVO, 0x4C98, 79, 83, 100, 78, 1 }, // 9
  { "CATERPIE", 11, 7, R_COMUN, 0x7CC4, 45, 30, 35, 45, 2 }, // 10
  { "METAPOD", 12, 10, R_EVO, 0x7CC4, 50, 20, 55, 30, 2 }, // 11
  { "BUTTERFREE", 0, 0, R_EVO, 0x7CC4, 60, 45, 50, 70, 2 }, // 12
  { "WEEDLE", 14, 7, R_COMUN, 0x7CC4, 40, 35, 30, 50, 2 }, // 13
  { "KAKUNA", 15, 10, R_EVO, 0x7CC4, 45, 25, 50, 35, 2 }, // 14
  { "BEEDRILL", 0, 0, R_EVO, 0x7CC4, 65, 90, 40, 75, 2 }, // 15
  { "PIDGEY", 17, 18, R_COMUN, 0x8C4D, 40, 45, 40, 56, 0 }, // 16
  { "PIDGEOTTO", 18, 36, R_EVO, 0x8C4D, 63, 60, 55, 71, 0 }, // 17
  { "PIDGEOT", 0, 0, R_EVO, 0x8C4D, 83, 80, 75, 101, 0 }, // 18
  { "RATTATA", 20, 20, R_COMUN, 0x8C4D, 30, 56, 35, 72, 0 }, // 19
  { "RATICATE", 0, 0, R_EVO, 0x8C4D, 55, 81, 60, 97, 0 }, // 20
  { "SPEAROW", 22, 20, R_COMUN, 0x8C4D, 40, 60, 30, 70, 0 }, // 21
  { "FEAROW", 0, 0, R_EVO, 0x8C4D, 65, 90, 65, 100, 0 }, // 22
  { "EKANS", 24, 22, R_COMUN, 0x8A73, 35, 60, 44, 55, 0 }, // 23
  { "ARBOK", 0, 0, R_EVO, 0x8A73, 60, 95, 69, 80, 0 }, // 24
  { "PIKACHU", 26, 30, R_COMUN, 0xBCA1, 35, 55, 40, 90, 0 }, // 25
  { "RAICHU", 0, 0, R_EVO, 0xBCA1, 60, 90, 55, 110, 0 }, // 26
  { "SANDSHREW", 28, 22, R_COMUN, 0xB447, 50, 75, 85, 40, 4 }, // 27
  { "SANDSLASH", 0, 0, R_EVO, 0xB447, 75, 100, 110, 65, 4 }, // 28
  { "NIDORAN H", 30, 16, R_COMUN, 0x8A73, 55, 47, 52, 41, 0 }, // 29
  { "NIDORINA", 31, 30, R_EVO, 0x8A73, 70, 62, 67, 56, 0 }, // 30
  { "NIDOQUEEN", 0, 0, R_EVO, 0x8A73, 90, 92, 87, 76, 0 }, // 31
  { "NIDORAN M", 33, 16, R_COMUN, 0x8A73, 46, 57, 40, 50, 0 }, // 32
  { "NIDORINO", 34, 30, R_EVO, 0x8A73, 61, 72, 57, 65, 0 }, // 33
  { "NIDOKING", 0, 0, R_EVO, 0x8A73, 81, 102, 77, 85, 0 }, // 34
  { "CLEFAIRY", 36, 30, R_COMUN, 0x8C4D, 70, 45, 48, 35, 0 }, // 35
  { "CLEFABLE", 0, 0, R_EVO, 0x8C4D, 95, 70, 73, 60, 0 }, // 36
  { "VULPIX", 38, 30, R_COMUN, 0xEA87, 38, 41, 40, 65, 3 }, // 37
  { "NINETALES", 0, 0, R_EVO, 0xEA87, 73, 76, 75, 100, 3 }, // 38
  { "JIGGLYPUFF", 40, 30, R_COMUN, 0x8C4D, 115, 45, 20, 20, 0 }, // 39
  { "WIGGLYTUFF", 0, 0, R_EVO, 0x8C4D, 140, 70, 45, 45, 0 }, // 40
  { "ZUBAT", 42, 22, R_COMUN, 0x8A73, 40, 45, 35, 55, 0 }, // 41
  { "GOLBAT", 169, 25, R_EVO, 0x8A73, 75, 80, 70, 90, 0 }, // 42
  { "ODDISH", 44, 21, R_COMUN, 0x3C49, 45, 50, 55, 30, 2 }, // 43
  { "GLOOM", 45, 36, R_EVO, 0x3C49, 60, 65, 70, 40, 2 }, // 44
  { "VILEPLUME", 0, 0, R_EVO, 0x3C49, 75, 80, 85, 50, 2 }, // 45
  { "PARAS", 47, 24, R_COMUN, 0x7CC4, 35, 70, 55, 25, 2 }, // 46
  { "PARASECT", 0, 0, R_EVO, 0x7CC4, 60, 95, 80, 30, 2 }, // 47
  { "VENONAT", 49, 31, R_COMUN, 0x7CC4, 60, 55, 50, 45, 2 }, // 48
  { "VENOMOTH", 0, 0, R_EVO, 0x7CC4, 70, 65, 60, 90, 2 }, // 49
  { "DIGLETT", 51, 26, R_COMUN, 0xB447, 10, 55, 25, 95, 4 }, // 50
  { "DUGTRIO", 0, 0, R_EVO, 0xB447, 35, 100, 50, 120, 4 }, // 51
  { "MEOWTH", 53, 28, R_COMUN, 0x8C4D, 40, 45, 35, 90, 0 }, // 52
  { "PERSIAN", 0, 0, R_EVO, 0x8C4D, 65, 70, 60, 115, 0 }, // 53
  { "PSYDUCK", 55, 33, R_COMUN, 0x4C98, 50, 52, 48, 55, 1 }, // 54
  { "GOLDUCK", 0, 0, R_EVO, 0x4C98, 80, 82, 78, 85, 1 }, // 55
  { "MANKEY", 57, 28, R_COMUN, 0xA2A5, 40, 80, 35, 70, 0 }, // 56
  { "PRIMEAPE", 0, 0, R_EVO, 0xA2A5, 65, 105, 60, 95, 0 }, // 57
  { "GROWLITHE", 59, 30, R_RARO, 0xEA87, 55, 70, 45, 60, 3 }, // 58
  { "ARCANINE", 0, 0, R_EVO, 0xEA87, 90, 110, 80, 95, 3 }, // 59
  { "POLIWAG", 61, 25, R_COMUN, 0x4C98, 40, 50, 40, 90, 1 }, // 60
  { "POLIWHIRL", 62, 36, R_EVO, 0x4C98, 65, 65, 65, 90, 1 }, // 61
  { "POLIWRATH", 0, 0, R_EVO, 0x4C98, 90, 95, 95, 70, 1 }, // 62
  { "ABRA", 64, 16, R_COMUN, 0xD28F, 25, 20, 15, 90, 0 }, // 63
  { "KADABRA", 65, 40, R_EVO, 0xD28F, 40, 35, 30, 105, 0 }, // 64
  { "ALAKAZAM", 0, 0, R_EVO, 0xD28F, 55, 50, 45, 120, 0 }, // 65
  { "MACHOP", 67, 28, R_COMUN, 0xA2A5, 70, 80, 50, 35, 0 }, // 66
  { "MACHOKE", 68, 40, R_EVO, 0xA2A5, 80, 100, 70, 45, 0 }, // 67
  { "MACHAMP", 0, 0, R_EVO, 0xA2A5, 90, 130, 80, 55, 0 }, // 68
  { "BELLSPROUT", 70, 21, R_COMUN, 0x3C49, 50, 75, 35, 40, 2 }, // 69
  { "WEEPINBELL", 71, 36, R_EVO, 0x3C49, 65, 90, 50, 55, 2 }, // 70
  { "VICTREEBEL", 0, 0, R_EVO, 0x3C49, 80, 105, 65, 70, 2 }, // 71
  { "TENTACOOL", 73, 30, R_COMUN, 0x4C98, 40, 40, 35, 70, 1 }, // 72
  { "TENTACRUEL", 0, 0, R_EVO, 0x4C98, 80, 70, 65, 100, 1 }, // 73
  { "GEODUDE", 75, 25, R_COMUN, 0x9407, 40, 80, 100, 20, 4 }, // 74
  { "GRAVELER", 76, 40, R_EVO, 0x9407, 55, 95, 115, 35, 4 }, // 75
  { "GOLEM", 0, 0, R_EVO, 0x9407, 80, 120, 130, 45, 4 }, // 76
  { "PONYTA", 78, 40, R_RARO, 0xEA87, 50, 85, 55, 90, 3 }, // 77
  { "RAPIDASH", 0, 0, R_EVO, 0xEA87, 65, 100, 70, 105, 3 }, // 78
  { "SLOWPOKE", 80, 37, R_COMUN, 0x4C98, 90, 65, 65, 15, 1 }, // 79
  { "SLOWBRO", 0, 0, R_EVO, 0x4C98, 95, 75, 110, 30, 1 }, // 80
  { "MAGNEMITE", 82, 30, R_COMUN, 0xBCA1, 25, 35, 70, 45, 0 }, // 81
  { "MAGNETON", 0, 0, R_EVO, 0xBCA1, 50, 60, 95, 70, 0 }, // 82
  { "FARFETCHD", 0, 0, R_RARO, 0x8C4D, 52, 90, 55, 60, 0 }, // 83
  { "DODUO", 85, 31, R_COMUN, 0x8C4D, 35, 85, 45, 75, 0 }, // 84
  { "DODRIO", 0, 0, R_EVO, 0x8C4D, 60, 110, 70, 110, 0 }, // 85
  { "SEEL", 87, 34, R_COMUN, 0x4C98, 65, 45, 55, 45, 1 }, // 86
  { "DEWGONG", 0, 0, R_EVO, 0x4C98, 90, 70, 80, 70, 1 }, // 87
  { "GRIMER", 89, 38, R_RARO, 0x8A73, 80, 80, 50, 25, 0 }, // 88
  { "MUK", 0, 0, R_EVO, 0x8A73, 105, 105, 75, 50, 0 }, // 89
  { "SHELLDER", 91, 30, R_COMUN, 0x4C98, 30, 65, 100, 40, 1 }, // 90
  { "CLOYSTER", 0, 0, R_EVO, 0x4C98, 50, 95, 180, 70, 1 }, // 91
  { "GASTLY", 93, 25, R_COMUN, 0x6AD3, 30, 35, 30, 80, 0 }, // 92
  { "HAUNTER", 94, 40, R_EVO, 0x6AD3, 45, 50, 45, 95, 0 }, // 93
  { "GENGAR", 0, 0, R_EVO, 0x6AD3, 60, 65, 60, 110, 0 }, // 94
  { "ONIX", 208, 40, R_RARO, 0x9407, 35, 45, 160, 70, 4 }, // 95
  { "DROWZEE", 97, 26, R_COMUN, 0xD28F, 60, 48, 45, 42, 0 }, // 96
  { "HYPNO", 0, 0, R_EVO, 0xD28F, 85, 73, 70, 67, 0 }, // 97
  { "KRABBY", 99, 28, R_COMUN, 0x4C98, 30, 105, 90, 50, 1 }, // 98
  { "KINGLER", 0, 0, R_EVO, 0x4C98, 55, 130, 115, 75, 1 }, // 99
  { "VOLTORB", 101, 30, R_COMUN, 0xBCA1, 40, 30, 50, 100, 0 }, // 100
  { "ELECTRODE", 0, 0, R_EVO, 0xBCA1, 60, 50, 70, 150, 0 }, // 101
  { "EXEGGCUTE", 103, 30, R_COMUN, 0x3C49, 60, 40, 80, 40, 2 }, // 102
  { "EXEGGUTOR", 0, 0, R_EVO, 0x3C49, 95, 95, 85, 55, 2 }, // 103
  { "CUBONE", 105, 28, R_COMUN, 0xB447, 50, 50, 95, 35, 4 }, // 104
  { "MAROWAK", 0, 0, R_EVO, 0xB447, 60, 80, 110, 45, 4 }, // 105
  { "HITMONLEE", 0, 0, R_RARO, 0xA2A5, 50, 120, 53, 87, 0 }, // 106
  { "HITMONCHAN", 0, 0, R_RARO, 0xA2A5, 50, 105, 79, 76, 0 }, // 107
  { "LICKITUNG", 0, 0, R_RARO, 0x8C4D, 90, 55, 75, 30, 0 }, // 108
  { "KOFFING", 110, 35, R_COMUN, 0x8A73, 40, 65, 95, 35, 0 }, // 109
  { "WEEZING", 0, 0, R_EVO, 0x8A73, 65, 90, 120, 60, 0 }, // 110
  { "RHYHORN", 112, 42, R_RARO, 0xB447, 80, 85, 95, 25, 4 }, // 111
  { "RHYDON", 0, 0, R_EVO, 0xB447, 105, 130, 120, 40, 4 }, // 112
  { "CHANSEY", 242, 25, R_RARO, 0x8C4D, 250, 5, 5, 50, 0 }, // 113
  { "TANGELA", 0, 0, R_RARO, 0x3C49, 65, 55, 115, 60, 2 }, // 114
  { "KANGASKHAN", 0, 0, R_RARO, 0x8C4D, 105, 95, 80, 90, 0 }, // 115
  { "HORSEA", 117, 32, R_COMUN, 0x4C98, 30, 40, 70, 60, 1 }, // 116
  { "SEADRA", 230, 40, R_EVO, 0x4C98, 55, 65, 95, 85, 1 }, // 117
  { "GOLDEEN", 119, 33, R_COMUN, 0x4C98, 45, 67, 60, 63, 1 }, // 118
  { "SEAKING", 0, 0, R_EVO, 0x4C98, 80, 92, 65, 68, 1 }, // 119
  { "STARYU", 121, 30, R_COMUN, 0x4C98, 30, 45, 55, 85, 1 }, // 120
  { "STARMIE", 0, 0, R_EVO, 0x4C98, 60, 75, 85, 115, 1 }, // 121
  { "MR. MIME", 0, 0, R_RARO, 0xD28F, 40, 45, 65, 90, 0 }, // 122
  { "SCYTHER", 212, 40, R_RARO, 0x7CC4, 70, 110, 80, 105, 2 }, // 123
  { "JYNX", 0, 0, R_RARO, 0x4DB8, 65, 50, 35, 95, 5 }, // 124
  { "ELECTABUZZ", 0, 0, R_RARO, 0xBCA1, 65, 83, 57, 105, 0 }, // 125
  { "MAGMAR", 0, 0, R_RARO, 0xEA87, 65, 95, 57, 93, 3 }, // 126
  { "PINSIR", 0, 0, R_RARO, 0x7CC4, 65, 125, 100, 85, 2 }, // 127
  { "TAUROS", 0, 0, R_RARO, 0x8C4D, 75, 100, 95, 110, 0 }, // 128
  { "MAGIKARP", 130, 20, R_COMUN, 0x4C98, 20, 10, 55, 80, 1 }, // 129
  { "GYARADOS", 0, 0, R_EVO, 0x4C98, 95, 125, 79, 81, 1 }, // 130
  { "LAPRAS", 0, 0, R_RARO, 0x4C98, 130, 85, 80, 60, 1 }, // 131
  { "DITTO", 0, 0, R_RARO, 0x8C4D, 48, 48, 48, 48, 0 }, // 132
  { "EEVEE", 134, 30, R_COMUN, 0x8C4D, 55, 55, 50, 55, 0 }, // 133
  { "VAPOREON", 0, 0, R_EVO, 0x4C98, 130, 65, 60, 65, 1 }, // 134
  { "JOLTEON", 0, 0, R_EVO, 0xBCA1, 65, 65, 60, 130, 0 }, // 135
  { "FLAREON", 0, 0, R_EVO, 0xEA87, 65, 130, 60, 65, 3 }, // 136
  { "PORYGON", 233, 40, R_RARO, 0x8C4D, 65, 60, 70, 40, 0 }, // 137
  { "OMANYTE", 139, 40, R_RARO, 0x9407, 35, 40, 100, 35, 1 }, // 138
  { "OMASTAR", 0, 0, R_EVO, 0x9407, 70, 60, 125, 55, 1 }, // 139
  { "KABUTO", 141, 40, R_RARO, 0x9407, 30, 80, 90, 55, 1 }, // 140
  { "KABUTOPS", 0, 0, R_EVO, 0x9407, 60, 115, 105, 80, 1 }, // 141
  { "AERODACTYL", 0, 0, R_RARO, 0x9407, 80, 105, 65, 130, 4 }, // 142
  { "SNORLAX", 0, 0, R_RARO, 0x8C4D, 160, 110, 65, 30, 0 }, // 143
  { "ARTICUNO", 0, 0, R_LEGENDARIO, 0x4DB8, 90, 85, 100, 85, 5 }, // 144
  { "ZAPDOS", 0, 0, R_LEGENDARIO, 0xBCA1, 90, 90, 85, 100, 0 }, // 145
  { "MOLTRES", 0, 0, R_LEGENDARIO, 0xEA87, 90, 100, 90, 90, 3 }, // 146
  { "DRATINI", 148, 30, R_RARO, 0x5A98, 41, 64, 45, 50, 1 }, // 147
  { "DRAGONAIR", 149, 55, R_EVO, 0x5A98, 61, 84, 65, 70, 1 }, // 148
  { "DRAGONITE", 0, 0, R_EVO, 0x5A98, 91, 134, 95, 80, 1 }, // 149
  { "MEWTWO", 0, 0, R_LEGENDARIO, 0xD28F, 106, 110, 90, 130, 0 }, // 150
  { "MEW", 0, 0, R_LEGENDARIO, 0xD28F, 100, 100, 100, 100, 0 }, // 151
  { "CHIKORITA", 153, 16, R_RARO, 0x3C49, 45, 49, 65, 45, 2 }, // 152
  { "BAYLEEF", 154, 32, R_EVO, 0x3C49, 60, 62, 80, 60, 2 }, // 153
  { "MEGANIUM", 0, 0, R_EVO, 0x3C49, 80, 82, 100, 80, 2 }, // 154
  { "CYNDAQUIL", 156, 14, R_RARO, 0xEA87, 39, 52, 43, 65, 3 }, // 155
  { "QUILAVA", 157, 36, R_EVO, 0xEA87, 58, 64, 58, 80, 3 }, // 156
  { "TYPHLOSION", 0, 0, R_EVO, 0xEA87, 78, 84, 78, 100, 3 }, // 157
  { "TOTODILE", 159, 18, R_RARO, 0x4C98, 50, 65, 64, 43, 1 }, // 158
  { "CROCONAW", 160, 30, R_EVO, 0x4C98, 65, 80, 80, 58, 1 }, // 159
  { "FERALIGATR", 0, 0, R_EVO, 0x4C98, 85, 105, 100, 78, 1 }, // 160
  { "SENTRET", 162, 15, R_COMUN, 0x8C4D, 35, 46, 34, 20, 0 }, // 161
  { "FURRET", 0, 0, R_EVO, 0x8C4D, 85, 76, 64, 90, 0 }, // 162
  { "HOOTHOOT", 164, 20, R_COMUN, 0x8C4D, 60, 30, 30, 50, 0 }, // 163
  { "NOCTOWL", 0, 0, R_EVO, 0x8C4D, 100, 50, 50, 70, 0 }, // 164
  { "LEDYBA", 166, 18, R_COMUN, 0x7CC4, 40, 20, 30, 55, 2 }, // 165
  { "LEDIAN", 0, 0, R_EVO, 0x7CC4, 55, 35, 50, 85, 2 }, // 166
  { "SPINARAK", 168, 22, R_COMUN, 0x7CC4, 40, 60, 40, 30, 2 }, // 167
  { "ARIADOS", 0, 0, R_EVO, 0x7CC4, 70, 90, 70, 40, 2 }, // 168
  { "CROBAT", 0, 0, R_EVO, 0x8A73, 85, 90, 80, 130, 0 }, // 169
  { "CHINCHOU", 171, 27, R_COMUN, 0x4C98, 75, 38, 38, 67, 1 }, // 170
  { "LANTURN", 0, 0, R_EVO, 0x4C98, 125, 58, 58, 67, 1 }, // 171
  { "PICHU", 25, 25, R_COMUN, 0xBCA1, 20, 40, 15, 60, 0 }, // 172
  { "CLEFFA", 35, 25, R_COMUN, 0xC333, 50, 25, 28, 15, 0 }, // 173
  { "IGGLYBUFF", 39, 25, R_COMUN, 0x8C4D, 90, 30, 15, 15, 0 }, // 174
  { "TOGEPI", 176, 25, R_COMUN, 0xC333, 35, 20, 65, 20, 0 }, // 175
  { "TOGETIC", 0, 0, R_EVO, 0xC333, 55, 40, 85, 40, 0 }, // 176
  { "NATU", 178, 25, R_COMUN, 0xD28F, 40, 50, 45, 70, 0 }, // 177
  { "XATU", 0, 0, R_EVO, 0xD28F, 65, 75, 70, 95, 0 }, // 178
  { "MAREEP", 180, 15, R_COMUN, 0xBCA1, 55, 40, 40, 35, 0 }, // 179
  { "FLAAFFY", 181, 30, R_EVO, 0xBCA1, 70, 55, 55, 45, 0 }, // 180
  { "AMPHAROS", 0, 0, R_EVO, 0xBCA1, 90, 75, 85, 55, 0 }, // 181
  { "BELLOSSOM", 0, 0, R_RARO, 0x3C49, 75, 80, 95, 50, 2 }, // 182
  { "MARILL", 184, 18, R_EVO, 0x4C98, 70, 20, 50, 40, 1 }, // 183
  { "AZUMARILL", 0, 0, R_EVO, 0x4C98, 100, 50, 80, 50, 1 }, // 184
  { "SUDOWOODO", 0, 0, R_COMUN, 0x9407, 70, 100, 115, 30, 4 }, // 185
  { "POLITOED", 0, 0, R_RARO, 0x4C98, 90, 75, 75, 70, 1 }, // 186
  { "HOPPIP", 188, 18, R_COMUN, 0x3C49, 35, 35, 40, 50, 2 }, // 187
  { "SKIPLOOM", 189, 27, R_EVO, 0x3C49, 55, 45, 50, 80, 2 }, // 188
  { "JUMPLUFF", 0, 0, R_EVO, 0x3C49, 75, 55, 70, 110, 2 }, // 189
  { "AIPOM", 0, 0, R_RARO, 0x8C4D, 55, 70, 55, 85, 0 }, // 190
  { "SUNKERN", 192, 30, R_COMUN, 0x3C49, 30, 30, 30, 30, 2 }, // 191
  { "SUNFLORA", 0, 0, R_EVO, 0x3C49, 75, 75, 55, 30, 2 }, // 192
  { "YANMA", 0, 0, R_COMUN, 0x7CC4, 65, 65, 45, 95, 2 }, // 193
  { "WOOPER", 195, 20, R_COMUN, 0x4C98, 55, 45, 45, 15, 1 }, // 194
  { "QUAGSIRE", 0, 0, R_EVO, 0x4C98, 95, 85, 85, 35, 1 }, // 195
  { "ESPEON", 0, 0, R_EVO, 0xD28F, 65, 65, 60, 110, 0 }, // 196
  { "UMBREON", 0, 0, R_EVO, 0x5A47, 95, 65, 110, 65, 2 }, // 197
  { "MURKROW", 0, 0, R_RARO, 0x5A47, 60, 85, 42, 91, 2 }, // 198
  { "SLOWKING", 0, 0, R_COMUN, 0x4C98, 95, 75, 80, 30, 1 }, // 199
  { "MISDREAVUS", 0, 0, R_RARO, 0x6AD3, 60, 60, 60, 85, 0 }, // 200
  { "UNOWN", 0, 0, R_COMUN, 0xD28F, 48, 72, 48, 48, 0 }, // 201
  { "WOBBUFFET", 0, 0, R_EVO, 0xD28F, 190, 33, 58, 33, 0 }, // 202
  { "GIRAFARIG", 0, 0, R_COMUN, 0x8C4D, 70, 80, 65, 85, 0 }, // 203
  { "PINECO", 205, 31, R_COMUN, 0x7CC4, 50, 65, 90, 15, 2 }, // 204
  { "FORRETRESS", 0, 0, R_EVO, 0x7CC4, 75, 90, 140, 40, 2 }, // 205
  { "DUNSPARCE", 0, 0, R_COMUN, 0x8C4D, 100, 70, 70, 45, 0 }, // 206
  { "GLIGAR", 0, 0, R_COMUN, 0xB447, 65, 75, 105, 85, 4 }, // 207
  { "STEELIX", 0, 0, R_EVO, 0x6BF1, 75, 85, 200, 30, 4 }, // 208
  { "SNUBBULL", 210, 23, R_COMUN, 0xC333, 60, 80, 50, 30, 0 }, // 209
  { "GRANBULL", 0, 0, R_EVO, 0xC333, 90, 120, 75, 45, 0 }, // 210
  { "QWILFISH", 0, 0, R_RARO, 0x4C98, 65, 95, 85, 85, 1 }, // 211
  { "SCIZOR", 0, 0, R_EVO, 0x7CC4, 70, 130, 100, 65, 2 }, // 212
  { "SHUCKLE", 0, 0, R_COMUN, 0x7CC4, 20, 10, 230, 5, 2 }, // 213
  { "HERACROSS", 0, 0, R_RARO, 0x7CC4, 80, 125, 75, 85, 2 }, // 214
  { "SNEASEL", 0, 0, R_COMUN, 0x5A47, 55, 95, 55, 115, 2 }, // 215
  { "TEDDIURSA", 217, 30, R_COMUN, 0x8C4D, 60, 80, 50, 40, 0 }, // 216
  { "URSARING", 0, 0, R_EVO, 0x8C4D, 90, 130, 75, 55, 0 }, // 217
  { "SLUGMA", 219, 38, R_COMUN, 0xEA87, 40, 40, 40, 20, 3 }, // 218
  { "MAGCARGO", 0, 0, R_EVO, 0xEA87, 60, 50, 120, 30, 3 }, // 219
  { "SWINUB", 221, 33, R_COMUN, 0x4DB8, 50, 50, 40, 50, 5 }, // 220
  { "PILOSWINE", 0, 0, R_EVO, 0x4DB8, 100, 100, 80, 50, 5 }, // 221
  { "CORSOLA", 0, 0, R_COMUN, 0x4C98, 65, 55, 95, 35, 1 }, // 222
  { "REMORAID", 224, 25, R_COMUN, 0x4C98, 35, 65, 35, 65, 1 }, // 223
  { "OCTILLERY", 0, 0, R_EVO, 0x4C98, 75, 105, 75, 45, 1 }, // 224
  { "DELIBIRD", 0, 0, R_RARO, 0x4DB8, 45, 55, 45, 75, 5 }, // 225
  { "MANTINE", 0, 0, R_COMUN, 0x4C98, 85, 40, 70, 70, 1 }, // 226
  { "SKARMORY", 0, 0, R_RARO, 0x6BF1, 65, 80, 140, 70, 4 }, // 227
  { "HOUNDOUR", 229, 24, R_COMUN, 0x5A47, 45, 60, 30, 65, 2 }, // 228
  { "HOUNDOOM", 0, 0, R_EVO, 0x5A47, 75, 90, 50, 95, 2 }, // 229
  { "KINGDRA", 0, 0, R_EVO, 0x4C98, 75, 95, 95, 85, 1 }, // 230
  { "PHANPY", 232, 25, R_COMUN, 0xB447, 90, 60, 60, 40, 4 }, // 231
  { "DONPHAN", 0, 0, R_EVO, 0xB447, 90, 120, 120, 50, 4 }, // 232
  { "PORYGON2", 0, 0, R_EVO, 0x8C4D, 85, 80, 90, 60, 0 }, // 233
  { "STANTLER", 0, 0, R_RARO, 0x8C4D, 73, 95, 62, 85, 0 }, // 234
  { "SMEARGLE", 0, 0, R_RARO, 0x8C4D, 55, 20, 35, 75, 0 }, // 235
  { "TYROGUE", 106, 20, R_COMUN, 0xA2A5, 35, 35, 35, 35, 0 }, // 236
  { "HITMONTOP", 0, 0, R_RARO, 0xA2A5, 50, 95, 95, 70, 0 }, // 237
  { "SMOOCHUM", 124, 30, R_RARO, 0x4DB8, 45, 30, 15, 65, 5 }, // 238
  { "ELEKID", 125, 30, R_RARO, 0xBCA1, 45, 63, 37, 95, 0 }, // 239
  { "MAGBY", 126, 30, R_RARO, 0xEA87, 45, 75, 37, 83, 3 }, // 240
  { "MILTANK", 0, 0, R_RARO, 0x8C4D, 95, 80, 105, 100, 0 }, // 241
  { "BLISSEY", 0, 0, R_EVO, 0x8C4D, 255, 10, 10, 55, 0 }, // 242
  { "RAIKOU", 0, 0, R_LEGENDARIO, 0xBCA1, 90, 85, 75, 115, 0 }, // 243
  { "ENTEI", 0, 0, R_LEGENDARIO, 0xEA87, 115, 115, 85, 100, 3 }, // 244
  { "SUICUNE", 0, 0, R_LEGENDARIO, 0x4C98, 100, 75, 115, 85, 1 }, // 245
  { "LARVITAR", 247, 30, R_RARO, 0x9407, 50, 64, 50, 41, 4 }, // 246
  { "PUPITAR", 248, 55, R_EVO, 0x9407, 70, 84, 70, 51, 4 }, // 247
  { "TYRANITAR", 0, 0, R_EVO, 0x9407, 100, 134, 110, 61, 4 }, // 248
  { "LUGIA", 0, 0, R_LEGENDARIO, 0xD28F, 106, 90, 130, 110, 0 }, // 249
  { "HO-OH", 0, 0, R_LEGENDARIO, 0xEA87, 106, 130, 90, 90, 3 }, // 250
  { "CELEBI", 0, 0, R_LEGENDARIO, 0xD28F, 100, 100, 100, 100, 0 }, // 251
  { "TREECKO", 253, 16, R_RARO, 0x3C49, 40, 45, 35, 70, 2 }, // 252
  { "GROVYLE", 254, 36, R_EVO, 0x3C49, 50, 65, 45, 95, 2 }, // 253
  { "SCEPTILE", 0, 0, R_EVO, 0x3C49, 70, 85, 65, 120, 2 }, // 254
  { "TORCHIC", 256, 16, R_RARO, 0xEA87, 45, 60, 40, 45, 3 }, // 255
  { "COMBUSKEN", 257, 36, R_EVO, 0xEA87, 60, 85, 60, 55, 3 }, // 256
  { "BLAZIKEN", 0, 0, R_EVO, 0xEA87, 80, 120, 70, 80, 3 }, // 257
  { "MUDKIP", 259, 16, R_RARO, 0x4C98, 50, 70, 50, 40, 1 }, // 258
  { "MARSHTOMP", 260, 36, R_EVO, 0x4C98, 70, 85, 70, 50, 1 }, // 259
  { "SWAMPERT", 0, 0, R_EVO, 0x4C98, 100, 110, 90, 60, 1 }, // 260
  { "POOCHYENA", 262, 18, R_COMUN, 0x5A47, 35, 55, 35, 35, 2 }, // 261
  { "MIGHTYENA", 0, 0, R_EVO, 0x5A47, 70, 90, 70, 70, 2 }, // 262
  { "ZIGZAGOON", 264, 20, R_COMUN, 0x8C4D, 38, 30, 41, 60, 0 }, // 263
  { "LINOONE", 0, 0, R_EVO, 0x8C4D, 78, 70, 61, 100, 0 }, // 264
  { "WURMPLE", 266, 7, R_COMUN, 0x7CC4, 45, 45, 35, 20, 2 }, // 265
  { "SILCOON", 267, 10, R_EVO, 0x7CC4, 50, 35, 55, 15, 2 }, // 266
  { "BEAUTIFLY", 0, 0, R_EVO, 0x7CC4, 60, 70, 50, 65, 2 }, // 267
  { "CASCOON", 269, 10, R_COMUN, 0x7CC4, 50, 35, 55, 15, 2 }, // 268
  { "DUSTOX", 0, 0, R_EVO, 0x7CC4, 60, 50, 70, 65, 2 }, // 269
  { "LOTAD", 271, 14, R_COMUN, 0x4C98, 40, 30, 30, 30, 1 }, // 270
  { "LOMBRE", 272, 30, R_EVO, 0x4C98, 60, 50, 50, 50, 1 }, // 271
  { "LUDICOLO", 0, 0, R_EVO, 0x4C98, 80, 70, 70, 70, 1 }, // 272
  { "SEEDOT", 274, 14, R_COMUN, 0x3C49, 40, 40, 50, 30, 2 }, // 273
  { "NUZLEAF", 275, 30, R_EVO, 0x3C49, 70, 70, 40, 60, 2 }, // 274
  { "SHIFTRY", 0, 0, R_EVO, 0x3C49, 90, 100, 60, 80, 2 }, // 275
  { "TAILLOW", 277, 22, R_COMUN, 0x8C4D, 40, 55, 30, 85, 0 }, // 276
  { "SWELLOW", 0, 0, R_EVO, 0x8C4D, 60, 85, 60, 125, 0 }, // 277
  { "WINGULL", 279, 25, R_COMUN, 0x4C98, 40, 30, 30, 85, 1 }, // 278
  { "PELIPPER", 0, 0, R_EVO, 0x4C98, 60, 50, 100, 65, 1 }, // 279
  { "RALTS", 281, 20, R_COMUN, 0xD28F, 28, 25, 25, 40, 0 }, // 280
  { "KIRLIA", 282, 30, R_EVO, 0xD28F, 38, 35, 35, 50, 0 }, // 281
  { "GARDEVOIR", 0, 0, R_EVO, 0xD28F, 68, 65, 65, 80, 0 }, // 282
  { "SURSKIT", 284, 22, R_COMUN, 0x7CC4, 40, 30, 32, 65, 2 }, // 283
  { "MASQUERAIN", 0, 0, R_EVO, 0x7CC4, 70, 60, 62, 80, 2 }, // 284
  { "SHROOMISH", 286, 23, R_COMUN, 0x3C49, 60, 40, 60, 35, 2 }, // 285
  { "BRELOOM", 0, 0, R_EVO, 0x3C49, 60, 130, 80, 70, 2 }, // 286
  { "SLAKOTH", 288, 18, R_COMUN, 0x8C4D, 60, 60, 60, 30, 0 }, // 287
  { "VIGOROTH", 289, 36, R_EVO, 0x8C4D, 80, 80, 80, 90, 0 }, // 288
  { "SLAKING", 0, 0, R_EVO, 0x8C4D, 150, 160, 100, 100, 0 }, // 289
  { "NINCADA", 291, 20, R_COMUN, 0x7CC4, 31, 45, 90, 40, 2 }, // 290
  { "NINJASK", 0, 0, R_EVO, 0x7CC4, 61, 90, 45, 160, 2 }, // 291
  { "SHEDINJA", 0, 0, R_RARO, 0x7CC4, 1, 90, 45, 40, 2 }, // 292
  { "WHISMUR", 294, 20, R_COMUN, 0x8C4D, 64, 51, 23, 28, 0 }, // 293
  { "LOUDRED", 295, 40, R_EVO, 0x8C4D, 84, 71, 43, 48, 0 }, // 294
  { "EXPLOUD", 0, 0, R_EVO, 0x8C4D, 104, 91, 63, 68, 0 }, // 295
  { "MAKUHITA", 297, 24, R_COMUN, 0xA2A5, 72, 60, 30, 25, 0 }, // 296
  { "HARIYAMA", 0, 0, R_EVO, 0xA2A5, 144, 120, 60, 50, 0 }, // 297
  { "AZURILL", 183, 25, R_COMUN, 0x8C4D, 50, 20, 40, 20, 0 }, // 298
  { "NOSEPASS", 0, 0, R_COMUN, 0x9407, 30, 45, 135, 30, 4 }, // 299
  { "SKITTY", 301, 30, R_COMUN, 0x8C4D, 50, 45, 45, 50, 0 }, // 300
  { "DELCATTY", 0, 0, R_EVO, 0x8C4D, 70, 65, 65, 90, 0 }, // 301
  { "SABLEYE", 0, 0, R_RARO, 0x5A47, 50, 75, 75, 50, 2 }, // 302
  { "MAWILE", 0, 0, R_RARO, 0x6BF1, 50, 85, 85, 50, 4 }, // 303
  { "ARON", 305, 32, R_COMUN, 0x6BF1, 50, 70, 100, 30, 4 }, // 304
  { "LAIRON", 306, 42, R_EVO, 0x6BF1, 60, 90, 140, 40, 4 }, // 305
  { "AGGRON", 0, 0, R_EVO, 0x6BF1, 70, 110, 180, 50, 4 }, // 306
  { "MEDITITE", 308, 37, R_COMUN, 0xA2A5, 30, 40, 55, 60, 0 }, // 307
  { "MEDICHAM", 0, 0, R_EVO, 0xA2A5, 60, 60, 75, 80, 0 }, // 308
  { "ELECTRIKE", 310, 26, R_COMUN, 0xBCA1, 40, 45, 40, 65, 0 }, // 309
  { "MANECTRIC", 0, 0, R_EVO, 0xBCA1, 70, 75, 60, 105, 0 }, // 310
  { "PLUSLE", 0, 0, R_COMUN, 0xBCA1, 60, 50, 40, 95, 0 }, // 311
  { "MINUN", 0, 0, R_COMUN, 0xBCA1, 60, 40, 50, 95, 0 }, // 312
  { "VOLBEAT", 0, 0, R_COMUN, 0x7CC4, 65, 73, 75, 85, 2 }, // 313
  { "ILLUMISE", 0, 0, R_COMUN, 0x7CC4, 65, 47, 75, 85, 2 }, // 314
  { "ROSELIA", 0, 0, R_COMUN, 0x3C49, 50, 60, 45, 65, 2 }, // 315
  { "GULPIN", 317, 26, R_COMUN, 0x8A73, 70, 43, 53, 40, 0 }, // 316
  { "SWALOT", 0, 0, R_EVO, 0x8A73, 100, 73, 83, 55, 0 }, // 317
  { "CARVANHA", 319, 30, R_COMUN, 0x4C98, 45, 90, 20, 65, 1 }, // 318
  { "SHARPEDO", 0, 0, R_EVO, 0x4C98, 70, 120, 40, 95, 1 }, // 319
  { "WAILMER", 321, 40, R_COMUN, 0x4C98, 130, 70, 35, 60, 1 }, // 320
  { "WAILORD", 0, 0, R_EVO, 0x4C98, 170, 90, 45, 60, 1 }, // 321
  { "NUMEL", 323, 33, R_COMUN, 0xEA87, 60, 60, 40, 35, 3 }, // 322
  { "CAMERUPT", 0, 0, R_EVO, 0xEA87, 70, 100, 70, 40, 3 }, // 323
  { "TORKOAL", 0, 0, R_COMUN, 0xEA87, 70, 85, 140, 20, 3 }, // 324
  { "SPOINK", 326, 32, R_COMUN, 0xD28F, 60, 25, 35, 60, 0 }, // 325
  { "GRUMPIG", 0, 0, R_EVO, 0xD28F, 80, 45, 65, 80, 0 }, // 326
  { "SPINDA", 0, 0, R_COMUN, 0x8C4D, 60, 60, 60, 60, 0 }, // 327
  { "TRAPINCH", 329, 35, R_COMUN, 0xB447, 45, 100, 45, 10, 4 }, // 328
  { "VIBRAVA", 330, 45, R_EVO, 0xB447, 50, 70, 50, 70, 4 }, // 329
  { "FLYGON", 0, 0, R_EVO, 0xB447, 80, 100, 80, 100, 4 }, // 330
  { "CACNEA", 332, 32, R_COMUN, 0x3C49, 50, 85, 40, 35, 2 }, // 331
  { "CACTURNE", 0, 0, R_EVO, 0x3C49, 70, 115, 60, 55, 2 }, // 332
  { "SWABLU", 334, 35, R_COMUN, 0x8C4D, 45, 40, 60, 50, 0 }, // 333
  { "ALTARIA", 0, 0, R_EVO, 0x5A98, 75, 70, 90, 80, 1 }, // 334
  { "ZANGOOSE", 0, 0, R_COMUN, 0x8C4D, 73, 115, 60, 90, 0 }, // 335
  { "SEVIPER", 0, 0, R_COMUN, 0x8A73, 73, 100, 60, 65, 0 }, // 336
  { "LUNATONE", 0, 0, R_RARO, 0x9407, 90, 55, 65, 70, 4 }, // 337
  { "SOLROCK", 0, 0, R_RARO, 0x9407, 90, 95, 85, 70, 4 }, // 338
  { "BARBOACH", 340, 30, R_COMUN, 0x4C98, 50, 48, 43, 60, 1 }, // 339
  { "WHISCASH", 0, 0, R_EVO, 0x4C98, 110, 78, 73, 60, 1 }, // 340
  { "CORPHISH", 342, 30, R_COMUN, 0x4C98, 43, 80, 65, 35, 1 }, // 341
  { "CRAWDAUNT", 0, 0, R_EVO, 0x4C98, 63, 120, 85, 55, 1 }, // 342
  { "BALTOY", 344, 36, R_COMUN, 0xB447, 40, 40, 55, 55, 4 }, // 343
  { "CLAYDOL", 0, 0, R_EVO, 0xB447, 60, 70, 105, 75, 4 }, // 344
  { "LILEEP", 346, 40, R_RARO, 0x9407, 66, 41, 77, 23, 4 }, // 345
  { "CRADILY", 0, 0, R_EVO, 0x9407, 86, 81, 97, 43, 4 }, // 346
  { "ANORITH", 348, 40, R_RARO, 0x9407, 45, 95, 50, 75, 4 }, // 347
  { "ARMALDO", 0, 0, R_EVO, 0x9407, 75, 125, 100, 45, 4 }, // 348
  { "FEEBAS", 350, 40, R_COMUN, 0x4C98, 20, 15, 20, 80, 1 }, // 349
  { "MILOTIC", 0, 0, R_EVO, 0x4C98, 95, 60, 79, 81, 1 }, // 350
  { "CASTFORM", 0, 0, R_RARO, 0x8C4D, 70, 70, 70, 70, 0 }, // 351
  { "KECLEON", 0, 0, R_COMUN, 0x8C4D, 60, 90, 70, 40, 0 }, // 352
  { "SHUPPET", 354, 37, R_COMUN, 0x6AD3, 44, 75, 35, 45, 0 }, // 353
  { "BANETTE", 0, 0, R_EVO, 0x6AD3, 64, 115, 65, 65, 0 }, // 354
  { "DUSKULL", 356, 37, R_COMUN, 0x6AD3, 20, 40, 90, 25, 0 }, // 355
  { "DUSCLOPS", 0, 0, R_EVO, 0x6AD3, 40, 70, 130, 25, 0 }, // 356
  { "TROPIUS", 0, 0, R_COMUN, 0x3C49, 99, 68, 83, 51, 2 }, // 357
  { "CHIMECHO", 0, 0, R_COMUN, 0xD28F, 75, 50, 80, 65, 0 }, // 358
  { "ABSOL", 0, 0, R_RARO, 0x5A47, 65, 130, 60, 75, 2 }, // 359
  { "WYNAUT", 202, 15, R_COMUN, 0xD28F, 95, 23, 48, 23, 0 }, // 360
  { "SNORUNT", 362, 42, R_COMUN, 0x4DB8, 50, 50, 50, 50, 5 }, // 361
  { "GLALIE", 0, 0, R_EVO, 0x4DB8, 80, 80, 80, 80, 5 }, // 362
  { "SPHEAL", 364, 32, R_COMUN, 0x4DB8, 70, 40, 50, 25, 5 }, // 363
  { "SEALEO", 365, 44, R_EVO, 0x4DB8, 90, 60, 70, 45, 5 }, // 364
  { "WALREIN", 0, 0, R_EVO, 0x4DB8, 110, 80, 90, 65, 5 }, // 365
  { "CLAMPERL", 367, 40, R_COMUN, 0x4C98, 35, 64, 85, 32, 1 }, // 366
  { "HUNTAIL", 0, 0, R_EVO, 0x4C98, 55, 104, 105, 52, 1 }, // 367
  { "GOREBYSS", 0, 0, R_COMUN, 0x4C98, 55, 84, 105, 52, 1 }, // 368
  { "RELICANTH", 0, 0, R_RARO, 0x4C98, 100, 90, 130, 55, 1 }, // 369
  { "LUVDISC", 0, 0, R_COMUN, 0x4C98, 43, 30, 55, 97, 1 }, // 370
  { "BAGON", 372, 30, R_RARO, 0x5A98, 45, 75, 60, 50, 1 }, // 371
  { "SHELGON", 373, 50, R_EVO, 0x5A98, 65, 95, 100, 50, 1 }, // 372
  { "SALAMENCE", 0, 0, R_EVO, 0x5A98, 95, 135, 80, 100, 1 }, // 373
  { "BELDUM", 375, 20, R_RARO, 0x6BF1, 40, 55, 80, 30, 4 }, // 374
  { "METANG", 376, 45, R_EVO, 0x6BF1, 60, 75, 100, 50, 4 }, // 375
  { "METAGROSS", 0, 0, R_EVO, 0x6BF1, 80, 135, 130, 70, 4 }, // 376
  { "REGIROCK", 0, 0, R_LEGENDARIO, 0x9407, 80, 100, 200, 50, 4 }, // 377
  { "REGICE", 0, 0, R_LEGENDARIO, 0x4DB8, 80, 50, 100, 50, 5 }, // 378
  { "REGISTEEL", 0, 0, R_LEGENDARIO, 0x6BF1, 80, 75, 150, 50, 4 }, // 379
  { "LATIAS", 0, 0, R_LEGENDARIO, 0x5A98, 80, 80, 90, 110, 1 }, // 380
  { "LATIOS", 0, 0, R_LEGENDARIO, 0x5A98, 80, 90, 80, 110, 1 }, // 381
  { "KYOGRE", 0, 0, R_LEGENDARIO, 0x4C98, 100, 100, 90, 90, 1 }, // 382
  { "GROUDON", 0, 0, R_LEGENDARIO, 0xB447, 100, 150, 140, 90, 4 }, // 383
  { "RAYQUAZA", 0, 0, R_LEGENDARIO, 0x5A98, 105, 150, 90, 95, 1 }, // 384
  { "JIRACHI", 0, 0, R_LEGENDARIO, 0x6BF1, 100, 100, 100, 100, 4 }, // 385
  { "DEOXYS", 0, 0, R_LEGENDARIO, 0xD28F, 50, 150, 50, 150, 0 }, // 386
};

static const char *const DEX_NAME_FR[152] = {
  nullptr, "BULBIZARRE", "HERBIZARRE", "FLORIZARRE",
  "SALAMECHE", "REPTINCEL", "DRACAUFEU", "CARAPUCE",
  "CARABAFFE", "TORTANK", "CHENIPAN", "CHRYSACIER",
  "PAPILUSION", "ASPICOT", "COCONFORT", "DARDARGNAN",
  "ROUCOOL", "ROUCOUPS", "ROUCARNAGE", nullptr,
  "RATTATAC", "PIAFABEC", "RAPASDEPIC", "ABO",
  nullptr, nullptr, nullptr, "SABELETTE",
  "SABLAIREAU", nullptr, nullptr, nullptr,
  nullptr, nullptr, nullptr, "MELOFEE",
  "MELODELFE", "GOUPIX", "FEUNARD", "RONDOUDOU",
  "GRODOUDOU", "NOSFERAPTI", "NOSFERALTO", "MYSTHERBE",
  "ORTIDE", "RAFFLESIA", nullptr, nullptr,
  "MIMITOSS", "AEROMITE", "TAUPIQUEUR", "TRIOPIKEUR",
  "MIAOUSS", nullptr, "PSYKOKWAK", "AKWAKWAK",
  "FEROSINGE", "COLOSSINGE", "CANINOS", "ARCANIN",
  "PTITARD", "TETARTE", "TARTARD", nullptr,
  nullptr, nullptr, "MACHOC", "MACHOPEUR",
  "MACKOGNEUR", "CHETIFLOR", "BOUSTIFLOR", "EMPIFLOR",
  nullptr, nullptr, "RACAILLOU", "GRAVALANCH",
  "GROLEM", nullptr, "GALOPA", "RAMOLOSS",
  "FLAGADOSS", "MAGNETI", nullptr, "CANARTICHO",
  nullptr, nullptr, "OTARIA", "LAMANTINE",
  "TADMORV", "GROTADMORV", "KOKIYAS", "CRUSTABRI",
  "FANTOMINUS", "SPECTRUM", "ECTOPLASMA", nullptr,
  "SOPORIFIK", "HYPNOMADE", nullptr, "KRABBOSS",
  "VOLTORBE", nullptr, "NOEUNOEUF", "NOADKOKO",
  "OSSELAIT", "OSSATUEUR", "KICKLEE", "TYGNON",
  "EXCELANGUE", "SMOGO", "SMOGOGO", "RHINOCORNE",
  "RHINOFEROS", "LEVEINARD", "SAQUEDENEU", "KANGOUREX",
  "HYPOTREMPE", "HYPOCEAN", "POISSIRENE", "POISSOROY",
  "STARI", "STAROSS", "M. MIME", "INSECATEUR",
  "LIPPOUTOU", "ELEKTEK", nullptr, "SCARABRUTE",
  nullptr, "MAGICARPE", "LEVIATOR", "LOKHLASS",
  "METAMORPH", "EVOLI", "AQUALI", "VOLTALI",
  "PYROLI", nullptr, "AMONITA", "AMONISTAR",
  nullptr, nullptr, "PTERA", "RONFLEX",
  "ARTIKODIN", "ELECTHOR", "SULFURA", "MINIDRACO",
  "DRACO", "DRACOLOSSE", nullptr, nullptr,
};

static const char *const DEX_NAME_DE[152] = {
  nullptr, "BISASAM", "BISAKNOSP", "BISAFLOR",
  "GLUMANDA", "GLUTEXO", "GLURAK", "SCHIGGY",
  "SCHILLOK", "TURTOK", "RAUPY", "SAFCON",
  "SMETTBO", "HORNLIU", "KOKUNA", "BIBOR",
  "TAUBSI", "TAUBOGA", "TAUBOSS", "RATTFRATZ",
  "RATTIKARL", "HABITAK", "IBITAK", "RETTAN",
  nullptr, nullptr, nullptr, "SANDAN",
  "SANDAMER", nullptr, nullptr, nullptr,
  nullptr, nullptr, nullptr, "PIEPI",
  "PIXI", nullptr, "VULNONA", "PUMMELUFF",
  "KNUDDELUFF", nullptr, nullptr, "MYRAPLA",
  "DUFLOR", "GIFLOR", nullptr, "PARASEK",
  "BLUZUK", "OMOT", "DIGDA", "DIGDRI",
  "MAUZI", "SNOBILIKAT", "ENTON", "ENTORON",
  "MENKI", "RASAFF", "FUKANO", "ARKANI",
  "QUAPSEL", "QUAPUTZI", "QUAPPO", nullptr,
  nullptr, "SIMSALA", "MACHOLLO", "MASCHOCK",
  "MACHOMEI", "KNOFENSA", "ULTRIGARIA", "SARZENIA",
  "TENTACHA", "TENTOXA", "KLEINSTEIN", "GEOROK",
  "GEOWAZ", "PONITA", "GALLOPA", "FLEGMON",
  "LAHMUS", "MAGNETILO", nullptr, "PORENTA",
  "DODU", "DODRI", "JUROB", "JUGONG",
  "SLEIMA", "SLEIMOK", "MUSCHAS", "AUSTOS",
  "NEBULAK", "ALPOLLO", nullptr, nullptr,
  "TRAUMATO", nullptr, nullptr, nullptr,
  "VOLTOBAL", "LEKTROBAL", "OWEI", "KOKOWEI",
  "TRAGOSSO", "KNOGGA", "KICKLEE", "NOCKCHAN",
  "SCHLURP", "SMOGON", "SMOGMOG", "RIHORN",
  "RIZEROS", "CHANEIRA", nullptr, "KANGAMA",
  "SEEPER", "SEEMON", "GOLDINI", "GOLKING",
  "STERNDU", nullptr, "PANTIMOS", "SICHLOR",
  "ROSSANA", "ELEKTEK", nullptr, nullptr,
  nullptr, "KARPADOR", "GARADOS", nullptr,
  nullptr, "EVOLI", "AQUANA", "BLITZA",
  "FLAMARA", nullptr, "AMONITAS", "AMOROSO",
  nullptr, nullptr, nullptr, "RELAXO",
  "ARKTOS", nullptr, "LAVADOS", nullptr,
  "DRAGONIR", "DRAGORAN", "MEWTU", nullptr,
};

static const char *const DEX_NAME_JA[152] = {
  nullptr, "フシギダネ", "フシギソウ", "フシギバナ",
  "ヒトカゲ", "リザード", "リザードン", "ゼニガメ",
  "カメール", "カメックス", "キャタピー", "トランセル",
  "バタフリー", "ビードル", "コクーン", "スピアー",
  "ポッポ", "ピジョン", "ピジョット", "コラッタ",
  "ラッタ", "オニスズメ", "オニドリル", "アーボ",
  "アーボック", "ピカチュウ", "ライチュウ", "サンド",
  "サンドパン", "ニドランF", "ニドリーナ", "ニドクイン",
  "ニドランM", "ニドリーノ", "ニドキング", "ピッピ",
  "ピクシー", "ロコン", "キュウコン", "プリン",
  "プクリン", "ズバット", "ゴルバット", "ナゾノクサ",
  "クサイハナ", "ラフレシア", "パラス", "パラセクト",
  "コンパン", "モルフォン", "ディグダ", "ダグトリオ",
  "ニャース", "ペルシアン", "コダック", "ゴルダック",
  "マンキー", "オコリザル", "ガーディ", "ウインディ",
  "ニョロモ", "ニョロゾ", "ニョロボン", "ケーシィ",
  "ユンゲラー", "フーディン", "ワンリキー", "ゴーリキー",
  "カイリキー", "マダツボミ", "ウツドン", "ウツボット",
  "メノクラゲ", "ドククラゲ", "イシツブテ", "ゴローン",
  "ゴローニャ", "ポニータ", "ギャロップ", "ヤドン",
  "ヤドラン", "コイル", "レアコイル", "カモネギ",
  "ドードー", "ドードリオ", "パウワウ", "ジュゴン",
  "ベトベター", "ベトベトン", "シェルダー", "パルシェン",
  "ゴース", "ゴースト", "ゲンガー", "イワーク",
  "スリープ", "スリーパー", "クラブ", "キングラー",
  "ビリリダマ", "マルマイン", "タマタマ", "ナッシー",
  "カラカラ", "ガラガラ", "サワムラー", "エビワラー",
  "ベロリンガ", "ドガース", "マタドガス", "サイホーン",
  "サイドン", "ラッキー", "モンジャラ", "ガルーラ",
  "タッツー", "シードラ", "トサキント", "アズマオウ",
  "ヒトデマン", "スターミー", "バリヤード", "ストライク",
  "ルージュラ", "エレブー", "ブーバー", "カイロス",
  "ケンタロス", "コイキング", "ギャラドス", "ラプラス",
  "メタモン", "イーブイ", "シャワーズ", "サンダース",
  "ブースター", "ポリゴン", "オムナイト", "オムスター",
  "カブト", "カブトプス", "プテラ", "カビゴン",
  "フリーザー", "サンダー", "ファイヤー", "ミニリュウ",
  "ハクリュー", "カイリュー", "ミュウツー", "ミュウ",
};

static const char *const DEX_NAME_KO[152] = {
  nullptr, "이상해씨", "이상해풀", "이상해꽃",
  "파이리", "리자드", "리자몽", "꼬부기",
  "어니부기", "거북왕", "캐터피", "단데기",
  "버터플", "뿔충이", "딱충이", "독침붕",
  "구구", "피죤", "피죤투", "꼬렛",
  "레트라", "깨비참", "깨비드릴조", "아보",
  "아보크", "피카츄", "라이츄", "모래두지",
  "고지", "니드런 암", "니드리나", "니드퀸",
  "니드런 수", "니드리노", "니드킹", "삐삐",
  "픽시", "식스테일", "나인테일", "푸린",
  "푸크린", "주뱃", "골뱃", "뚜벅쵸",
  "냄새꼬", "라플레시아", "파라스", "파라섹트",
  "콘팡", "도나리", "디그다", "닥트리오",
  "나옹", "페르시온", "고라파덕", "골덕",
  "망키", "성원숭", "가디", "윈디",
  "발챙이", "슈륙챙이", "강챙이", "캐이시",
  "윤겔라", "후딘", "알통몬", "근육몬",
  "괴력몬", "모다피", "우츠동", "우츠보트",
  "왕눈해", "독파리", "꼬마돌", "데구리",
  "딱구리", "포니타", "날쌩마", "야돈",
  "야도란", "코일", "레어코일", "파오리",
  "두두", "두트리오", "쥬쥬", "쥬레곤",
  "질퍽이", "질뻐기", "셀러", "파르셀",
  "고오스", "고우스트", "팬텀", "롱스톤",
  "슬리프", "슬리퍼", "크랩", "킹크랩",
  "찌리리공", "붐볼", "아라리", "나시",
  "탕구리", "텅구리", "시라소몬", "홍수몬",
  "내루미", "또가스", "또도가스", "뿔카노",
  "코뿌리", "럭키", "덩쿠리", "캥카",
  "쏘드라", "시드라", "콘치", "왕콘치",
  "별가사리", "아쿠스타", "마임맨", "스라크",
  "루주라", "에레브", "마그마", "쁘사이저",
  "켄타로스", "잉어킹", "갸라도스", "라프라스",
  "메타몽", "이브이", "샤미드", "쥬피썬더",
  "부스터", "폴리곤", "암나이트", "암스타",
  "투구", "투구푸스", "프테라", "잠만보",
  "프리져", "썬더", "파이어", "미뇽",
  "신뇽", "망나뇽", "뮤츠", "뮤",
};

// Nombre de la especie en el idioma activo
static inline const char *dexName(int16_t dex) {
  if (dex < 1 || dex > DEX_COUNT) return DEX_TBL[0].name;
  const char *n = nullptr;
  if (dex <= 151) {
    n = (gLang == LANG_FR) ? DEX_NAME_FR[dex]
      : (gLang == LANG_DE) ? DEX_NAME_DE[dex]
      : (gLang == LANG_JA) ? DEX_NAME_JA[dex]
      : (gLang == LANG_KO) ? DEX_NAME_KO[dex] : nullptr;
  }
  return n ? n : DEX_TBL[dex].name;
}

static const int16_t CLASSIC_DEX[] = { 1, 4, 7, 25, 133 };
#define NUM_CLASSIC_DEX 5
