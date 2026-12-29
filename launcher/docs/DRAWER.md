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

Implementation and tests are under development. No successful build, emulator or owner-device acceptance is claimed for 0.11 yet. Prior 0.10 Dock evidence remains separate and does not validate these changes. Do not install or describe this work as a completed release until CI and integrated regression evidence are recorded.

Limits: folder membership is explicit picker-based management, not folder drag/drop; usage statistics are device-local and not exported; folder limits are 20 folders / 64 members; live animation quality, TalkBack, physical-device upgrade, OEM and performance/power acceptance remain outstanding.
