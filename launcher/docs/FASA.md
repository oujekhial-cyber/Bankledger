# FasaLauncher 0.9 — interaction and lighting revision

## Identity
The visible application label is **FasaLauncher**. The user selected option 2 of the generated icon audition; its original artwork is `deliverables/FasaLauncher-icon.png`. The installed icon has mdpi–xxxhdpi raster fallbacks and an API-26+ adaptive version with extra mask-safe breathing room and no white corner backdrop. No Microsoft branding or artwork is included.

The application ID (`com.rahim.paperlauncher`), widget host ID, FileProvider authority, settings/workspace preferences and existing stable-signing alias remain unchanged. This is a rename, not a different application or an automatic fix for older signing-key incompatibility.

## Home and settings
Permanent home toolbar actions and the full-width All Apps button have been replaced by a contextual bottom sheet. Touch empty space/clock to open it; long press always opens it, including when single-tap opening is disabled in settings. Actions include apps, search, widgets, edit/pages, wallpaper, default Home selection and settings. A double-tap action remains configurable; if it is `none`, single tap does not wait unnecessarily for a second tap. Home edit mode exposes page/folder actions and a Done control. Child app/widget interactions retain ownership of their touches.

Settings now use original consistent outline pictograms, compact category rows, selected-value rows and scrollable radio-choice dialogs rather than long horizontally clipped chip rows. The interaction hierarchy is inspired by conventional professional launchers including Microsoft Launcher; this is not a replica, Microsoft integration or feature-parity claim. Existing settings categories, local search, backups and options remain available. Long press on empty Home is reserved as the recovery path to its menu rather than an arbitrary gesture action.

## Actual Android widget manipulation
`TouchWidgetHost`/`TouchWidgetView` host real Android RemoteViews. A stationary Android long-press timeout selects a widget; movement beyond touch slop before the hold cancels selection so normal scrolling can proceed. Once held, raw-screen-coordinate deltas support continuing the same gesture into a drag, as well as later drags of the selected frame. The view owns an otherwise unhandled DOWN, preventing non-clickable widget surfaces from being mistaken for empty wallpaper.

Selected widgets expose a bottom-corner resize handle, Done, deletion confirmation and provider configuration when available. Width fraction and height are stored per widget. Provider horizontal/vertical resize flags and resize min/max limits (including API-31 maximums) are respected. Size updates are delivered through `updateAppWidgetSize`.

Vertical drops reorder widgets within the current page's list slots. Horizontal drops beyond 100dp move to the adjacent existing page; explicit page buttons remain available. This is NOT arbitrary overlapping pixel-position placement. Selection controls are placed after the content and shortcut edit hints are suppressed while a widget is selected, avoiding a layout jump underneath the initial hold. Actual measured translated/resized bounds still drive weather collisions. Deleting a widget does not delete its app.

## Alphabet and glass material
The drawer has a physical-right letter rail when alphabetical grouping/name sort is active and at least two groups exist. Dragging selects the nearest present section, jumps to its header and magnifies that letter/neighbors with an enlarged bubble. Accessible letter clicks also jump. Search results recalculate the groups. Numbers/symbols use `#`; Arabic kaf/yeh variants normalize to Persian equivalents. No empty-letter targets or fabricated app rows are added.

Appearance > میزان شیشه‌ای‌بودن آیکون و کارت controls 0–100% translucency, a reflective top sheen, edge highlight and subtle icon transparency. Card opacity remains independent; high glass values use light text. This is a screen-space material, NOT true backdrop refraction or physically simulated glass.

## Lightning and sunlight
Midpoint-displaced channels generate one 65-point primary leader, six attached secondary branches and twelve attached tertiary branches (19 bounded paths, 227 points). Branches have differing energy and multi-pass optical bloom, cool halo and white-hot core. An approximately 90ms rise decays into a single 1.35s stroke/afterglow; events remain separated by 9–18s. There is no rapid repeated strobe sequence and no thunder audio.

Enabled scene illumination brightens the full screen in sync with the bolt plus a radial source bloom, rather than lighting just the narrow stroke. The old lighting-off preference is respected; new settings default to lighting on, and it remains switchable for users sensitive to changing light. Amount controls the lighting intensity. Raw maximum overlay alphas are .19 for the scene wash and .20 for the source bloom, multiplied by the event envelope and amount.

Sunny mode uses eleven independently modulated inward shafts, four feather layers per shaft, slow angular drift, warm moving source falloff, subdued lens scatter and dust. These are real-time screen-space drawings, not a 3D volumetric renderer or pre-recorded video.

## Test scope and limitations
JVM tests cover settings/migration, Persian index normalization, section offsets, coordinate clamping, widget reorder/width bounds, connected multi-level lightning geometry, deterministic particle state and existing rain/update policies.

API-31 tests use a **real test-APK-only AppWidgetProvider and RemoteViews layout**, temporarily grant widget binding to the emulator host, bind two widgets, select by held touch, resize via the actual handle, reorder via drag and check persisted state. Fixture IDs are deleted and the temporary binding grant revoked afterward; physical devices are excluded by the suite's existing emulator guard. This provider/layout is not in the production APK.

Other device tests exercise Home long-press/menu access, actual glass-slider persistence, all weather-choice dialogs, style/restart persistence, held alphabet magnification/release, production water pixels and screen-wide lightning illumination. Controlled diagnostic PNGs are not screenshots of an end user's device. Existing CI also records the actual populated emulator launcher in each weather mode; lightning/storm recordings now enable scene illumination.

Physical/OEM widget behavior, configuration activities from arbitrary third-party providers, large-font/landscape layout, GPU frame pacing, battery/thermal impact and subjective reference matching still need physical-device/human review. Passing tests do not establish that the design is identical to Microsoft Launcher or the supplied rain footage.

## Verified release candidate
Code **edb0025** (`0.9.0-fasa`):
- Build, JVM tests, lint and ephemeral signing validation: **52330683467**, success. Artifact **18064297784**, `FasaLauncher-debug-apk` (~8.9MB).
- All **11 API-31 instrumented tests**, same-key reinstall preservation and actual per-weather recordings: **52330683298**, success. Artifact **18065726181** (~22.2MB).
- Relevant evidence: `fasa-home-context-menu.png`, `fasa-alphabet-magnifier.png`, `fasa-real-widget-edit.png`, `fasa-real-widget-resized.png`, `fasa-lightning-screen-illumination.png`, plus the actual `weather-*.mp4` captures.
- Earlier revisions exposed a missing scrolling import, an invalid test import, the optional double-tap delay before menu assertions and clipped horizontal choice interaction after a long scroll. The final implementation/tests address these rather than disabling the failing coverage.
- Stable-owner signing is still not configured. These debug artifacts cannot promise an in-place upgrade over an older/differently signed APK. Human visual acceptance and physical-device performance remain open.
