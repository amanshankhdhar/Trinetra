# AIMEMORY.md — Trinetra running context (paste into every new chat)

Last updated: 2026-12-30 · Phase 2 Step 1 delivered (MJPEG manual-IP link); build/test pending

## Current Phase

Phase 2 — Step 1: local multi-phone camera link. Sender=Camera1+MJPEG ServerSocket:8080;
Director=WebView img. Manual IP, single cam, landscape (Step 2/3 fix). versionCode 6 / v0.2.0.

## Completed Tasks

- [x] Phase 1 + 1.5 verified (splash 2.1s, 1080p RTMP, FGS background/screen-off, notification, icons, sound).
- [x] Phase 2 transport decision: zero-new-dep MJPEG/HTTP (honors single-video-engine constraint); WebRTC reserved.
- [x] Step 1 files: NetUtil, CameraSenderActivity, DirectorActivity, layouts, MainActivity 3 buttons,
      manifest (+2 activities, usesCleartextTraffic), strings, build.gradle v0.2.0.
- [ ] USER: build -> 2-phone test (A CAMERA shows IP; B DIRECTOR connect -> preview) -> report.

## Known Bugs / Limitations (Step 1 by design)

1. Manual IP (NSD in Step 2). Single camera (grid Step 2). Landscape feed (orientation Step 3).
2. Sender uses platform Camera1 (deprecated) for NV21->JPEG; main YouTube path stays RootEncoder GenericStream.
3. aapt2 "No package ID 7f" spam = benign.

## Applied Fixes (Never Repeat These Mistakes)

1. VERSIONING: versionCode +1 (now 6); v0.2.x Phase 2; bump on every code output; APK copy w/ version.
2. COMMAND RULE: no cmds on Q&A; code -> build+git push; gh release ONLY verified milestones; skeleton for new files.
3. Phase 2 transport = MJPEG over ServerSocket + WebView (no new deps). usesCleartextTraffic=true for local http.
4. STREAM ENGINE (YouTube) = GenericStream + SurfaceView + autoHandle + release(); FGS camera|microphone;
   notif permission up-front + re-post on grant.
5. Kotlin 2.2.20; compileSdk 35; targetSdk 34; minSdk 24; buildTools 34.0.0; platforms 34+35; Java17 pinned;
   aapt2 absolute override; MaxMetaspace 768m; Xmx2048m; Kotlin in-process.
6. NEVER Kotlin DSL/Compose; NEVER /sdcard; verify deps/fonts; NO OAuth (stream-key only).
7. Splash: v31 #000000 + transparent icon; 2100ms + 650ms hold; audio via getIdentifier try-catch.
8. Desktop/CI: comment ONLY the two Termux-only gradle.properties lines.

## Next Exact Step

1. User builds v0.2.0, 2-phone MJPEG test, reports (preview works? latency?).
2. If OK -> Phase 2 Step 2: NSD/mDNS auto-discovery + multi-camera grid (versionCode 7 / v0.2.1).
3. Then Step 3: orientation/quality + feed mixing into RootEncoder for YouTube (leads into Phase 3).
4. If link fails -> check same-network, IP, cleartext; logcat; fix before Step 2.
