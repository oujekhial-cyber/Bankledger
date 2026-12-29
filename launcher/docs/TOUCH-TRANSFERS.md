# Direct touch transfers — architecture before implementation

Request: directly reorder Dock by touch; hold/drag Drawer apps to Home or Dock; refuse additions when Dock is full; improve gesture continuity without claiming unmeasured physical smoothness.

- Preserve the five-slot horizontal bottom Dock, all existing overflow, permanent identity and financial app. Presentation geometry determines new admission capacity (`min(12, rows × visibleColumns)`, default five), but never truncates old data. Reordering/removal of existing entries remains possible while full.
- Drawer drag remains owned by a stable ancestor, not a lazy cell. During ordinary long-hold, show explicit Home/current-page and Dock drop targets in the same window. Do not dispose the Drawer or switch screens while a pointer is held; commit a pure validated plan via the existing journal only on release. Normal tap still launches; a hold/release without movement retains the app menu. Folder-organizing drag remains a separate mode.
- Dock direct long-hold drag is owned by the stable Home root above the ghost; source cell menu detectors must not steal it. A stationary hold/release retains menus. No edit-mode prerequisite; existing explicit editing/accessibility manager stays available.
- Admission is validated again at the mutation boundary, not just by greying a button. Existing pins and Dock content are preserved for Drawer additions. Canceled/outside/multitouch gestures perform no write. Hidden/missing apps and relevant layout locks reject a plan.
- Replace fixed 16ms edge scroll loops with frame-clock, elapsed-time-based scrolling, bounded after stalls. Respect lifecycle/reduced-motion policy; no spring lag on the pointer ghost. Add pure capacity/transfer and actual gesture UI regressions, including a full Dock rejection with unchanged stores.

These changes address the explicit touch request. They do not complete unrelated open MASTER gates (native-widget spans, full themes/translations, sensitive integrations, physical/OEM and store acceptance).

## Implemented behavior (CI pending)

- Ordinary Drawer long-hold starts a ghost with fixed same-window Home/Dock targets. Releasing without travel opens the original menu; a normal tap still launches. Ordinary dragging over another app does not accidentally create a folder. The existing organizing mode remains separate.
- Direct Dock long-hold/release reorders without opening edit mode first. Stationary holds retain menus; explicit manager previous/next controls remain. Semantic app-menu actions are retained for accessibility even where physical long-hold belongs to dragging.
- Five-slot admission is checked for Drawer copies, Home transfers, app menu and Dock manager/picker. Legacy overflow stays stored/scrollable; folders count as top-level slots, while explicit editing of existing folder members retains its independent limit. Repeated Drawer drops of an existing Dock shortcut are idempotent.
- Multitouch, cancellation/outside drop and inactive lifecycle cause no committed transfer. Ghost follows pointer directly; frame-clock edge speed depends on elapsed time rather than display refresh rate. Hover uses derived state so per-pixel motion does not require recomposing every non-hovered Drawer cell.
- Six pure tests and seven actual-pointer/API31 cases added. Version 0.15.0-fasa includes the previous integrated internal features; final acceptance/evidence pending, no claim that unrelated MASTER phases are complete.


## Regression corrections before release

The first device pass found two real integration problems: Compose-clock edge scrolling prevented the existing lazy-source-disposal test from reaching idle, and a second finger could hit the floating ghost outside the gesture owner's subtree. Edge scrolling now uses cancellable native Choreographer vsync with bounded elapsed-time integration. Drawer and Dock owners are ancestors of both source and ghost; all pointers therefore share the same cancellation boundary. Recognition also rejects extra pointers before timeout and drains canceled events until all fingers lift. Existing assertions remain, with extra checks for pre-timeout multitouch and Dock ghost cancellation in both directions. Final CI rerun pending.
