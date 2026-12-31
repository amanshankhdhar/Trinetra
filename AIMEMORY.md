# AIMEMORY.md — Trinetra running context (paste into every new chat)

Last updated: 2026-12-30 · Phase 2 Step 1 VERIFIED; Step 2 (NSD + 2x2 grid) delivered, test pending

## Current Phase

Phase 2 — Step 2: NSD/mDNS auto-discovery + 2x2 multi-camera grid. versionCode 8 / v0.2.2.
Step 1 (manual-IP MJPEG link, Director WebView fix v0.2.1) VERIFIED by user (LIVE FEED renders).

## Completed Tasks

- [x] Phase 1 + 1.5 verified (splash 2.1s, 1080p RTMP, FGS background/screen-off, notification, icons, sound).
- [x] Phase 2 Step 1 verified: sender MJPEG (Chrome + in-app Director both render after v0.2.1 fix).
- [x] Step 2 delivered: net/Nsd.kt (NsdAdvertiser + NsdScanner with resolve queue + MulticastLock);
      CameraSenderActivity advertises _trinetra._tcp. with unique name + DISCOVERABLE status line;
      DirectorActivity rewritten: SCAN toggle, discovered chips (tap=add), 2x2 grid (4 WebViews),
      per-feed name + ✕ remove, manual ADD fallback, normalize() kept; strings + layouts + v0.2.2 bump.
- [ ] USER: install v0.2.2 on ALL phones -> senders show DISCOVERABLE -> Director SCAN -> chips ->
      tap 2 chips -> 2 feeds in grid -> ✕ remove -> manual ADD fallback -> report.

## Known Bugs & Root Causes

1. (FIXED v0.2.1) Director broken img: double-port URL + WebView mixed-content block. Fix: normalize +
   ALWAYS_ALLOW + same-origin baseUrl + usesCleartextTraffic. VERIFIED.
2. (HANDLED Step 2) NsdManager allows only ONE resolve at a time -> resolve queue; mDNS needs
   MulticastLock on some phones; service-name collisions -> random suffix; some OEM hotspots block
   multicast entirely -> manual ADD fallback always available.
3. (BY DESIGN) Step 2 feeds: 640x480 landscape ~15fps q60; orientation/quality in Step 3.
4. (BENIGN) aapt2 "No package ID 7f" spam — ignore. (FIXED earlier) Kotlin 2.2.20; compileSdk 35;
   notification race; GenericStream crash pattern.

## Applied Fixes (Never Repeat These Mistakes)

1. VERSIONING: versionCode +1 (now 8); v0.2.x Phase 2; bump on every code output; APK copy w/ version.
2. COMMAND RULE: no cmds on Q&A; code -> build+git push; gh release ONLY verified milestones;
   new/deleted files -> mkdir/touch/rm skeleton first.
3. NSD: single-resolve queue (resolving flag + ArrayDeque), MulticastLock acquire/release,
   unregister/stopDiscovery guarded try-catch, callbacks via Handler(mainLooper).
4. Director WebView per feed: mixedContentMode ALWAYS_ALLOW, loadDataWithBaseURL(same http origin),
   normalize never doubles port; destroy WebViews on remove/onDestroy.
5. STREAM ENGINE = GenericStream + SurfaceView + autoHandle + release(); FGS camera|microphone;
   notif permission up-front + re-post on grant.
6. Kotlin 2.2.20; compileSdk 35; targetSdk 34; minSdk 24; buildTools 34.0.0; platforms 34+35;
   Java17 pinned; aapt2 absolute override; MaxMetaspace 768m; Xmx2048m; Kotlin in-process.
7. NEVER Kotlin DSL/Compose; NEVER /sdcard; verify deps/fonts; NO OAuth (stream-key only).
8. Phase 2 transport = MJPEG ServerSocket + WebView + NSD (zero new deps). WebRTC reserved for later.
9. Desktop/CI: comment ONLY the two Termux-only gradle.properties lines.

## Next Exact Step

1. User tests v0.2.2: same-version on all phones, same hotspot; senders DISCOVERABLE; Director SCAN ->
   chips -> multi-grid; report (incl. if hotspot blocks mDNS -> manual fallback).
2. If OK -> Phase 2 Step 3: sender orientation (portrait) + quality ladder + feed mixing into
   RootEncoder GenericStream (BitmapSource/custom source) for YouTube multiview (Phase 3 bridge).
   Bump versionCode 9 / v0.2.3. Deliver complete files + skeleton + build/push (no release until verified).
3. If scan/grid fails -> exact step + logcat; fix before Step 3.
