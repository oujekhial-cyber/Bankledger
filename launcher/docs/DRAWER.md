# App Drawer — integrated work in progress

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

## Acceptance status

Source `85214b7` passed both integrated checks:

- Build, JVM tests, lint and stable signed APK: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52471735480
- APK artifact: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52471735480/artifacts/18124041694 (`launcher-release.apk` inside ZIP).
- API 31: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52471735413 — check `162324801061` reports **21 tests, zero failures/errors**, `API31_PHASE=all-complete`, reinstall and all six weather capture phases.
- Evidence artifact: `18124770902`, `Android12-tests-and-captures`.
- Added 15 JVM cases for catalog/normalization/privacy/sorting/geometry/settings/migration/folder validation and two emulator UI cases for search privacy, folder members, layout and folder creation. Existing Dock/widget/weather regressions remain in the combined emulator suite.
- Financial `app/` diff remains empty. Application ID and permanent signing identity are unchanged; version is `0.11.0-fasa`.

This establishes implemented/unit-tested/emulator-tested status, not owner-device acceptance or full MASTER completion. Emulator reinstall is not proof of upgrading the owner's installation. System animations are disabled in this CI environment, so functional transition coverage is not visual motion acceptance.

Limits: folder membership is explicit picker-based management, not folder drag/drop; usage statistics are device-local and not exported; folder limits are 20 folders / 64 members; live animation quality, TalkBack, physical-device upgrade, OEM and performance/power acceptance remain outstanding.

## Next completion pass — architecture before code

Remaining folder manipulation will reuse the existing immutable `DrawerSettings` JSON boundary (no workspace/Dock migration). A pure `DrawerEdits` policy will validate destination capacity and membership before returning a changed snapshot. The UI will use a drawer-scoped drag controller with root-space hit targets, disposable target registration, absolute RTL-independent ghost placement, edge scrolling and cancellation when editing closes or the view is disposed. Main-drawer organizing mode separates long-press drag from the existing app context-menu gesture. Folder-dialog drag stays within its own window; an explicit return-to-drawer target avoids trying to drag across Android dialog windows. Buttons/pickers will provide the same operations without dragging, including reorder and extraction. UI commits read the latest settings rather than a drag-start snapshot, so stale targets cannot overwrite intervening edits. Hidden/missing apps cannot be introduced by a drag; retained missing/hidden members still count toward capacity. Automated pure-policy and actual-pointer UI tests precede release acceptance.
