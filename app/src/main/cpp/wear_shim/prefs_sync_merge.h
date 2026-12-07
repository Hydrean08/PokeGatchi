#pragma once

#include <cstddef>
#include <cstdint>
#include <vector>

std::vector<uint8_t> wearPrefsExportBlob();
bool wearPrefsMergeBlob(const uint8_t *remoteData, size_t remoteLen, bool remoteIsNewer);
void wearPrefsMarkMutated(uint64_t epochMs);
uint64_t wearPrefsGetMutatedMs();
