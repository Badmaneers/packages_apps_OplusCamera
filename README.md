# OplusCamera (Soong Build-Time Patched)

Stock Realme `com.oplus.camera` APK split into GitHub-safe chunks (`parts/OplusCamera_orig.apk.part*`), patched and built directly with **Soong** during AOSP ROM builds (no standalone build script).

## Structure
- `parts/` — split stock APK (`45 MB` chunks, verified via `OplusCamera_orig.apk.sha256`)
- `patches/oplus_camera_fixes.patch` — unified diff of all patched smali files
- `compat/` — `oplus_camera_compat` wrapper stubs (28 Java files)
- `extras_src/` — `OsenseResClientCompat`, `SettingsCompat`, `ManualWbCompat`, `AboutGithubCompat`, `FeatureFlagsCompat`
- `assets/videofilter_lut/` — 61 Polarr/Realme filter LUTs
- `sepolicy/vendor/priv_app.te` + `BoardConfigOplusCamera.mk` — watermark `camera_dump` sepolicy

## ROM Integration
1. Clone/map this repo to `packages/apps/OplusCamera`.
2. In your device makefile:
   ```makefile
   $(call inherit-product-if-exists, packages/apps/OplusCamera/oplus_camera.mk)
   ```
3. In your `BoardConfig.mk`:
   ```makefile
   -include packages/apps/OplusCamera/BoardConfigOplusCamera.mk
   ```
4. Ensure `com.oplus.camera` is in `vendor.camera.aux.packagelist` (Macro camera ID `3`).
5. Ensure `/data/vendor/camera_dump` has `chmod 0777` in `init.mt6768.rc` for automatic zero-loss HAL watermarks.

*(Note: `OplusCamera` uses `certificate: "platform"` so Soong signs it with the ROM's platform key. If using `platform_app` SELinux domain, update `sepolicy/vendor/priv_app.te` to `platform_app` if needed.)*
