> Current revision: **0.8** replaces the rejected capsule style with reference cards and six live weather materials. See [WEATHER.md](WEATHER.md) for current design, migration, verification and unresolved visual acceptance. Older sections below are historical.

# Reference analysis — rain launcher, iteration 1

## Accepted source and exclusions
User supplied six still frames. Frame 4 (glass categories) is explicitly excluded. Frames 1–3 show the app list; frames 5–6 show the tall pink clock. Gallery chrome, play button, hand, phone bezel and thumbnail strip are NOT launcher UI.

## Observations vs reconstruction
- App list: nearly black wine background, horizontal pink/red translucent rounded cards, app image left, small dark label right, alphabet headings, up to three columns with incomplete rows.
- Rain: fine bright streaks; bright beads/splash-like marks along upper CARD edges. Collision geometry must use the card, not only the bitmap icon.
- Clock: thin condensed pink hour/minute stacked right, date underneath. Its system role (lock screen/AOD/app) cannot be established from stills.
- Perspective photographs prevent reliable direct pixel measurement. Provisional layout values below are implementation parameters, NOT measured product dimensions.

## Provisional parameters to compare on device
Three columns, 8dp gutters, 14dp outer margin, card height 60dp, 14dp corner radius, 34dp real icon; 11sp labels, 14sp group letters. Background #100D16 with muted wine gradients. These require rectified frame comparison before acceptance. Original wallpaper, font and icon pack have not been supplied; installed app icons are used, not claimed as identical assets.

## Unknown temporal properties
No video timing is available: speed, lifetime, splash trajectories, coalescence and evaporation are requirements-driven approximations, not extracted measurements. Still images do not establish optical refraction or physically simulated water in the source.

## Architecture and sequence
1. Launcher activity: system Home role/fallback, package discovery and direct launch (existing code retained).
2. Reference app list: actual installed apps grouped alphabetically, local search, Compose layout reports visible card bounds.
3. RainEngine: bounded shared particle state; swept top-edge collisions; gravity splash; persistent card-local beads, merging, runoff and fade. All units converted from logical dp to viewport pixels at the rendering boundary.
4. RainLayer: frame-clock-driven hardware-accelerated Compose Canvas. Stops on pause, discards large time gaps. No touch interception. GPU fluid/refraction solver is NOT implemented in this iteration.
5. Settings: enable, intensity, speed, persisted locally. Quality caps bound memory; device FPS/battery testing remains necessary.
6. Later: wallpaper selection, drag/reorder, widgets, page management and clock treatment after assets and device constraints are confirmed. No replacement of secure Android keyguard.

## Acceptance status
NOT a completed recreation. Require device screenshots/video and reference comparison; specifically verify impacts on actual visible card edges while scrolling and app launching. Lock screen, true refraction, near-camera glass film, widgets and full launcher customization are outstanding.

## Revision 0.3 — user-requested changes
The user explicitly requested a home page, genuine widget hosting and separate apps page, and vertical/slanted rain. Home is functional new layout, not a claim of matching the reference lock screen. On system Home return, show home rather than the app list. Original card appearance retained. Old teal status bar removed.

Rain changes: separate runoff from rain streaks; runoff accelerates under gravity, renders as compact shaded water, and briefly hangs at an edge. Small droplets pin/evaporate; larger merged beads slide with varying motion. Droplet shading uses Android 13+ AGSL RuntimeShader (normal/specular/Fresnel-inspired rim), with GPU Canvas gradient fallback on earlier Android versions. This is analytic lighting, NOT true background refraction or a 3D fluid solver, and does not establish perceptual realism without device testing.

Lower rows: screen-space depth flux emits real collision-tested drops just above surfaces, attenuated by overlapping higher rows and depth. This approximates a rain volume and avoids complete 2D shielding; it is not a full physical 3D water simulation. Upper rows still receive dominant incoming flux.

Widgets: AppWidgetHost/Manager with system bind confirmation, optional provider configuration, cancellation cleanup, persisted IDs, removal, height adjustment and move-up controls. Rain uses host bounds, not opaque pixel masks of arbitrary provider contents. Thus a widget with transparent padding still collides at its rectangular host bounds. Android provider/user-profile and OEM restrictions apply. No replacement of system keyguard.

## Revision 0.4 — functional launcher settings
User explicitly expanded customization scope beyond the reference. Defaults keep the rose cards. Added local versioned settings and a dedicated settings surface with appearance, wallpaper, home/clock, gestures, rain, hidden apps and system/backup sections. All listed switches/sliders are connected to implementation; no placeholder options for unimplemented features.

- Custom wallpaper is a bounded internal copy selected using Android documents UI; no broad storage permission. Separate home/drawer dimming. Drawer-only bounded, downsampled separable blur off the main thread, including pre-Android-12 support. Only wallpaper is blurred, not apps/widgets. Original default gradient remains when no image exists.
- Card columns, height, corner, gap, icon/text sizing, text visibility, opacity, three color palettes, alphabetical grouping and name/recent-launch sorting. Recent means launches through this app, not system usage access.
- Up to eight home shortcuts via app long press; remove/reorder from settings. Hiding removes app from this launcher's list only, not a security boundary. App info opens Android management UI.
- Clock toggle, size, stacked/inline, 12/24-hour, seconds, Gregorian date. No claim of Persian calendar implementation.
- Home clock/gesture area recognizes up/down swipe, double tap and long press with assignable none/apps/search/settings/wallpaper. Deliberately not installed over widget touch regions or drawer scroll. Buttons always allow access to apps/settings even if every gesture is disabled.
- Status bar toggle, portrait lock, page crossfade toggle, haptics. Rain enable per page and suspend during Android power saver.
- Export/import versioned JSON with bounded size and validation, import confirmation and reset confirmation. Backup excludes widget host IDs, image files and other apps' data. Reset leaves wallpaper and hosted widgets intact; explicit wallpaper remove is separate.

Still outstanding: folders, drag-and-drop grid placement/home page editor, icon packs, Android shortcut pin requests, work-profile app management, notification badges, full system launcher transitions and lock screen. This iteration is not advertised as a fully complete launcher.

## Revision 0.5 — Android 12 water and workspace
Supersedes the API-33 AGSL water path described above: ALL supported versions now use the same antialiased water sprite, prepared once with radial gradients/rim/specular highlights and composited through hardware Canvas. It is a particle texture, not a static wallpaper or recorded animation: collisions, merging, runoff acceleration and position are still simulated each frame. Tiny beads have a dp visibility floor, rain streaks a minimum width, and contrast is adjustable. No RuntimeShader or Android-13-only rendering class remains in this path. This does not implement physically correct background refraction.

Settings now opens a searchable category dashboard with summary, cards and individual detail panels. Back returns from detail to dashboard before leaving settings.

Workspace: up to five selectable home pages, horizontal swipe on the clock area, up to 64 home shortcuts, folder create/rename/member management, transfer shortcuts/folders/widgets between pages. Deleting the LAST page merges its contents into the previous page. In Home edit mode, long-drag reorders standalone shortcuts; widgets remain a vertical hosted list with explicit resize/move controls. This is not arbitrary pixel placement or dragging items directly into folders. Folder deletion keeps shortcuts. System Home returns to first page. Widgets added through Android bind/configure are assigned to the active page.

Backups include page/folder/app-placement metadata, not widget host IDs; old version-1 settings without workspace metadata still import. Folder membership is normalized against pinned apps. Widget allocations themselves are never transferred or regenerated by settings import.

Icon packs: common ADW/GO/Anddoes theme discovery and appfilter.xml component-to-drawable mappings. Only installed package resources are read; original icons used when mapping/resource is absent. Masks/backplates, arbitrary icon-pack-specific engines and work-profile discovery are not implemented. No QUERY_ALL_PACKAGES, accessibility-service or notification-listener permission is added.

## Revision 0.6 — surface-water rendering, not decorative dots
The previous repeated circular water sprite has been removed from production rendering. A continuous vector material generates each silhouette with volume-compensated elongation, compression on impact, neck pinching during edge suspension, wobble, transmissive body shading, dark contact rim and two reflection lobes. It runs on the same Canvas path for API 24+, including Android 12; no RuntimeShader requirement.

Each real contact now drives a short local crown-sheet splash and expanding elliptical contact wave. Ejected particles have larger, energy-dependent trajectories, gravity and fade; returning droplets can redeposit onto the originating surface. Small incoming beads coalesce at impact, larger beads slide, deposit short attached wet trails, hang at the lower edge before detachment, then fall as compact accelerating drops. Contacts, trails and film are surface-local and disappear when that surface is removed. Wet-film highlights are intentionally subtle; opaque long-line runoff is not used.

Depth affects incoming drop size, speed, opacity and exposure length. Controls separate drop scale, splash energy, rain intensity, speed, angle and visibility. Bounds: 300 falling drops, 500 splash particles, 180 surface beads, 80 active contacts and 400 wet-trail segments. This is a screen-space real-time approximation, NOT CFD or actual optical refraction of Android widgets/icons. Subjective beauty and physical-phone GPU performance still require review.

## Optional capsule reference style (0.7)
The later supplied phone/GIF reference is a separate visual style, now the default as requested. `visualStyle=capsule` uses a single physical-left column of compact 48dp-high, maximum-160dp-wide dark translucent pills, light single-line labels and desaturated real application icons. They remain live shortcuts (tap to launch, long press for actions), not an image overlay. Actual measured capsule bounds/radius feed the same rounded-surface rain collision engine, including diagonal side entry.

The capsule rain profile scales saved intensity by .65, contrast by .8, drop size by .65 (subject to the engine's minimum size), and splash strength by .6. This produces finer, sparser rain while retaining actual collision splashes, water trails and runoff. Slant, speed, page switches and power-saving options remain active. The reference's photo/Spider-Man wallpaper is NOT bundled or extracted from the filmed phone; existing wallpaper/photo selection is retained. Clock, widgets, folders and pages are not removed.

`visualStyle=classic` restores the previous colored card grid and unscaled rain profile. The saved classic columns, icon size, card height, corner and gap are never rewritten by capsule presentation or shortcut reordering. The selector is in Settings > ظاهر برنامه‌ها > سبک نمایش. Existing JSON without the new optional field also defaults to capsule; an explicit classic choice persists through restart and backup/restore. User wallpaper and workspace content are not reset.

These are renderer/layout adaptations to the reference, not a claim of identical footage or physical fluid simulation. Original app bitmaps are desaturated; they are not replaced with invented brand-outline artwork.
