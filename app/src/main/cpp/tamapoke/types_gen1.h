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
  T_DARK,
  T_STEEL,
  T_FAIRY,
  T_NONE = 18,
  T_COUNT = 18
};

struct TypePair {
  uint8_t t1;
  uint8_t t2;
};

static const char *const TYPE_NAMES[T_COUNT] = {
  "NORM", "FIRE", "WATR", "GRAS", "ELEC", "ICE", "FGHT", "POIS", "GRND", "FLY", "PSYC", "BUG", "ROCK", "GHST", "DRGN", "DARK", "STEL", "FAIR"
};

static const char *const TYPE_MOVES[T_COUNT] = {
  "SLAM", "FLAME", "WAVE", "VINE", "SPARK", "FROST", "STRIKE", "VENOM", "QUAKE", "GUST", "PSI", "STING", "SLIDE", "SHADOW", "CLAW", "BITE", "IRON", "GLEAM"
};

static const uint16_t TYPE_COLORS[T_COUNT] = {
  0x9CD3, 0xEA87, 0x4C98, 0x3C49, 0xE6A4, 0x6EBD, 0xC246, 0x9A73, 0xC4EA, 0x859E, 0xE311, 0x8D24, 0xA488, 0x6A91, 0x627D, 0x5A48, 0x6BF1, 0xE333
};

// Effectiveness in halves: 0=0x, 1=0.5x, 2=1x, 4=2x
static const uint8_t TYPE_CHART[T_COUNT][T_COUNT] = {
  { 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 0, 2, 2, 1, 2 }, // normal
  { 2, 1, 1, 4, 2, 4, 2, 2, 2, 2, 2, 4, 1, 2, 1, 2, 4, 2 }, // fire
  { 2, 4, 1, 1, 2, 2, 2, 2, 4, 2, 2, 2, 4, 2, 1, 2, 2, 2 }, // water
  { 2, 1, 4, 1, 2, 2, 2, 1, 4, 1, 2, 1, 4, 2, 1, 2, 1, 2 }, // grass
  { 2, 2, 4, 1, 1, 2, 2, 2, 0, 4, 2, 2, 2, 2, 1, 2, 2, 2 }, // electric
  { 2, 1, 1, 4, 2, 1, 2, 2, 4, 4, 2, 2, 2, 2, 4, 2, 1, 2 }, // ice
  { 4, 2, 2, 2, 2, 4, 2, 1, 2, 1, 1, 1, 4, 0, 2, 4, 4, 1 }, // fighting
  { 2, 2, 2, 4, 2, 2, 2, 1, 1, 2, 2, 2, 1, 1, 2, 2, 0, 4 }, // poison
  { 2, 4, 2, 1, 4, 2, 2, 4, 2, 0, 2, 1, 4, 2, 2, 2, 4, 2 }, // ground
  { 2, 2, 2, 4, 1, 2, 4, 2, 2, 2, 2, 4, 1, 2, 2, 2, 1, 2 }, // flying
  { 2, 2, 2, 2, 2, 2, 4, 4, 2, 2, 1, 2, 2, 2, 2, 0, 1, 2 }, // psychic
  { 2, 1, 2, 4, 2, 2, 1, 1, 2, 1, 4, 2, 2, 1, 2, 4, 1, 1 }, // bug
  { 2, 4, 2, 2, 2, 4, 1, 2, 1, 4, 2, 4, 2, 2, 2, 2, 1, 2 }, // rock
  { 0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 4, 2, 1, 2, 2 }, // ghost
  { 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 1, 0 }, // dragon
  { 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 4, 2, 2, 4, 2, 1, 2, 1 }, // dark
  { 2, 1, 1, 2, 1, 4, 2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 1, 4 }, // steel
  { 2, 1, 2, 2, 2, 2, 4, 1, 2, 2, 2, 2, 2, 2, 4, 4, 1, 2 }, // fairy
};

static inline uint8_t typeEffectivenessX4(uint8_t atkType, uint8_t defT1, uint8_t defT2) {
  if (atkType >= T_COUNT || defT1 >= T_COUNT) return 4;
  uint8_t m1 = TYPE_CHART[atkType][defT1];
  uint8_t m2 = (defT2 < T_COUNT && defT2 != defT1) ? TYPE_CHART[atkType][defT2] : 2;
  return static_cast<uint8_t>(m1 * m2);
}

static inline uint8_t bestSpecialType(uint8_t atkT1, uint8_t atkT2, uint8_t defT1, uint8_t defT2) {
  if (atkT2 < T_COUNT && atkT2 != atkT1) {
    uint8_t e1 = typeEffectivenessX4(atkT1, defT1, defT2);
    uint8_t e2 = typeEffectivenessX4(atkT2, defT1, defT2);
    if (e2 > e1) return atkT2;
  }
  return atkT1;
}

static const TypePair DEX_TYPES[387] = {
  {T_NORMAL, T_NONE},
  {T_GRASS, T_POISON}, // 1
  {T_GRASS, T_POISON}, // 2
  {T_GRASS, T_POISON}, // 3
  {T_FIRE, T_NONE}, // 4
  {T_FIRE, T_NONE}, // 5
  {T_FIRE, T_FLYING}, // 6
  {T_WATER, T_NONE}, // 7
  {T_WATER, T_NONE}, // 8
  {T_WATER, T_NONE}, // 9
  {T_BUG, T_NONE}, // 10
  {T_BUG, T_NONE}, // 11
  {T_BUG, T_FLYING}, // 12
  {T_BUG, T_POISON}, // 13
  {T_BUG, T_POISON}, // 14
  {T_BUG, T_POISON}, // 15
  {T_NORMAL, T_FLYING}, // 16
  {T_NORMAL, T_FLYING}, // 17
  {T_NORMAL, T_FLYING}, // 18
  {T_NORMAL, T_NONE}, // 19
  {T_NORMAL, T_NONE}, // 20
  {T_NORMAL, T_FLYING}, // 21
  {T_NORMAL, T_FLYING}, // 22
  {T_POISON, T_NONE}, // 23
  {T_POISON, T_NONE}, // 24
  {T_ELECTRIC, T_NONE}, // 25
  {T_ELECTRIC, T_NONE}, // 26
  {T_GROUND, T_NONE}, // 27
  {T_GROUND, T_NONE}, // 28
  {T_POISON, T_NONE}, // 29
  {T_POISON, T_NONE}, // 30
  {T_POISON, T_GROUND}, // 31
  {T_POISON, T_NONE}, // 32
  {T_POISON, T_NONE}, // 33
  {T_POISON, T_GROUND}, // 34
  {T_FAIRY, T_NONE}, // 35
  {T_FAIRY, T_NONE}, // 36
  {T_FIRE, T_NONE}, // 37
  {T_FIRE, T_NONE}, // 38
  {T_NORMAL, T_FAIRY}, // 39
  {T_NORMAL, T_FAIRY}, // 40
  {T_POISON, T_FLYING}, // 41
  {T_POISON, T_FLYING}, // 42
  {T_GRASS, T_POISON}, // 43
  {T_GRASS, T_POISON}, // 44
  {T_GRASS, T_POISON}, // 45
  {T_BUG, T_GRASS}, // 46
  {T_BUG, T_GRASS}, // 47
  {T_BUG, T_POISON}, // 48
  {T_BUG, T_POISON}, // 49
  {T_GROUND, T_NONE}, // 50
  {T_GROUND, T_NONE}, // 51
  {T_NORMAL, T_NONE}, // 52
  {T_NORMAL, T_NONE}, // 53
  {T_WATER, T_NONE}, // 54
  {T_WATER, T_NONE}, // 55
  {T_FIGHTING, T_NONE}, // 56
  {T_FIGHTING, T_NONE}, // 57
  {T_FIRE, T_NONE}, // 58
  {T_FIRE, T_NONE}, // 59
  {T_WATER, T_NONE}, // 60
  {T_WATER, T_NONE}, // 61
  {T_WATER, T_FIGHTING}, // 62
  {T_PSYCHIC, T_NONE}, // 63
  {T_PSYCHIC, T_NONE}, // 64
  {T_PSYCHIC, T_NONE}, // 65
  {T_FIGHTING, T_NONE}, // 66
  {T_FIGHTING, T_NONE}, // 67
  {T_FIGHTING, T_NONE}, // 68
  {T_GRASS, T_POISON}, // 69
  {T_GRASS, T_POISON}, // 70
  {T_GRASS, T_POISON}, // 71
  {T_WATER, T_POISON}, // 72
  {T_WATER, T_POISON}, // 73
  {T_ROCK, T_GROUND}, // 74
  {T_ROCK, T_GROUND}, // 75
  {T_ROCK, T_GROUND}, // 76
  {T_FIRE, T_NONE}, // 77
  {T_FIRE, T_NONE}, // 78
  {T_WATER, T_PSYCHIC}, // 79
  {T_WATER, T_PSYCHIC}, // 80
  {T_ELECTRIC, T_STEEL}, // 81
  {T_ELECTRIC, T_STEEL}, // 82
  {T_NORMAL, T_FLYING}, // 83
  {T_NORMAL, T_FLYING}, // 84
  {T_NORMAL, T_FLYING}, // 85
  {T_WATER, T_NONE}, // 86
  {T_WATER, T_ICE}, // 87
  {T_POISON, T_NONE}, // 88
  {T_POISON, T_NONE}, // 89
  {T_WATER, T_NONE}, // 90
  {T_WATER, T_ICE}, // 91
  {T_GHOST, T_POISON}, // 92
  {T_GHOST, T_POISON}, // 93
  {T_GHOST, T_POISON}, // 94
  {T_ROCK, T_GROUND}, // 95
  {T_PSYCHIC, T_NONE}, // 96
  {T_PSYCHIC, T_NONE}, // 97
  {T_WATER, T_NONE}, // 98
  {T_WATER, T_NONE}, // 99
  {T_ELECTRIC, T_NONE}, // 100
  {T_ELECTRIC, T_NONE}, // 101
  {T_GRASS, T_PSYCHIC}, // 102
  {T_GRASS, T_PSYCHIC}, // 103
  {T_GROUND, T_NONE}, // 104
  {T_GROUND, T_NONE}, // 105
  {T_FIGHTING, T_NONE}, // 106
  {T_FIGHTING, T_NONE}, // 107
  {T_NORMAL, T_NONE}, // 108
  {T_POISON, T_NONE}, // 109
  {T_POISON, T_NONE}, // 110
  {T_GROUND, T_ROCK}, // 111
  {T_GROUND, T_ROCK}, // 112
  {T_NORMAL, T_NONE}, // 113
  {T_GRASS, T_NONE}, // 114
  {T_NORMAL, T_NONE}, // 115
  {T_WATER, T_NONE}, // 116
  {T_WATER, T_NONE}, // 117
  {T_WATER, T_NONE}, // 118
  {T_WATER, T_NONE}, // 119
  {T_WATER, T_NONE}, // 120
  {T_WATER, T_PSYCHIC}, // 121
  {T_PSYCHIC, T_FAIRY}, // 122
  {T_BUG, T_FLYING}, // 123
  {T_ICE, T_PSYCHIC}, // 124
  {T_ELECTRIC, T_NONE}, // 125
  {T_FIRE, T_NONE}, // 126
  {T_BUG, T_NONE}, // 127
  {T_NORMAL, T_NONE}, // 128
  {T_WATER, T_NONE}, // 129
  {T_WATER, T_FLYING}, // 130
  {T_WATER, T_ICE}, // 131
  {T_NORMAL, T_NONE}, // 132
  {T_NORMAL, T_NONE}, // 133
  {T_WATER, T_NONE}, // 134
  {T_ELECTRIC, T_NONE}, // 135
  {T_FIRE, T_NONE}, // 136
  {T_NORMAL, T_NONE}, // 137
  {T_ROCK, T_WATER}, // 138
  {T_ROCK, T_WATER}, // 139
  {T_ROCK, T_WATER}, // 140
  {T_ROCK, T_WATER}, // 141
  {T_ROCK, T_FLYING}, // 142
  {T_NORMAL, T_NONE}, // 143
  {T_ICE, T_FLYING}, // 144
  {T_ELECTRIC, T_FLYING}, // 145
  {T_FIRE, T_FLYING}, // 146
  {T_DRAGON, T_NONE}, // 147
  {T_DRAGON, T_NONE}, // 148
  {T_DRAGON, T_FLYING}, // 149
  {T_PSYCHIC, T_NONE}, // 150
  {T_PSYCHIC, T_NONE}, // 151
  {T_GRASS, T_NONE}, // 152
  {T_GRASS, T_NONE}, // 153
  {T_GRASS, T_NONE}, // 154
  {T_FIRE, T_NONE}, // 155
  {T_FIRE, T_NONE}, // 156
  {T_FIRE, T_NONE}, // 157
  {T_WATER, T_NONE}, // 158
  {T_WATER, T_NONE}, // 159
  {T_WATER, T_NONE}, // 160
  {T_NORMAL, T_NONE}, // 161
  {T_NORMAL, T_NONE}, // 162
  {T_NORMAL, T_FLYING}, // 163
  {T_NORMAL, T_FLYING}, // 164
  {T_BUG, T_FLYING}, // 165
  {T_BUG, T_FLYING}, // 166
  {T_BUG, T_POISON}, // 167
  {T_BUG, T_POISON}, // 168
  {T_POISON, T_FLYING}, // 169
  {T_WATER, T_ELECTRIC}, // 170
  {T_WATER, T_ELECTRIC}, // 171
  {T_ELECTRIC, T_NONE}, // 172
  {T_FAIRY, T_NONE}, // 173
  {T_NORMAL, T_FAIRY}, // 174
  {T_FAIRY, T_NONE}, // 175
  {T_FAIRY, T_FLYING}, // 176
  {T_PSYCHIC, T_FLYING}, // 177
  {T_PSYCHIC, T_FLYING}, // 178
  {T_ELECTRIC, T_NONE}, // 179
  {T_ELECTRIC, T_NONE}, // 180
  {T_ELECTRIC, T_NONE}, // 181
  {T_GRASS, T_NONE}, // 182
  {T_WATER, T_FAIRY}, // 183
  {T_WATER, T_FAIRY}, // 184
  {T_ROCK, T_NONE}, // 185
  {T_WATER, T_NONE}, // 186
  {T_GRASS, T_FLYING}, // 187
  {T_GRASS, T_FLYING}, // 188
  {T_GRASS, T_FLYING}, // 189
  {T_NORMAL, T_NONE}, // 190
  {T_GRASS, T_NONE}, // 191
  {T_GRASS, T_NONE}, // 192
  {T_BUG, T_FLYING}, // 193
  {T_WATER, T_GROUND}, // 194
  {T_WATER, T_GROUND}, // 195
  {T_PSYCHIC, T_NONE}, // 196
  {T_DARK, T_NONE}, // 197
  {T_DARK, T_FLYING}, // 198
  {T_WATER, T_PSYCHIC}, // 199
  {T_GHOST, T_NONE}, // 200
  {T_PSYCHIC, T_NONE}, // 201
  {T_PSYCHIC, T_NONE}, // 202
  {T_NORMAL, T_PSYCHIC}, // 203
  {T_BUG, T_NONE}, // 204
  {T_BUG, T_STEEL}, // 205
  {T_NORMAL, T_NONE}, // 206
  {T_GROUND, T_FLYING}, // 207
  {T_STEEL, T_GROUND}, // 208
  {T_FAIRY, T_NONE}, // 209
  {T_FAIRY, T_NONE}, // 210
  {T_WATER, T_POISON}, // 211
  {T_BUG, T_STEEL}, // 212
  {T_BUG, T_ROCK}, // 213
  {T_BUG, T_FIGHTING}, // 214
  {T_DARK, T_ICE}, // 215
  {T_NORMAL, T_NONE}, // 216
  {T_NORMAL, T_NONE}, // 217
  {T_FIRE, T_NONE}, // 218
  {T_FIRE, T_ROCK}, // 219
  {T_ICE, T_GROUND}, // 220
  {T_ICE, T_GROUND}, // 221
  {T_WATER, T_ROCK}, // 222
  {T_WATER, T_NONE}, // 223
  {T_WATER, T_NONE}, // 224
  {T_ICE, T_FLYING}, // 225
  {T_WATER, T_FLYING}, // 226
  {T_STEEL, T_FLYING}, // 227
  {T_DARK, T_FIRE}, // 228
  {T_DARK, T_FIRE}, // 229
  {T_WATER, T_DRAGON}, // 230
  {T_GROUND, T_NONE}, // 231
  {T_GROUND, T_NONE}, // 232
  {T_NORMAL, T_NONE}, // 233
  {T_NORMAL, T_NONE}, // 234
  {T_NORMAL, T_NONE}, // 235
  {T_FIGHTING, T_NONE}, // 236
  {T_FIGHTING, T_NONE}, // 237
  {T_ICE, T_PSYCHIC}, // 238
  {T_ELECTRIC, T_NONE}, // 239
  {T_FIRE, T_NONE}, // 240
  {T_NORMAL, T_NONE}, // 241
  {T_NORMAL, T_NONE}, // 242
  {T_ELECTRIC, T_NONE}, // 243
  {T_FIRE, T_NONE}, // 244
  {T_WATER, T_NONE}, // 245
  {T_ROCK, T_GROUND}, // 246
  {T_ROCK, T_GROUND}, // 247
  {T_ROCK, T_DARK}, // 248
  {T_PSYCHIC, T_FLYING}, // 249
  {T_FIRE, T_FLYING}, // 250
  {T_PSYCHIC, T_GRASS}, // 251
  {T_GRASS, T_NONE}, // 252
  {T_GRASS, T_NONE}, // 253
  {T_GRASS, T_NONE}, // 254
  {T_FIRE, T_NONE}, // 255
  {T_FIRE, T_FIGHTING}, // 256
  {T_FIRE, T_FIGHTING}, // 257
  {T_WATER, T_NONE}, // 258
  {T_WATER, T_GROUND}, // 259
  {T_WATER, T_GROUND}, // 260
  {T_DARK, T_NONE}, // 261
  {T_DARK, T_NONE}, // 262
  {T_NORMAL, T_NONE}, // 263
  {T_NORMAL, T_NONE}, // 264
  {T_BUG, T_NONE}, // 265
  {T_BUG, T_NONE}, // 266
  {T_BUG, T_FLYING}, // 267
  {T_BUG, T_NONE}, // 268
  {T_BUG, T_POISON}, // 269
  {T_WATER, T_GRASS}, // 270
  {T_WATER, T_GRASS}, // 271
  {T_WATER, T_GRASS}, // 272
  {T_GRASS, T_NONE}, // 273
  {T_GRASS, T_DARK}, // 274
  {T_GRASS, T_DARK}, // 275
  {T_NORMAL, T_FLYING}, // 276
  {T_NORMAL, T_FLYING}, // 277
  {T_WATER, T_FLYING}, // 278
  {T_WATER, T_FLYING}, // 279
  {T_PSYCHIC, T_FAIRY}, // 280
  {T_PSYCHIC, T_FAIRY}, // 281
  {T_PSYCHIC, T_FAIRY}, // 282
  {T_BUG, T_WATER}, // 283
  {T_BUG, T_FLYING}, // 284
  {T_GRASS, T_NONE}, // 285
  {T_GRASS, T_FIGHTING}, // 286
  {T_NORMAL, T_NONE}, // 287
  {T_NORMAL, T_NONE}, // 288
  {T_NORMAL, T_NONE}, // 289
  {T_BUG, T_GROUND}, // 290
  {T_BUG, T_FLYING}, // 291
  {T_BUG, T_GHOST}, // 292
  {T_NORMAL, T_NONE}, // 293
  {T_NORMAL, T_NONE}, // 294
  {T_NORMAL, T_NONE}, // 295
  {T_FIGHTING, T_NONE}, // 296
  {T_FIGHTING, T_NONE}, // 297
  {T_NORMAL, T_FAIRY}, // 298
  {T_ROCK, T_NONE}, // 299
  {T_NORMAL, T_NONE}, // 300
  {T_NORMAL, T_NONE}, // 301
  {T_DARK, T_GHOST}, // 302
  {T_STEEL, T_FAIRY}, // 303
  {T_STEEL, T_ROCK}, // 304
  {T_STEEL, T_ROCK}, // 305
  {T_STEEL, T_ROCK}, // 306
  {T_FIGHTING, T_PSYCHIC}, // 307
  {T_FIGHTING, T_PSYCHIC}, // 308
  {T_ELECTRIC, T_NONE}, // 309
  {T_ELECTRIC, T_NONE}, // 310
  {T_ELECTRIC, T_NONE}, // 311
  {T_ELECTRIC, T_NONE}, // 312
  {T_BUG, T_NONE}, // 313
  {T_BUG, T_NONE}, // 314
  {T_GRASS, T_POISON}, // 315
  {T_POISON, T_NONE}, // 316
  {T_POISON, T_NONE}, // 317
  {T_WATER, T_DARK}, // 318
  {T_WATER, T_DARK}, // 319
  {T_WATER, T_NONE}, // 320
  {T_WATER, T_NONE}, // 321
  {T_FIRE, T_GROUND}, // 322
  {T_FIRE, T_GROUND}, // 323
  {T_FIRE, T_NONE}, // 324
  {T_PSYCHIC, T_NONE}, // 325
  {T_PSYCHIC, T_NONE}, // 326
  {T_NORMAL, T_NONE}, // 327
  {T_GROUND, T_NONE}, // 328
  {T_GROUND, T_DRAGON}, // 329
  {T_GROUND, T_DRAGON}, // 330
  {T_GRASS, T_NONE}, // 331
  {T_GRASS, T_DARK}, // 332
  {T_NORMAL, T_FLYING}, // 333
  {T_DRAGON, T_FLYING}, // 334
  {T_NORMAL, T_NONE}, // 335
  {T_POISON, T_NONE}, // 336
  {T_ROCK, T_PSYCHIC}, // 337
  {T_ROCK, T_PSYCHIC}, // 338
  {T_WATER, T_GROUND}, // 339
  {T_WATER, T_GROUND}, // 340
  {T_WATER, T_NONE}, // 341
  {T_WATER, T_DARK}, // 342
  {T_GROUND, T_PSYCHIC}, // 343
  {T_GROUND, T_PSYCHIC}, // 344
  {T_ROCK, T_GRASS}, // 345
  {T_ROCK, T_GRASS}, // 346
  {T_ROCK, T_BUG}, // 347
  {T_ROCK, T_BUG}, // 348
  {T_WATER, T_NONE}, // 349
  {T_WATER, T_NONE}, // 350
  {T_NORMAL, T_NONE}, // 351
  {T_NORMAL, T_NONE}, // 352
  {T_GHOST, T_NONE}, // 353
  {T_GHOST, T_NONE}, // 354
  {T_GHOST, T_NONE}, // 355
  {T_GHOST, T_NONE}, // 356
  {T_GRASS, T_FLYING}, // 357
  {T_PSYCHIC, T_NONE}, // 358
  {T_DARK, T_NONE}, // 359
  {T_PSYCHIC, T_NONE}, // 360
  {T_ICE, T_NONE}, // 361
  {T_ICE, T_NONE}, // 362
  {T_ICE, T_WATER}, // 363
  {T_ICE, T_WATER}, // 364
  {T_ICE, T_WATER}, // 365
  {T_WATER, T_NONE}, // 366
  {T_WATER, T_NONE}, // 367
  {T_WATER, T_NONE}, // 368
  {T_WATER, T_ROCK}, // 369
  {T_WATER, T_NONE}, // 370
  {T_DRAGON, T_NONE}, // 371
  {T_DRAGON, T_NONE}, // 372
  {T_DRAGON, T_FLYING}, // 373
  {T_STEEL, T_PSYCHIC}, // 374
  {T_STEEL, T_PSYCHIC}, // 375
  {T_STEEL, T_PSYCHIC}, // 376
  {T_ROCK, T_NONE}, // 377
  {T_ICE, T_NONE}, // 378
  {T_STEEL, T_NONE}, // 379
  {T_DRAGON, T_PSYCHIC}, // 380
  {T_DRAGON, T_PSYCHIC}, // 381
  {T_WATER, T_NONE}, // 382
  {T_GROUND, T_NONE}, // 383
  {T_DRAGON, T_FLYING}, // 384
  {T_STEEL, T_PSYCHIC}, // 385
  {T_PSYCHIC, T_NONE}, // 386
};

static inline TypePair dexTypes(int16_t dex) {
  if (dex < 1 || dex > 386) return {T_NORMAL, T_NONE};
  return DEX_TYPES[dex];
}
