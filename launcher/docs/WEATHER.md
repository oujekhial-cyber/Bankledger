# Reference-card weather redesign (0.8)

## Reference review and scope
The user rejected the capsule interpretation and supplied `VID_20261228_161907.gif`. Local decoding found 81 frames totaling 2,710ms, 720×1280. Frames 0, 16, 32, 48 and 64 were extracted for inspection; frames 16 and 48 were viewed. The phone/camera moves and changes perspective, so screen-space speed and physical dimensions cannot be inferred precisely from the footage.

Observed design cues: colored warm/lilac rectangular cards with real colored icons, centered alphabet headings and incomplete rows; fine separated rain streaks; short irregular highlights/spray along struck top edges. The prior narrow grey capsule column and large regular tooth-shaped impact crowns were not a faithful interpretation. No numerical claim of reference-matched fluid dynamics or photographic realism follows from the observations.

## Implementation
- `reference` is the default visual style. Legacy `capsule` and unknown styles migrate to `reference` without rewriting pins, columns, widgets, wallpaper or gestures. Explicit `classic` remains selectable.
- Reference cards have warm/lilac material gradients, a subtle rim, real unfiltered icons and centered incomplete rows. The original dimension controls remain effective. Reference card colors are fixed to this material family; palette selection still affects accents, and classic cards retain palette-driven colors.
- On the original fallback wallpaper only, subdued radial light falloff adds depth behind content. User photographs remain unchanged apart from existing dim/blur settings.
- Primary rain remains genuinely emitted from the top/upstream side, with swept rounded-rectangle collisions selecting the nearest actual surface. Faster fine streaks, smaller ballistic spray and short asymmetric capillary jets replace the large repetitive crown sheet. Newly deposited beads briefly straddle the struck edge before running down. No always-on fake wet fringe is painted.
- This is a live screen-space/vector renderer with depth cues, not a 3D mesh, CFD solver or physically correct refraction. No source-film footage is substituted for simulation.

## Six manually selected weather materials
Settings > باران و سازگاری contains all modes. These are offline visual scenes, NOT a forecast or geolocation service.

| Mode | Motion/material | Geometry interaction |
| --- | --- | --- |
| Rain | Depth-varied fine streaks, capillary jets, ballistic micro-spray, wet runoff | Actual rounded card/widget entry, nearest hit, real deposited beads |
| Snow | Slow layered drifting/rotating crystals | Swept entry; powder only on upward-facing hit cells; capped banks slowly melt |
| Sunny | Warm falloff, inward light shafts, slow dust motes | Atmospheric light, does not replace icon artwork |
| Lightning | Rain, cool haze, a branched low-contrast bolt | Same rain collisions; one slow pulse at irregular 9–18s intervals after the initial 8–13s delay |
| Storm | Time-varying signed gusts, stronger oblique rain, haze and sparse windborne flecks | Same nearest-hit water engine |
| Fog | Broad feathered slowly moving layers | Low-alpha atmosphere preserving content legibility; no false collision simulation |

Global enabled/home/apps/power-saver controls apply to every mode; inactive/background scenes stop advancing and clear state. Rain sliders retain their existing function; a separate amount controls snow/light/fog. Full-screen lightning illumination is OFF by default; optional illumination is capped at 4.5% alpha with an 0.8s pulse, not rapid full-white strobing. Bolts are still visible without that illumination option. Users sensitive to changing light should choose a non-lightning mode. There is no thunder audio.

Snow is limited to 180 flakes, 80 banks × 20 cells and 4dp accumulation. Water retains its particle/contact/trail limits. These are resource bounds, not a measured battery/FPS guarantee.

## Verification and outstanding acceptance
`13d3b2a`:
- Build/JVM/lint/ephemeral signing: run **52302764228**, success; debug APK artifact **18053905798**.
- API-31 device suite and actual launcher captures: run **52302764194**, success; artifact **18053068415** (~22.5MB).
- JVM: migration/preservation, all weather settings round-trip, seeded repeatability, actual snow entry/deposition/removal, long-run bounds/reset, varying gusts, infrequent bounded lightning and precipitation-free modes.
- Device: reference geometry and centered partial rows; real settings selection of all six modes; persistence across activity restart; production-rendered visible samples of all modes; existing rain/splash/runoff pixels and same-key reinstall preservation.
- Controlled files `weather-*-production.png` exercise the production painters, not the launcher UI. Lightning diagnostics sample the first actual engine pulse rather than inserting a test-only flash.
- Actual app captures: `launcher-android12.mp4` (18s rain) plus `weather-snow.mp4`, `weather-sunny.mp4`, `weather-lightning.mp4`, `weather-storm.mp4`, `weather-fog.mp4`. The additional recordings are 7s, except lightning/storm at 18s to include the initial bolt delay. The script installs real app shortcuts into an explicit emulator-only fixture, confirms the resumed activity, and records the live app. No video compositing is used.
- An earlier new selector test attempted to scroll directly to an uncomposed LazyColumn item. The final suite explicitly scrolls the tagged category list into composition before selecting weather.

Still required: human comparison of these recordings against the GIF, physical Android-12/OEM rendering and frame pacing, thermal/battery testing, accessibility review at large fonts and subjective approval of rain motion. Passing pixel/geometry tests is not visual acceptance or proof of exact reference equivalence. Stable owner signing is still not configured; debug artifacts do not promise an in-place upgrade over a differently signed installation.
