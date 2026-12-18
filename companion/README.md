# Supernova Discover Companion — native overlay diagnostic

Version 0.1.0-alpha3. This is a diagnostic app, not yet a launcher feed
provider. The Supernova launcher remains unchanged.

## Build

From the repository root:

    ./gradlew :companion:testDebugUnitTest :companion:assembleProbe

The probe APK is non-debuggable. Local builds without a signing key use a
temporary debug key; the branch's Actions workflow **requires** the repository
secrets `COMPANION_KEYSTORE_B64` and `COMPANION_KEYSTORE_PASSWORD`.
The former is a base64-encoded PKCS12 keystore with alias `companion`; the
latter is the keystore/key password. Keep the key and password securely backed
up outside the repository. Never commit them. CI restores the keystore into a
private temporary file, removes it after Gradle exits, verifies the APK
signature, and publishes a versioned APK, SHA256SUMS, and signing certificate
information. Only this feature branch is eligible for this workflow.
For local persistent signing, provide the absolute keystore file path as
`COMPANION_SIGNING_STORE` and its password as `COMPANION_SIGNING_PASSWORD`.
The first persistent-signed build cannot update a temporary-signed alpha2
using the ordinary package installer. Subsequent builds with the same key can
normally update it.

## Device test

1. Install the probe on a rooted test device, open it and tap **Test connection**.
   For an ordinary install expect status 3 (not a system app).
2. Install this companion as a system app using the test device's chosen
   systemization method and reboot. When switching from a temporary-signed build, remove the old systemized
   companion using the same method if necessary; do not replace Nova's companion.
3. Open the app and press **Test connection**. Status 2 still indicates that
   Google returned the expected overlay Binder. Alpha3 then attaches the
   diagnostic Activity window and reports Google's API and callback status.
4. A callback with bit 0 set (for example status 1 or 3) enables **Open Discover**.
   Tap it and check whether the native feed renders. Scroll progress is shown
   separately. Use Google's usual back or swipe gesture if the feed covers the
   controls, and test **Close Discover** when the controls are accessible.
5. Open and close Discover several times **without** disconnecting. Press
   Home, reopen the diagnostic activity, and repeat. Pause/stop now retain the
   binding and attachment; a real window detach retires its callback.
6. Press **Test connection** again. A ready session is reused; an unready
   session refreshes the existing attachment/callback. A transient remote
   service disconnection waits for Android to reconnect; a terminal failure
   can be retested manually.
7. Separately test the diagnostic **Disconnect** button, then reconnect.
   Record whether this still reproduces the alpha2 timeout. If Google already
   holds stale state from alpha2, force-stop both apps once before this baseline
   test. Alpha3 never force-stops Google itself.
8. Capture a log while reproducing any timeout:
   
       adb logcat -v threadtime -s DiscoverProbe:D

   Logs include lifecycle flags, attachment generations, readiness status,
   scroll endpoints, binding events, and errors. They do not include feed
   content. Remove the diagnostic APK after testing if desired.

The original Nova companion need not be replaced: our package ID is
`com.supernova.discover.companion`.

## Security and implementation scope

The exported service still exposes only the original, versioned probe API.
Every call requires the existing signature permission, matching certificate
and expected launcher package. It never exports the Google Binder or
receives arbitrary window tokens. Overlay attachment, lifecycle, callbacks
and open/close are local to the diagnostic Activity; callbacks are checked
against the UID of the resolved Google service. No Internet permission,
root command execution, Shizuku, input capture, updater or dependency added.

## Source provenance

New source in this module is AGPL-3.0-only, subject to the repository LICENSE.
The architecture was reviewed against GPL-3.0
[Lawnchair V1](https://github.com/LawnchairLauncher/Lawnchair-V1/tree/alpha/lawnfeed)
and the Apache-2.0 [Lawnchair 16 license](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/LICENSE.txt).
For the wire contract, the following files were reviewed at that revision:

- [LauncherClient.java](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/LauncherClient.java):
  metadata version, window attachment bundle, lifecycle flags and readiness bit.
- [LauncherClientService.java](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/LauncherClientService.java) and [BaseClientService.java](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/BaseClientService.java):
  separate service binding lifetime from Activity visibility. Alpha3 uses one retained binding rather than Lawnchair's dual-binding design, retires callbacks only on actual detachment/loss, and does not automatically disconnect on stop. The private protocol remains unchanged.
- [ILauncherOverlay.aidl](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/aidl/com/google/android/libraries/launcherclient/ILauncherOverlay.aidl)
  and [ILauncherOverlayCallback.aidl](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/aidl/com/google/android/libraries/launcherclient/ILauncherOverlayCallback.aidl):
  interface descriptors, parameter types, and transaction offsets.

The new session implementation and minimal, explicitly numbered AIDL
declarations were written for this diagnostic module; no third-party
implementation code was imported. The private wire contract is necessarily
compatible with the existing Google interface and may change. No Google
binary, standalone Lawnfeed, AIDL Bridge or legacy updater implementation is
redistributed.

Rendering and lifecycle compatibility require on-device testing. Launcher
integration and gesture forwarding are deliberately deferred.
