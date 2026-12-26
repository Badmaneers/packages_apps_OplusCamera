# OplusCamera (Stock Split + Build-Time Patches)

Stock Realme `com.oplus.camera` APK split into GitHub-safe chunks (`parts/OplusCamera_orig.apk.part*`), patched and signed during build time via [tools/build_patched.sh](tools/build_patched.sh).

## Structure
- `parts/` — split stock APK (`45 MB` chunks, verified via `OplusCamera_orig.apk.sha256`)
- `patches/oplus_camera_fixes.patch` — unified diff of all 23 patched smali files
- `compat/` — `oplus_camera_compat` wrapper stubs (28 Java files + `Android.bp`)
- `extras_src/` — `OsenseResClientCompat`, `SettingsCompat`, `ManualWbCompat`, `AboutGithubCompat`
- `assets/videofilter_lut/` — 61 Polarr/Realme filter LUTs
- `sepolicy/vendor/priv_app.te` + `BoardConfigOplusCamera.mk` — watermark `camera_dump` sepolicy

## Integration
1. Clone/map this repo to `packages/apps/OplusCamera`.
2. In your device makefile:
   ```makefile
   $(call inherit-product, packages/apps/OplusCamera/oplus_camera.mk)
   ```
3. In your `BoardConfig.mk`:
   ```makefile
   -include packages/apps/OplusCamera/BoardConfigOplusCamera.mk
   ```
4. Ensure `com.oplus.camera` is in `vendor.camera.aux.packagelist` (Macro camera ID `3`).
5. For automatic zero-loss HAL watermarks, set `chmod 0777 /data/vendor/camera_dump` in `init.mt6768.rc`.

## Manual Build
```bash
OPLUS_CAM_TOOLS=/path/to/tools bash tools/build_patched.sh OplusCamera.apk
```
Required in `$OPLUS_CAM_TOOLS`: `baksmali.jar`, `smali.jar`, `r8.jar`, `android-33.jar`, `uber-apk-signer.jar`, and JDK 17 (`jdk/bin/java`, `jdk/bin/javac` or system `java`/`javac`).
