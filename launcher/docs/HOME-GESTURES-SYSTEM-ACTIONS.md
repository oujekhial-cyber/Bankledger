# Home gestures and complete-card dragging — source-only iteration

Owner reports swipe-up not opening Drawer and requests swipe-down for notification shade, double-tap to lock, an empty-space hold menu with smooth entry, and full-card animated dragging in both Dock/Home. The previous **no APK until asked** instruction remains active: no Gradle/APK/device test, push or workflow dispatch in this increment.

## Architecture before implementation

- Existing vertical gestures are attached only to the clock, while the Home LazyColumn consumes other swipes. Move navigation recognition to the stable Home root, before nested scrolling, for quick single-finger vertical gestures on workspace/background and shortcuts. Exclude native widgets, notes, folders, smart-panel controls and Dock. Long-held icon drags, horizontal gestures, edit mode and multitouch must not be reclassified as navigation.
- Empty-space single tap does nothing. Only a stationary hold opens the Home menu; only an empty-space double tap requests the configured lock action. Keep explicit accessible menu actions. Remove the conflicting parent/clock/empty single-tap menu detectors, rather than adding another competing detector. Migrate the old default downward-search/no-double-tap combination once, retaining subsequent explicit customization.
- Use only documented AccessibilityService global actions for notification shade and screen lock (lock requires API28+). Explicit disclosure and user navigation to Android Accessibility settings are required. The service must request **no window content, no gesture injection, no screenshots, no event subscriptions** and make no network/storage calls. No hidden StatusBar API, device-admin enrollment or fake black-screen lock. Failed/disabled/unsupported states remain visible and do not silently change Android settings. Existing Android lock credentials remain authoritative.
- Animate the Home menu surface under the existing lifecycle/system/reduced-motion policy. Do not introduce an unapproved palette or long spring delay.
- Extend measured grab-point-preserving full-card preview and landing from Home to Dock, including folder cover/label. Hide the complete original card while held and during landing; retain real measured rain geometry. Keep the five-slot admission and existing persistent transfer/reorder paths. Source-only tests must cover geometry, recognition/cancel, migration and consent boundaries.

New AccessibilityService declaration is a sensitive optional integration. Store policy/owner physical acceptance remain open; it is never enabled automatically and is not described as a system security bypass.

## Implemented in source (not an acceptance claim)

- `HomeNavigation.kt`: stable-root Initial-pass, single-pointer vertical intent before LazyColumn, stationary empty-space hold and spatially bounded double-tap; horizontal intent and multitouch cancel. A held icon is left to the existing root drag owner. Native widget/note/smart-panel regions have measured disposal-aware exclusions; Home folder controls are excluded. Vertical workspace swipes now navigate, rather than simultaneously scrolling the workspace. Widget/note interactions retain nested scrolling. Existing held-drag edge scrolling remains available.
- Removed all physical single-tap menu handlers, including the parent LazyColumn handler. The empty region still exposes a semantic menu action for assistive technology. `homeTouchMenu` remains a legacy serialized compatibility field but has no physical single-tap effect and no misleading toggle.
- `HomeMenuDialog.kt`: explicit fade/short vertical entry and dismissal controlled by the existing system/launcher/power-save motion policy. Menu palette is unchanged; actions still work. Selecting an action transitions immediately; backdrop/Back dismissal animates.
- Defaults are up=apps, down=notifications, empty-background double-tap=lock. The old down=search/double=none pair migrates once using `homeGestureVersion`; other customized pairs remain. Newly saved explicit search/none pairs survive reload. Settings list both actions and explain optional access.
- `LauncherSystemActions.kt` plus manifest/resource declaration: Android's two documented global actions only. First request without an active service shows disclosure and Cancel/Accessibility-settings choices. It never enables itself or retries/locks automatically after returning. No content retrieval, event subscriptions, gesture injection, screenshots, storage or network implementation. Lock requires API28+; disabled or unsupported execution is reported. OEM settings, Android restricted-settings controls for sideloads, and store accessibility policy remain real limitations; no bypass is provided.
- Dock now captures its complete measured source rectangle and exact grab offset, hides the original, and uses the shared full-card preview/landing for apps **and Dock folders**, preserving original card IDs/colors and Dock presentation. Landing interpolates position and size to measured destination. Per-surface hidden IDs avoid hiding another screen's active source. Existing five-slot admission/transfer/history logic was not replaced.

## Verification actually performed

No Gradle, JVM test runner, instrumentation runner, APK/AAB build, push, CI, signing or version change was performed. No new APK/AAB was found under `launcher/`.

Tree-sitter Kotlin syntax and trailing-whitespace checks passed for the nine implementation/settings files (HomeNavigation, HomeMenuDialog, LauncherSystemActions, HomeScreen, HomeTouchMotion, DockBar, DockDrag, LauncherSettings, SettingsScreen) and three test files. MainActivity's changed dispatcher passed an **isolated** syntax parse; the full activity triggers the parser's existing catch/finally/nested-expression limitations and is not reported as full-file verified. Manifest and both new XML resources parsed successfully; static declaration assertions confirm content/gesture capabilities disabled and no event/screenshot request. `git diff --check` passed, but most launcher files are untracked, so direct whitespace checks were also necessary. These checks do not establish type/API correctness or runtime behavior.

Added source tests: one complete-Dock/folder-geometry case in HomeTouchMotionTest, three gesture-default/migration cases in HomeGestureSettingsTest, and three isolated UI cases in HomeNavigationAndroidTest (vertical vs LazyColumn, single/double/hold separation, excluded region). All remain **unexecuted**.

## Still-open acceptance gates

- Compile Kotlin/Compose and execute JVM/instrumentation sources after owner permits builds; existing historical green CI does not verify this source.
- Physical Home swipe up/down on background/shortcuts; ensure widgets, notes, folders and horizontal page navigation remain independent.
- Consent cancel, accessibility disabled/enabled/revoked, Android/OEM restrictions, unsupported/failed global actions, actual keyguard security and credential behavior.
- Empty-region hold versus tap/double-tap, accessible menu action, Back/outside dismissal, reduced/disabled/system/power-save motion.
- Dock/Home whole-card grab continuity and landing, folder cover/label, cancel/multitouch, edge scroll, cross-surface transfer, full-Dock rejection and no speculative persistence. Home folder's pre-existing editing path is preserved, not redesigned into the app-pin drag owner.
- Physical-device frame pacing and visual approval remain unverified; no claim of finished MASTER acceptance.

### Subsequent authorized build verification
After owner authorization for APK delivery, Build `52523092271` and API31 `52523092359` succeeded on source `7fce9d8` (**66 device tests/0 failures**, including HomeNavigation and HomeTouchMotion cases). Home menu test helpers now use long press rather than the explicitly removed single-tap behavior. English service disclosures were added to pass Lint. Earlier source-only notes are historical; real accessibility enable/revoke/notification/lock and user-device visual/performance/security acceptance remain open. Delivery/evidence: `DRAWER-SCROLL-PERFORMANCE.md`.
