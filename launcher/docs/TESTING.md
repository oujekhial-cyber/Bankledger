# Rain iteration test status

Automated tests added: swept top-edge hit emits splash + attached wetness; miss; removed card cleanup; runoff; five-minute bounded simulation/reset. GitHub Actions runs these alongside compile and Android lint. A green CI build verifies code/tests, not visual accuracy.

Device tests NOT executed in this workspace: no Android SDK/JDK/emulator or attached phone. 60FPS, memory, battery, OEM Home behavior, scroll alignment and perceptual matching remain unverified.

Manual checklist:
- Select Home, press system Home, open/search an installed app; return Home.
- Watch upper card edges: impacts emit upward particles, leave beads, merge and drip. Check rounded corners; no splash should occur in empty column gaps.
- Scroll quickly: wetness follows attached cards; no phantom collision at old positions.
- Disable rain: particles disappear and frame loop stops. Background app: no simulation. Resume: no time jump.
- Restart app: enabled/intensity/speed persist.
- Capture 30s device video and screenshots, document model/Android/resolution/refresh rate. Compare perspective-corrected reference crop against output; do not compare gallery UI.
- Use Android Studio profiler / Perfetto and frame stats for rendering/memory; sustained thermal/battery tests on physical devices required.

Known gaps: original wallpaper/font/icon pack unavailable; three-column list and incomplete rows are approximations pending rectification. No lock screen, widgets, drag/drop, home page editor, camera-glass refraction or GPU fluid solver. Quality is capped, not adaptively benchmarked. Splash particles are screen-space immediately after impact, while beads attach to cards; high-speed scrolling may need velocity transfer. Water shading is highlight-based, not optical refraction.

## Revision 0.3 additional tests
Automated: lower rows have nonzero attenuated impacts; vertical/slanted direction; gravity acceleration of runoff; small beads pin and evaporate. Runoff test now allows edge-hang time.

Required physical-device checks (NOT performed here):
- API 33+ AGSL compilation/rendering and pre-33 fallback, including GPU driver compatibility; ensure highlights are subtle, no thick lines, no shader errors.
- Add widget with binding confirmation and configuration (e.g. clock/calendar); cancel each dialog and check no orphan host IDs. Restart launcher/process; verify widgets persist and taps work. Remove provider and delete unavailable widget.
- Resize and reorder widgets; verify provider receives size options and rain follows moved bounds. Scroll home and apps; switch pages repeatedly, check no stale collisions.
- Vertical, left/right slant persist after restart. Observe lower-row rain for at least 30 seconds at nonzero intensity.
- Widget collision uses host bounds including transparent padding; not provider alpha geometry.
- Measure frame timings/thermal/battery on target phone. No 60FPS guarantee from a passing build.

## Revision 0.4 — settings tests and device checklist
Automated additions: settings/default/changed JSON round trips, defaults for incomplete JSON, range and finite-number validation, unknown version rejection, hidden/pinned normalization; blur zero-radius copy, uniform-edge invariance, light spread/opaque alpha and dimension validation. CI continues rain unit tests, Android compilation and lint.

Manual (not run in workspace):
1. Change every appearance control, switch pages, restart/recreate/rotate; settings persist and water collision geometry matches changed cards.
2. Select JPEG/PNG/EXIF-rotated photos; try invalid/over-20MB files and cancel picker. Previous wallpaper must survive import error. Verify blur only on drawer background, slider 0 gives original, changing sliders rapidly does not accumulate memory. Remove photo, test dim on default gradient.
3. Try each gesture action on clock/gesture area, disabled gesture and all gestures disabled. Test normal widget taps/scrolls unaffected. Search gesture focuses input even when permanent search bar is disabled.
4. Pin/unpin/hide/unhide, reach 8-shortcut cap, reorder favorites, uninstall a favorite app, open Android app info. Recent sort changes after launch through this launcher.
5. Confirm export/import/cancel/invalid/unknown-version/oversized file/reset behavior. Backup contains app identifiers (inform user); no wallpaper or widget migration is implied.
6. Toggle system power saver while rain is active, per-page rain switches, status bar toggle and portrait rotation. Crossfade does not imply control of OS app-launch animation.
7. On small phones/large fonts/landscape and 2–5 columns, inspect accessibility and clipping. App icon size is constrained to available card bounds. Widgets/provider compatibility still needs physical-device checks.

No on-device screenshots/video, FPS, battery or thermal measurements have been produced in this environment.

## Revision 0.6
Additional unit tests: crown contacts exist only after collision; removing a surface removes its contact state; sliding leaves trails; edge suspension precedes detachment; finite memory bounds include new layers; update policy rejects equal/older versions, other package IDs, missing/different signers and accepts higher same-key versions.

API-31 instrumentation uses the production `renderWater` function for controlled impact/runoff frames (4, 9, 16 and 24), checks visible water above the actual card edge and confirms trail/runoff state. These controlled frames are renderer diagnostics, not full-app screenshots or claims of photographic realism. The same workflow also records the actual populated launcher, now for 18 seconds, and tests in-place same-key reinstall retains preferences. Subjective comparison must use the recording and physical-phone review, not just passing pixel assertions.

Stable release provisioning/old-debug migration and limits are documented in `UPDATES.md`. A successful test-key signing build is not a promise that the owner-configured stable signing secrets already exist.

CI capture hardening for 0.6: Android UTP can remove the target APK and app-specific external files after instrumentation. The API-31 suite exports diagnostic PNGs into the emulator's Download test-evidence directory BEFORE cleanup. The capture script explicitly installs the tested debug APK, seeds a documented emulator-only fixture with real installed app components, verifies same-key reinstall preserves that fixture byte-for-byte, and asserts Paper Launcher is the resumed activity before recording. This prevents a recording of the emulator's stock Home from being mislabeled as launcher output. Instrumentation fixture tests are skipped on physical phones to avoid replacing personal launcher settings.

### Verified 0.6 code: 571042b
- Build/JVM tests/lint and ephemeral-key release-signing verification: run **52266045932**, success.
- API-31 instrumentation, production-renderer contact/runoff frames, same-key reinstall preservation and resumed-Paper-Launcher recording: run **52266045989**, success.
- Debug preview APK artifact: **18037529209**. It is not a stable-key release.
- Test report, controlled production-renderer frames and actual 18-second launcher recording artifact: **18038820747**.
- Stable-key release step was intentionally skipped: owner repository signing secrets are not configured. No promise of updating legacy debug installs in place is made.
- Physical-device GPU performance, thermal/battery measurements and subjective visual acceptance remain unverified.

## Revision 0.6.1 — diagonal boundary inflow
Primary rain samples both the top boundary and the upstream left/right boundary, weighted by projected incoming flux. Positive slant enters from the left and travels down-right; negative enters from the right and travels down-left; zero remains vertical. Lower-plane attenuated rain remains enabled. Segment intersections now select the earliest entry into the actual rounded rectangle (straight sides and circular corners), independently of surface-list order. Contact crowns rotate to the entry normal and splash particles eject outward; existing bead/runoff rendering is retained.

New JVM regressions cover both screen-side sources, both side impacts/contact normals/outward particles, rounded-corner misses and entries, rejection of exiting segments, nearest-hit ordering at high speed, and vertical mode. New API-31 instrumentation checks visible pixels OUTSIDE each struck side using the production renderer and exports `water-diagonal-from-left.png` and `water-diagonal-from-right.png`. These are controlled renderer diagnostics, not screenshots of a user's phone.

### Verified code: 90e6411
- Build/unit tests/lint/ephemeral signing: **52281385551**, success.
- API-31 instrumentation including both diagonal splash pixel checks, same-key reinstall preservation and actual launcher capture: **52281385468**, success.
- Debug APK artifact: **18044391804** (version `0.6.1-diagonal`).
- Android-12 test/capture artifact: **18043712657**.
- Owner stable signing is still not configured; the debug APK is not guaranteed to update a previously installed APK. Physical-phone visual acceptance/performance remain unverified.

## Revision 0.7 — default capsule style
New JVM regressions verify capsule defaults for fresh/missing-field JSON, invalid-style fallback, explicit classic round-trip, compact presentation values and preservation of saved classic dimensions. API-31 instrumentation verifies live home shortcuts are 48dp high, no wider than 161dp and physically left-aligned; switches to classic through the actual settings UI; restarts the activity; verifies the selected style and restored 60dp card height. It exports `capsule-home.png` and `classic-home.png`. The test explicitly waits for asynchronous installed-app loading after restart rather than assuming Compose idleness implies IO completion.

### Verified code: fcaf8c0
- Build/JVM tests/lint/ephemeral-key signing verification: **52295062539**, success.
- API-31 instrumentation, style switch/restart/geometry, existing water pixel checks, same-key reinstall preservation and actual launcher recording: **52295062553**, success.
- Debug APK artifact: **18049847082**, version `0.7.0-capsule`.
- Android-12 report/captures artifact: **18051120470**.
- Two earlier attempts exposed test-navigation and asynchronous-load assumptions in the new test; both were corrected before the successful final run.
- The workspace network could not download the evidence ZIP from GitHub's redirected blob host (EOF). No manual screenshot comparison or physical-phone performance/visual acceptance is claimed. Owner stable signing remains unconfigured; the debug artifact is not guaranteed to update older debug installs in place.


## Revision 0.8 — reference cards and six live weather modes
Verified code **13d3b2a**: build/JVM/lint/signing-check run **52302764228** and API-31 test/capture run **52302764194**, both successful. Debug artifact **18053905798**; test and actual per-weather recordings artifact **18053068415**. See [WEATHER.md](WEATHER.md) for exact test scope, evidence filenames, safety limits and open human/physical-phone acceptance checks. The new capsule-to-reference migration preserves workspace/settings; all six selectors and restart persistence are exercised through the real settings UI. Pixel assertions and a successful build are explicitly NOT proof of reference-matched visual quality.

## Revision 0.9 — FasaLauncher
Verified **edb0025**: **52330683467** build/JVM/lint/signing validation and **52330683298** API-31 device/capture suite, both successful. All 11 device tests pass, including real RemoteViews widget long-press/resize/reorder and persistence, Home context menu, held alphabet zoom, glass-slider persistence, radio-choice selection/restart and scene-wide lightning illumination. Debug APK **18064297784**; device reports/captures **18065726181**. See [FASA.md](FASA.md) for exact interaction limits, selected icon provenance, test fixture isolation, evidence filenames and remaining physical/human acceptance checks. No full Microsoft Launcher feature-parity or physically refractive/volumetric rendering claim is made.
