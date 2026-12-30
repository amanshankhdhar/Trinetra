# PROJECT.md — Trinetra architecture & context (paste into new chats with AIMEMORY.md)

## Identity

- App: Trinetra — multicam live streaming & switching for spiritual/event live streaming
- Package: com.trinetra.live · free, GNU GPLv3 (or later), no subscriptions
- Dev: OPPO K13 5G (SD 6 Gen 4, 8 GB RAM, ARM64) · Acode · Termux (OpenJDK 17 + native aapt2)
- GitHub push only after a clean local build.

## Versioning rule (STRICT)

- versionCode +1 on EVERY build/fix. Current: versionCode 5, versionName "v0.1.2-polish".
- versionName: v0.1.x Phase 1, v0.2.x Phase 2, v0.3.x Phase 3, v0.4.x Phase 4, v1.0.0 final.
- Always bump versionCode+versionName in app/build.gradle on any code output.
- APK copy command includes version: Trinetra-<versionName>.apk.
- MainActivity shows BuildConfig.VERSION_NAME bottom-corner (buildConfig true).

## Termux command rule (STRICT)

- Q&A / ideas: NO commands.
- Code changes: concise build + git add/commit/push block only.
- gh release create ONLY on completed+verified milestones.
- New/deleted files: start with Termux mkdir -p + touch / rm skeleton block.

## Verified version matrix

| Component            | Version                                        |
| -------------------- | ---------------------------------------------- |
| Gradle wrapper       | 8.10.2                                         |
| AGP                  | 8.7.3                                          |
| Kotlin               | 2.2.20                                         |
| compileSdk           | 35                                             |
| targetSdk            | 34                                             |
| minSdk               | 24                                             |
| buildToolsVersion    | 34.0.0                                         |
| SDK platforms        | android-34 + android-35                        |
| Termux aapt2         | 2.20-android-16.0.0_r4                         |
| core-ktx / appcompat | 1.13.1 / 1.7.0                                 |
| RootEncoder          | com.github.pedroSG94.RootEncoder:library:2.8.2 |
| Font                 | Poppins (OFL 1.1) res/font                     |

## Streaming engine

- GenericStream + plain SurfaceView + startPreview(autoHandle=true) + release() in onDestroy.
- prepareVideo(1920,1080,4500*1024, rotation=90); prepareAudio(44100,true,128*1024).
- switchCamera/tapToFocus/enableAutoFocus via (videoSource as Camera2Source).
- Background/screen-off: StreamService (foreground camera|microphone) started while foreground;
  no stopStream in onStop; notification permission up-front + re-posted on grant; STOP via broadcast.
- NO OAuth/YouTube API: raw RTMPS + stream key; Studio Auto-start/Auto-stop; Unlisted for tests.

## Splash (v0.1.2-polish)

- Android 12+ system splash: #000000 background + @android:color/transparent icon (no icon flash/jump).
- AuraBlinkView 2100 ms on #000000: energy rise+grid 0-450; blink snap+shockwave 450-850;
  eye slide-left + wordmark to 1.0 alpha 850-1450; 650 ms hold 1450-2100.
- SplashActivity: after 2100 ms, 240 ms view fade then MainActivity fade_in (no ghost).
- Optional intro res/raw/trinetra_intro.wav (~1.8 s, impact 0.45 s, sub-bass + temple bell) via getIdentifier.
- Icon geometry unified: stroke ~1/30 eye width; diamond 0.80/0.62 of lens apex; halo 1.6x @22% alpha.

## Folder tree (Phase 1.5)

Trinetra/
├── LICENSE, README.md, PROJECT.md, AIMEMORY.md, .gitignore
├── licenses/Poppins-OFL.txt
├── settings.gradle, build.gradle, gradle.properties, local.properties
├── gradlew, gradle/wrapper/{gradle-wrapper.jar, gradle-wrapper.properties}
└── app/
├── build.gradle
└── src/main/
├── AndroidManifest.xml
├── java/com/trinetra/live/
│ ├── SplashActivity.kt, MainActivity.kt, StreamActivity.kt, StreamService.kt
│ └── ui/AuraBlinkView.kt
└── res/
├── anim/{tn_fade_in,tn_fade_out}.xml
├── drawable/{ic_trinetra_eye,ic_launcher_foreground,ic_stat_live,bg_panel,
│ bg_button_saffron,bg_button_outline,bg_input,bg_badge_live}.xml
├── font/poppins_{regular,medium,semibold,bold}.ttf
├── layout/{activity_splash,activity_main,activity_stream}.xml
├── mipmap-anydpi/ic_launcher.xml, mipmap-anydpi-v26/ic_launcher.xml
├── raw/trinetra_intro.wav (optional, generated)
├── values/{colors,strings,themes}.xml
└── values-v31/themes.xml

## Roadmap

- Phase 1 DONE+verified (splash, 1080p RTMP, FGS background, notification).
- Phase 1.5 (this): seamless black splash + 2.1s hold + unified icons + intro sound + versioning + repo.
- Phase 2: Wi-Fi/hotspot multi-phone camera receiver (sender + NSD discovery).
- Phase 3: live switching, primary audio lock, overlays.
- Phase 4: PiP + thermal optimization.

## Licensing

GPLv3(or later) Trinetra; RootEncoder Apache-2.0 (compatible); Poppins SIL OFL 1.1.
