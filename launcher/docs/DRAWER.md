# App Drawer — integrated implementation and acceptance evidence

## Architecture and preservation boundary

The existing drawer is `AppsScreen` in the launcher module, hosted by `MainActivity`'s Home/Apps crossfade. Existing `AppCard`, `AlphabetRail`, app menu, icon packs, wallpaper and weather surfaces remain shared implementation points; no replacement of the Home workspace or Dock stores is intended. `LauncherSettingsStore` already provides JSON persistence and backup transport. The financial `app/` module is outside this change.

## Current implementation

- Independent nested `drawerSettings` with one-time fallback from legacy shared appearance fields. Existing nested settings take precedence thereafter.
- Grid/list selection, responsive effective columns, independent sizing, label controls, alphabet headers/rail and transition duration honoring system/launcher motion disablement.
- Persian/Arabic normalization, accents, digit normalization, case-insensitive token search over label/component. Search ignores category/quick filters but always respects hidden apps.
- Name/install/recent/frequent sorting. Recent/frequent measure only successful launches from this launcher; no Usage Access permission or claims about system-wide history.
- Categories use Android application metadata; missing metadata is Other. No network classification.
- Drawer-only folders: create, rename, choose members, move membership between folders, remove grouping without uninstalling. Search exposes matching members directly. Hidden members remain hidden. Missing/uninstalled members are retained for reinstall rather than silently deleted.
- Persian/English body strings and layout direction. Whole launcher localization is not claimed.

## 0.11.0 baseline evidence (historical)

Source `85214b7` passed both integrated checks:

- Build, JVM tests, lint and stable signed APK: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52471735480
- APK artifact: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52471735480/artifacts/18124041694 (`launcher-release.apk` inside ZIP).
- API 31: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52471735413 — check `162324801061` reports **21 tests, zero failures/errors**, `API31_PHASE=all-complete`, reinstall and all six weather capture phases.
- Evidence artifact: `18124770902`, `Android12-tests-and-captures`.
- Added 15 JVM cases for catalog/normalization/privacy/sorting/geometry/settings/migration/folder validation and two emulator UI cases for search privacy, folder members, layout and folder creation. Existing Dock/widget/weather regressions remain in the combined emulator suite.
- Financial `app/` diff remains empty. Application ID and permanent signing identity are unchanged; version is `0.11.0-fasa`.

This establishes implemented/unit-tested/emulator-tested status, not owner-device acceptance or full MASTER completion. Emulator reinstall is not proof of upgrading the owner's installation. System animations are disabled in this CI environment, so functional transition coverage is not visual motion acceptance.

Baseline 0.11.0 used picker-only folder membership; the 0.11.1 completion below supersedes that limitation. Usage statistics remain device-local and are not exported. Folder limits remain 20 folders / 64 members. Live animation quality, TalkBack, physical-device upgrade, OEM and performance/power acceptance remain outstanding.

## 0.11.1 completion — pre-implementation architecture record

Remaining folder manipulation will reuse the existing immutable `DrawerSettings` JSON boundary (no workspace/Dock migration). A pure `DrawerEdits` policy will validate destination capacity and membership before returning a changed snapshot. The UI will use a drawer-scoped drag controller with root-space hit targets, disposable target registration, absolute RTL-independent ghost placement, edge scrolling and cancellation when editing closes or the view is disposed. Main-drawer organizing mode separates long-press drag from the existing app context-menu gesture. Folder-dialog drag stays within its own window; an explicit return-to-drawer target avoids trying to drag across Android dialog windows. Buttons/pickers will provide the same operations without dragging, including reorder and extraction. UI commits read the latest settings rather than a drag-start snapshot, so stale targets cannot overwrite intervening edits. Hidden/missing apps cannot be introduced by a drag; retained missing/hidden members still count toward capacity. Automated pure-policy and actual-pointer UI tests precede release acceptance.


## 0.11.1 — implemented interaction and latest evidence

### Owner interaction

1. In the drawer tap **چیدمان پوشه‌ها / Organize folders**. Existing app long-press menus remain unchanged outside this mode.
2. Hold an app and drop on a folder to add it; hold an app and drop on another top-level app to create a folder. Hold a folder and drop on another folder to change folder order.
3. Tap an app in organizing mode to select a destination folder without dragging. Tap **پایان چیدمان / Done organizing** or Back to leave this mode.
4. Open a folder: hold/drop members to reorder. Drop a member on **بازگرداندن به فهرست برنامه‌ها / Return to app drawer** to remove only its grouping, not uninstall it.
5. Each member's **گزینه‌ها / Options** offers Previous, Next, Return to drawer and destination folders. Previous/Next folder buttons offer non-drag folder ordering. The picker, rename/save/cancel, app menu and confirmed folder deletion remain available.

### Preservation and geometry

- Edits are pure validated commands (`DrawerEdits`), committed to the latest immutable drawer settings. A missing destination, full folder, hidden/uninstalled source or stale membership does not remove the source or evict another member.
- Drag state/targets are drawer-scoped and disposable. Root-space hit tests and an absolute ghost avoid mirrored RTL coordinates. Leaving organizing mode or disposing/cancelling the pointer gesture clears drag state. Dropping outside a target does nothing.
- Long-press input belongs to the viewport, not a lazy cell, so scrolling the source offscreen does not dispose the gesture. After long-press acquisition, Initial-pass consumption prevents the nested list scroll recognizer from stealing vertical drags. Edge scrolling uses the actual viewport.
- Folder drag/extraction stays within the dialog's own Android window. Cross-window drag from the main drawer into an already-open dialog is not claimed; move-to-folder buttons/picker cover this path.
- Picker saves retain hidden/uninstalled members that it cannot present, respect the 64-member budget and retain existing selected-member order. Cancelled rename text is discarded on reopening.
- Home, Dock, installed apps and hidden-app policy are not mutated by drawer grouping commands. JSON backup includes folder/member order using the existing settings schema; no signing or financial-module changes.

### Final verification

Source **`bfa06b0`**, version **`0.11.1-fasa`**:

- Build, JVM tests, lint and stable signing: **SUCCESS**, https://github.com/oujekhial-cyber/Bankledger/actions/runs/52476104650
- Signed APK: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52476104650/artifacts/18124774060 (`launcher-release.apk` in ZIP).
- Android 12 / API 31: **SUCCESS**, https://github.com/oujekhial-cyber/Bankledger/actions/runs/52476104626
- Check `162339124818`: **26 tests, zero failures/errors**, `API31_PHASE=all-complete`, reinstall and all six weather capture phases completed. Evidence artifact **`18125891927`**.
- Added ten JVM folder-command cases and five UI tests: actual LTR/RTL add/reorder/extract gestures, button-only member management, edge scrolling past source-cell disposal, outside-target cancellation and app-on-app grouping. These run alongside existing drawer privacy and Dock/widget/weather regressions.
- Intermediate source `513be83` exposed three vertical-gesture/edge-scroll failures; those are not counted as success. The Initial-pass fix above passes the same tests; they were not removed or weakened.
- The financial `app/` diff from the preceding release is empty.

Status: implemented / unit-tested / emulator-tested, **not owner-accepted**. Emulator reinstall does not establish upgrade compatibility of an unknown owner installation. CI disables system animations, so no active-motion visual quality or physical frame/RAM/battery figures are inferred. Full MASTER completion, physical-device TalkBack/large-font/small-landscape/OEM/upgrade acceptance and hardware profiling remain open.
