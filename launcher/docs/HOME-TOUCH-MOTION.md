# Home touch motion — source-only iteration

Owner requested direct, fluid Home icon dragging with animated motion, and explicitly **no APK until requested**. No Gradle assembly, connected device test, workflow dispatch or push is authorized in this iteration. Existing push workflows build APKs, so leave changes local. No version/signing/financial-module change.

## Architecture before code

- Reuse the stable Home root above both shortcuts and floating preview, and the single-pointer recognition/cancellation path proven by the Dock work. Do not give a lazy cell ownership of the held pointer.
- Ordinary Home shortcuts become directly draggable without edit mode. Tap still opens an app; a stationary hold/release opens options. Home layout lock blocks movement, not launching. Folders/native widgets keep their existing behavior.
- Movement follows the actual finger in both axes without tween lag. Preserve the finger's original grab point and original card size, rather than replacing a Home card with the small Dock ghost.
- On release or cancellation, animate the preview to the measured final Home cell; hide the underlying duplicate until landing completes. Neighboring cards animate spatially when their slots/order change. Settings/system reduced motion and inactive/power-saving gates remain authoritative; dragging itself must still follow the finger immediately.
- Final placement remains on the existing collision-aware grid (or reference row layout). This means free movement **during the gesture**, not permanently overlapping pixel coordinates, preserving the earlier snap-grid requirement and existing data schema.
- Reuse existing persistence/history for grid placement. An outside/canceled/multitouch gesture never changes storage. No speculative writes while moving. A completed Home→Dock transfer still uses the existing full-Dock admission check.

## Verification policy

Add pure model and actual gesture/animation tests as source. Run only non-APK checks available locally. Device execution and visual/frame acceptance are explicitly pending until APK generation is allowed. Do not reuse the previous 0.15 green CI as evidence for this change.

## Implemented in source — not built or accepted yet

- Added a direct Home-pin owner on the same stable root as the Dock owner and previews. It preserves tap/menu alternatives and excludes folders/native widgets from the new pin-only gesture.
- Home preview uses the full card's measured dimensions and exact original grab offset. It is placed in physical top-left coordinates, independent of RTL, rather than the Dock's small centered ghost. The original duplicate is hidden while dragging/landing; the moving preview updates its measured rain surface and restores the resting surface on disposal.
- Added measured landing/return motion and component-keyed spatial placement state for both the reference rows and optional empty-cell grid, using the existing motion policy. No schema or wallpaper/palette change.
- Row swaps now use `HomeEdit.Swap` and the existing journal/history route. Grid placement retains `HomeEdit.Place`. Drop gaps resolve to the closest measured cell inside the shortcut area; clock/widget space and outside locations are not invented placement cells. No write occurs until a valid release.
- Native-vsync bounded edge scroll uses the existing touch scrolling helper. Additional fingers, lifecycle/config/page changes, layout locks and new gestures cancel/replace transient drag state. Serial numbers stop an older landing from clearing a newer one.
- Added **5 JVM test cases** (grab geometry, cancellation/landing identity, commit count/Dock preservation, hit testing and guarded row plans) and **2 Android test cases** (diagonal full-card movement with deferred persistence; second finger on preview). These are test source, **not executed**.

## Checks actually performed

- Parsed the eight changed/new Kotlin implementation/test files with tree-sitter Kotlin: syntax checks passed after formatting property setters onto separate lines. This is **not** Kotlin compiler, Compose type, behavior or instrumentation verification.
- Trailing-whitespace checks on those eight files and local `git diff --check` passed.
- No `.apk`/`.aab` present in `launcher/` at the final check. No Gradle tasks, device tests, GitHub workflow dispatch, push, version bump or signing operation performed. Previous 0.15 CI results are historical and do not verify this code.
- Still pending once authorized: compile/unit/instrumentation, real animation frames, scroll/release/cancel interactions, RTL/TalkBack, rain alignment during movement, physical smoothness and regression suites.
