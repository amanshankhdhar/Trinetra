# AIMEMORY.md — Trinetra running context (paste into every new chat)

Last updated: 2026-12-29 · Phase 1 · Step 3 background/screen-off VERIFIED; notification race fix delivered

## Current Phase

Phase 1 — Step 3: background + screen-off streaming VERIFIED (4.42 Mbps, stream continued).
Notification was missing (permission race). Fix delivered. Next: verify notification, then Phase 2.

## Completed Tasks

- [x] Step 1 + Step 2 verified (splash, font, 1080p AF tap-focus, Unlisted live, switch, stop, no crash).
- [x] Step 3 background + screen-off streaming VERIFIED by user.
- [x] Diagnosed missing notification: POST_NOTIFICATIONS dialog raced startForeground; FGS notification
      posted before grant is hidden on 13+ and not auto-reposted. NOT caused by update-vs-clean install.
- [x] Fix delivered: request camera+mic+notifications together up-front; re-post FGS notification on grant
      (permLauncher + notifLauncher callbacks call startStreamService when live).
- [ ] USER: rebuild -> LIVE -> home -> shade shows Trinetra (Silent group) + STOP works -> report.

## Known Bugs & Root Causes

1. (FIX DELIVERED) Notification hidden: permission granted AFTER startForeground posted it; never re-posted.
   Fix: up-front combined permission request + re-post on grant. ColorOS may also need per-app notif/auto-launch.
2. (FIXED) background/return crash -> GenericStream + SurfaceView + autoHandle + release().
3. (FIXED) quality -> 1080p + AF + tap-focus. Kotlin 2.2.20; compileSdk 35.
4. (BENIGN) aapt2 "No package ID 7f" spam — ignore.
5. (NOTE) user used rtmp:// (unencrypted); recommend rtmps://a.rtmps.youtube.com/live2/KEY (TLS).

## Applied Fixes (Never Repeat These Mistakes)

1. Request POST_NOTIFICATIONS WITH camera/mic up-front (single dialog), before streaming; re-post FGS
   notification on grant (startStreamService again). Never post FGS notif before permission then forget re-post.
2. STREAM ENGINE = GenericStream + SurfaceView + startPreview(autoHandle=true) + release() in onDestroy.
3. Background = foreground Service(type camera|microphone) started while foreground; do NOT stopStream in onStop;
   stop service on stop/disconnect/authError/destroy; notification STOP -> broadcast.
4. prepareVideo BEFORE preview; prepareAudio(sampleRate,isStereo,bitrate); Camera2Source for switch/AF/tap.
5. Kotlin 2.2.20; compileSdk 35; targetSdk 34; minSdk 24; buildTools 34.0.0; platforms 34+35.
6. PIN org.gradle.java.home=java-17; MaxMetaspace 768m; Xmx2048m; Kotlin in-process; aapt2 absolute override.
7. After Kotlin/JVM change: --stop + pkill (+clean). NEVER Kotlin DSL/Compose; NEVER /sdcard; verify deps/fonts.
8. WORKFLOW: every step with new/deleted files starts with Termux mkdir -p + touch / rm block.
9. ARCHITECTURE: stream-key RTMP only, NO OAuth by default. Optional future "Connect YouTube" (Data API +
   refresh-token) + "Saved Streams" list (name+key) for schedules.
10. Desktop/CI: comment ONLY the two Termux-only gradle.properties lines.

## Next Exact Step

1. User rebuilds notification fix, verifies shade shows Trinetra + STOP; report.
2. Then Phase 2: Wi-Fi/hotspot multi-phone camera receiver (sender mode + NSD discovery). OR optional
   "Saved Streams" list first if user prefers. Deliver complete files + Termux skeleton + updated AIMEMORY.
3. If notification still hidden -> ColorOS per-app notification/auto-launch settings; logcat if needed.
