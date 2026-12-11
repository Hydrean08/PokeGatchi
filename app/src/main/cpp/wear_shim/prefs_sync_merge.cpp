#include "prefs_sync_merge.h"
#include "prefs_store_wear.h"

#include <algorithm>
#include <cstring>

namespace {
using namespace wear_prefs;
constexpr char NVS_MAGIC[4] = {'T', 'P', 'K', 'V'};

void appendBytes(std::vector<uint8_t> &out, const void *src, size_t n) {
  const auto *p = static_cast<const uint8_t *>(src);
  out.insert(out.end(), p, p + n);
}

bool readBuf(const uint8_t *data, size_t len, size_t &pos, void *dst, size_t n) {
  if (n > len || pos > len - n) return false;
  if (n > 0) std::memcpy(dst, data + pos, n);
  pos += n;
  return true;
}

bool parseBlob(const uint8_t *data, size_t len, StoreMap &out) {
  if (!data || len < 8) return false;
  size_t pos = 0;
  char magic[4];
  uint32_t nsCount = 0;
  if (!readBuf(data, len, pos, magic, 4) || std::memcmp(magic, NVS_MAGIC, 4) != 0 ||
      !readBuf(data, len, pos, &nsCount, 4) || nsCount > 64) {
    return false;
  }
  for (uint32_t i = 0; i < nsCount; i++) {
    uint16_t nsLen = 0;
    uint32_t kvCount = 0;
    if (!readBuf(data, len, pos, &nsLen, 2) || nsLen == 0 || nsLen > 256) return false;
    std::string ns(nsLen, '\0');
    if (!readBuf(data, len, pos, &ns[0], nsLen) || !readBuf(data, len, pos, &kvCount, 4) ||
        kvCount > 4096) {
      return false;
    }
    KvMap &kv = out[ns];
    for (uint32_t j = 0; j < kvCount; j++) {
      uint16_t kLen = 0;
      uint32_t vLen = 0;
      if (!readBuf(data, len, pos, &kLen, 2) || kLen == 0 || kLen > 256) return false;
      std::string key(kLen, '\0');
      if (!readBuf(data, len, pos, &key[0], kLen) || !readBuf(data, len, pos, &vLen, 4) ||
          vLen > 65536) {
        return false;
      }
      std::vector<uint8_t> val(vLen);
      if (!readBuf(data, len, pos, val.data(), vLen)) return false;
      kv[key] = std::move(val);
    }
  }
  return pos == len;
}
}  // namespace

namespace {
uint8_t readU8(const KvMap &m, const char *k, uint8_t def = 0) {
  auto it = m.find(k);
  if (it == m.end() || it->second.size() != sizeof(uint8_t)) return def;
  return it->second[0];
}

uint16_t readU16(const KvMap &m, const char *k, uint16_t def = 0) {
  auto it = m.find(k);
  if (it == m.end() || it->second.size() != sizeof(uint16_t)) return def;
  uint16_t v = 0;
  std::memcpy(&v, it->second.data(), sizeof(uint16_t));
  return v;
}

uint32_t readU32(const KvMap &m, const char *k, uint32_t def = 0) {
  auto it = m.find(k);
  if (it == m.end() || it->second.size() != sizeof(uint32_t)) return def;
  uint32_t v = 0;
  std::memcpy(&v, it->second.data(), sizeof(uint32_t));
  return v;
}

uint64_t readU64(const KvMap &m, const char *k, uint64_t def = 0) {
  auto it = m.find(k);
  if (it == m.end() || it->second.size() != sizeof(uint64_t)) return def;
  uint64_t v = 0;
  std::memcpy(&v, it->second.data(), sizeof(uint64_t));
  return v;
}

bool readBool(const KvMap &m, const char *k, bool def = false) {
  auto it = m.find(k);
  if (it == m.end() || it->second.size() != 1) return def;
  return it->second[0] != 0;
}

template <typename T>
void writeVal(KvMap &m, const char *k, T v) {
  const auto *p = reinterpret_cast<const uint8_t *>(&v);
  m[k].assign(p, p + sizeof(T));
}

void mergeBitmask(KvMap &dst, const KvMap &src, const char *k) {
  auto sit = src.find(k);
  if (sit == src.end() || sit->second.empty()) return;
  auto &d = dst[k];
  if (d.size() < sit->second.size()) d.resize(sit->second.size(), 0);
  for (size_t i = 0; i < sit->second.size(); i++) d[i] |= sit->second[i];
}

void mergeMaxU16(KvMap &dst, const KvMap &src, const char *k) {
  if (src.find(k) == src.end()) return;
  uint16_t lv = readU16(dst, k, 0);
  uint16_t rv = readU16(src, k, 0);
  if (rv > lv || dst.find(k) == dst.end()) writeVal<uint16_t>(dst, k, std::max(lv, rv));
}

void mergeOrU32(KvMap &dst, const KvMap &src, const char *k) {
  if (src.find(k) == src.end()) return;
  uint32_t lv = readU32(dst, k, 0);
  uint32_t rv = readU32(src, k, 0);
  writeVal<uint32_t>(dst, k, lv | rv);
}
}  // namespace

std::vector<uint8_t> wearPrefsExportBlob() {
  std::lock_guard<std::mutex> lock(gMux);
  loadLocked();
  std::vector<uint8_t> out;
  out.reserve(1024);
  appendBytes(out, NVS_MAGIC, 4);
  uint32_t nsCount = static_cast<uint32_t>(gStore.size());
  appendBytes(out, &nsCount, 4);
  for (const auto &ns : gStore) {
    uint16_t nsLen = static_cast<uint16_t>(ns.first.size());
    uint32_t kvCount = static_cast<uint32_t>(ns.second.size());
    appendBytes(out, &nsLen, 2);
    appendBytes(out, ns.first.data(), nsLen);
    appendBytes(out, &kvCount, 4);
    for (const auto &kv : ns.second) {
      uint16_t kLen = static_cast<uint16_t>(kv.first.size());
      uint32_t vLen = static_cast<uint32_t>(kv.second.size());
      appendBytes(out, &kLen, 2);
      appendBytes(out, kv.first.data(), kLen);
      appendBytes(out, &vLen, 4);
      appendBytes(out, kv.second.data(), vLen);
    }
  }
  return out;
}

void wearPrefsMarkMutated(uint64_t epochMs) {
  if (epochMs == 0) return;
  std::lock_guard<std::mutex> lock(gMux);
  loadLocked();
  KvMap &dst = gStore["tamapoke"];
  uint64_t cur = readU64(dst, "mutms", 0);
  uint64_t next = epochMs > cur ? epochMs : cur + 1;
  writeVal<uint64_t>(dst, "mutms", next);
  gDirty = true;
  flushLocked();
}

uint64_t wearPrefsGetMutatedMs() {
  std::lock_guard<std::mutex> lock(gMux);
  loadLocked();
  auto nsIt = gStore.find("tamapoke");
  if (nsIt == gStore.end()) return 0;
  return readU64(nsIt->second, "mutms", 0);
}

bool wearPrefsMergeBlob(const uint8_t *remoteData, size_t remoteLen, bool remoteIsNewer) {
  StoreMap remoteStore;
  if (!parseBlob(remoteData, remoteLen, remoteStore)) return false;
  auto rNsIt = remoteStore.find("tamapoke");
  if (rNsIt == remoteStore.end()) return false;

  std::lock_guard<std::mutex> lock(gMux);
  loadLocked();
  KvMap &dst = gStore["tamapoke"];
  const KvMap &src = rNsIt->second;

  mergeBitmask(dst, src, "dexreg");
  mergeBitmask(dst, src, "dexsh");
  for (const char *k : {"ghi", "mhi", "shi", "bstrk", "bwin", "bbst", "tmedal", "farcnt", "ctch"}) {
    mergeMaxU16(dst, src, k);
  }
  mergeOrU32(dst, src, "gbdg");
  mergeOrU32(dst, src, "tmed");
  writeVal<uint8_t>(dst, "e4clr", readU8(dst, "e4clr", 0) | readU8(src, "e4clr", 0));
  writeVal<uint8_t>(dst, "hown", readU8(dst, "hown", 0) | readU8(src, "hown", 0));

  uint32_t lWthTs = readU32(dst, "wthts", 0), rWthTs = readU32(src, "wthts", 0);
  if (rWthTs > lWthTs) {
    for (const char *wk : { "wthk", "wtht", "wsr", "wss", "wthts" }) {
      auto wit = src.find(wk);
      if (wit != src.end()) dst[wk] = wit->second;
    }
  }

  uint32_t lDay = readU32(dst, "stpday", 0), rDay = readU32(src, "stpday", 0);
  uint32_t lSteps = readU32(dst, "stpd", 0), rSteps = readU32(src, "stpd", 0);
  if (rDay > lDay) {
    writeVal<uint32_t>(dst, "stpday", rDay);
    writeVal<uint32_t>(dst, "stpd", rSteps);
    writeVal<uint8_t>(dst, "stpgm", readU8(src, "stpgm", 0));
  } else if (rDay == lDay) {
    if (rSteps > lSteps) writeVal<uint32_t>(dst, "stpd", rSteps);
    writeVal<uint8_t>(dst, "stpgm", readU8(dst, "stpgm", 0) | readU8(src, "stpgm", 0));
  }
  uint32_t lTot = readU32(dst, "stpt", 0), rTot = readU32(src, "stpt", 0);
  if (rTot > lTot) writeVal<uint32_t>(dst, "stpt", rTot);

  bool localAwaiting = !readBool(dst, "init", false) || readBool(dst, "stpk", false);
  bool remoteAwaiting = !readBool(src, "init", false) || readBool(src, "stpk", false);
  uint64_t lMut = readU64(dst, "mutms", 0);
  uint64_t rMut = readU64(src, "mutms", 0);
  bool takeLive = false;
  if (remoteAwaiting) {
    takeLive = false;
  } else if (localAwaiting) {
    takeLive = true;
  } else if (rMut > 0 || lMut > 0) {
    takeLive = (rMut > lMut);
  } else {
    takeLive = remoteIsNewer && (readU32(src, "age", 0) >= readU32(dst, "age", 0));
  }
  if (takeLive) {
    for (const char *k : {
             "init", "dexn", "age", "full", "joy", "ene", "hyg", "poop", "wgt",
             "bond", "tatk", "tdef", "tspe", "gatk", "gdef", "gspe", "sleep",
             "nick", "seen", "strk", "cday", "medal", "mstone", "shy", "eshy",
             "stpk", "eggT2", "eggr", "crack", "mist", "lend", "bk", "bstr", "stpr", "stps",
             "favd", "boxcnt", "boxbin", "balls", "vits", "money", "pots", "evst", "held", "mutms"
         }) {
      auto it = src.find(k);
      if (it != src.end()) dst[k] = it->second;
      else if (std::strcmp(k, "boxbin") == 0 && src.find("boxcnt") != src.end()) dst.erase(k);
    }
  }

  gDirty = true;
  flushLocked();
  return true;
}
