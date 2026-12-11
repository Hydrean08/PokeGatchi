#pragma once

#include "battle.h"
#include "types_gen1.h"

void closeBattle() {
  battle.close();
  battleFoePmd.unload();
  screenKeyValid = false;
  lastRender = millis() - 200u;
}

void startBattle() {
  if (pet.isEgg() || pet.sleeping || pet.ceremony != CER_NONE || pet.energy < 10) {
    sfxPlay(SFX_DENY);
    return;
  }
  ensureMon();
  battle.start(pet, millis());
  if (!battle.isOpen()) return;
  battleFoePmd.load(battle.foe.speciesId, battle.foe.shiny);
  sfxPlay(SFX_TAP);
  screenKeyValid = false;
  lastRender = millis() - 200u;
}

void startGymBattle(int8_t gymIdx) {
  if (pet.isEgg() || pet.sleeping || pet.ceremony != CER_NONE || pet.energy < 10) {
    sfxPlay(SFX_DENY);
    return;
  }
  ensureMon();
  battle.startGym(pet, gymIdx, millis());
  if (!battle.isOpen()) return;
  battleFoePmd.load(battle.foe.speciesId, battle.foe.shiny);
  sfxPlay(SFX_TAP);
  screenKeyValid = false;
  lastRender = millis() - 200u;
}

void startEliteFourBattle(int8_t region) {
  if (pet.isEgg() || pet.sleeping || pet.ceremony != CER_NONE || pet.energy < 10) {
    sfxPlay(SFX_DENY);
    return;
  }
  ensureMon();
  if (!battle.startEliteFour(pet, region, millis())) {
    sfxPlay(SFX_DENY);
    closeBattle();
    return;
  }
  battleFoePmd.unload();
  battleFoePmd.load(battle.foe.speciesId, battle.foe.shiny);
  sfxPlay(SFX_TAP);
  screenKeyValid = false;
  lastRender = millis() - 200u;
}

static void drawBattleHpBar(int x, int y, int w, int h, uint16_t hp, uint16_t maxHp) {
  gfx->fillRoundRect(x, y, w, h, 4, UI_TRACK);
  uint16_t pct = maxHp > 0 ? (uint16_t)((uint32_t)hp * 100U / maxHp) : 0;
  uint16_t col = pct > 50 ? UI_BAR_OK : (pct > 20 ? UI_BAR_WARN : UI_BAR_BAD);
  int fw = maxHp > 0 ? (int)((int32_t)(w - 4) * hp / maxHp) : 0;
  if (fw > 0) gfx->fillRoundRect(x + 2, y + 2, fw, h - 4, 3, col);
  gfx->drawRoundRect(x, y, w, h, 4, UI_INK);
}

static void drawBattleBtn(int x, int y, int w, int h, const char *label, uint16_t bg, uint16_t fg) {
  gfx->fillRoundRect(x, y, w, h, 10, bg);
  gfx->drawRoundRect(x, y, w, h, 10, UI_INK);
  gfx->setTextColor(fg);
  setSize(2);
  setCur(x + (w - textW(label, 2)) / 2, y + (h - 14) / 2);
  printT(label);
}

static void drawMiniPokeball(int cx, int cy) {
  gfx->fillCircle(cx, cy, 6, UI_WHITE);
  gfx->fillRect(cx - 3, cy - 5, 7, 1, UI_BAR_BAD);
  gfx->fillRect(cx - 4, cy - 4, 9, 1, UI_BAR_BAD);
  gfx->fillRect(cx - 5, cy - 3, 11, 3, UI_BAR_BAD);
  gfx->fillRect(cx - 5, cy - 1, 11, 2, UI_INK);
  gfx->drawCircle(cx, cy, 6, UI_INK);
  gfx->fillCircle(cx, cy, 2, UI_WHITE);
  gfx->drawCircle(cx, cy, 2, UI_INK);
}

static void drawStatusTag(int x, int y, uint8_t st) {
  if (st == BST_NONE) return;
  static const char *const SL[6] = { "", "BRN", "PAR", "PSN", "FRZ", "SLP" };
  static const uint16_t SC[6] = { 0, UI_BAR_BAD, UI_BAR_WARN, 0x9A73, 0x6EBD, 0x6A91 };
  if (st > BST_SLEEP) return;
  gfx->fillRoundRect(x, y, 26, 13, 3, SC[st]);
  gfx->setTextColor(st == BST_PARALYZE ? UI_INK : UI_WHITE);
  setSize(1);
  setCur(x + 4, y + 3);
  printT(SL[st]);
}

static void drawBallBtn(int x, int y, int w, int h, const char *tag, uint8_t cnt, uint8_t pct, uint16_t bg, uint16_t fg) {
  bool has = cnt > 0;
  gfx->fillRoundRect(x, y, w, h, 10, has ? bg : UI_TRACK);
  gfx->drawRoundRect(x, y, w, h, 10, UI_INK);
  gfx->setTextColor(has ? fg : UI_INK);
  char top[12], bot[8];
  snprintf(top, sizeof(top), "%s:%u", tag, cnt);
  snprintf(bot, sizeof(bot), "%u%%", pct);
  setSize(2);
  setCur(x + (w - textW(top, 2)) / 2, y + 6);
  printT(top);
  setSize(1);
  setCur(x + (w - textW(bot, 1)) / 2, y + 29);
  printT(bot);
}

static uint8_t battleSpriteAct(const PmdMon &m, bool atk, bool hurt) {
  if (atk && m.has(PMD_ATTACK)) return PMD_ATTACK;
  if (hurt && m.has(PMD_HURT)) return PMD_HURT;
  return PMD_IDLE;
}

void renderBattle() {
  uint32_t now = millis();
  battle.update(pet, now);
  if (!battle.isOpen()) return;

  bool bNight = (sceneHour() < 6 || sceneHour() >= 20);
  drawScene(DEX_TBL[battle.foe.speciesId].biome, now, bNight);
  gfx->fillRect(0, 236, LCD_WIDTH, LCD_HEIGHT - 236, UI_BG_DAY);
  gfx->fillRect(0, 236, LCD_WIDTH, 2, UI_INK);

  char fHead[32];
  snprintf(fHead, sizeof(fHead), "%s%s Lv.%u",
           battle.foe.shiny ? "*" : "", dexName(battle.foe.speciesId), battle.foe.level);
  int fHeadX = centerX(fHead, 2);
  if (battle.gymIndex < 0 && battle.e4Region < 0 && pet.isRegistered(battle.foe.speciesId)) {
    drawMiniPokeball(fHeadX - 12, 32);
  }
  gfx->setTextColor(bNight ? UI_INK_NIGHT : UI_INK);
  setSize(2);
  setCur(fHeadX, 26);
  printT(fHead);

  const char *fType = TYPE_NAMES[battle.foe.type1];
  int fBadgeW = textW(fType, 1) + 14;
  bool hasTag = battle.isBoss || battle.gymIndex >= 0 || battle.e4Region >= 0;
  int fBadgeX = hasTag ? (CX - fBadgeW - 4) : (CX - fBadgeW / 2);
  gfx->fillRoundRect(fBadgeX, 46, fBadgeW, 14, 4, TYPE_COLORS[battle.foe.type1]);
  gfx->setTextColor(UI_WHITE);
  setSize(1);
  setCur(fBadgeX + 7, 49);
  printT(fType);
  if (hasTag) {
    const char *tag = battle.e4Region >= 0 ? "E4" : (battle.gymIndex >= 0 ? "GYM" : "BOSS");
    gfx->fillRoundRect(CX + 4, 46, 42, 14, 4, battle.e4Region >= 0 ? 0x7A93 : (battle.gymIndex >= 0 ? 0x4C98 : UI_BAR_BAD));
    gfx->setTextColor(UI_WHITE);
    setCur(CX + (42 - textW(tag, 1)) / 2 + 4, 49);
    printT(tag);
  }
  drawStatusTag(hasTag ? (CX + 50) : (fBadgeX + fBadgeW + 4), 46, battle.foe.status);
  drawBattleHpBar(128 + UI_DX, 64, 210, 14, battle.foe.hp, battle.foe.maxHp);

  int px = 132 + UI_DX + (battle.playerAnimAtk ? 24 : 0) - (battle.playerAnimHurt ? 10 : 0);
  int fx = 334 + UI_DX - (battle.foeAnimAtk ? 24 : 0) + (battle.foeAnimHurt ? 10 : 0);
  if (pmd.loaded) {
    drawPmdAct(battleSpriteAct(pmd, battle.playerAnimAtk, battle.playerAnimHurt),
               px, 224, now, true, false, 3);
  }
  if (battleFoePmd.loaded) {
    drawPmdActM(battleFoePmd, battleSpriteAct(battleFoePmd, battle.foeAnimAtk, battle.foeAnimHurt),
                fx, 200, now, true, false, 3);
  } else {
    const uint8_t *ft = thumbs.get(battle.foe.speciesId);
    if (ft) drawThumb(ft, fx - 40, 120, 2, false);
  }

  const char *pName = pet.nick[0] ? pet.nick : dexName(battle.player.speciesId);
  char pHead[28];
  snprintf(pHead, sizeof(pHead), "%s Lv.%u", pName, battle.player.level);
  gfx->setTextColor(UI_INK);
  setSize(2);
  setCur(58 + UI_DX, 243);
  printT(pHead);
  drawStatusTag(318 + UI_DX, 244, battle.player.status);

  for (int i = 0; i < 3; i++) {
    int cx = 360 + UI_DX + i * 18, cy = 250;
    if (i < battle.player.charges) gfx->fillCircle(cx, cy, 6, UI_BAR_WARN);
    gfx->drawCircle(cx, cy, 6, UI_INK);
  }
  drawBattleHpBar(58 + UI_DX, 263, 350, 14, battle.player.hp, battle.player.maxHp);

  uint16_t logCol = battle.phase == B_VICTORY ? UI_BAR_OK
                  : (battle.phase == B_DEFEAT ? UI_BAR_BAD : UI_INK);
  gfx->setTextColor(logCol);
  setSize(2);
  setCur(centerX(battle.logLine, 2), 285);
  printT(battle.logLine);

  if (battle.phase == B_VICTORY || battle.phase == B_DEFEAT) {
    if (battle.canCatch) {
      drawBallBtn(58 + UI_DX, 306, 110, 44, "PK", pet.balls[BALL_POKE],
                  battle.catchChancePct(pet, BALL_POKE), UI_BAR_BAD, UI_BG_DAY);
      drawBallBtn(176 + UI_DX, 306, 110, 44, "GR", pet.balls[BALL_GREAT],
                  battle.catchChancePct(pet, BALL_GREAT), 0x4C98, UI_BG_DAY);
      drawBallBtn(294 + UI_DX, 306, 110, 44, "UL", pet.balls[BALL_ULTRA],
                  battle.catchChancePct(pet, BALL_ULTRA), UI_BAR_WARN, UI_INK);
      if (battle.foe.shiny) {
        char shLbl[12];
        snprintf(shLbl, sizeof(shLbl), "SH:%u", pet.balls[BALL_SHINY]);
        drawBattleBtn(68 + UI_DX, 356, 104, 42, shLbl,
                      pet.balls[BALL_SHINY] ? 0xD28F : UI_TRACK, UI_BG_DAY);
        drawBattleBtn(180 + UI_DX, 356, 104, 42, "NEXT", UI_BAR_OK, UI_BG_DAY);
        drawBattleBtn(292 + UI_DX, 356, 104, 42, "EXIT", UI_WHITE, UI_INK);
      } else {
        drawBattleBtn(86 + UI_DX, 356, 140, 42, "NEXT", UI_BAR_OK, UI_BG_DAY);
        drawBattleBtn(240 + UI_DX, 356, 140, 42, "EXIT", UI_WHITE, UI_INK);
      }
    } else {
      drawBattleBtn(86 + UI_DX, 328, 140, 50, "NEXT", UI_BAR_OK, UI_BG_DAY);
      drawBattleBtn(240 + UI_DX, 328, 140, 50, "EXIT", UI_WHITE, UI_INK);
    }
  } else {
    bool ready = (battle.phase == B_INPUT);
    drawBattleBtn(58 + UI_DX, 312, 168, 44, "TACKLE", ready ? UI_WHITE : UI_TRACK, UI_INK);
    bool canSpec = ready && battle.player.charges > 0;
    uint8_t specType = bestSpecialType(battle.player.type1, battle.player.type2, battle.foe.type1, battle.foe.type2);
    uint16_t specBg = canSpec ? TYPE_COLORS[specType] : UI_TRACK;
    drawBattleBtn(240 + UI_DX, 312, 168, 44, TYPE_MOVES[specType],
                  specBg, canSpec ? UI_WHITE : UI_INK);
    drawBattleBtn(82 + UI_DX, 364, 96, 40, "GUARD", ready ? UI_BAR_WARN : UI_TRACK, UI_INK);
    char potLbl[12];
    snprintf(potLbl, sizeof(potLbl), "POT:%u", pet.potions);
    bool canPot = ready && pet.potions > 0 && battle.player.hp < battle.player.maxHp;
    drawBattleBtn(184 + UI_DX, 364, 98, 40, potLbl, canPot ? UI_BAR_OK : UI_TRACK, canPot ? UI_BG_DAY : UI_INK);
    drawBattleBtn(288 + UI_DX, 364, 96, 40, "RUN", UI_WHITE, UI_INK);
  }
  flushUI();
}

void battleTap(int16_t x, int16_t y) {
  if (!battle.isOpen()) return;
  if (battle.phase == B_VICTORY || battle.phase == B_DEFEAT) {
    if (battle.canCatch) {
      if (y >= 306 && y <= 350) {
        if (x >= 58 + UI_DX && x <= 168 + UI_DX) { battle.tryCatchFoe(pet, BALL_POKE); return; }
        if (x >= 176 + UI_DX && x <= 286 + UI_DX) { battle.tryCatchFoe(pet, BALL_GREAT); return; }
        if (x >= 294 + UI_DX && x <= 404 + UI_DX) { battle.tryCatchFoe(pet, BALL_ULTRA); return; }
      }
      if (y >= 356 && y <= 398) {
        if (battle.foe.shiny) {
          if (x >= 68 + UI_DX && x <= 172 + UI_DX) { battle.tryCatchFoe(pet, BALL_SHINY); return; }
          if (x >= 180 + UI_DX && x <= 284 + UI_DX) { if (pet.energy >= 10) startBattle(); else closeBattle(); return; }
          if (x >= 292 + UI_DX && x <= 396 + UI_DX) { closeBattle(); return; }
        } else {
          if (x >= 86 + UI_DX && x <= 226 + UI_DX) { if (pet.energy >= 10) startBattle(); else closeBattle(); return; }
          if (x >= 240 + UI_DX && x <= 380 + UI_DX) { closeBattle(); return; }
        }
      }
    } else if (y >= 328 && y <= 378) {
      if (x >= 86 + UI_DX && x <= 226 + UI_DX) {
        if (battle.phase == B_VICTORY && battle.e4Region >= 0 && battle.e4Round < 4) {
          if (battle.advanceEliteFour(pet, millis())) {
            battleFoePmd.unload();
            battleFoePmd.load(battle.foe.speciesId, false);
          } else {
            closeBattle();
          }
        } else if (battle.e4Region >= 0) {
          if (pet.energy >= 10) startEliteFourBattle(battle.e4Region);
          else closeBattle();
        } else if (pet.energy >= 10) {
          if (battle.gymIndex >= 0) startGymBattle((battle.gymIndex + 1) % KANTO_GYM_COUNT);
          else startBattle();
        } else {
          closeBattle();
        }
        return;
      }
      if (x >= 240 + UI_DX && x <= 380 + UI_DX) { closeBattle(); return; }
    }
    return;
  }
  if (y >= 364 && y <= 404 && x >= 288 + UI_DX && x <= 384 + UI_DX) {
    sfxPlay(SFX_TAP);
    closeBattle();
    return;
  }
  if (battle.phase != B_INPUT) return;
  if (y >= 312 && y <= 356) {
    if (x >= 58 + UI_DX && x <= 226 + UI_DX) battle.chooseAction(BACT_TACKLE, pet, millis());
    else if (x >= 240 + UI_DX && x <= 408 + UI_DX) battle.chooseAction(BACT_SPECIAL, pet, millis());
  } else if (y >= 364 && y <= 404) {
    if (x >= 82 + UI_DX && x <= 178 + UI_DX) battle.chooseAction(BACT_GUARD, pet, millis());
    else if (x >= 184 + UI_DX && x <= 282 + UI_DX) battle.chooseAction(BACT_POTION, pet, millis());
  }
}
