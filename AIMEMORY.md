# AIMEMORY.md — Trinetra running context (paste into every new chat)

Last updated: 2026-12-30 · Phase 1.5 · v0.1.2-polish delivered (splash glitches fixed); build/verify pending

## Current Phase

Phase 1.5 polish: seamless black system splash, 2.1s splash + 650ms hold, unified sleek icons,
richer intro sound. versionCode 5 / versionName "v0.1.2-polish". Phase 1 fully verified earlier.

## Completed Tasks

- [x] Phase 1 verified (splash, 1080p RTMP, FGS background/screen-off, notification, no crash).
- [x] v0.1.2 fix 1: values-v31 splash = #000000 bg + @android:color/transparent icon + 0 duration
      (removes Android 12+ thick-icon flash / shrink jump); values/themes + splash layout pure black.
- [x] v0.1.2 fix 2: AuraBlinkView 2100 ms (rise 0-450, blink 450-850, slide+word to 1.0 by 1450,
      hold 1450-2100). SplashActivity fades view 240 ms after 2100 then Main fade_in (no ghost).
- [x] v0.1.2 fix 3: unified icon ratios (stroke ~1/30 eye width; diamond 0.80/0.62 apex; halo 1.6x @22%)
      in ic_launcher_foreground, ic_trinetra_eye, mipmap-anydpi fallback.
- [x] v0.1.2 fix 4: python3 one-liner regenerates res/raw/trinetra_intro.wav (~1.8 s, impact 0.45 s,
      sub-bass drop + metallic temple-bell partials); Termux build+commit+push block (NO release yet).
- [ ] USER: run sound cmd + build + install; verify no icon flash, full wordmark + 650ms hold, sleek icons;
      then push. gh release ONLY after user verifies.

## Known Bugs & Root Causes

1. (FIXED v0.1.2) Android 12+ double-icon flash: system splash used ic_launcher_foreground -> thick static
   icon ~1s then shrink-jump. Fix: transparent icon + #000000 system splash.
2. (FIXED v0.1.2) premature cut-off: wordmark reached 1.0 exactly when fade began. Fix: 2100 ms + 650 ms hold.
3. (FIXED v0.1.2) icons too thick vs splash. Fix: unified sleek ratios.
4. (FIXED earlier) notification race; background/return crash (GenericStream+autoHandle+release);
   Kotlin 2.2.20; compileSdk 35. aapt2 "No package ID 7f" spam = benign.

## Applied Fixes (Never Repeat These Mistakes)

1. VERSIONING: versionCode +1 every build/fix (now 5); v0.1.x P1 ... v1.0.0 final; bump on every code output;
   APK copy includes version; MainActivity BuildConfig.VERSION_NAME bottom-corner.
2. COMMAND RULE: no cmds on Q&A; code -> build+git add/commit/push; gh release ONLY verified milestones;
   new/deleted files -> mkdir/touch/rm skeleton first.
3. System splash (v31): #000000 + transparent icon + 0 duration; splash theme/layout pure amoled_black.
4. Splash timeline 2100 ms with 650 ms hold; fade handled by SplashActivity view-alpha 240 ms then Main fade_in.
5. Splash audio via getIdentifier("trinetra_intro","raw") in try-catch (compile-safe without file).
6. Icon geometry: stroke ~1/30 eye width; diamond dv=0.80*apex, dh=0.62*apex; halo 1.6x @0.22 alpha.
7. STREAM ENGINE = GenericStream + SurfaceView + autoHandle + release(); FGS camera|microphone for background;
   notification permission up-front + re-post on grant.
8. Kotlin 2.2.20; compileSdk 35; targetSdk 34; minSdk 24; buildTools 34.0.0; platforms 34+35; Java17 pinned;
   aapt2 absolute override; MaxMetaspace 768m; Xmx2048m; Kotlin in-process.
9. NEVER Kotlin DSL/Compose; NEVER /sdcard; verify deps/fonts; NO OAuth by default (stream-key only).
10. Desktop/CI: comment ONLY the two Termux-only gradle.properties lines.

## Next Exact Step

1. User runs python3 sound cmd + Termux build block, installs Trinetra-v0.1.2-polish.apk, verifies:
   no icon flash on launch; wordmark fully visible + 650 ms hold; sleek icons; intro sound at blink.
2. User confirms -> then gh release create v0.1.2-polish (only after verification) OR proceed to Phase 2.
3. Phase 2: Wi-Fi/hotspot multi-phone camera receiver (sender mode + NSD discovery). Bump versionCode 6 / v0.2.0.
4. If any glitch persists -> screenshot/logcat; fix before Phase 2.
