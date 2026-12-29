# Consolidated release gates (MASTER phases 1–7)

This is an acceptance ledger, not a claim that CI can certify a finished launcher.

| Gate | Required evidence | Current state |
|---|---|---|
| Permanent identity | pinned owner certificate verified on every release; same applicationId/higher versionCode | existing CI guard; no key changes in this program |
| Home data | old settings/backups, journal recovery, slots/pages/folders/Dock/history | automated regression suites; unified widget/folder spans still open |
| Theme/accessibility | actual light/dark/auto tokens, RTL/LTR, TalkBack, large font, contrast on real screens | partial typography/palettes; full gate open |
| Motion | lifecycle/system/power gates; cancellation and 60/90/120Hz frame metrics | policy + automated fixtures; spatial engine/physical metrics open |
| Weather | opt-in/manual fallback, units/date/cache validation, HTTP failure and provider interoperability, all surface types | parser/controller fixtures; live provider/physical power tests open |
| Intelligence | useful local suggestions, real navigable search, hidden filtering, deletion; permission-backed integrations consent/denial/cancel | local panel/search added; contacts/voice/media/traffic/badges not implemented |
| Privacy/backup | bounded reads, authenticated password envelope, failure leaves stores unchanged, legacy compatibility, actual platform roundtrip | implementation/tests in this increment; device restore workflow acceptance pending |
| Device/OEM | Android 12+ devices, reboot, provider bind/configure/resize; landscape and large font | API31 emulator only; physical/OEM coverage open |
| Upgrade | install signed A then B without removal; verify notes, folders, wallpaper, AppWidget bindings after reboot | debug same-key reinstall CI only; physical owner release A→B pending |
| Performance | frame jank, RAM/thermal, overnight idle/battery, long-running soak | not measured on physical hardware |
| Distribution | no critical failures, complete privacy/permission policy, provider terms/commercial plan, current store targetSdk rules | personal/internal only; Bazaar/Myket/Play submission not performed |

Do not auto-check the open gates or turn missing integrations into non-functional controls. No new sensitive Android permission was added for the local panel/search or backups. INTERNET remains gated in application behavior by explicit weather source/consent and user Search/Refresh actions.
