#include "Arduino_GFX_Library.h"
#include "Preferences.h"
#include "prefs_sync_merge.h"
#include "wear_bridge.h"

#include <android/asset_manager_jni.h>
#include <android/bitmap.h>
#include <cstring>
#include <jni.h>

extern void wearSetAssetManager(AAssetManager *mgr);
extern void wearSetAudioCallback(void (*fn)(const int16_t *samples, int count));
extern void wearSetBatteryState(int percent, bool charging);

namespace {
JavaVM *gVm = nullptr;
jobject gActivity = nullptr;
jmethodID gPlayAudioMid = nullptr;
jmethodID gRasterTextMid = nullptr;
jmethodID gToggleReqMid = nullptr;

JNIEnv *getEnv() {
  if (!gVm) return nullptr;
  JNIEnv *env = nullptr;
  if (gVm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) return nullptr;
  return env;
}

void onToggleRequest(int feature, bool enable) {
  JNIEnv *env = getEnv();
  if (!env || !gActivity || !gToggleReqMid) return;
  env->CallVoidMethod(gActivity, gToggleReqMid, static_cast<jint>(feature), enable ? JNI_TRUE : JNI_FALSE);
}

void onAudioPcm(const int16_t *samples, int count) {
  JNIEnv *env = getEnv();
  if (!env || !gActivity || !gPlayAudioMid || count <= 0) return;
  jshortArray arr = env->NewShortArray(count);
  if (!arr) return;
  env->SetShortArrayRegion(arr, 0, count, samples);
  env->CallVoidMethod(gActivity, gPlayAudioMid, arr);
  env->DeleteLocalRef(arr);
}

void onUtf8Measure(const char *utf8, uint8_t size, int16_t *y1, uint16_t *w, uint16_t *h) {
  JNIEnv *env = getEnv();
  if (!env || !gActivity || !gRasterTextMid || !utf8) return;
  jstring js = env->NewStringUTF(utf8);
  if (!js) return;
  auto arr = static_cast<jintArray>(env->CallObjectMethod(gActivity, gRasterTextMid, js, static_cast<jint>(size), JNI_FALSE));
  env->DeleteLocalRef(js);
  if (!arr) return;
  if (env->GetArrayLength(arr) >= 3) {
    jint hdr[3] = {0, 0, 0};
    env->GetIntArrayRegion(arr, 0, 3, hdr);
    *w = static_cast<uint16_t>(hdr[0] > 0 ? hdr[0] : 0);
    *h = static_cast<uint16_t>(hdr[1] > 0 ? hdr[1] : 0);
    *y1 = static_cast<int16_t>(hdr[2]);
  }
  env->DeleteLocalRef(arr);
}

int16_t onUtf8Draw(const char *utf8, int16_t x, int16_t y, uint8_t size, uint16_t color,
                   uint16_t *buf, int16_t bufW, int16_t bufH) {
  JNIEnv *env = getEnv();
  if (!env || !gActivity || !gRasterTextMid || !utf8) return x;
  jstring js = env->NewStringUTF(utf8);
  if (!js) return x;
  auto arr = static_cast<jintArray>(env->CallObjectMethod(gActivity, gRasterTextMid, js, static_cast<jint>(size), JNI_TRUE));
  env->DeleteLocalRef(js);
  if (!arr) return x;
  jsize len = env->GetArrayLength(arr);
  if (len < 3) { env->DeleteLocalRef(arr); return x; }
  jint *elems = env->GetIntArrayElements(arr, nullptr);
  int tw = elems[0], th = elems[1], y1 = elems[2];
  if (tw > 0 && th > 0 && len >= 3 + tw * th) {
    int yTop = y + y1;
    for (int row = 0; row < th; row++) {
      int py = yTop + row;
      if (py < 0 || py >= bufH) continue;
      for (int col = 0; col < tw; col++) {
        int px = x + col;
        if (px < 0 || px >= bufW) continue;
        if (elems[3 + row * tw + col] >= 96) {
          buf[static_cast<size_t>(py) * bufW + px] = color;
        }
      }
    }
  }
  env->ReleaseIntArrayElements(arr, elems, JNI_ABORT);
  env->DeleteLocalRef(arr);
  return static_cast<int16_t>(x + tw);
}
}  // namespace

extern "C" {

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeInit(JNIEnv *env, jobject thiz, jobject assetMgr, jstring filesDir) {
  env->GetJavaVM(&gVm);
  if (gActivity) env->DeleteGlobalRef(gActivity);
  gActivity = env->NewGlobalRef(thiz);
  jclass cls = env->GetObjectClass(thiz);
  gPlayAudioMid = env->GetMethodID(cls, "playPcmAudio", "([S)V");
  gRasterTextMid = env->GetMethodID(cls, "rasterizeUtf8Text", "(Ljava/lang/String;IZ)[I");
  gToggleReqMid = env->GetMethodID(cls, "onWearToggleRequested", "(IZ)V");
  env->DeleteLocalRef(cls);

  wearSetAssetManager(AAssetManager_fromJava(env, assetMgr));
  wearSetAudioCallback(onAudioPcm);
  wearSetToggleRequestCallback(onToggleRequest);
  WearUtf8TextHooks textHooks{onUtf8Measure, onUtf8Draw};
  wearSetUtf8TextHooks(textHooks);

  const char *dirStr = env->GetStringUTFChars(filesDir, nullptr);
  wearCoreInit(dirStr, nullptr);
  env->ReleaseStringUTFChars(filesDir, dirStr);
}

JNIEXPORT jboolean JNICALL
Java_com_tamapoke_watch_MainActivity_nativeStep(JNIEnv *env, jobject, jobject bitmap) {
  if (!wearCoreStep()) return JNI_FALSE;
  const uint16_t *fb = wearCoreFramebuffer();
  if (!fb) return JNI_FALSE;
  AndroidBitmapInfo info{};
  if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS) return JNI_FALSE;
  void *pixels = nullptr;
  if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS || !pixels) return JNI_FALSE;
  const int w = wearCoreWidth(), h = wearCoreHeight();
  const int copyW = static_cast<int>(info.width) < w ? static_cast<int>(info.width) : w;
  const int copyH = static_cast<int>(info.height) < h ? static_cast<int>(info.height) : h;
  auto *dstBytes = static_cast<uint8_t *>(pixels);
  for (int row = 0; row < copyH; row++) {
    std::memcpy(dstBytes + static_cast<size_t>(row) * info.stride,
                fb + static_cast<size_t>(row) * w,
                static_cast<size_t>(copyW) * sizeof(uint16_t));
  }
  AndroidBitmap_unlockPixels(env, bitmap);
  return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeTouch(JNIEnv *, jobject, jint action, jint x, jint y) {
  wearCoreTouch(action, static_cast<int16_t>(x), static_cast<int16_t>(y));
}

JNIEXPORT jboolean JNICALL
Java_com_tamapoke_watch_MainActivity_nativeBackPressed(JNIEnv *, jobject) {
  return wearCoreBackPressed() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeRotary(JNIEnv *, jobject, jint delta) {
  wearCoreRotary(delta);
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeOnPause(JNIEnv *, jobject) {
  wearCorePause();
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeOnResume(JNIEnv *, jobject) {
  wearCoreResume();
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeSetBattery(JNIEnv *, jobject, jint percent, jboolean charging) {
  wearSetBatteryState(percent, charging == JNI_TRUE);
}

JNIEXPORT jbooleanArray JNICALL
Java_com_tamapoke_watch_MainActivity_nativeGetWearOptions(JNIEnv *env, jobject) {
  jbooleanArray arr = env->NewBooleanArray(2);
  if (!arr) return nullptr;
  jboolean vals[2] = {
      static_cast<jboolean>(wearStepsEnabled() ? JNI_TRUE : JNI_FALSE),
      static_cast<jboolean>(wearNotifsEnabled() ? JNI_TRUE : JNI_FALSE),
  };
  env->SetBooleanArrayRegion(arr, 0, 2, vals);
  return arr;
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeSetWearOptions(JNIEnv *, jobject, jboolean stepsOn, jboolean notifsOn) {
  wearCoreSetOptions(stepsOn == JNI_TRUE, notifsOn == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeAddSteps(JNIEnv *, jobject, jint delta) {
  if (delta > 0) wearCoreAddSteps(static_cast<uint32_t>(delta));
}

JNIEXPORT jintArray JNICALL
Java_com_tamapoke_watch_MainActivity_nativeGetNotifSchedule(JNIEnv *env, jobject) {
  WearNotifSnapshot snap{};
  wearCoreGetNotifSnapshot(&snap);
  jintArray arr = env->NewIntArray(6);
  if (!arr) return nullptr;
  jint vals[6] = {
      snap.notifsEnabled ? 1 : 0,
      snap.minutesToCare,
      snap.minutesToRested,
      snap.minutesToEvolve,
      snap.minutesToFarewell,
      snap.minutesToHatch,
  };
  env->SetIntArrayRegion(arr, 0, 6, vals);
  return arr;
}

JNIEXPORT jstring JNICALL
Java_com_tamapoke_watch_MainActivity_nativeGetPetName(JNIEnv *env, jobject) {
  WearNotifSnapshot snap{};
  wearCoreGetNotifSnapshot(&snap);
  return env->NewStringUTF(snap.petName);
}

JNIEXPORT jintArray JNICALL
Java_com_tamapoke_watch_MainActivity_nativeGetComplicationSnapshot(JNIEnv *env, jobject) {
  WearComplicationSnapshot snap{};
  wearCoreGetComplicationSnapshot(&snap);
  jintArray arr = env->NewIntArray(11);
  if (!arr) return nullptr;
  jint vals[11] = {
      snap.speciesId,
      snap.level,
      snap.fullness,
      snap.joy,
      snap.energy,
      snap.hygiene,
      snap.eggCracks,
      snap.flags,
      snap.ageMinutes,
      snap.evolveTargetAgeMin,
      snap.stepsToday,
  };
  env->SetIntArrayRegion(arr, 0, 11, vals);
  return arr;
}

JNIEXPORT jintArray JNICALL
Java_com_tamapoke_watch_MainActivity_nativeRenderPetIcon(JNIEnv *env, jobject, jint size) {
  if (size <= 8 || size > 128) return nullptr;
  const int count = size * size;
  auto *buf = new uint32_t[count];
  bool ok = wearCoreRenderPetIcon(buf, size);
  if (!ok) {
    delete[] buf;
    return nullptr;
  }
  jintArray arr = env->NewIntArray(count);
  if (arr) {
    env->SetIntArrayRegion(arr, 0, count, reinterpret_cast<const jint *>(buf));
  }
  delete[] buf;
  return arr;
}

JNIEXPORT jbyteArray JNICALL
Java_com_tamapoke_watch_MainActivity_nativeExportSave(JNIEnv *env, jobject) {
  std::vector<uint8_t> blob = wearCoreExportSave();
  if (blob.empty()) return nullptr;
  jbyteArray arr = env->NewByteArray(static_cast<jsize>(blob.size()));
  if (arr) env->SetByteArrayRegion(arr, 0, static_cast<jsize>(blob.size()), reinterpret_cast<const jbyte *>(blob.data()));
  return arr;
}

JNIEXPORT jboolean JNICALL
Java_com_tamapoke_watch_MainActivity_nativeMergeSave(JNIEnv *env, jobject, jbyteArray data, jboolean remoteIsNewer) {
  if (!data) return JNI_FALSE;
  jsize len = env->GetArrayLength(data);
  if (len <= 0) return JNI_FALSE;
  jbyte *ptr = env->GetByteArrayElements(data, nullptr);
  bool ok = wearCoreMergeRemoteSave(reinterpret_cast<const uint8_t *>(ptr), static_cast<size_t>(len), remoteIsNewer == JNI_TRUE);
  env->ReleaseByteArrayElements(data, ptr, JNI_ABORT);
  return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tamapoke_watch_MainActivity_nativeReloadFromDisk(JNIEnv *, jobject) {
  wearCoreReloadFromDisk();
}

JNIEXPORT jlong JNICALL
Java_com_tamapoke_watch_MainActivity_nativeGetMutatedMs(JNIEnv *, jobject) {
  return static_cast<jlong>(wearCoreGetMutatedMs());
}

JNIEXPORT jboolean JNICALL
Java_com_tamapoke_watch_WearSyncClient_nativeMergeSaveToDir(
    JNIEnv *env, jclass, jstring filesDir, jbyteArray data, jboolean remoteIsNewer) {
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

}  // extern "C"
