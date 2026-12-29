# Drawer scroll correction — architecture before changes

Owner reports choppy vertical scrolling and now explicitly authorizes sending the current accumulated source for APK build. No physical device model or frame trace is available, so do not claim measured FPS or a device-proven fix.

Inspection identifies a concrete invalidation path: every visible AppCard writes measured collision bounds to the observable surface registry on scroll; the top-level Launcher reads the entire registry while composing WeatherLayer, invalidating the enclosing launcher UI and repeatedly rebuilding drawer/catalog/layout work. Keep real live collision surfaces, but move the registry read into an independent small weather composable boundary. Do not disable rain/collisions or invent slower pointer/scroll animations to mask jank.

Preserve native LazyColumn touch/fling physics. Cache catalog-derived folder/row/presentation work at its true inputs and supply lazy item content types for compatible row reuse. Cache card brushes/bitmap wrappers and glass draw resources rather than allocating gradients during every draw. Preserve stable app IDs, labels/colors, alphabet rail behavior, held-drag edge scrolling and full-Dock admission. Add an invalidation-boundary regression source test, then use CI to compile/test/lint/package all accumulated Home/Dock/gesture changes under the existing permanent signing identity. Inspect compiler/test failures automatically. No private signing files may be added. Merge the existing remote session history without force-pushing or switching branch.

## Implemented correction

- `LiveWeatherLayer`/`WithVisibleSurfaces` own the snapshot-registry read in a dedicated composable restart scope. Launcher no longer reads `surfaces.values` in its enclosing composition. Geometry still updates on scroll and continues to drive actual rain/atmospheric collisions; when weather is disabled no collision snapshot is consumed by the overlay.
- Drawer folder filtering, grouped entries, card presentation, folder chunks and section row chunks are cached by their actual inputs. Lazy items distinguish app rows, folder rows and headings using `contentType` while preserving ID-based keys.
- AppCard retains its gradient brush and ImageBitmap wrapper by identity/settings; glass gradient creation moved into `drawWithCache`. Existing artwork, colors, opacity and native LazyColumn fling physics were preserved.
- Added two API31 regressions: moving collision bounds restarts only the surface consumer, not its host; a 240-app drawer can swipe repeatedly and return to top without putting its host into the geometry invalidation loop. These are composition/functional checks, **not** FPS benchmarks.

## Build and regression results

Owner authorization to build supersedes the earlier source-only prohibition for this delivery. All accumulated source changes were preserved and the existing remote session history merged without branch switching or force push.

Initial run `52521755861` failed Lint on missing English translations for the optional service label/description; both were added. Initial API31 run `52521755783` reported 66 tests/4 failures: three old navigation tests still expected a single-tap Home menu, and the new full-card preview test could not locate its semantics tag. Test helpers now use the explicitly requested long press; preview tag ordering preserves its tag while clearing child semantics. Pager input no longer dynamically disables scrolling merely because a held drag starts, avoiding gesture-owner churn; new drag starts are rejected during pager movement without changing the active owner's coroutine key. Multitouch regression now first asserts an active preview, so it cannot pass without a drag.

**Final verified application source:** `7fce9d8ce06e84b56101e2668cd0cf188827188f`.

- Build `52523092271`: **SUCCESS** — stable identity guard, JVM tests, debug compile/package, Lint, isolated temporary signing validation, permanent-owner signed release and certificate-pin verification, artifact upload.
- Version **0.16.0-fasa**, workflow run_number 84 → **versionCode 1084** (existing `1000 + GITHUB_RUN_NUMBER` scheme). Application ID and permanent signing identity unchanged.
- API31 `52523092359`, check `162497210757`: **SUCCESS**, **66 tests, 0 failures/errors**. Includes drawer invalidation/large-list tests and the new Home paging/navigation/full-card regressions. Reinstall phase and rain/snow/sunny/lightning/storm/fog capture phases all completed.
- Signed APK ZIP: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52523092271/artifacts/18146291682 (artifact `FasaLauncher-updateable-apk`, 6,912,181 bytes, includes release APK and public certificate report).
- Device test/capture evidence: https://github.com/oujekhial-cyber/Bankledger/actions/runs/52523092359/artifacts/18145912857 .

The sandbox could not download the artifact blob (EOF from the external artifact storage endpoint); the authenticated GitHub artifact link is the delivery path. No APK was added to Git and no permanent key was changed. CI's test-only signing key is not the distributed release identity.

**Still open:** actual user-device frame pacing, OEM/native-widget gesture interception and accessibility enable/revoke/lock behavior, physical upgrade acceptance, graphics-layer collision alignment and final visual approval. Emulator tests run with animations disabled; they do not prove 60fps, fluid rendering on the user's device, or completion of the entire MASTER program.
