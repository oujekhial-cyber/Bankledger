# Paired delivery: icon personalization and shared launcher motion

## Architecture review before implementation

Baseline `fd450b1`: `MainActivity.loadApps` renders appfilter-or-system drawables to 120px bitmaps; all Home/Dock/Drawer/folder presentations consume `AppEntry`. Settings JSON is already bounded by a 1MiB portable backup transport. There is no per-app presentation model. Page movement uses a Home/Drawer Crossfade; Dock has separate duration/placement and system animator observation; folder windows rely on platform dialogs. No application-return/Recents animation engine exists.

This pair will retain those boundaries: a validated icon-settings model in the existing settings JSON, bounded user-picked raster import and a central bitmap presentation step (no broad storage permissions or external paths in backups). Per-app labels remain launcher-local; original labels stay searchable. Shapes apply to the launcher-rendered icon, not the app's branding outside the launcher. A byte-bounded in-memory bitmap cache uses content/settings keys and package-change invalidation.

Shared motion will use a pure policy plus a CompositionLocal provided by the launcher. Global enablement, speed, style and per-effect controls will compose with existing Dock/Drawer durations. System animation disablement, lifecycle pause and optional power-saving disablement force zero duration. Launcher-owned page/folder content and press feedback will consume this policy, with no claim to override system app-open/Recents animations. Settings are persisted, backed up and resettable. Both modules require pure-policy/codec and API31 regression tests before a shared APK is offered. Financial app and permanent signing identity are outside scope.

## Delivered scope — 0.12.0

### 1. Icon personalization

- Long-press an app → **نام و آیکون اختصاصی**, or Settings → **آیکون‌های اختصاصی** → choose an app.
- Set/save a launcher-local label, select a picture through Android's document picker, reset just its picture or reset both its label/image. The original Android label stays searchable in the drawer.
- Original/pack, circle, rounded-square and square rendering shapes are selectable globally. Appfilter/system fallback is retained. The central AppEntry rendering path shares the resulting icon/name across Home, Dock, Drawer and folder previews.
- Pictures are limited to 2MiB input. Dimensions are read before decoding, downsampled, EXIF orientation normalized, center-cropped and encoded to a 120px PNG. No general gallery/storage permission or persisted external URI is needed.
- At most 64 overrides; at most 90,000 Base64 characters per picture and 360,000 total. Replacement refuses an exhausted budget rather than evicting an unrelated icon. Missing apps' overrides are retained for reinstall (their editor is available again when the app is installed; full settings reset also clears them).
- PNG content is inside the existing settings JSON and portable backup. **Backups are ordinary JSON, not encrypted: sharing one also shares selected icon pictures and labels.** The existing 1MiB transport limit/pre-truncation check still applies.
- Bitmap cache has a 4MiB bitmap-allocation budget, content/pack/shape keys, refresh/resume invalidation and an explicit clear/reload button. Eviction does not recycle bitmaps still referenced by visible UI. This is a cache budget, not a measurement of total launcher RAM.

### 2. Shared UI motion

- Settings → **حرکت و انیمیشن**: global UI-animation toggle, fade/short-slide/none, speed 50–200%, folder-entry, card-press, Dock-placement and optional power-saving reduction controls, a working scene preview and independent reset.
- A pure policy combines these controls with system animator/window/transition disablement, Activity active state and power-saving state. A faster percentage means a shorter duration. Existing independent Drawer/Dock base durations are retained.
- Home↔Drawer scenes, Home shortcut-page scenes, Home/Dock/Drawer folder-content entry, app-card press feedback and Dock reveal/placement consume the policy. In-flight Dock placement is cancelled/snapped when disabled.
- This is launcher-owned UI motion, not Android app-launch/return/Recents control, shared-element morphing, widget-page animation, or control over native dialog-window enter/exit animation. Folder **content entry** is configurable; native dialog dismissal remains platform-owned. No full animation-engine/MASTER acceptance is claimed.
- The live weather renderer keeps its independent weather enablement/lifecycle/power controls; this UI-motion policy does not stop rain/snow simulation. This preserves existing live-effect capture behavior when system UI animations are disabled. Broader adaptive-weather/reduced-motion product work remains separate.

## Verification and acceptance

Source **`2debb42`**, version **`0.12.0-fasa`**, both modules in one APK:

- Build, JVM tests, lint and stable signing **SUCCESS**: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52478758826
- Signed APK: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52478758826/artifacts/18127860250 (`launcher-release.apk` in ZIP).
- API31 **SUCCESS**: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52478758906 ; check `162347818665` reports **30 tests, zero failures/errors**, `API31_PHASE=all-complete`, reinstall and all six weather-capture phases complete.
- Evidence artifact **`18126802207`** (`Android12-tests-and-captures`).
- Eight new JVM cases cover icon/motion defaults, roundtrip/budgets/reset/original-label search and policy gates/speed bounds. Four new device cases exercise real provider-stream import/oversize refusal, image masking/cache/fallback, editor isolation/reset and disabled-motion scene functionality. Existing 26 Dock/Drawer/widget/weather regressions remain passing.
- Financial `app/` diff is empty; application ID, permanent signing identity and key are unchanged.

Status: implemented / unit-tested / emulator-tested. Physical-device upgrade, visual/OEM acceptance, TalkBack, large-font/landscape and frame/RAM/power profiling remain open. CI disables system animations, and the new motion UI test covers the disabled path: these results do **not** establish active-motion visual quality or 60/90/120Hz performance. No hardware figures are assumed.
