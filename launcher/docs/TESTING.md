# Rain iteration test status

Automated tests added: swept top-edge hit emits splash + attached wetness; miss; removed card cleanup; runoff; five-minute bounded simulation/reset. GitHub Actions runs these alongside compile and Android lint. A green CI build verifies code/tests, not visual accuracy.

Device tests NOT executed in this workspace: no Android SDK/JDK/emulator or attached phone. 60FPS, memory, battery, OEM Home behavior, scroll alignment and perceptual matching remain unverified.

Manual checklist:
- Select Home, press system Home, open/search an installed app; return Home.
- Watch upper card edges: impacts emit upward particles, leave beads, merge and drip. Check rounded corners; no splash should occur in empty column gaps.
- Scroll quickly: wetness follows attached cards; no phantom collision at old positions.
- Disable rain: particles disappear and frame loop stops. Background app: no simulation. Resume: no time jump.
- Restart app: enabled/intensity/speed persist.
- Capture 30s device video and screenshots, document model/Android/resolution/refresh rate. Compare perspective-corrected reference crop against output; do not compare gallery UI.
- Use Android Studio profiler / Perfetto and frame stats for rendering/memory; sustained thermal/battery tests on physical devices required.

Known gaps: original wallpaper/font/icon pack unavailable; three-column list and incomplete rows are approximations pending rectification. No lock screen, widgets, drag/drop, home page editor, camera-glass refraction or GPU fluid solver. Quality is capped, not adaptively benchmarked. Splash particles are screen-space immediately after impact, while beads attach to cards; high-speed scrolling may need velocity transfer. Water shading is highlight-based, not optical refraction.

## Revision 0.3 additional tests
Automated: lower rows have nonzero attenuated impacts; vertical/slanted direction; gravity acceleration of runoff; small beads pin and evaporate. Runoff test now allows edge-hang time.

Required physical-device checks (NOT performed here):
- API 33+ AGSL compilation/rendering and pre-33 fallback, including GPU driver compatibility; ensure highlights are subtle, no thick lines, no shader errors.
- Add widget with binding confirmation and configuration (e.g. clock/calendar); cancel each dialog and check no orphan host IDs. Restart launcher/process; verify widgets persist and taps work. Remove provider and delete unavailable widget.
- Resize and reorder widgets; verify provider receives size options and rain follows moved bounds. Scroll home and apps; switch pages repeatedly, check no stale collisions.
- Vertical, left/right slant persist after restart. Observe lower-row rain for at least 30 seconds at nonzero intensity.
- Widget collision uses host bounds including transparent padding; not provider alpha geometry.
- Measure frame timings/thermal/battery on target phone. No 60FPS guarantee from a passing build.
