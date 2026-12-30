# PROJECT.md — Trinetra architecture & context (paste into new chats with AIMEMORY.md)

## Identity

- App: Trinetra — multicam live streaming & switching for spiritual/event live streaming
- Package: com.trinetra.live · free, GNU GPLv3 (or later), no subscriptions
- Dev: OPPO K13 5G (SD 6 Gen 4, 8 GB RAM, ARM64) · Acode · Termux (OpenJDK 17 + native aapt2)
- GitHub push only after a clean local build.

## Versioning rule (STRICT)

- versionCode +1 every build/fix. Current: versionCode 6, versionName "v0.2.0".
- v0.1.x P1, v0.2.x P2, v0.3.x P3, v0.4.x P4, v1.0.0 final. Bump on every code output.
- APK copy includes version; MainActivity shows BuildConfig.VERSION_NAME.

## Termux command rule (STRICT)

- Q&A: no commands. Code: build + git add/commit/push only. gh release ONLY verified milestones.
- New/deleted files: start with mkdir -p + touch / rm skeleton block.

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

## Streaming engine (YouTube)

- GenericStream + SurfaceView + startPreview(autoHandle=true) + release() in onDestroy.
- prepareVideo(1920,1080,4500*1024,rotation=90); prepareAudio(44100,true,128*1024).
- switch/tapToFocus/enableAutoFocus via (videoSource as Camera2Source).
- Background/screen-off: StreamService FGS camera|microphone; notif permission up-front + re-post on grant.
- NO OAuth: raw RTMPS + stream key; Studio Auto-start/Auto-stop; Unlisted tests.

## Phase 2 local multi-cam transport (KEY DECISION)

- Constraint: only ONE external video dep (RootEncoder) + standard AndroidX/WebRTC. NO RTMP/RTSP server dep.
- Step 1: sender = platform Camera1 NV21 -> YuvImage JPEG -> embedded MJPEG HTTP (ServerSocket:8080).
  director = WebView <img src=http://ip:8080/> (usesCleartextTraffic=true). Manual IP. Zero new deps.
- Step 2 (next): NSD/mDNS auto-discovery + multi-camera grid. Step 3: orientation/quality + mix into RootEncoder.
- WebRTC reserved as future low-latency upgrade (allowed by constraint).

## Splash (v0.1.2)

- v31 system splash #000000 + transparent icon; AuraBlinkView 2100ms (rise/blink/slide/650ms hold);
  SplashActivity 240ms view fade then Main fade_in; optional res/raw/trinetra_intro.wav via getIdentifier.

## Folder tree (Phase 2 Step 1)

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
│ ├── CameraSenderActivity.kt, DirectorActivity.kt
│ ├── net/NetUtil.kt
│ └── ui/AuraBlinkView.kt
└── res/
├── anim/{tn_fade_in,tn_fade_out}.xml
├── drawable/{ic_trinetra_eye,ic_launcher_foreground,ic_stat_live,bg_panel,
│ bg_button_saffron,bg_button_outline,bg_input,bg_badge_live}.xml
├── font/poppins_{regular,medium,semibold,bold}.ttf
├── layout/{activity_splash,activity_main,activity_stream,activity_camera_sender,activity_director}.xml
├── mipmap-anydpi/ic_launcher.xml, mipmap-anydpi-v26/ic_launcher.xml
├── raw/trinetra_intro.wav
├── values/{colors,strings,themes}.xml
└── values-v31/themes.xml

## Roadmap

- Phase 1 + 1.5 DONE+verified (splash, 1080p RTMP, FGS, notification, icons, sound, versioning, repo).
- Phase 2 Step 1 delivered (MJPEG manual-IP link). Step 2 NSD+grid. Step 3 mix/orientation.
- Phase 3: live switching, primary audio lock, overlays.
- Phase 4: PiP + thermal optimization.

## Licensing

GPLv3(or later) Trinetra; RootEncoder Apache-2.0 (compatible); Poppins SIL OFL 1.1.
