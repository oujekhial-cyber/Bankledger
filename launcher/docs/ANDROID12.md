# Android 12 verification and release 0.5

## Rendering change
The weak pre-33 gradient fallback and separate RuntimeShader renderer have been replaced with one common animated water renderer. Card-local moisture, falling runoff, oblique rain and splash are supported on API 31/32 through standard antialiased Bitmap/Canvas compositing. Android 13+ uses the same path, eliminating shader-version divergence. The simulation and bounded particle counts remain shared.

## Automated device evidence
First verification: GitHub Actions run **52257230527**, code **fd75d1d**, successfully ran on an API-31 google_apis x86_64 Pixel-2-profile emulator. Verified visible sprite-body/highlight pixels, workspace page/folder persistence and merge behavior, and navigation through the redesigned settings and app drawer. Run **52257230444** passed JVM tests, APK build and Android lint for that code.

The workflow `Android 12 compatibility` runs again on subsequent code changes. The final run additionally checks compositing a tiny falling water bead onto a rose card at density 3, producing `water-render-android12.png`, and exercises absent-icon-pack fallback. See the actual run result, not this design document, for the status of later changes.

Artifact `Android12-tests-and-captures` includes instrumentation results, settings/dashboard/app screenshots, particle texture, and a 12-second recording plus screenshot of the actual populated launcher with rain enabled. Captures come from the emulator, not a mockup. They are not a frame-by-frame acceptance comparison against the reference video. No physical phone GPU, FPS, battery or thermal measurements are claimed.

## On-phone checks still needed
- On the user's Android 12/12L phone, inspect small moisture, falling water, splash contrast and slant. Increase Rain → contrast if needed; test bright and dark wallpapers.
- Long-drag standalone shortcuts while Home edit mode is enabled. Test folder launch/remove/rename and every page transfer; folder dialogs do not run a separate rain overlay.
- Add/configure/remove real third-party widgets; all provider/OEM combinations are not covered by the emulator.
- Install a supported icon pack and check matched AND unmatched apps. Arbitrary third-party packs were not installed in automated tests.
- Inspect settings at large font scale and landscape; verify backup/restore with and without workspace metadata.

## Remaining scope
Not a system-keyguard replacement, not a full 3D fluid/refraction solver. No notification badges, work-profile launcher integration, folder drag-drop targets, system pin-shortcut API, arbitrary free-position desktop grid or provider-specific icon-pack masks. Such capabilities are not represented by placeholder controls.

## Final verified code for 0.5.0
Code commit **fffcbb7**:
- APK/JVM tests/Android lint: **52259077328 — success**.
- API-31 emulator, all four instrumentation tests including small-bead compositing, page/folder consistency, dashboard navigation and absent-icon-pack fallback: **52259077312 — success**.
- APK artifact: `18034278073` / `PaperLauncher-debug-apk`.
- Device reports/screenshots/12-second recording: `18034523707` / `Android12-tests-and-captures`.

This validates rendering calls and navigation on the emulator, not subjective naturalness or universal compatibility with every physical Android 12 GPU. No third-party icon pack or widget was installed by these tests. The captured media has not been used to claim visual equivalence to the user's reference.
