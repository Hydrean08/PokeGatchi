cmake_minimum_required(VERSION 3.22.1)
project(tamapoke_mobile LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(SHARED_SHIM "${CMAKE_CURRENT_SOURCE_DIR}/../../../../app/src/main/cpp/wear_shim")
set(SHARED_CORE "${CMAKE_CURRENT_SOURCE_DIR}/../../../../app/src/main/cpp/tamapoke")

add_library(tamapoke_mobile SHARED
    mobile_core.cpp
    mobile_sprites.cpp
    mobile_jni.cpp
    ${SHARED_SHIM}/arduino_wear.cpp
    ${SHARED_SHIM}/prefs_store_wear.cpp
    ${SHARED_SHIM}/prefs_sync_merge.cpp
    ${SHARED_SHIM}/preferences_wear.cpp
    ${SHARED_SHIM}/sdmon_wear.cpp
    ${SHARED_SHIM}/sdmon_thumbs_wear.cpp
    ${SHARED_SHIM}/rtcbat_wear.cpp
    ${SHARED_SHIM}/audio_wear.cpp
    ${SHARED_CORE}/pet.cpp
    ${SHARED_CORE}/battle.cpp
    ${SHARED_CORE}/i18n.cpp
)

target_include_directories(tamapoke_mobile PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${SHARED_SHIM}
    ${SHARED_CORE}
)

target_compile_definitions(tamapoke_mobile PRIVATE
    BOARD_WEAR_OS=1
    BOARD_AMOLED_175C=0
)

target_link_libraries(tamapoke_mobile
    android
    log
)
