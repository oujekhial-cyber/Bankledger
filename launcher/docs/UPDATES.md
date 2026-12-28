# Updates and signing — 0.6

## What works
Settings → System and backup → Install APK update opens the Android document picker. The app makes a bounded private-cache copy, checks package name, a strictly higher versionCode and equality of the installed/candidate signing-certificate sets. Android's own installer then validates the APK signature and asks the user to approve installation. On Android 8+, the explicit unknown-source grant is requested if required. No silent installation, signature bypass, automatic web download or background update-checking is implemented.

Application ID stays `com.rahim.paperlauncher`. The build workflow uses `1000 + GITHUB_RUN_NUMBER` for increasing version codes. Keep that workflow's run-number sequence; a different version-numbering scheme must not regress below installed versions. Re-running the same run does not create a newer version.

## Stable-key setup is required once
Earlier debug APKs were signed with ephemeral CI debug keys. This checkout contains no recoverable copy of those old keys and the Actions cache lookup returned no signing-key cache. A new release key cannot update an APK signed by a different lost debug key. Before a one-time migration, export launcher settings; uninstalling also removes widget allocations, so widgets must be re-added. We do not circumvent Android's signature enforcement.

The Arena integration returned HTTP 403 for Actions-secret administration. No GitHub credentials were requested, no secret was placed in Git, and stable release signing is NOT active until the owner configures the following repository secrets:

1. `LAUNCHER_KEYSTORE_BASE64`
2. `LAUNCHER_KEYSTORE_PASSWORD`

A private setup bundle is available to the owner in the workspace at `deliverables/PaperLauncher-signing-setup.zip`. It contains a fresh PKCS12 release key (alias `paperlauncher`), its base64 encoding, password and instructions. Treat the WHOLE ZIP as a private signing credential; do not publish, commit or paste it into chat. Store an offline backup. The generating script refuses to overwrite an existing bundle or partial key material.

In GitHub → repository Settings → Secrets and variables → Actions, set the two secrets from the corresponding text files INSIDE the ZIP. Re-run **Build Paper Launcher APK** on this branch. A separate **PaperLauncher-updateable-apk** artifact is created ONLY when both secrets exist and the stable-key release passes `apksigner verify`. Keep exactly the same key for future versions. The debug artifact remains test-only and is never advertised as stable-key updateable.

## CI checks and boundaries
Every build validates the release-signing configuration with an ephemeral test key, verifies that APK, and deletes it rather than distributing it. That test does not prove the owner's unconfigured stable key is installed or that an old debug APK can migrate in place. API-31 CI also repeats installation of the SAME locally signed debug APK with `adb install -r` and verifies launcher settings survive. This is separate from cross-run stable-release signing.

The fixed-key installer rejects certificate changes, including unsupported key-rotation lineages. Android is the final authority on package verification. For production distribution or Google Play, keep signing custody and store-specific policies under owner control; REQUEST_INSTALL_PACKAGES is intended here for explicitly user-initiated sideload updates.
