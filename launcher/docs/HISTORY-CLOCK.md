# Paired delivery: guarded Home history + internal clock/date

## Architecture review before code

Baseline `9ac9e5d`: bulk Home operations produce pure plans committed through the existing settings/workspace journal. There is no Home undo history; restoring an entire old LauncherSettings would incorrectly overwrite newer icon/note text settings. The internal clock currently formats Date inside HomeScreen and ticks even while not visible. Dock defaults are nominally one row/five columns, but fixed-width cells can clip the fifth icon on phones, and short rows need true centering.

This pair will add a bounded session-only Home history of structural projections (pins, pages, assignments, folders and note page mappings), with current-state guards and merges that preserve newer note text/icon/settings changes. Only successful bulk Home/page-removal plans are recorded; external structural changes invalidate history. Undo/redo uses the same durable journal and respects Home layout lock. It is not a full workspace history or persistent backup history.

Clock/date presentation will be extracted with a lifecycle-aware ticker, configurable digital/analog form, explicit system/custom timezone, and localized Gregorian/Persian date selection using Android's ICU on supported API24+. Settings persist in the existing JSON; no network/location/alarm permission or fake provider is needed. Existing clock gestures remain on their parent Home surface. Analog visuals use existing accent colors only; weather/date are not network forecasts.

Owner-requested Dock correction is part of this release: old saved layouts migrate once to one horizontal row/five visible slots/full available width; content and folders remain intact and >5 entries scroll. Responsive cells fit five touch targets when physical width permits, short rows center, and the dock remains bottom-centered independent of scrollable Home content. Device orientation stays automatic; this is a horizontal dock, not forced landscape. Financial app/signing identity remain unchanged.
