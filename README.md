# Trinetra

Free, open-source (GNU GPLv3), subscription-free Android multicam live streaming & switching app —
for spiritual gatherings, satsangs, kirtans and community events.

- 100% Kotlin + traditional Android XML Views (no Jetpack Compose)
- Obsidian dark UI #0B0D10 · Sacred Saffron #FF6B00 · crisp white #FFFFFF
- Seamless AMOLED-black "Aura Blink" splash (2.1 s, optional intro sound)
- Brand font: Poppins (OFL, Devanagari + Latin)
- Single video engine: RootEncoder 2.8.2 (Apache-2.0, via JitPack)
- NO Google login / OAuth / YouTube API — raw RTMPS + stream key only
- Background & screen-off streaming via foreground service + notification
- Multi-phone cameras over Wi-Fi/hotspot: auto-discovery (mDNS) + 2x2 director grid, zero extra deps
- No ads, no accounts, no telemetry, no paywalls. Developed entirely on a phone (Termux + Acode).

## Roadmap

| Phase | Scope                                                                   |
| ----- | ----------------------------------------------------------------------- |
| 1     | Termux build + splash + single-camera YouTube RTMP + background service |
| 2     | Multi-phone camera link: MJPEG + NSD discovery + 2x2 grid (mixing next) |
| 3     | Live switching, primary audio lock & overlays                           |
| 4     | PiP & thermal optimization                                              |

## Build in Termux (ARM64, no PC)

Environment: OPPO K13 5G (8 GB RAM), OpenJDK 17, Gradle 8.10.2, AGP 8.7.3, Kotlin 2.2.20,
compileSdk 35, targetSdk 34, build-tools 34.0.0.

### 1. Toolchain

    pkg update -y && pkg upgrade -y
    pkg install -y openjdk-17 gradle aapt aapt2 apksigner android-tools wget unzip git gh

### 2. Java 17

    export JAVA_HOME="/data/data/com.termux/files/usr/lib/jvm/java-17-openjdk"
    export PATH="$JAVA_HOME/bin:$PATH"

### 3. Android SDK (platforms 34 AND 35)

    mkdir -p ~/android-sdk/cmdline-tools && cd ~/android-sdk/cmdline-tools
    wget https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O tools.zip
    unzip -o tools.zip && rm -rf latest && mv cmdline-tools latest
    export ANDROID_HOME="$HOME/android-sdk"
    yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" --licenses
    "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" "platforms;android-34" "platforms;android-35" "build-tools;34.0.0"

### 4. Fonts (Poppins, OFL)

    cd ~/Trinetra && mkdir -p app/src/main/res/font licenses
    BASE="https://raw.githubusercontent.com/google/fonts/main/ofl/poppins"
    wget -O app/src/main/res/font/poppins_regular.ttf  "$BASE/Poppins-Regular.ttf"
    wget -O app/src/main/res/font/poppins_medium.ttf   "$BASE/Poppins-Medium.ttf"
    wget -O app/src/main/res/font/poppins_semibold.ttf "$BASE/Poppins-SemiBold.ttf"
    wget -O app/src/main/res/font/poppins_bold.ttf     "$BASE/Poppins-Bold.ttf"
    wget -O licenses/Poppins-OFL.txt                   "$BASE/OFL.txt"

### 5. Build + install

    termux-wake-lock
    ./gradlew assembleDebug
    termux-setup-storage
    cp app/build/outputs/apk/debug/app-debug.apk ~/storage/shared/Download/Trinetra-v0.2.2.apk

## Multi-phone cameras (Phase 2)

Same Wi-Fi/hotspot, same app version on all phones.
Sender phones: CAMERA MODE -> shows "DISCOVERABLE: Trinetra-...".
Director phone: DIRECTOR -> SCAN FOR CAMERAS -> tap a discovered chip -> feed appears in the 2x2 grid
(up to 4). ✕ removes a feed. Manual IP + ADD works as fallback if a hotspot blocks mDNS.

## Going live (YouTube) — no login needed

Studio (desktop mode) -> Go Live -> Unlisted + Auto-start/Auto-stop -> copy key ->
rtmps://a.rtmps.youtube.com/live2/YOUR_KEY -> START LIVE. 1080p30 portrait ~4.5 Mbps + 128 kbps AAC.
Tap preview to focus. Stream continues in background / screen-off. Treat the key like a password.

## Versioning

versionCode +1 per build; v0.1.x P1 ... v1.0.0 final. Shown bottom-corner in app.

## License

Copyright (C) 2026 Trinetra contributors. GNU GPLv3 (or later) — see LICENSE.
RootEncoder Apache-2.0 (GPLv3-compatible). Poppins SIL OFL 1.1 — see licenses/Poppins-OFL.txt.
