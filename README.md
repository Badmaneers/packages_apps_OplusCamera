# OplusCamera & OppoGallery2 (Soong Build-Time Patched)

Stock Realme/ColorOS **`com.oplus.camera`** and **`com.coloros.gallery3d`** (`OppoGallery2` v15.37.4) APKs split into GitHub-safe chunks, patched and built directly with **Soong** during AOSP ROM builds (no standalone build scripts).

## Repository Structure

### OplusCamera (`com.oplus.camera`)
- `parts/OplusCamera_orig.apk.part00..02` — split stock APK (`45 MB` / `45 MB` / `26 MB`), verified via `OplusCamera_orig.apk.sha256`
- `patches/oplus_camera_fixes.patch` — unified smali diff for `classes.dex`
- `compat/src/` — AOSP compat stubs (28 Java files)
- `extras_src/` — helpers: `OsenseResClientCompat`, `SettingsCompat`, `ManualWbCompat`, `AboutGithubCompat`, `FeatureFlagsCompat`, `DngWriterCompat`
- `assets/videofilter_lut/` — 61 filter LUTs
- `sepolicy/vendor/priv_app.te` + `BoardConfigOplusCamera.mk` — watermark `camera_dump` sepolicy
- `privapp-permissions-com.oplus.camera.xml` — privileged permissions whitelist

### OppoGallery2 (`com.coloros.gallery3d`)
- `parts/OppoGallery2_orig.apk.part00..02` — split stock APK (`95 MB` / `95 MB` / `78 MB`), verified via `OppoGallery2_orig.apk.sha256`
- `patches/oppo_gallery_classes4.patch` — unified smali diff for `classes4.dex` (broadcast receiver flags, safe-box/vault disabling, `320 dpi` density fix)
- `patches/oppo_gallery_classes5.patch` — unified smali diff for `classes5.dex` (hide Google Photos backup & Private album toggle, remove `Set as private`, `GitHub — Badmaneers` About dialog, `WallpaperCompat` hook)
- `gallery_compat_src/` — AOSP-backed Java implementations (`OplusUsbEnvironment` via `StorageManager`, `OplusBuild` via `SystemProperties`, `OplusPlatformLevelUtils`, `LinearmotorVibrator`/`WaveformEffect`, `OplusAppSwitch*`, `AboutGithubCompat`, `WallpaperCompat`)

### Build Tools
- `tools/baksmali.jar` & `tools/smali.jar` — bundled for AOSP/LineageOS trees that do not export `baksmali`/`smali` Soong host modules (`d8` and `zipalign` come from the ROM tree).

## Key Fixes & Features

### OplusCamera
- 50 MP / 4:3 Photo, Night mode (6-frame `MFNR2` / `SuperNightMode`), Portrait (main camera `0`, filter effects enabled), Burst (`CShot`), Macro (`OV02B10`), Video (`1080p` @ 30 fps), Pro mode with continuous manual WB (`2000K–8000K`), Time-Lapse, Stickers, Front camera, and AI Scene toggle
- **Pro RAW/DNG (`DngWriterCompat`)**: trims zero-padded `8160×6144` HAL buffer to the real `2040×1536` (`3.1 MP`, `6.0 MB`) linear Bayer frame, fixes `DefaultCropOrigin`, `DefaultCropSize`, `ActiveArea`, and `OpcodeList2` `GainMap` rects, skips the broken paired `null.jpg`, and updates `ThumbImageView` directly from the DNG
- Native HAL watermark support (requires `sepolicy/vendor/priv_app.te` + `chmod 0777 /data/vendor/camera_dump`)
- **About** page GitHub dialog (`Badmaneers`)

### OppoGallery2
- Native `320 dpi` scaling on `720×1600` displays (fixes `480 dpi` `1.5×` UI fallback in `DensityUtils` / `BaseActivity`)
- Removable SD card detection via `StorageManager.getStorageVolumes()`
- Working Photo viewer, RAW/DNG badge & viewer, `PhotoEditorActivity`, video playback, and **Set as wallpaper** (`WallpaperCompat`)
- Removed non-functional Google Photos backup entry (blocked by Google's original-signature allowlist) and disabled Private album / Vault / `Set as private`
- **About Photos** GitHub dialog (`Badmaneers`)

## ROM Integration

1. Clone or map this repo to `packages/apps/OplusCamera`.
2. In your device makefile (`device.mk`):
   ```makefile
   $(call inherit-product-if-exists, packages/apps/OplusCamera/oplus_camera.mk)
   ```
   This installs both `OplusCamera` (overrides `Aperture`, `Camera2`, `Snap`) and `OppoGallery2` (overrides `Gallery2`, `Glimpse`, `Photos`).
3. In your `BoardConfig.mk`:
   ```makefile
   -include packages/apps/OplusCamera/BoardConfigOplusCamera.mk
   ```
4. Add `com.oplus.camera` to `vendor.camera.aux.packagelist` (for Macro camera ID `3`).
5. Ensure `/data/vendor/camera_dump` has `chmod 0777` in `init.mt6768.rc` for automatic HAL watermarks.

## Signing & SELinux Notes
- Both apps use **Soong's default app signing key** (`testkey` on `userdebug`/`eng` or `releasekey` on signed release builds) — not `certificate: "platform"` — and run in the `priv_app` domain matching `sepolicy/vendor/priv_app.te`.
- Because `OppoGallery2` is re-signed, Google Photos' in-app backup SDK returns `PERMISSION_DENIED`; use the standalone Google Photos app for cloud backup.

## Known Limitations
- **60 fps video** is not supported by the MT6769 HAL (`aeAvailableTargetFpsRanges` max `[30, 30]`).
- **RAW/DNG** resolution is `2040×1536` (`3.1 MP`), matching what the MT6769 P1 ISP outputs inside the `RAW_SENSOR` buffer.
- **Cross-app switch events** (`OplusAppSwitchManager`) are a ColorOS framework IPC service not present in AOSP; the compat layer provides only an in-process observer registry.

## Licensing & Legal
- Original source code, compat classes, patches, SELinux policy, and build files in this repository are licensed under the **Apache License 2.0** — see [LICENSE](LICENSE).
- Third-party and proprietary component notices (including `baksmali`/`smali` under BSD-3-Clause and proprietary OPPO/Realme binaries/assets) are listed in [NOTICE](NOTICE).
- This is an unofficial community compatibility project for Realme `even` (`RMX3430`). It is **not affiliated with, endorsed by, or supported by OPPO, Realme, OnePlus, or Google**. All trademarks and proprietary APKs remain the property of their respective owners.
