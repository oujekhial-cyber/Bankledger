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
