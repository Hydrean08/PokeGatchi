#pragma once

#include <cstdint>

bool mobileRenderActiveSprite(int actId, uint32_t timeMs, uint32_t *argbOut, int size);
bool mobileRenderFoeSprite(int actId, uint32_t timeMs, uint32_t *argbOut, int size);
bool mobileRenderDexSprite(int16_t dex, bool shiny, bool silhouette, uint32_t *argbOut, int size);
