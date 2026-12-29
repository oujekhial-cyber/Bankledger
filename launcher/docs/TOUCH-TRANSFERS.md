# Direct touch transfers — architecture before implementation

Request: directly reorder Dock by touch; hold/drag Drawer apps to Home or Dock; refuse additions when Dock is full; improve gesture continuity without claiming unmeasured physical smoothness.

- Preserve the five-slot horizontal bottom Dock, all existing overflow, permanent identity and financial app. Presentation geometry determines new admission capacity (`min(12, rows × visibleColumns)`, default five), but never truncates old data. Reordering/removal of existing entries remains possible while full.
- Drawer drag remains owned by a stable ancestor, not a lazy cell. During ordinary long-hold, show explicit Home/current-page and Dock drop targets in the same window. Do not dispose the Drawer or switch screens while a pointer is held; commit a pure validated plan via the existing journal only on release. Normal tap still launches; a hold/release without movement retains the app menu. Folder-organizing drag remains a separate mode.
- Dock direct long-hold drag is owned by the stable Dock row; source cell menu detectors must not steal it. A stationary hold/release retains menus. No edit-mode prerequisite; existing explicit editing/accessibility manager stays available.
- Admission is validated again at the mutation boundary, not just by greying a button. Existing pins and Dock content are preserved for Drawer additions. Canceled/outside/multitouch gestures perform no write. Hidden/missing apps and relevant layout locks reject a plan.
- Replace fixed 16ms edge scroll loops with frame-clock, elapsed-time-based scrolling, bounded after stalls. Respect lifecycle/reduced-motion policy; no spring lag on the pointer ghost. Add pure capacity/transfer and actual gesture UI regressions, including a full Dock rejection with unchanged stores.

These changes address the explicit touch request. They do not complete unrelated open MASTER gates (native-widget spans, full themes/translations, sensitive integrations, physical/OEM and store acceptance).
