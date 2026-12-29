# Paired delivery: Home management + local note widgets

## Architecture review before implementation

Baseline `95b090c`: Home pins live in `LauncherSettings`, page/folder metadata in `WorkspaceStore`, and native Android widget IDs/geometry in `WidgetController`. Cross-store edits already have a recoverable `WorkspaceTransferJournal`. Home is a scrolling shortcut/widget workspace, not a free-cell grid. Native widgets must remain real and interactive. The `app/` financial module is out of scope.

This pair will add a persisted **Home layout lock** (not a security/app lock), a pure validated bulk-shortcut policy and a management sheet. Multi-container settings/workspace commands reuse the existing journal. Destination validity/capacity is checked before removing sources. Existing Dock lock stays independent; Home↔Dock transfers respect both locks. Manual Home structural mutation paths (drag, folder/page controls, widget resize/move/removal, pin/hide actions that remove Home pins) must respect Home lock. Navigation, app launch, native widget interaction and note text editing remain allowed. Explicit settings restore/reset remains an owner-controlled operation.

Local note widgets will be actual editable launcher content, not static images or pretend native AppWidgets. A bounded model in existing settings JSON provides title/body/page/size, add/edit/confirmed-delete, reorder and backup roundtrip, without network/storage permissions or native widget IDs. Note bounds register in the existing weather-surface map. Home lock preserves note geometry/removal while allowing text edits. Page removal must move notes to a remaining page with the rest of the workspace, in one journaled plan. No external note sync, encryption, reminders or OS-wide widgets are claimed.

Status: implemented and verified as recorded below. Free-cell grid, full Home history, all built-in widget types, owner-device/OEM/upgrade, TalkBack and physical profiling remain outside acceptance for this pair.

## Owner guide and exact scope

### 1. Home management

- Empty-space Home menu → **مدیریت گروهی خانه**, or Settings → **خانه و ساعت** → **انتخاب و انتقال گروهی میان‌برها**.
- Select individual pinned shortcuts or Select all; move the whole selection to an existing page/folder, create a folder from it, or remove only those Home shortcuts after confirmation. Missing/stale selections, hidden items, invalid pages and full destinations refuse the complete operation before source membership changes.
- New grouped folders use the page of the first selected shortcut (including its source folder's page). Folder capacity remains 64; Home remains at most 64 pins / 30 folders / 5 pages. This is batch **shortcut** management, not multi-selection of native widgets or entire folders.
- The existing replayable journal commits both stores. Successful reload tests verify grouping/pins. As with existing journaled transfers/imports, these commits clear session Dock undo history; Dock content itself is preserved by Home-only commands. Full Home undo/redo is not part of this delivery.
- Home menu → **قفل چیدمان خانه**, or Settings → **خانه و ساعت** → the same toggle. This prevents accidental Home shortcut moves/removal, folder/page changes, widget editing and Home↔Dock transfers. Normal app launch, page navigation, native widget interaction and note text edits remain allowed. Dock-only copy/reorder remains independent of Home lock.
- This is **not a security lock/PIN/app lock**. Explicit appearance settings and confirmed backup restoration/settings reset are owner controls, not a security boundary.

### 2. Local note widgets

- Home empty-space menu → **افزودن یادداشت**, or Settings → **یادداشت‌های خانه** → **یادداشت تازه**.
- Set a title/body, page, width (35–100%) and height (96–360dp). Save commits; Cancel keeps the previous note. Tap a note to edit. The note's body scrolls within its card.
- Move notes before/after one another from the editor. Confirmed deletion removes one note only; it does not erase older backup files. At most 20 notes, each title 60 characters and body 2,000 characters.
- Home layout lock still permits title/body changes, while rejecting new-note creation, geometry/page changes, reordering and deletion. A pure save policy preserves old geometry even if a stale editor attempts to send new dimensions.
- Removing the last Home page remaps shortcut/folder/native-widget assignments and note pages in one journaled plan. Notes imported with a page beyond the available Home pages render on the last available page until edited/remapped; text is retained.
- Cards use actual bounded geometry, register `home:note:<id>` weather collision surfaces, match their 14dp corner and remove the surface when disposed.
- Notes are real launcher-local content, **not Android AppWidget providers**, images, reminders, external synchronization or encrypted storage. Existing native AppWidgets and their binding/permission flow remain separate and unchanged.

## Data preservation and privacy

- Notes are inside the existing settings JSON and portable backup; no native widget IDs or external URI permissions are added. No network, contacts, storage, location or accessibility permission is requested.
- **Settings reset preserves note text and geometry.** Note deletion has its own confirmation. Explicit backup restoration replaces notes too, including clearing current notes when the selected backup has no notes; its confirmation warns about this.
- Backup JSON is **not encrypted** and includes note contents. Do not store passwords/secrets here or share a backup without reviewing it. The existing 1MiB backup transport limit/pre-truncation guard remains in force; a combined over-budget backup refuses export rather than truncating an existing destination.
- Financial `app/`, application ID and permanent signing key are outside this change.

## Final verification — 0.13.0-fasa

Source **`b37e8f0`**, both modules in one signed APK:

- Build, JVM tests, lint and stable signing **SUCCESS**: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52482890043
- Signed APK: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52482890043/artifacts/18128548099 (`launcher-release.apk` inside ZIP).
- Android 12 / API31 **SUCCESS**: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52482890042
- Check **`162361638772`** reports **36 tests, zero failures/errors**, `API31_PHASE=all-complete`, reinstall and all six weather-capture phases completed. Evidence artifact **`18129790456`**.
- Eleven new JVM cases cover migration/roundtrip, bulk destination/lock/capacity/selection validation, grouping/removal/page remapping, Home↔Dock locks and note bounds/content/geometry/capacity/reorder rules.
- Six new device cases cover real group selection and journal/store reload, note cancellation and locked text save, create/page/delete confirmation, live note surface bounds/disposal, locked Home versus independent Dock action enablement, and note survival through settings reset. The existing 30 regression tests remain passing.
- Financial `app/` diff from `95b090c` is empty; stable signing/application identity is unchanged.

Status: implemented / unit-tested / emulator-tested, **not owner-device accepted**. Emulator reinstall does not establish upgrade/reboot behavior on the owner's unknown installation. Free-cell grid, full Home undo/redo, group widget/folder selection, all built-in widgets, translation of the entire new UI, TalkBack/large-font/small-landscape/OEM acceptance and actual RAM/frame/battery profiling remain open. System UI animations are disabled in CI; no active-motion visual acceptance or benchmark figures are inferred. Full MASTER completion is not claimed.
