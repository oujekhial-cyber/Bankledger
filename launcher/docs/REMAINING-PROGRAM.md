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
