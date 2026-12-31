# PROJECT.md — Trinetra architecture & context (paste into new chats with AIMEMORY.md)

## Identity

- App: Trinetra — multicam live streaming & switching for spiritual/event live streaming
- Package: com.trinetra.live · free, GNU GPLv3 (or later), no subscriptions
- Dev: OPPO K13 5G (SD 6 Gen 4, 8 GB RAM, ARM64) · Acode · Termux (OpenJDK 17 + native aapt2)
- GitHub push only after a clean local build.

## Versioning rule (STRICT)

- versionCode +1 every build/fix. Current: versionCode 8, versionName "v0.2.2".
- v0.1.x P1, v0.2.x P2, v0.3.x P3, v0.4.x P4, v1.0.0 final. Bump on every code output.
- APK copy includes version; MainActivity shows BuildConfig.VERSION_NAME bottom-corner.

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

## YouTube engine (Phase 1, verified)

- GenericStream + SurfaceView + startPreview(autoHandle=true) + release() in onDestroy.
- prepareVideo(1920,1080,4500*1024, rotation=90); prepareAudio(44100,true,128*1024).
- switch/tapToFocus/enableAutoFocus via (videoSource as Camera2Source); setReTries+reTry reconnect.
- StreamService FGS camera|microphone (background/screen-off); notif permission up-front + re-post on grant.
- NO OAuth: raw RTMPS + stream key; Studio Auto-start/Auto-stop; Unlisted tests.

## Phase 2 local multi-cam (zero new deps)

- Transport: sender Camera1 NV21 -> YuvImage JPEG(q60, ~15fps, 640x480) -> MJPEG HTTP ServerSocket:8080.
- Director: WebView <img> per feed; mixedContentMode ALWAYS_ALLOW + same-origin baseUrl + cleartext manifest;
  normalize() accepts IP / IP:PORT / http:// (never doubles port).
- Step 2 (v0.2.2): NSD/mDNS. Sender NsdAdvertiser registers _trinetra._tcp. (unique name w/ random suffix).
  Director NsdScanner: discoverServices + single-resolve queue + WifiManager.MulticastLock; chips -> tap adds feed.
  2x2 grid (4 cells), per-feed name label + ✕ remove; manual ADD fallback (some hotspots block multicast).
- Step 3 next: orientation/quality + mix feeds into RootEncoder for YouTube (Phase 3 bridge).

## Splash (v0.1.2, verified)

- v31 system splash #000000 + transparent icon; AuraBlinkView 2100ms + 650ms hold; 240ms fade to Main.
- Optional res/raw/trinetra_intro.wav via getIdentifier try-catch. Unified sleek icon ratios.

## Folder tree (Phase 2 Step 2)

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
│ ├── net/{NetUtil.kt, Nsd.kt}
│ └── ui/AuraBlinkView.kt
└── res/
├── anim/{tn_fade_in,tn_fade_out}.xml
├── drawable/{ic_trinetra_eye,ic_launcher_foreground,ic_stat_live,bg_panel,
│ bg_button_saffron,bg_button_outline,bg_input,bg_badge_live}.xml
├── font/poppins_{regular,medium,semibold,bold}.ttf
├── layout/{activity_splash,activity_main,activity_stream,
│ activity_camera_sender,activity_director}.xml
├── mipmap-anydpi/ic_launcher.xml, mipmap-anydpi-v26/ic_launcher.xml
├── raw/trinetra_intro.wav
├── values/{colors,strings,themes}.xml
└── values-v31/themes.xml

## Roadmap

- Phase 1 + 1.5 DONE+verified (splash, 1080p RTMP, FGS, notification, icons, sound, repo).
- Phase 2: Step 1 manual MJPEG link VERIFIED; Step 2 NSD + 2x2 grid delivered (test pending);
  Step 3 orientation/quality + RootEncoder mixing.
- Phase 3: live switching, primary audio lock, overlays.
- Phase 4: PiP + thermal optimization.

## Licensing

GPLv3(or later) Trinetra; RootEncoder Apache-2.0 (compatible); Poppins SIL OFL 1.1.
