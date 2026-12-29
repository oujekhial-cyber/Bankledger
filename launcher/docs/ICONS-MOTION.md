# Paired delivery: icon personalization and shared launcher motion

## Architecture review before implementation

Baseline `fd450b1`: `MainActivity.loadApps` renders appfilter-or-system drawables to 120px bitmaps; all Home/Dock/Drawer/folder presentations consume `AppEntry`. Settings JSON is already bounded by a 1MiB portable backup transport. There is no per-app presentation model. Page movement uses a Home/Drawer Crossfade; Dock has separate duration/placement and system animator observation; folder windows rely on platform dialogs. No application-return/Recents animation engine exists.

This pair will retain those boundaries: a validated icon-settings model in the existing settings JSON, bounded user-picked raster import and a central bitmap presentation step (no broad storage permissions or external paths in backups). Per-app labels remain launcher-local; original labels stay searchable. Shapes apply to the launcher-rendered icon, not the app's branding outside the launcher. A byte-bounded in-memory bitmap cache uses content/settings keys and package-change invalidation.

Shared motion will use a pure policy plus a CompositionLocal provided by the launcher. Global enablement, speed, style and per-effect controls will compose with existing Dock/Drawer durations. System animation disablement, lifecycle pause and optional power-saving disablement force zero duration. Launcher-owned page/folder content and press feedback will consume this policy, with no claim to override system app-open/Recents animations. Settings are persisted, backed up and resettable. Both modules require pure-policy/codec and API31 regression tests before a shared APK is offered. Financial app and permanent signing identity are outside scope.

Status: implementing. Device visual/OEM/upgrade, TalkBack and frame/power acceptance are open; no performance figures are assumed.
