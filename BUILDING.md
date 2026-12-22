# Building Supernova Discover

These instructions build the two components used by the 0.1.2 distribution. The [CI workflow](.github/workflows/discover-ci.yml) is the authoritative build and verification recipe.

## Prerequisites

- A normal Git checkout of this repository.
- JDK 17 and Android SDK command-line tools, with `ANDROID_HOME` pointing to the SDK.
- Android SDK platform 37.0, a recent build-tools installation containing `apksigner` and `aapt2`, and accepted SDK licenses.
- Git, Bash, zip and unzip.

From the repository root:

```bash
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-37.0"
```

## Signing

The launcher and companion authenticate each other by signing certificate. They must be built with the same key.

For repeatable local builds, use an existing PKCS12 keystore with alias `companion` and the same store and key password. To create a separate local testing key if you do not have one:

```bash
keytool -genkeypair -v -storetype PKCS12 \
  -keystore "$HOME/supernova-discover-local.p12" -alias companion \
  -keyalg RSA -keysize 2048 -validity 10000
```

Set the absolute keystore path and password in the environment before building. For Bash:

```bash
export COMPANION_SIGNING_STORE="$HOME/supernova-discover-local.p12"
read -rs -p "Keystore password: " COMPANION_SIGNING_PASSWORD
echo
export COMPANION_SIGNING_PASSWORD
```

Do not commit private keys or passwords. Without these variables, Gradle uses its local debug key for diagnostic builds. Locally signed packages cannot update official packages signed with a different certificate. Preserve backups before replacing an installed launcher, because uninstallation removes its local data.

The official CI uses repository secrets `COMPANION_KEYSTORE_B64` and `COMPANION_KEYSTORE_PASSWORD` to inject the existing persistent signing key. This is distinct from the upstream launcher release signing configuration.

## Build and unit tests

Run the same Gradle tasks as Discover CI:

```bash
./gradlew --no-daemon --no-configuration-cache \
  :companion:testDebugUnitTest :companion:assembleProbe \
  :app:testDebugUnitTest :app:assembleDebug -x :app:detekt
```

This matches the CI exclusion of the upstream Detekt task; it is not a claim that all upstream checks pass.

| Output | Path |
| --- | --- |
| Launcher APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Companion APK | `companion/build/outputs/apk/probe/companion-probe.apk` |

The distributed launcher intentionally uses the debug variant (package `com.supernova.launcher.debug`, version `v0.3.5-discover-0.1.2`). It can coexist with upstream Supernova and can assist compatibility diagnostics. LeakCanary and its debug initialization provider are excluded from the distributed APK. The companion probe variant is non-debuggable and headless (package `com.supernova.discover.companion`, version 0.1.2, version code 12). Do not substitute the upstream launcher release variant: the companion authenticates the separate Discover package.

## Package a local Magisk module

Use a new temporary staging directory to avoid including old files.

```bash
version=$(sed -n 's/^version=//p' magisk/module.prop)
staging=$(mktemp -d)
mkdir -p artifacts "$staging/system/app/SupernovaDiscoverCompanion"
cp magisk/module.prop magisk/customize.sh "$staging/"
cp LICENSE "$staging/"
cp -r licenses "$staging/"
cp companion/README.md "$staging/README.md"
printf 'Corresponding source: https://github.com/username227/Supernova-Discover/tree/%s\n' \
  "$(git rev-parse HEAD)" > "$staging/SOURCE.txt"
cp companion/build/outputs/apk/probe/companion-probe.apk \
  "$staging/system/app/SupernovaDiscoverCompanion/SupernovaDiscoverCompanion.apk"
cp app/build/outputs/apk/debug/app-debug.apk \
  "artifacts/Supernova-Discover-Launcher-${version}.apk"
module="Supernova-Discover-Companion-Magisk-${version}.zip"
out="$(pwd)/artifacts/$module"
rm -f "$out"
(cd "$staging" && zip -qr "$out" .)
rm -rf "$staging"
unzip -t "$out"
(cd artifacts && sha256sum "$module" "Supernova-Discover-Launcher-${version}.apk" > SHA256SUMS)
```

The source URL should identify your actual source revision if distributing a modified build. The Magisk module ID is `supernova_discover_companion`.

## Verification

With `apksigner` and `aapt2` from the installed Android build-tools on your PATH:

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/debug/app-debug.apk
apksigner verify --verbose --print-certs companion/build/outputs/apk/probe/companion-probe.apk
aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
aapt2 dump permissions companion/build/outputs/apk/probe/companion-probe.apk
aapt2 dump badging companion/build/outputs/apk/probe/companion-probe.apk
(cd artifacts && sha256sum --check SHA256SUMS)
```

Check that both certificate SHA-256 digests match, both packages lack `android.permission.INTERNET`, and the companion has no launchable Activity. For official 0.1.2 packages, CI expects certificate SHA-256 digest:

`c09e8580191453d790384ed9c293dffa6cd85ffcb567745a9808dec37e4054c0`

CI also checks Google overlay URI negotiation (`v=9`, no `cv`), version metadata and ZIP layout. Use the [device integration checklist](companion/INTEGRATION-TEST.md) for functional testing. Do not run Gradle connected tests on a personal phone: upstream guards those tests because Gradle uninstalls the app afterward.

## Release automation

The [release workflow](.github/workflows/discover-release.yml) runs for version tags matching `v*.*.*`. It calls Discover CI, verifies that the tag matches the Magisk module version, validates SHA-256 checksums and publishes the APK, module ZIP, and checksums. Both signing reports remain available as CI artifacts, but are not published as release assets. Public release artifacts are built with the persistent CI key, not the local test key.
