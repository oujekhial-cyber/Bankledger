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
