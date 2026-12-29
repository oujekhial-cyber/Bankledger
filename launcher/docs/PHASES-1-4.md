# Joint execution of MASTER phases 1–4

Owner selected the **first four full MASTER phases**, not four small modules. Baseline: `dcd9da3`, 0.14.0, 41 passing API31 tests. This file is the shared gate/status ledger. No incremental feature or green build alone completes one of these phases; no small-change APK delivery is requested.

## Architecture reviewed before implementation

- Home pins/settings and workspace pages/folders are separate immutable JSON boundaries, with an existing journal for coordinated changes. HomeShortcuts still chunks order lists; native widgets and notes are separate scrolling items. Dock must remain a five-visible-slot horizontal bottom-centered component, with all overflow content preserved.
- Typography/theme colors are spread across MaterialTheme and reference-specific card/wallpaper painters. Default reference visuals must not be replaced by an invented palette. Safe first theme work: existing palettes, built-in fonts, bounded text scaling, working preview/apply/cancel, and portable settings. A light-mode checkbox before auditing hardcoded foreground/background colors would be fake completion and is not planned.
- Motion policy exists, including system/lifecycle gates, but the full shared transition/drag engine and physical frame acceptance remain open. Grid placement must not animate scrolling or corrupt drag target coordinates.
- Weather is a real local graphics simulation with registered surfaces. There is no online forecast provider or INTERNET permission. Source/provider/privacy selection is an explicit gate before any city submission. Frame budgets can be added/tested locally without pretending to provide forecasts.

## Full phase gates

| Phase | Implementation gates still required | Acceptance gates | Status |
|---|---|---|---|
| 1 Core | collision-aware empty-cell Home layout, spans/native widgets, coherent placement/history/migration and Android integration | persistence/old backup/journal regressions; real Home↔Dock behavior | implementing |
| 2 Design | theme studio with actual preview/cancel/import/export; readable light/dark/auto, font and complete RTL/LTR/settings integration; widget coverage | approved reference preservation, large-font/accessibility/OEM visual review | implementing |
| 3 Motion | shared page/folder/placement/drag policy and transitions with cancellation/lifecycle/reduced motion | functional tests AND physical 60/90/120Hz frame review | implementing |
| 4 Weather | measured surface behavior/quality budgets, provider/city/cache/offline integration, remaining materials | provider/privacy decision, network failure tests, physical power/visual acceptance | implementing; online provider decision pending |

## First internal checkpoint (not a four-phase release)

Implement persistent empty-cell **shortcut** placement and accessible slot selection while retaining the legacy layout as a selectable fallback; share placement animation with existing policy. Add real typography/palette preview and a bounded renderer frame/quality policy. These are dependency work for all four phases, not completion of the table above. Notes/native AppWidget spans, full theme modes, full animation engine and forecast service remain explicit open gates. Financial `app/`, signing identity and existing data are preserved. Internal CI can run incrementally; a user-facing APK should not be presented as completing all four phases until the gates are honestly resolved.

## Internal checkpoint A implemented (verification pending)

- Optional shortcut grid stores bounded per-component slots in backward-compatible settings JSON. It preserves empty cells, repairs collisions without dropping IDs, swaps occupied targets and keeps other-page positions. Legacy row order remains untouched. Empty-slot picker supplies an alternative to drag. Layout lock gates both actions. Folders, notes and native widget spans are **not** integrated yet; grid placement is **not** included in session undo yet.
- Theme-bound typography now supports system/serif/monospace at 85–125%, with a local draft and explicit preview/apply/cancel. Uses existing palettes only and preserves system font scaling. Fixed-size clock/icon labels remain independently controlled. Light mode/full theme studio/translations remain open.
- Placement fade reuses folder entry's cancellation/system/lifecycle/power-save gates; does **not** claim interpolated spatial dragging.
- Rain/atmosphere use the same monotonic 30/60fps budget, bounded 60Hz simulation substeps and pause reset. No provider/network permission/data submission added. Physical power/frame measurements remain open.
- Added 10 JVM cases and 2 device UI cases for these foundations. CI outcome pending; no four-phase release claimed.

## Weather source decision (owner response)

Owner requested **both selectable sources**, with manual effect selection active for tests. Implemented default offline/manual; optional Open-Meteo city search + current conditions, with a separate explicit city-sharing consent. Manual-effect override defaults ON even after selecting online. No GPS permission. INTERNET is a normal manifest permission, not a runtime permission dialog. Data requests happen only on explicit Search/Refresh, not on launch or in background. Consent revocation clears private city/cache; source-off blocks future requests and ignores already in-flight results. Reset disables source, clears consent/cache and restores manual effect override. Private weather state is excluded from transferable layout backups.

Bounded HTTPS transport uses fixed provider endpoints, rejects redirects and oversized/malformed replies, finite timeouts and validated units/coordinates/WMO codes. One last-good current reading is cached privately; older-than-one-hour/future retrieval timestamps never drive automatic effects. Unsupported cloudy visuals fall back to manual rather than inventing sunshine. Network failures preserve but label cached data. Provider attribution is shown. The free service is for personal use; commercial distribution needs terms review. **Live provider interoperability is not yet verified** (sandbox outbound allowlist excludes provider). Multi-day forecast, automatic refresh/location, additional weather materials and real-device battery/performance validation remain open.

Checkpoint A CI: build/JVM/lint/signing passed on `8a47144`, build 52489429455. API31 ran 43 tests: 42 passed, one studio test failed because it attempted to click an option without first opening its selector. Test corrected to use the actual selector/option interaction; no assertion removed. Additional provider parser/controller fixture tests added; rerun pending.

### Checkpoint A follow-up

Shortcut placement is now routed through `HomeEdit.Place` → existing coordinated journal → session history. Undo/redo includes slot positions, preserves current theme and refuses stale slot/page structures. Pure planner checks same-page visible membership, hidden/folder exclusions and lock before a write. Full history of widget resize/add and all other interactions remains open. Responsive grid columns keep targets at least 48dp when available width permits, and edit mode adds a spare row for accessible moves even when existing rows are full.

Provider response also requires `is_day`: clear nighttime conditions never select the sun effect. No moon material is fabricated; nighttime clear/cloud-only conditions use the explicit manual fallback. Baseline online implementation `379f89b` passed build/JVM/lint/signing (52491515366) and API31 (52491515416), **45 tests, 0 failures/errors**, including consent/cache fixtures. Grid-journal and subsequent condition-label/daylight changes require the final CI rerun.

## Final internal checkpoint evidence — 2026-12-10

Source `3bf792c` (still an internal checkpoint, **not** a completed four-phase release):

- Build/JVM/lint/permanent signing: **52493299372 SUCCESS**. 14 added JVM cases in HomeGridTest (6), PhaseFoundationTest (5), OnlineWeatherTest (3).
- Android API31: **52493299436 SUCCESS**, check **162396615168**, **45 tests, 0 failures/errors** (four new device cases in two classes). Includes actual selector apply/cancel, slot picker persistence/lock and isolated fake-client privacy/cache tests. Existing in-place debug reinstall and all six production weather captures completed.
- Artifacts retained by CI: signed internal APK **18134080148**, device tests/captures **18132652983**. VersionName intentionally remains the baseline during this internal program; no user-facing four-phase APK release announced.
- Local signing guard suite: **11 passed**. `app/` and signing pin unchanged from `dcd9da3`; no signing material regenerated.
- Live Open-Meteo service compatibility **not tested** (provider outside sandbox network allowlist). No provider request was made by these tests. Physical upgrade, motion smoothness, weather quality/battery, accessibility/OEM review and all remaining full-phase gates above remain **unverified/open**.

Next implementation gates: unified Home spans for native widgets/notes/folders; full interaction history and page/Dock acceptance; complete theme modes/RTL-LTR/accessibility; spatial drag/page motion beyond placement fade; multi-day/service resilience/refresh design and real-device weather acceptance. Do not mark phases 1–4 complete on the strength of this checkpoint.
