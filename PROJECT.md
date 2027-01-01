# PROJECT.md — Trinetra architecture & context (paste into new chats with AIMEMORY.md)

## Identity

- App: Trinetra — multicam live streaming & switching for spiritual/event live streaming
- Package: com.trinetra.live · free, GNU GPLv3 (or later), no subscriptions
- Dev: OPPO K13 5G (SD 6 Gen 4, 8 GB RAM, ARM64) · Acode · Termux (OpenJDK 17 + native aapt2)
- GitHub push only after a clean local build.

## Versioning rule (STRICT)

- versionCode +1 every build/fix. Current: versionCode 9, versionName "v0.2.3".
- v0.1.x P1, v0.2.x P2, v0.3.x P3, v0.4.x P4, v1.0.0 final. Bump on every code output.
- APK copy includes version; MainActivity shows BuildConfig.VERSION_NAME bottom-corner.

## Termux command rule (STRICT)

- Q&A: no commands. Code: build + git add/commit/push only. gh release ONLY verified milestones.
- New/deleted files: start with mkdir -p + touch / rm skeleton block.

## Verified version matrix

| Component                       | Version                                        |
| ------------------------------- | ---------------------------------------------- |
| Gradle wrapper                  | 8.10.2                                         |
| AGP                             | 8.7.3                                          |
| Kotlin                          | 2.2.20                                         |
| compileSdk / targetSdk / minSdk | 35 / 34 / 24                                   |
| buildToolsVersion               | 34.0.0                                         |
| SDK platforms                   | android-34 + android-35                        |
| Termux aapt2                    | 2.20-android-16.0.0_r4                         |
| core-ktx / appcompat            | 1.13.1 / 1.7.0                                 |
| RootEncoder                     | com.github.pedroSG94.RootEncoder:library:2.8.2 |
| Font                            | Poppins (OFL 1.1) res/font                     |

## YouTube engine (local camera, verified)

- GenericStream + SurfaceView + startPreview(autoHandle=true) + release() in onDestroy.
- prepareVideo(1920,1080,4500*1024, rotation=90); prepareAudio(44100,true,128*1024).
- switch/tapToFocus/enableAutoFocus via (videoSource as Camera2Source); setReTries+reTry.
- StreamService FGS camera|microphone; notif permission up-front + re-post on grant.
- NO OAuth: raw RTMPS + stream key; Studio Auto-start/Auto-stop; Unlisted tests.

## Phase 2 multi-cam (zero new deps)

- Sender: Camera1 NV21 -> rotate90 CW (reused buffer) -> JPEG 480x640 PORTRAIT q65 ~15fps
  (knobs CAP_W/CAP_H/FRAME_MS/JPEG_Q) -> MJPEG ServerSocket:8080; NSD advertise _trinetra._tcp.
- Director: NsdScanner (resolve queue + MulticastLock) -> chips; 2x2 grid WebViews with
  object-fit:cover (fills cells, no black bars); tile tap = SELECT (bg_cell_selected foreground);
  ✕ remove; manual ADD fallback; normalize() never doubles port; mixedContent ALWAYS_ALLOW +
  same-origin baseUrl + usesCleartextTraffic.
- Wireless YouTube bridge (RemoteStreamActivity): MjpegClient (auto-reconnect) -> decode JPEG ->
  createScaledBitmap 720x1280 -> getPixels -> BufferVideoSource(ARGB, 3500*1024).setBuffer.
  GenericStream(context, checker, bufferSource, MicrophoneSource()) 4-arg ctor (default Camera2Source
  rejects portrait heights in prepareVideo). prepareVideo(720,1280,bitrate, rotation=0) — frames
  already upright. Audio = Director mic. FGS EXTRA_MIC_ONLY=true (camera-type FGS without CAMERA
  permission crashes on Android 14).
- BufferVideoSource verified in encoder module: setBuffer(IntArray) only while running; ARGB->YUV queue.
- Limitations: remote audio not carried (Director mic only); ~15fps source; live switching = Phase 3.

## Splash (v0.1.2, verified)

- v31 system splash #000000 + transparent icon; AuraBlinkView 2100ms + 650ms hold; 240ms fade.
- Optional res/raw/trinetra_intro.wav via getIdentifier try-catch. Unified sleek icon ratios.

## Folder tree (Phase 2 Step 3)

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
│ ├── CameraSenderActivity.kt, DirectorActivity.kt, RemoteStreamActivity.kt
│ ├── net/{NetUtil.kt, Nsd.kt, MjpegClient.kt}
│ └── ui/AuraBlinkView.kt
└── res/
├── anim/{tn_fade_in,tn_fade_out}.xml
├── drawable/{ic_trinetra_eye,ic_launcher_foreground,ic_stat_live,bg_panel,
│ bg_button_saffron,bg_button_outline,bg_input,bg_badge_live,bg_cell_selected}.xml
├── font/poppins_{regular,medium,semibold,bold}.ttf
├── layout/{activity_splash,activity_main,activity_stream,
│ activity_camera_sender,activity_director,activity_remote_stream}.xml
├── mipmap-anydpi/ic_launcher.xml, mipmap-anydpi-v26/ic_launcher.xml
├── raw/trinetra_intro.wav
├── values/{colors,strings,themes}.xml
└── values-v31/themes.xml

## Roadmap

- Phase 1 + 1.5 DONE+verified.
- Phase 2: Step 1 manual link VERIFIED; Step 2 NSD+grid VERIFIED (4 phones, 3/4 feeds);
  Step 3 delivered (portrait rotation + cover-fit + wireless YouTube bridge) — TEST PENDING.
- Phase 3: live switching between feeds, primary audio lock, overlays, remote audio.
- Phase 4: PiP + thermal optimization.

## Licensing

GPLv3(or later) Trinetra; RootEncoder Apache-2.0 (compatible); Poppins SIL OFL 1.1.
