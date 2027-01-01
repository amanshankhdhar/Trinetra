# AIMEMORY.md — Trinetra running context (paste into every new chat)

Last updated: 2026-12-30 · Phase 2 Step 2 VERIFIED (4 phones); Step 3 delivered — test pending

## Current Phase

Phase 2 — Step 3 (v0.2.3, versionCode 9): portrait frame fix + cover-fit cells + tile-select +
wireless-camera → YouTube bridge (BufferVideoSource). Step 2 (NSD + 3/4 grid + ✕ + ADD) VERIFIED.

## Completed Tasks

- [x] Phase 1 + 1.5 verified; Phase 2 Step 1 (manual link) + Step 2 (NSD/grid, 4 phones) VERIFIED.
- [x] Root cause of sideways feeds: sender JPEG was landscape sensor frame. Fix: NV21 rotate90 CW
      on sender (reused buffer) -> wire format 480x640 PORTRAIT q65 ~15fps (knobs in companion).
- [x] Director cells: object-fit:cover HTML -> fills cells, no black bars.
- [x] Tile SELECT (saffron foreground bg_cell_selected) + btnGoLive -> RemoteStreamActivity(feedUrl,name).
- [x] RemoteStreamActivity: MjpegClient(auto-reconnect) -> decode -> 720x1280 ARGB -> BufferVideoSource
      .setBuffer -> GenericStream(4-arg ctor with MicrophoneSource) -> RTMPS. rotation=0 (frames upright).
      Audio = Director mic. Mic-only FGS via StreamService.EXTRA_MIC_ONLY.
- [x] Verified from RootEncoder 2.8.2 source: VideoSource API + BufferVideoSource (encoder module,
      Format.ARGB, setBuffer only while running) -> ZERO new dependencies.
- [ ] USER: install v0.2.3 on ALL phones -> upright/filled cells -> select tile -> wireless YouTube
      Unlisted test (video from sender, audio from Director mic) -> background/STOP -> report.

## Known Bugs & Root Causes

1. (FIXED v0.2.3) Sideways feeds + black space: landscape JPEG in portrait cells. Fix: sender-side
   NV21 rotate90 CW + object-fit:cover. If any device shows 180°, flip rotation constant.
2. (DESIGN) Remote audio NOT carried yet — YouTube audio = Director mic (Phase 3 adds remote audio).
3. (DESIGN) ~15fps MJPEG source -> YouTube motion step-wise; quality ladder later.
4. (FIXED earlier) Director double-port/mixed-content; notification race; GenericStream crash pattern;
   Kotlin 2.2.20; compileSdk 35. aapt2 "7f" spam benign.

## Applied Fixes (Never Repeat These Mistakes)

1. NV21 rotate90 CW: Y out[x*h+(h-1-y)]; VU pairs loop x step2 / y desc; reuse one ByteArray buffer.
2. BufferVideoSource: pass via GenericStream 4-arg ctor BEFORE prepareVideo (default Camera2Source
   rejects portrait heights); setBuffer only while running; ARGB IntArray = w*h pixels.
3. FGS camera type WITHOUT CAMERA permission crashes Android 14 -> EXTRA_MIC_ONLY mic-only mode.
4. Director WebView: object-fit cover; mixedContent ALWAYS_ALLOW; same-origin baseUrl; normalize port.
5. VERSIONING: versionCode +1 (now 9); bump on every code output; APK copy w/ version.
6. COMMAND RULE: no cmds on Q&A; code -> build+git push; gh release ONLY verified milestones;
   new/deleted files -> mkdir/touch/rm skeleton first.
7. STREAM ENGINE = GenericStream + SurfaceView + autoHandle + release(); prepareVideo BEFORE preview;
   prepareAudio(sampleRate,isStereo,bitrate); callbacks runOnUiThread.
8. Kotlin 2.2.20; compileSdk 35; targetSdk 34; minSdk 24; buildTools 34.0.0; platforms 34+35;
   Java17 pinned; aapt2 absolute override; MaxMetaspace 768m; Xmx2048m; Kotlin in-process.
9. NEVER Kotlin DSL/Compose; NEVER /sdcard; verify deps/APIs from source; NO OAuth (stream-key only).
10. Desktop/CI: comment ONLY the two Termux-only gradle.properties lines.

## Next Exact Step

1. User tests v0.2.3 (all phones same build): upright cover-fit feeds; select tile; wireless YouTube
   Unlisted live; background/screen-off; STOP; report screenshots/result.
2. If verified -> gh release create v0.2.3 (Phase 2 milestone) AND start Phase 3 Step 1: live SWITCHING
   between wireless feeds inside RemoteStream (swap MjpegClient url on selected tile), primary audio
   lock, then overlays. Bump versionCode 10 / v0.3.0.
3. If orientation wrong on a device (180°) or bridge fails -> screenshot/logcat; fix before Phase 3.
