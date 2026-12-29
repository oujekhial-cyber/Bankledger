# Paired delivery: Home management + local note widgets

## Architecture review before implementation

Baseline `95b090c`: Home pins live in `LauncherSettings`, page/folder metadata in `WorkspaceStore`, and native Android widget IDs/geometry in `WidgetController`. Cross-store edits already have a recoverable `WorkspaceTransferJournal`. Home is a scrolling shortcut/widget workspace, not a free-cell grid. Native widgets must remain real and interactive. The `app/` financial module is out of scope.

This pair will add a persisted **Home layout lock** (not a security/app lock), a pure validated bulk-shortcut policy and a management sheet. Multi-container settings/workspace commands reuse the existing journal. Destination validity/capacity is checked before removing sources. Existing Dock lock stays independent; Home↔Dock transfers respect both locks. Manual Home structural mutation paths (drag, folder/page controls, widget resize/move/removal, pin/hide actions that remove Home pins) must respect Home lock. Navigation, app launch, native widget interaction and note text editing remain allowed. Explicit settings restore/reset remains an owner-controlled operation.

Local note widgets will be actual editable launcher content, not static images or pretend native AppWidgets. A bounded model in existing settings JSON provides title/body/page/size, add/edit/confirmed-delete, reorder and backup roundtrip, without network/storage permissions or native widget IDs. Note bounds register in the existing weather-surface map. Home lock preserves note geometry/removal while allowing text edits. Page removal must move notes to a remaining page with the rest of the workspace, in one journaled plan. No external note sync, encryption, reminders or OS-wide widgets are claimed.

Status: implementing. Free-cell grid, full Home history, all built-in widget types, owner-device/OEM/upgrade, TalkBack and physical profiling remain outside acceptance for this pair.
