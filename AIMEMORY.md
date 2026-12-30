# AIMEMORY.md — Trinetra running context (paste into every new chat)

Last updated: 2026-12-30 · Phase 2 Step 1 · v0.2.1 Director WebView fix delivered; test pending

## Current Phase

Phase 2 — Step 1: local MJPEG camera link. Sender VERIFIED (Chrome plays). Director WebView was
broken (double-port + mixed-content). v0.2.1 fix delivered. versionCode 7 / v0.2.1.

## Completed Tasks

- [x] Phase 1 + 1.5 verified (splash, 1080p RTMP, FGS background/screen-off, notification, icons, sound).
- [x] Phase 2 Step 1: CameraSenderActivity (Camera1 NV21->JPEG->ServerSocket:8080) VERIFIED via Chrome.
- [x] Diagnosed Director failure: (a) input "IP:8080" + code appending ":8080" => double-port invalid URL;
      (b) loadDataWithBaseURL(null) + default MIXED_CONTENT_NEVER_ALLOW blocks http <img> on API21+.
- [x] v0.2.1 fix: normalize(IP/IP:PORT/http://) never doubles port; mixedContentMode=ALWAYS_ALLOW;
      baseUrl=same http origin; manifest usesCleartextTraffic=true; WebViewClient LIVE FEED/ERROR status.
- [ ] USER: rebuild v0.2.1 -> DIRECTOR connect IP:8080 -> LIVE FEED + video -> report.

## Known Bugs & Root Causes

1. (FIXED v0.2.1) Director broken img / stuck Connecting: double-port URL + WebView mixed-content block.
2. (FIXED earlier) notification race; background/return crash (GenericStream+autoHandle+release);
   Kotlin 2.2.20; compileSdk 35; splash icon-flash/cut-off; aapt2 "7f" spam benign.
3. (BY DESIGN) Step 1 manual IP + single cam + landscape feed; NSD/grid/orientation in Step 2/3.

## Applied Fixes (Never Repeat These Mistakes)

1. Director WebView: normalize host/port (never append port if present); mixedContentMode ALWAYS_ALLOW;
   loadDataWithBaseURL(same http origin); manifest usesCleartextTraffic=true; WebViewClient for status.
2. VERSIONING: versionCode +1 (now 7); v0.2.x Phase 2; bump on every code output; APK copy w/ version.
3. COMMAND RULE: no cmds on Q&A; code -> build+git push; gh release ONLY verified milestones; skeleton for new files.
4. STREAM ENGINE = GenericStream + SurfaceView + autoHandle + release(); FGS camera|microphone; notif up-front+re-post.
5. Kotlin 2.2.20; compileSdk 35; targetSdk 34; minSdk 24; buildTools 34.0.0; platforms 34+35; Java17 pinned;
   aapt2 absolute override; MaxMetaspace 768m; Xmx2048m; Kotlin in-process.
6. NEVER Kotlin DSL/Compose; NEVER /sdcard; verify deps/fonts; NO OAuth (stream-key only).
7. Phase 2 transport = MJPEG ServerSocket + WebView (zero new deps). WebRTC reserved for later.
8. Desktop/CI: comment ONLY the two Termux-only gradle.properties lines.

## Next Exact Step

1. User rebuilds v0.2.1, DIRECTOR connects to sender IP:8080, verifies LIVE FEED + video like Chrome; report.
2. If OK -> Phase 2 Step 2: NSD/mDNS auto-discovery + multi-camera grid (versionCode 8 / v0.2.2).
3. Then Step 3: orientation/quality + feed mixing into RootEncoder for YouTube (leads to Phase 3).
4. If Director still blank -> logcat + confirm same-network; fix before Step 2.
