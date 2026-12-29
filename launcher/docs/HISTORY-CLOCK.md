# Paired delivery: guarded Home history + internal clock/date

## Architecture review before code

Baseline `9ac9e5d`: bulk Home operations produce pure plans committed through the existing settings/workspace journal. There is no Home undo history; restoring an entire old LauncherSettings would incorrectly overwrite newer icon/note text settings. The internal clock currently formats Date inside HomeScreen and ticks even while not visible. Dock defaults are nominally one row/five columns, but fixed-width cells can clip the fifth icon on phones, and short rows need true centering.

This pair will add a bounded session-only Home history of structural projections (pins, pages, assignments, folders and note page mappings), with current-state guards and merges that preserve newer note text/icon/settings changes. Only successful bulk Home/page-removal plans are recorded; external structural changes invalidate history. Undo/redo uses the same durable journal and respects Home layout lock. It is not a full workspace history or persistent backup history.

Clock/date presentation will be extracted with a lifecycle-aware ticker, configurable digital/analog form, explicit system/custom timezone, and localized Gregorian/Persian date selection using Android's ICU on supported API24+. Settings persist in the existing JSON; no network/location/alarm permission or fake provider is needed. Existing clock gestures remain on their parent Home surface. Analog visuals use existing accent colors only; weather/date are not network forecasts.

Owner-requested Dock correction is part of this release: old saved layouts migrate once to one horizontal row/five visible slots/full available width; content and folders remain intact and >5 entries scroll. Responsive cells fit five touch targets when physical width permits, short rows center, and the dock remains bottom-centered independent of scrollable Home content. Device orientation stays automatic; this is a horizontal dock, not forced landscape. Financial app/signing identity remain unchanged.

## Owner guide and limits

### 1. Guarded Home undo/redo

- Open **مدیریت گروهی خانه** from the empty-space Home menu or Settings → **خانه و ساعت**.
- Successful bulk page/folder/group/remove commands and deletion of the last Home page now record a structural before/after pair. **واگرد / ازنو** buttons are enabled only for compatible state and unlocked Home.
- The 20-step history belongs to this Activity session; recreation/restart clears it. It is not exported and does not track drag reorder, single-app context-menu changes, native widget size changes or note editing.
- Current pins/pages/assignments/folders/note-page identities must match the expected projection. External structural changes refuse stale replay. Newer note text/size, icons and unrelated settings are preserved by merging only recorded structural fields. Current Dock content is retained.
- Replay uses the existing durable journal; failed persistence does not advance history stacks. Home lock and hidden-app checks remain authoritative. These journal commits retain the existing behavior of clearing session Dock undo history; they do not remove Dock content.

### 2. Internal clock and date

- Settings → **خانه و ساعت**: digital/analog display; Gregorian/Persian date calendar; system/Persian/English language; system timezone or an explicit valid timezone ID. Common timezone choices and a validated custom ID field are functional.
- Existing 12/24-hour, stacked digital layout, seconds, size and show-date controls are retained. The analog clock draws working hour/minute hands and optional seconds, not a static picture. Android ICU formats the actual Persian calendar, not a fixed year offset.
- A timezone changes only the launcher's display. It does not change Android's system clock/timezone, request location/network/alarm permission, provide forecasts, or schedule reminders.
- Periodic updates stop while the owning launcher content is inactive/disposed or both clock/date are hidden. Resume and time/timezone/locale broadcasts refresh the display. Existing parent gestures remain usable.
- This is the internal Home clock, not a newly exported Android AppWidget or a complete clock/alarm suite. Advanced analog styles, drag/free-cell clock placement and full visual acceptance remain open.

### Requested Dock layout

- Default/legacy geometry is one horizontal row, five visible slots, full available width, centered at the bottom of Home. The legacy marker migration preserves existing shortcuts/folders, background, lock and other settings; modern exported settings preserve later deliberate geometry choices.
- Responsive cells/padding/gaps fit five complete touch targets whenever the chosen panel is at least 240dp wide. Smaller custom widths/windows must scroll rather than shrinking targets below 48dp. More than five stored entries are retained, up to the existing 12-entry capacity, and scroll into view; short rows center their actual icons.
- Home edit controls are above, not below, the Dock. Device orientation is still automatic; “horizontal” applies to Dock layout, not forced phone landscape.
- No arbitrary five apps or fake empty icons are inserted. Existing selected apps remain selected; an empty Dock remains empty until populated through its management UI.

## Final verification — 0.14.0-fasa

Source **`b18551d`**:

- Build/JVM/lint/stable-signing **SUCCESS**: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52486080501
- Shared signed APK: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52486080501/artifacts/18128264919 (`launcher-release.apk` in ZIP).
- API31 **SUCCESS**: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52486080477 ; check **`162372298928`** reports **41 tests, zero failures/errors**, `API31_PHASE=all-complete`, reinstall and all weather-capture phases completed.
- Evidence artifact **`18130916084`**, `Android12-tests-and-captures`.
- Six added JVM cases cover guarded history merges/failures/lock/staleness, one-time Dock migration and responsive five-slot geometry, and clock validation/backup. Five added device cases cover actual ICU Persian date/timezones, selectable clock modes, real Home bottom-centered five-slot/overflow and short-row geometry, and journaled UI undo/redo preserving newer note text.
- Financial `app/` diff from `9ac9e5d` is empty. Application ID and permanent signing identity are unchanged.

Status: implemented / unit-tested / emulator-tested, **not physical-device accepted**. Full Home grid/history, comprehensive clock styles/widgets, owner upgrade/reboot, TalkBack/large-font/small-landscape/OEM acceptance and frame/RAM/power profiling remain open. Emulator success and disabled-system-animation captures do not establish natural active-motion quality or hardware benchmarks. Full MASTER completion is not claimed.
