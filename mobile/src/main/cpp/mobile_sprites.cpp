#include "mobile_sprites.h"

#include "battle.h"
#include "dex.h"
#include "pet.h"
#include "sdmon.h"

#include <algorithm>
#include <cstring>

extern Pet gPet;
extern BattleState gBattle;
extern PmdMon gActivePmd;
extern PmdMon gFoePmd;

namespace {
uint32_t rgb565ToArgb(uint16_t c) {
  uint32_t r = ((c >> 11) & 31u) * 255u / 31u;
  uint32_t g = ((c >> 5) & 63u) * 255u / 63u;
  uint32_t b = (c & 31u) * 255u / 31u;
  return 0xFF000000u | (r << 16) | (g << 8) | b;
}

uint8_t pmdFrameAt(const PmdAct &a, uint32_t tMs) {
  if (a.frames <= 1) return 0;
  uint32_t total = 0;
  for (uint8_t i = 0; i < a.frames; i++) total += a.ms[i];
  if (total == 0) return 0;
  uint32_t pos = tMs % total;
  uint32_t acc = 0;
  for (uint8_t i = 0; i < a.frames; i++) {
    acc += a.ms[i];
    if (pos < acc) return i;
  }
  return static_cast<uint8_t>(a.frames - 1);
}

bool rasterizePmdFrame(const PmdMon &m, int actId, uint32_t timeMs, bool silhouette,
                       uint32_t *argbOut, int size) {
  if (!m.loaded || !argbOut || size <= 8) return false;
  int chosen = (actId >= 0 && actId < PMD_NACTS && m.has(static_cast<uint8_t>(actId)))
                   ? actId
                   : PMD_IDLE;
  if (!m.has(static_cast<uint8_t>(chosen))) return false;

  const PmdAct &a = m.acts[chosen];
  if (!a.data || a.w == 0 || a.h == 0) return false;

  uint8_t frameIdx = pmdFrameAt(a, timeMs);
  const uint8_t *frame = a.data + static_cast<uint32_t>(frameIdx) * a.w * a.h;

  int minX = a.w, maxX = -1, minY = a.h, maxY = -1;
  for (int y = 0; y < a.h; y++) {
    for (int x = 0; x < a.w; x++) {
      if (frame[y * a.w + x] != 0xFF) {
        minX = std::min(minX, x);
        maxX = std::max(maxX, x);
        minY = std::min(minY, y);
        maxY = std::max(maxY, y);
      }
    }
  }
  if (maxX < minX || maxY < minY) return false;

  int bw = maxX - minX + 1;
  int bh = maxY - minY + 1;
  int scale = std::max(1, std::min((size - 4) / bw, (size - 4) / bh));
  int ox = (size - bw * scale) / 2;
  int oy = (size - bh * scale) / 2;

  for (int y = 0; y < bh; y++) {
    for (int x = 0; x < bw; x++) {
      uint8_t idx = frame[(minY + y) * a.w + (minX + x)];
      if (idx == 0xFF || idx >= m.palCount) continue;
      uint32_t col = silhouette ? 0xFF2A2A36u : rgb565ToArgb(m.pal[idx]);
      for (int sy = 0; sy < scale; sy++) {
        int py = oy + y * scale + sy;
        if (py < 0 || py >= size) continue;
        for (int sx = 0; sx < scale; sx++) {
          int px = ox + x * scale + sx;
          if (px >= 0 && px < size) argbOut[py * size + px] = col;
        }
      }
    }
  }
  return true;
}

void renderEgg(uint32_t *argbOut, int size, uint8_t rarity, uint8_t cracks) {
  int cx = size / 2, cy = size / 2 + 2;
  int rx = size / 3, ry = (size * 2) / 5;
  uint32_t spot = (rarity == R_LEGENDARIO) ? 0xFFE8A23Cu
                : (rarity == R_RARO)       ? 0xFF568CE8u
                                           : 0xFF4FB864u;
  for (int y = 0; y < size; y++) {
    for (int x = 0; x < size; x++) {
      float dx = static_cast<float>(x - cx) / static_cast<float>(rx);
      float dy = static_cast<float>(y - cy) / static_cast<float>(ry);
      float narrow = dy < 0.0f ? (1.0f + (-dy) * 0.22f) : 1.0f;
      float dist = (dx * narrow) * (dx * narrow) + dy * dy;
      if (dist > 1.0f) continue;
      uint32_t col = dist >= 0.80f ? 0xFF2A2A36u : 0xFFF2EFE1u;
      int s1x = x - (cx - rx / 3), s1y = y - (cy - ry / 5);
      int s2x = x - (cx + rx / 3), s2y = y - (cy + ry / 5);
      int rSq = (size / 14) * (size / 14) + 4;
      if (dist < 0.80f && (s1x * s1x + s1y * s1y <= rSq || s2x * s2x + s2y * s2y <= rSq)) col = spot;
      argbOut[y * size + x] = col;
    }
  }
  if (cracks > 0) {
    int midY = cy;
    int span = (cracks >= 2) ? rx - 2 : rx / 2;
    for (int dx = -span; dx <= span; dx++) {
      int px = cx + dx;
      int py = midY + ((dx / 5) % 2 == 0 ? 2 : -2);
      if (px >= 0 && px < size && py >= 1 && py < size - 1) {
        argbOut[py * size + px] = 0xFF2A2A36u;
        argbOut[(py + 1) * size + px] = 0xFF2A2A36u;
      }
    }
  }
}
}  // namespace

bool mobileRenderActiveSprite(int actId, uint32_t timeMs, uint32_t *argbOut, int size) {
  if (!argbOut || size <= 8) return false;
  std::memset(argbOut, 0, static_cast<size_t>(size) * size * sizeof(uint32_t));
  if (gPet.isEgg()) {
    renderEgg(argbOut, size, gPet.eggRarity(), gPet.eggCracks());
    return true;
  }
  if (rasterizePmdFrame(gActivePmd, actId, timeMs, false, argbOut, size)) return true;
  return mobileRenderDexSprite(gPet.speciesId, gPet.shiny, false, argbOut, size);
}

bool mobileRenderFoeSprite(int actId, uint32_t timeMs, uint32_t *argbOut, int size) {
  if (!argbOut || size <= 8) return false;
  std::memset(argbOut, 0, static_cast<size_t>(size) * size * sizeof(uint32_t));
  if (rasterizePmdFrame(gFoePmd, actId, timeMs, false, argbOut, size)) return true;
  return mobileRenderDexSprite(gBattle.foe.speciesId, gBattle.foe.shiny, false, argbOut, size);
}

static bool renderThumb(int16_t dex, bool silhouette, uint32_t *argbOut, int size) {
  const uint8_t *b = thumbs.get(dex);
  if (!b) return false;
  uint8_t tw = b[0], th = b[1], np = b[2];
  if (tw == 0 || th == 0) return false;
  const uint8_t *palPtr = b + 3;
  const uint8_t *idxPtr = b + 3 + static_cast<uint32_t>(np) * 2u;
  int scale = std::max(1, std::min((size - 4) / tw, (size - 4) / th));
  int ox = (size - tw * scale) / 2;
  int oy = (size - th * scale) / 2;
  for (int y = 0; y < th; y++) {
    for (int x = 0; x < tw; x++) {
      uint8_t cIdx = idxPtr[y * tw + x];
      if (cIdx == 0xFF || cIdx >= np) continue;
      uint16_t c565 = static_cast<uint16_t>(palPtr[cIdx * 2] | (palPtr[cIdx * 2 + 1] << 8));
      uint32_t col = silhouette ? 0xFF2A2A36u : rgb565ToArgb(c565);
      for (int sy = 0; sy < scale; sy++) {
        int py = oy + y * scale + sy;
        if (py < 0 || py >= size) continue;
        for (int sx = 0; sx < scale; sx++) {
          int px = ox + x * scale + sx;
          if (px >= 0 && px < size) argbOut[py * size + px] = col;
        }
      }
    }
  }
  return true;
}

bool mobileRenderDexSprite(int16_t dex, bool shiny, bool silhouette, uint32_t *argbOut, int size) {
  if (!argbOut || size <= 8 || dex < 1 || dex > DEX_COUNT) return false;
  std::memset(argbOut, 0, static_cast<size_t>(size) * size * sizeof(uint32_t));

  if (!shiny && size <= 96 && renderThumb(dex, silhouette, argbOut, size)) {
    return true;
  }

  PmdMon tmp;
  if (tmp.load(static_cast<uint16_t>(dex), shiny)) {
    bool ok = rasterizePmdFrame(tmp, PMD_IDLE, 0, silhouette, argbOut, size);
    tmp.unload();
    if (ok) return true;
  }
  return renderThumb(dex, silhouette, argbOut, size);
}
