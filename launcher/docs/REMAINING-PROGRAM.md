# Remaining MASTER program — unified execution

Owner requested all remaining work together rather than repeated tiny releases. Baseline `e1e6ca3` / verified source `3bf792c`. This expands the execution queue to all remaining gates in phases 1–7; it does **not** waive physical/device/store acceptance or approve simulated controls.

## Architecture before this implementation

- Keep `app/`, permanent signing, five-slot bottom Dock and current workspace journal unchanged unless a narrowly tested extension requires it.
- Smart panel/search: derive suggestions solely from this launcher's existing local launch counters; exclude hidden/missing apps. Reuse settings section IDs and actual note editor actions. No Contacts/UsageStats/notification/microphone permission just to populate a panel. Weather data flows from the existing explicitly authorized city controller; reading a panel must never trigger network traffic.
- Extend weather reading/cache with validated daily summaries returned in the **same explicit refresh**; no parallel provider, background request or silent location access. Cache and manual test effects remain independent.
- Backup: retain legacy plaintext interoperability with explicit warning; add an optional password-protected authenticated envelope using platform/JCA primitives, fixed bounded KDF parameters, fresh random salt/nonce, bounded reads, no stored password. Decrypt and validate both settings/workspace before existing replacement confirmation/journal. No home/widget token export, no key regeneration. User backup security is separate from the owner's release signing archive.
- QA: test pure search/filter/forecast/envelope contracts plus actual consent/cache/panel/draft UI on API31; record CI outcomes. Green CI is not OEM, physical frame/power, accessibility or app-store acceptance.

## This integrated increment

Implement a real local smart panel + settings/note search; multi-day city forecast/cache; optional encrypted portable layout backup; explicit local usage-history deletion; regression tests and a consolidated release gate inventory. This is substantive implementation across phases 4–7, but unified native-widget/cell spans, comprehensive themes/translations/motion and permission-dependent integrations from the full MASTER remain open unless separately implemented and tested. Do not label this increment completion of all stages.

No new sensitive permission is planned for these functions. Multi-device testing, live provider access and distribution credentials/terms remain external acceptance gates.

## Verified implementation — source `29094c4`

- Smart panel is opt-in under Home/clock settings; upgrade defaults remain off. It lists up to four launcher-local recent suggestions, excludes hidden/missing/unlaunched/future-dated entries, opens actual apps, exposes local search and reuses authorized city weather. Panel bounds are registered as a real Home rain surface and removed on disposal.
- Local search is available from the app-list header or panel. Settings results use the actual stable section IDs; Persian/Arabic normalization and English keywords share the existing catalog. Personal note text is searched only after a per-session opt-in; note results open the real editor. Queries are never saved or transmitted. No Contacts/microphone/notification/UsageStats permission added.
- Explicit Open-Meteo refresh now requests daily low/high/WMO summaries for up to five days in the same request. Validated dates/order/count/units/temperature ranges round-trip with current cache. Old current-only caches still decode. Stale labels and manual-effect override remain; opening the panel never fetches automatically. Live provider access remains unverified.
- Optional portable user backup: AES-256-GCM via JCA, fresh 16-byte salt/12-byte nonce, fixed PBKDF2-HMAC-SHA256/600000, authenticated version context, bounded envelope and plaintext. Android 8+ for that option; legacy plaintext path remains supported. Secure password dialog requires matching 12–256-character input for export; password is not persisted, logged or saved across recreation. Mutable password/key buffers are cleared best-effort; immutable UI/JVM strings cannot promise memory erasure. Device/process recreation cancels transient password/export state rather than persisting it.
- Encrypted import authenticates first, validates both documents before showing the existing replacement confirmation, then uses the established workspace journal. Wrong password, altered data, invalid metadata/oversize input do not reach restore. Password is owner-managed, with no recovery backdoor. Private backup is independent of the permanent release key. Native AppWidget IDs and online city/consent are not exported.
- Privacy action deletes only local launch times/counters after confirmation and invalidates suggestion state; notes, installed apps, workspace and financial `app/` remain untouched.

## Evidence / remaining acceptance

- **Build 52496331550 SUCCESS**: JVM suite (9 new cases), lint, APK and permanent-signing verification. Internal signed artifact **18132424985**. No new user-facing release/version announced during this unified program.
- **API31 52496331672 SUCCESS**, check **162406857687**: **49 tests, 0 failures/errors**, including four new tests: real settings navigation, note-search opt-in, password-match/submission UI and actual platform encrypted-backup roundtrip. Existing same-key debug reinstall and all six weather captures completed. Evidence **18134422150**.
- Local Python signing guard suite: **11 passed**. Financial module and signing pin unchanged from `e1e6ca3`.
- CI reports a recovered Kotlin daemon first-start message and existing Node/setup-java deprecation warnings; final build/device conclusions are success, not ignored test failures.
- This is **not completion of all remaining MASTER phases**. See [RELEASE-GATES.md](RELEASE-GATES.md): unified native-widget/folder cell spans, complete theme modes/translations/accessibility, spatial/shared motion, permission-backed intelligent integrations, biometric/private-folder protection, real provider interoperability, physical/OEM/upgrade/battery/soak testing and store release remain open. No external acceptance has been fabricated.
