#include "mobile_core.h"
#include "mobile_sprites.h"
#include "Preferences.h"
#include "prefs_sync_merge.h"
#include "i18n.h"

#include <android/asset_manager_jni.h>
#include <cstring>
#include <jni.h>
#include <vector>

extern void wearSetAssetManager(AAssetManager *mgr);
extern void wearSetAudioCallback(void (*fn)(const int16_t *samples, int count));
extern void wearSetBatteryState(int percent, bool charging);

namespace {
JavaVM *gVm = nullptr;
jobject gEngineObj = nullptr;
jmethodID gPlayAudioMid = nullptr;

// CP437 0x80..0xFF -> Unicode codepoint so French/German accents never crash CheckJNI NewStringUTF
constexpr uint16_t CP437_HIGH[128] = {
    0x00C7, 0x00FC, 0x00E9, 0x00E2, 0x00E4, 0x00E0, 0x00E5, 0x00E7,
    0x00EA, 0x00EB, 0x00E8, 0x00EF, 0x00EE, 0x00EC, 0x00C4, 0x00C5,
    0x00C9, 0x00E6, 0x00C6, 0x00F4, 0x00F6, 0x00F2, 0x00FB, 0x00F9,
    0x00FF, 0x00D6, 0x00DC, 0x00A2, 0x00A3, 0x00A5, 0x20A7, 0x0192,
    0x00E1, 0x00ED, 0x00F3, 0x00FA, 0x00F1, 0x00D1, 0x00AA, 0x00BA,
    0x00BF, 0x2310, 0x00AC, 0x00BD, 0x00BC, 0x00A1, 0x00AB, 0x00BB,
    0x2591, 0x2592, 0x2593, 0x2502, 0x2524, 0x2561, 0x2562, 0x2556,
    0x2555, 0x2563, 0x2551, 0x2557, 0x255D, 0x255C, 0x255B, 0x2510,
    0x2514, 0x2534, 0x252C, 0x251C, 0x2500, 0x253C, 0x255E, 0x255F,
    0x255A, 0x2554, 0x2569, 0x2566, 0x2560, 0x2550, 0x256C, 0x2567,
    0x2568, 0x2564, 0x2565, 0x2559, 0x2558, 0x2552, 0x2553, 0x256B,
    0x256A, 0x2518, 0x250C, 0x2588, 0x2584, 0x258C, 0x2590, 0x2580,
    0x03B1, 0x00DF, 0x0393, 0x03C0, 0x03A3, 0x03C3, 0x00B5, 0x03C4,
    0x03A6, 0x0398, 0x03A9, 0x03B4, 0x221E, 0x03C6, 0x03B5, 0x2229,
    0x2261, 0x00B1, 0x2265, 0x2264, 0x2320, 0x2321, 0x00F7, 0x2248,
    0x00B0, 0x2219, 0x00B7, 0x221A, 0x207F, 0x00B2, 0x25A0, 0x00A0
};

jstring toJstring(JNIEnv *env, const char *s, bool forceUtf8) {
  if (!s) return env->NewStringUTF("");
  if (forceUtf8 || LANG_IS_CJK(gLang)) {
    return env->NewStringUTF(s);
  }
  size_t len = std::strlen(s);
  std::vector<jchar> utf16(len);
  for (size_t i = 0; i < len; i++) {
    uint8_t c = static_cast<uint8_t>(s[i]);
    utf16[i] = (c < 0x80) ? static_cast<jchar>(c) : static_cast<jchar>(CP437_HIGH[c - 0x80]);
  }
  return env->NewString(utf16.data(), static_cast<jsize>(len));
}

void onAudioPcm(const int16_t *samples, int count) {
  if (!gVm || !gEngineObj || !gPlayAudioMid || !samples || count <= 0) return;
  JNIEnv *env = nullptr;
  if (gVm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
  jshortArray arr = env->NewShortArray(count);
  if (!arr) return;
  env->SetShortArrayRegion(arr, 0, count, samples);
  env->CallVoidMethod(gEngineObj, gPlayAudioMid, arr);
  env->DeleteLocalRef(arr);
}
}  // namespace

extern "C" {

JNIEXPORT void JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeInit(
    JNIEnv *env, jobject thiz, jobject assetMgr, jstring filesDir) {
  env->GetJavaVM(&gVm);
  if (gEngineObj) env->DeleteGlobalRef(gEngineObj);
  gEngineObj = env->NewGlobalRef(thiz);
  jclass cls = env->GetObjectClass(thiz);
  gPlayAudioMid = env->GetMethodID(cls, "playPcmAudio", "([S)V");
  env->DeleteLocalRef(cls);

  wearSetAssetManager(AAssetManager_fromJava(env, assetMgr));
  wearSetAudioCallback(onAudioPcm);
  wearSetBatteryState(100, false);

  const char *dirStr = env->GetStringUTFChars(filesDir, nullptr);
  mobileInit(dirStr);
  env->ReleaseStringUTFChars(filesDir, dirStr);
}

JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativePause(JNIEnv *, jobject) { mobilePause(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeResume(JNIEnv *, jobject) { mobileResume(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeTick(JNIEnv *, jobject) { mobileTick(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeChooseStarter(JNIEnv *, jobject, jint dex) { mobileChooseStarter(static_cast<int16_t>(dex)); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeEggTap(JNIEnv *, jobject) { mobileEggTap(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeFeedBerry(JNIEnv *, jobject, jint color) { mobileFeedBerry(static_cast<uint8_t>(color)); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeFeedCandy(JNIEnv *, jobject) { mobileFeedCandy(); }
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeUseVitamin(JNIEnv *, jobject, jint kind) {
  return mobileUseVitamin(static_cast<uint8_t>(kind < 0 ? 0 : kind)) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativePlayQuick(JNIEnv *, jobject) { mobilePlayQuick(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativePlayBallResult(JNIEnv *, jobject, jint score) { mobilePlayBallResult(static_cast<uint16_t>(score < 0 ? 0 : score)); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeMemoryGameResult(JNIEnv *, jobject, jint matched, jboolean cleared) {
  mobileMemoryGameResult(static_cast<uint8_t>(matched < 0 ? 0 : matched), cleared == JNI_TRUE);
}
JNIEXPORT jint JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeTrainStrength(JNIEnv *, jobject, jint hits) { return static_cast<jint>(mobileTrainStrength(static_cast<uint16_t>(hits < 0 ? 0 : hits))); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeToggleSleep(JNIEnv *, jobject) { mobileToggleSleep(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeClean(JNIEnv *, jobject) { mobileClean(); }
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSweepPoop(JNIEnv *, jobject) { return mobileSweepPoop() ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeToggleFavorite(JNIEnv *, jobject, jint dex) {
  return mobileToggleFavorite(static_cast<int16_t>(dex)) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSwapWithBox(JNIEnv *, jobject, jint idx) {
  return mobileSwapWithBox(idx) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRemoveBoxSlot(JNIEnv *, jobject, jint idx) {
  return mobileRemoveBoxSlot(idx) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeApplyTrade(
    JNIEnv *env, jobject, jint slot, jint speciesId, jint ageMin, jboolean shiny,
    jint gAtk, jint gDef, jint gSpe, jint tAtk, jint tDef, jint tSpe,
    jint bond, jint medals, jstring nick) {
  const char *s = nick ? env->GetStringUTFChars(nick, nullptr) : "";
  bool ok = mobileApplyTrade(
      slot, static_cast<int16_t>(speciesId), static_cast<uint32_t>(ageMin < 0 ? 0 : ageMin),
      shiny == JNI_TRUE, static_cast<uint8_t>(gAtk), static_cast<uint8_t>(gDef), static_cast<uint8_t>(gSpe),
      static_cast<uint8_t>(tAtk), static_cast<uint8_t>(tDef), static_cast<uint8_t>(tSpe),
      static_cast<uint8_t>(bond), static_cast<uint16_t>(medals), s);
  if (nick) env->ReleaseStringUTFChars(nick, s);
  return ok ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jint JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetBoxCount(JNIEnv *, jobject) {
  return static_cast<jint>(mobileGetBoxCount());
}
JNIEXPORT jintArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetBoxSlot(JNIEnv *env, jobject, jint slot) {
  int32_t buf[11];
  if (!mobileFillBoxSlot(slot, buf)) return nullptr;
  jintArray arr = env->NewIntArray(11);
  if (arr) env->SetIntArrayRegion(arr, 0, 11, buf);
  return arr;
}
JNIEXPORT jstring JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetBoxNick(JNIEnv *env, jobject, jint slot) {
  return toJstring(env, mobileGetBoxNick(slot), false);
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeCaress(JNIEnv *, jobject) { mobileCaress(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeEvolve(JNIEnv *, jobject) { mobileEvolve(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeDeclineEvolve(JNIEnv *, jobject) { mobileDeclineEvolve(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeFarewell(JNIEnv *, jobject) { mobileFarewell(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeDeclineFarewell(JNIEnv *, jobject) { mobileDeclineFarewell(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRelease(JNIEnv *, jobject) { mobileRelease(); }
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRunaway(JNIEnv *, jobject) { mobileRunaway(); }

JNIEXPORT void JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRename(JNIEnv *env, jobject, jstring nick) {
  const char *s = nick ? env->GetStringUTFChars(nick, nullptr) : "";
  mobileRename(s);
  if (nick) env->ReleaseStringUTFChars(nick, s);
}

JNIEXPORT void JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSetOptions(JNIEnv *, jobject, jboolean stepsOn, jboolean notifsOn) {
  mobileSetOptions(stepsOn == JNI_TRUE, notifsOn == JNI_TRUE);
}

JNIEXPORT jbooleanArray JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetOptions(JNIEnv *env, jobject) {
  jbooleanArray arr = env->NewBooleanArray(2);
  if (!arr) return nullptr;
  jboolean vals[2] = {
      static_cast<jboolean>(mobileStepsEnabled() ? JNI_TRUE : JNI_FALSE),
      static_cast<jboolean>(mobileNotifsEnabled() ? JNI_TRUE : JNI_FALSE),
  };
  env->SetBooleanArrayRegion(arr, 0, 2, vals);
  return arr;
}

JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeAddSteps(JNIEnv *, jobject, jint delta) {
  if (delta > 0) mobileAddSteps(static_cast<uint32_t>(delta));
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSetAudio(JNIEnv *, jobject, jboolean enabled, jint vol) {
  mobileSetAudio(enabled == JNI_TRUE, static_cast<uint8_t>(vol < 0 ? 0 : vol));
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSetLang(JNIEnv *, jobject, jint lang) {
  mobileSetLang(static_cast<uint8_t>(lang < 0 ? 0 : lang));
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSetWeather(
    JNIEnv *, jobject, jint kind, jint tempF, jint sunriseMin, jint sunsetMin, jlong epochSec) {
  mobileSetWeather(
      static_cast<uint8_t>(kind < 0 ? 0 : kind),
      static_cast<int16_t>(tempF),
      static_cast<uint16_t>(sunriseMin < 0 ? 360 : sunriseMin),
      static_cast<uint16_t>(sunsetMin < 0 ? 1140 : sunsetMin),
      static_cast<uint32_t>(epochSec < 0 ? 0 : epochSec));
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeSetEggRegion(JNIEnv *, jobject, jint region) {
  mobileSetEggRegion(static_cast<uint8_t>(region < 0 ? 0 : region));
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeStartBattle(JNIEnv *, jobject) {
  return mobileStartBattle() ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeStartGymBattle(JNIEnv *, jobject, jint gymIdx) {
  return mobileStartGymBattle(gymIdx) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeCatchBattleFoe(JNIEnv *, jobject, jint ballKind) {
  return mobileCatchBattleFoe(ballKind) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeBattleAction(JNIEnv *, jobject, jint act) {
  mobileBattleAction(act);
}
JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeCloseBattle(JNIEnv *, jobject) {
  mobileCloseBattle();
}

JNIEXPORT jintArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetNotifSchedule(JNIEnv *env, jobject) {
  int32_t buf[6];
  mobileGetNotifSchedule(buf);
  jintArray arr = env->NewIntArray(6);
  if (arr) env->SetIntArrayRegion(arr, 0, 6, buf);
  return arr;
}

JNIEXPORT jintArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetPetState(JNIEnv *env, jobject) {
  int32_t buf[82];
  mobileFillPetState(buf);
  jintArray arr = env->NewIntArray(82);
  if (arr) env->SetIntArrayRegion(arr, 0, 82, buf);
  return arr;
}

JNIEXPORT jintArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetBattleState(JNIEnv *env, jobject) {
  int32_t buf[38];
  mobileFillBattleState(buf);
  jintArray arr = env->NewIntArray(38);
  if (arr) env->SetIntArrayRegion(arr, 0, 38, buf);
  return arr;
}

JNIEXPORT jintArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetDexSummary(JNIEnv *env, jobject) {
  int32_t buf[386];
  mobileFillDexSummary(buf);
  jintArray arr = env->NewIntArray(386);
  if (arr) env->SetIntArrayRegion(arr, 0, 386, buf);
  return arr;
}

JNIEXPORT jintArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetDexDetail(JNIEnv *env, jobject, jint dex) {
  int32_t buf[12];
  mobileFillDexDetail(static_cast<int16_t>(dex), buf);
  jintArray arr = env->NewIntArray(12);
  if (arr) env->SetIntArrayRegion(arr, 0, 12, buf);
  return arr;
}

JNIEXPORT jstring JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetPetName(JNIEnv *env, jobject) {
  return toJstring(env, mobilePetDisplayName(), false);
}
JNIEXPORT jstring JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetSpeciesName(JNIEnv *env, jobject, jint dex) {
  return toJstring(env, mobileSpeciesDisplayName(static_cast<int16_t>(dex)), false);
}
JNIEXPORT jstring JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetStatusText(JNIEnv *env, jobject) {
  return toJstring(env, mobileStatusText(), false);
}
JNIEXPORT jstring JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetBattleLog(JNIEnv *env, jobject) {
  return toJstring(env, mobileBattleLog(), false);
}
JNIEXPORT jstring JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetNewMedalName(JNIEnv *env, jobject) {
  return toJstring(env, mobileNewMedalName(), false);
}

JNIEXPORT jintArray JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRenderActiveSprite(JNIEnv *env, jobject, jint actId, jint timeMs, jint size) {
  if (size <= 8 || size > 256) return nullptr;
  std::vector<uint32_t> buf(static_cast<size_t>(size) * size);
  if (!mobileRenderActiveSprite(actId, static_cast<uint32_t>(timeMs), buf.data(), size)) return nullptr;
  jintArray arr = env->NewIntArray(size * size);
  if (arr) env->SetIntArrayRegion(arr, 0, size * size, reinterpret_cast<const jint *>(buf.data()));
  return arr;
}

JNIEXPORT jintArray JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRenderFoeSprite(JNIEnv *env, jobject, jint actId, jint timeMs, jint size) {
  if (size <= 8 || size > 256) return nullptr;
  std::vector<uint32_t> buf(static_cast<size_t>(size) * size);
  if (!mobileRenderFoeSprite(actId, static_cast<uint32_t>(timeMs), buf.data(), size)) return nullptr;
  jintArray arr = env->NewIntArray(size * size);
  if (arr) env->SetIntArrayRegion(arr, 0, size * size, reinterpret_cast<const jint *>(buf.data()));
  return arr;
}

JNIEXPORT jintArray JNICALL
Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRenderDexSprite(JNIEnv *env, jobject, jint dex, jboolean shiny, jboolean silhouette, jint size) {
  if (size <= 8 || size > 256) return nullptr;
  std::vector<uint32_t> buf(static_cast<size_t>(size) * size);
  if (!mobileRenderDexSprite(static_cast<int16_t>(dex), shiny == JNI_TRUE, silhouette == JNI_TRUE, buf.data(), size)) return nullptr;
  jintArray arr = env->NewIntArray(size * size);
  if (arr) env->SetIntArrayRegion(arr, 0, size * size, reinterpret_cast<const jint *>(buf.data()));
  return arr;
}

JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeRecordLinkBattleResult(JNIEnv *, jobject, jboolean won) {
  mobileRecordLinkBattleResult(won == JNI_TRUE);
}

JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativePlaySfx(JNIEnv *, jobject, jint id) {
  mobilePlaySfx(id);
}

JNIEXPORT jbyteArray JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeExportSave(JNIEnv *env, jobject) {
  std::vector<uint8_t> blob = mobileExportSave();
  if (blob.empty()) return nullptr;
  jbyteArray arr = env->NewByteArray(static_cast<jsize>(blob.size()));
  if (arr) env->SetByteArrayRegion(arr, 0, static_cast<jsize>(blob.size()), reinterpret_cast<const jbyte *>(blob.data()));
  return arr;
}

JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeMergeSave(JNIEnv *env, jobject, jbyteArray data, jboolean remoteIsNewer) {
  if (!data) return JNI_FALSE;
  jsize len = env->GetArrayLength(data);
  if (len <= 0) return JNI_FALSE;
  jbyte *ptr = env->GetByteArrayElements(data, nullptr);
  bool ok = mobileMergeRemoteSave(reinterpret_cast<const uint8_t *>(ptr), static_cast<size_t>(len), remoteIsNewer == JNI_TRUE);
  env->ReleaseByteArrayElements(data, ptr, JNI_ABORT);
  return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeMergeSaveToDir(
    JNIEnv *env, jobject, jstring filesDir, jbyteArray data, jboolean remoteIsNewer) {
  if (!filesDir || !data) return JNI_FALSE;
  const char *dir = env->GetStringUTFChars(filesDir, nullptr);
  wearPrefsSetDir(dir);
  env->ReleaseStringUTFChars(filesDir, dir);
  jsize len = env->GetArrayLength(data);
  if (len <= 0) return JNI_FALSE;
  jbyte *ptr = env->GetByteArrayElements(data, nullptr);
  bool ok = wearPrefsMergeBlob(reinterpret_cast<const uint8_t *>(ptr), static_cast<size_t>(len), remoteIsNewer == JNI_TRUE);
  env->ReleaseByteArrayElements(data, ptr, JNI_ABORT);
  return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeGetMutatedMs(JNIEnv *, jobject) {
  return static_cast<jlong>(mobileGetMutatedMs());
}

JNIEXPORT void JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeReloadFromDisk(JNIEnv *, jobject) {
  mobileReloadFromDisk();
}

JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeBuyMartItem(JNIEnv *, jobject, jint id) {
  return mobileBuyMartItem(id) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeEquipHeldItem(JNIEnv *, jobject, jint item) {
  return mobileEquipHeldItem(item) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeUseEvoItem(JNIEnv *, jobject, jint item) {
  return mobileUseEvoItem(item) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeStartEliteFour(JNIEnv *, jobject, jint region) {
  return mobileStartEliteFour(region) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jboolean JNICALL Java_com_tamapoke_mobile_engine_TamaPokeEngine_nativeAdvanceEliteFour(JNIEnv *, jobject) {
  return mobileAdvanceEliteFour() ? JNI_TRUE : JNI_FALSE;
}

}  // extern "C"
