#!/usr/bin/env python3
import os
import struct
import sys

PACK_DIR = '/tmp/pokegatchi_packs'
REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, PACK_DIR)

from dex_data import DEX, TYPE_ACCENTS, RARE, LEGENDARY, EEVEE_BRANCHES
from dex_stats import BASE_STATS
from dex_types import TYPES, CHART

OUR_TYPE_ORDER = [
    'normal', 'fire', 'water', 'electric', 'grass', 'ice', 'fighting',
    'poison', 'ground', 'flying', 'psychic', 'bug', 'rock', 'ghost',
    'dragon', 'dark', 'steel', 'fairy',
]
# Keep exact enum order 0..14 from original types_gen1.h, then 15..17:
ENUM_TYPES = [
    ('normal',   'T_NORMAL',   'NORM', 'SLAM',   '0x9CD3'),
    ('fire',     'T_FIRE',     'FIRE', 'FLAME',  '0xEA87'),
    ('water',    'T_WATER',    'WATR', 'WAVE',   '0x4C98'),
    ('grass',    'T_GRASS',    'GRAS', 'VINE',   '0x3C49'),
    ('electric', 'T_ELECTRIC', 'ELEC', 'SPARK',  '0xE6A4'),
    ('ice',      'T_ICE',      'ICE',  'FROST',  '0x6EBD'),
    ('fighting', 'T_FIGHTING', 'FGHT', 'STRIKE', '0xC246'),
    ('poison',   'T_POISON',   'POIS', 'VENOM',  '0x9A73'),
    ('ground',   'T_GROUND',   'GRND', 'QUAKE',  '0xC4EA'),
    ('flying',   'T_FLYING',   'FLY',  'GUST',   '0x859E'),
    ('psychic',  'T_PSYCHIC',  'PSYC', 'PSI',    '0xE311'),
    ('bug',      'T_BUG',      'BUG',  'STING',  '0x8D24'),
    ('rock',     'T_ROCK',     'ROCK', 'SLIDE',  '0xA488'),
    ('ghost',    'T_GHOST',    'GHST', 'SHADOW', '0x6A91'),
    ('dragon',   'T_DRAGON',   'DRGN', 'CLAW',   '0x627D'),
    ('dark',     'T_DARK',     'DARK', 'BITE',   '0x5A48'),
    ('steel',    'T_STEEL',    'STEL', 'IRON',   '0x6BF1'),
    ('fairy',    'T_FAIRY',    'FAIR', 'GLEAM',  '0xE333'),
]

TYPE_BIOME = {
    'agua': 1, 'planta': 2, 'bicho': 2, 'fuego': 3,
    'roca': 4, 'tierra': 4, 'dragon': 1, 'hielo': 5,
    'normal': 0, 'electrico': 0, 'lucha': 0, 'veneno': 0,
    'psiquico': 0, 'fantasma': 0, 'acero': 4, 'siniestro': 2, 'hada': 0, 'volador': 0,
}
BIOME_OVERRIDE = {138: 1, 139: 1, 140: 1, 141: 1}


def rgb565(hexcol):
    r, g, b = int(hexcol[1:3], 16), int(hexcol[3:5], 16), int(hexcol[5:7], 16)
    return ((r >> 3) << 11) | ((g >> 2) << 5) | (b >> 3)


def read_pak(path):
    items = {}
    with open(path, 'rb') as f:
        if f.read(4) != b'TPAK':
            raise ValueError(f'Not TPAK: {path}')
        (cnt,) = struct.unpack('<H', f.read(2))
        idx = []
        for _ in range(cnt):
            (nl,) = struct.unpack('<B', f.read(1))
            nm = f.read(nl).decode('utf-8')
            (sz,) = struct.unpack('<I', f.read(4))
            idx.append((nm, sz))
        for nm, sz in idx:
            items[nm] = f.read(sz)
    return items


def read_tpk2_idle(buf):
    if buf[:4] != b'TPK2':
        raise ValueError('Not TPK2')
    nacts = buf[4]
    (palcount,) = struct.unpack_from('<H', buf, 5)
    pal = list(struct.unpack_from(f'<{palcount}H', buf, 7))
    p = 7 + palcount * 2
    for _ in range(nacts):
        aid, w, h, nf = buf[p], buf[p + 1], buf[p + 2], buf[p + 3]
        p += 4 + nf * 2
        if aid == 0:
            return w, h, pal, buf[p:p + w * h]
        p += w * h * nf
    raise ValueError('Missing idle act')


def shrink_thumb(w, h, pal, data, cell=40):
    scale = min(cell / w, cell / h, 1.0)
    nw = max(1, round(w * scale))
    nh = max(1, round(h * scale))
    remap = {}
    out_pal = []
    idx = bytearray(nw * nh)
    for y in range(nh):
        sy = min(h - 1, int(y / scale))
        for x in range(nw):
            sx = min(w - 1, int(x / scale))
            px = data[sy * w + sx]
            if px == 0xFF or px >= len(pal):
                idx[y * nw + x] = 0xFF
            else:
                c = pal[px]
                if c not in remap:
                    if len(out_pal) >= 254:
                        idx[y * nw + x] = 0
                        continue
                    remap[c] = len(out_pal)
                    out_pal.append(c)
                idx[y * nw + x] = remap[c]
    return bytes([nw, nh, len(out_pal)]) + struct.pack(f'<{len(out_pal)}H', *out_pal) + bytes(idx)


def read_existing_thumbs(path):
    with open(path, 'rb') as f:
        buf = f.read()
    assert buf[:4] == b'TPTH'
    (cnt,) = struct.unpack_from('<H', buf, 4)
    offs = list(struct.unpack_from(f'<{cnt}I', buf, 6))
    blobs = {}
    for i, off in enumerate(offs, start=1):
        tw, th, np = buf[off], buf[off + 1], buf[off + 2]
        sz = 3 + np * 2 + tw * th
        blobs[i] = buf[off:off + sz]
    return blobs


def write_thumbs_386(out_path, blobs):
    cnt = 386
    header_sz = 6 + 4 * cnt
    offs = []
    cur = header_sz
    for d in range(1, cnt + 1):
        offs.append(cur)
        cur += len(blobs[d])
    with open(out_path, 'wb') as f:
        f.write(b'TPTH')
        f.write(struct.pack('<H', cnt))
        f.write(struct.pack(f'<{cnt}I', *offs))
        for d in range(1, cnt + 1):
            f.write(blobs[d])


def gen_types_header(path):
    tm = {t[0]: t[1] for t in ENUM_TYPES}
    lines = [
        '#pragma once\n\n#include <cstdint>\n\n',
        'enum PokeType : uint8_t {\n',
    ]
    for i, (_, en, _, _, _) in enumerate(ENUM_TYPES):
        lines.append(f'  {en} = {i},\n' if i == 0 else f'  {en},\n')
    lines.append('  T_NONE = 18,\n  T_COUNT = 18\n};\n\n')
    lines.append('struct TypePair {\n  uint8_t t1;\n  uint8_t t2;\n};\n\n')
    lines.append('static const char *const TYPE_NAMES[T_COUNT] = {\n  ')
    lines.append(', '.join(f'"{t[2]}"' for t in ENUM_TYPES) + '\n};\n\n')
    lines.append('static const char *const TYPE_MOVES[T_COUNT] = {\n  ')
    lines.append(', '.join(f'"{t[3]}"' for t in ENUM_TYPES) + '\n};\n\n')
    lines.append('static const uint16_t TYPE_COLORS[T_COUNT] = {\n  ')
    lines.append(', '.join(t[4] for t in ENUM_TYPES) + '\n};\n\n')
    lines.append('// Effectiveness in halves: 0=0x, 1=0.5x, 2=1x, 4=2x\n')
    lines.append('static const uint8_t TYPE_CHART[T_COUNT][T_COUNT] = {\n')
    for atk, *_ in ENUM_TYPES:
        row = [str(int(CHART.get(atk, {}).get(dfn, 1) * 2)) for dfn, *_ in ENUM_TYPES]
        lines.append('  { ' + ', '.join(row) + f' }}, // {atk}\n')
    lines.append('};\n\n')
    lines.append(
        'static inline uint8_t typeEffectivenessX4(uint8_t atkType, uint8_t defT1, uint8_t defT2) {\n'
        '  if (atkType >= T_COUNT || defT1 >= T_COUNT) return 4;\n'
        '  uint8_t m1 = TYPE_CHART[atkType][defT1];\n'
        '  uint8_t m2 = (defT2 < T_COUNT && defT2 != defT1) ? TYPE_CHART[atkType][defT2] : 2;\n'
        '  return static_cast<uint8_t>(m1 * m2);\n}\n\n'
    )
    lines.append('static const TypePair DEX_TYPES[387] = {\n  {T_NORMAL, T_NONE},\n')
    for d in range(1, 387):
        t1, t2 = TYPES[d]
        lines.append(f'  {{{tm[t1]}, {tm[t2] if t2 else "T_NONE"}}}, // {d}\n')
    lines.append('};\n\n')
    lines.append(
        'static inline TypePair dexTypes(int16_t dex) {\n'
        '  if (dex < 1 || dex > 386) return {T_NORMAL, T_NONE};\n'
        '  return DEX_TYPES[dex];\n}\n'
    )
    with open(path, 'w') as f:
        f.writelines(lines)


def gen_dex_header(dex_h_path):
    # Preserve exact i18n name arrays (FR/DE/JA/KO for 1..151) from existing dex.h
    existing = open(dex_h_path, 'r').read()
    idx_fr = existing.index('static const char *const DEX_NAME_FR')
    idx_fn = existing.index('// Nombre de la especie')
    i18n_block = existing[idx_fr:idx_fn].replace('DEX_COUNT + 1', '152')

    dex386 = [d for d in DEX if d[0] <= 386]
    # Preserve Gen-1 hatchability for Kanto Pokemon whose baby forms live in Johto
    kanto_evo = {d[4] for d in dex386 if d[0] <= 151 and 1 <= d[4] <= 151}
    jh_evo = {d[4] for d in dex386 if 152 <= d[4] <= 386} | {b for b in EEVEE_BRANCHES if b <= 386}
    evolved = kanto_evo | jh_evo

    lines = [
        '#pragma once\n#include <stdint.h>\n#include "i18n.h"\n\n',
        '#define DEX_COUNT 386\n',
        '#define DEX_EEVEE 133\n',
        '#define EEVEE_EVO_COUNT 5\n',
        'static const int16_t EEVEE_EVOS[EEVEE_EVO_COUNT] = { 134, 135, 136, 196, 197 };\n\n',
        'enum : uint8_t { R_EVO = 0, R_COMUN, R_RARO, R_LEGENDARIO };\n\n',
        'struct DexEntry {\n',
        '  const char *name;\n',
        '  uint16_t evolvesTo;\n',
        '  uint8_t evolveLevel;\n',
        '  uint8_t rarity;\n',
        '  uint16_t accent;\n',
        '  uint8_t bHp, bAtk, bDef, bSpe;\n',
        '  uint8_t biome;\n',
        '};\n\n',
        'static const DexEntry DEX_TBL[DEX_COUNT + 1] = {\n',
        '  { "?", 0, 0, 0, 0x2946, 50, 50, 50, 50, 0 },\n',
    ]
    for num, slug, display, typ, evo, lvl in dex386:
        if evo > 386:
            evo, lvl = 0, 0
        if num in evolved:
            rar = 'R_EVO'
        elif num in LEGENDARY:
            rar = 'R_LEGENDARIO'
        elif num in RARE:
            rar = 'R_RARO'
        else:
            rar = 'R_COMUN'
        hp, atk, dfn, spe, *_ = BASE_STATS[num]
        biome = BIOME_OVERRIDE.get(num, TYPE_BIOME[typ])
        acc = rgb565(TYPE_ACCENTS[typ])
        lines.append(f'  {{ "{display}", {evo}, {lvl}, {rar}, 0x{acc:04X}, {hp}, {atk}, {dfn}, {spe}, {biome} }}, // {num}\n')
    lines.append('};\n\n')
    lines.append(i18n_block)
    lines.append(
        '// Nombre de la especie en el idioma activo\n'
        'static inline const char *dexName(int16_t dex) {\n'
        '  if (dex < 1 || dex > DEX_COUNT) return DEX_TBL[0].name;\n'
        '  const char *n = nullptr;\n'
        '  if (dex <= 151) {\n'
        '    n = (gLang == LANG_FR) ? DEX_NAME_FR[dex]\n'
        '      : (gLang == LANG_DE) ? DEX_NAME_DE[dex]\n'
        '      : (gLang == LANG_JA) ? DEX_NAME_JA[dex]\n'
        '      : (gLang == LANG_KO) ? DEX_NAME_KO[dex] : nullptr;\n  }\n'
        '  return n ? n : DEX_TBL[dex].name;\n}\n\n'
        'static const int16_t CLASSIC_DEX[] = { 1, 4, 7, 25, 133 };\n'
        '#define NUM_CLASSIC_DEX 5\n'
    )
    with open(dex_h_path, 'w') as f:
        f.writelines(lines)


if __name__ == '__main__':
    thumbs_path = os.path.join(REPO, 'app/src/main/assets/mons/thumbs.bin')
    blobs = read_existing_thumbs(thumbs_path)
    assert len(blobs) == 151, f'Expected 151 thumbs, got {len(blobs)}'
    johto = read_pak(os.path.join(PACK_DIR, 'sprites-johto.pak'))
    hoenn = read_pak(os.path.join(PACK_DIR, 'sprites-hoenn.pak'))
    merged = dict(johto)
    merged.update(hoenn)
    for d in range(152, 387):
        key = f'mons/p{d:03d}.bin'
        assert key in merged, f'Missing {key} in paks'
        w, h, pal, frm = read_tpk2_idle(merged[key])
        blobs[d] = shrink_thumb(w, h, pal, frm)
    write_thumbs_386(thumbs_path, blobs)
    gen_types_header(os.path.join(REPO, 'app/src/main/cpp/tamapoke/types_gen1.h'))
    gen_dex_header(os.path.join(REPO, 'app/src/main/cpp/tamapoke/dex.h'))
    print(f'Generated dex.h (386), types_gen1.h (18 types), and thumbs.bin ({os.path.getsize(thumbs_path)} bytes, 386 entries)')
