# Supernova Discover Companion — native connection probe

Phase 1, version 0.1.0-alpha1. This is a diagnostic app, not yet a working feed
provider. The launcher remains unchanged.

## Build

From the repository root:

    ./gradlew :companion:testDebugUnitTest :companion:assembleProbe

The `probe` APK is non-debuggable and uses the build machine's temporary
debug signing key. The APK is not a stable release; builds from another
machine may require uninstall/reinstall. A private, persistent release key
shared between the launcher fork and companion will be configured before
integration testing or release. Never commit a private signing key.

## Device test

Install the probe on a test device, open it and tap **Test connection**.
On an ordinary install, expect status 3 (not a system app).
After intentionally installing the companion as a system app on a rooted test
device and rebooting, reopen it and run the probe again.
Status 2 indicates Google returned the expected native overlay Binder.
This checks connection eligibility only: it does not prove window attachment,
rendering, gestures or lifecycle interoperability. Use the Disconnect button
after testing. Remove the test companion after use, using the same installation
method used to systemize it.

The original Nova companion does not have to be replaced: this application
has its own package ID, `com.supernova.discover.companion`.

## Security and implementation scope

The service exposes a deliberately limited, versioned probe API; it does not
forward arbitrary Binder transactions. Calls require a signature permission,
matching signing certificates and an expected launcher package, verified on
each call. The debug signing key is unsuitable for distribution.
Google connects to the companion locally via Android Binder. Neither network
permission nor root command execution is required by the APK.
No Shizuku, input capture, updater or additional dependency is included.

## Source provenance

New source in this module is AGPL-3.0-only, subject to the repository LICENSE.
The architecture and protocol behavior were reviewed against the GPL-3.0
[Lawnchair V1 companion](https://github.com/LawnchairLauncher/Lawnchair-V1/tree/alpha/lawnfeed)
and Apache-2.0
[Lawnchair 16 client](https://github.com/LawnchairLauncher/lawnchair/tree/16-dev/lawnchair/src/com/google/android/libraries/launcherclient).
This initial probe is newly written and does not include copied source from
standalone Lawnfeed, AIDL Bridge, Google binaries or the legacy updater.
Google's native overlay protocol is private and may change. Its action and
interface names are used for interoperability; the probe does not implement or
redistribute Google's Binder implementation.

Full overlay attach/scroll/callback forwarding will be implemented and tested
in a later step. The launcher-facing protocol version will be updated if
needed.
