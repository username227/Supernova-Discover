# Supernova Discover Companion — native overlay diagnostic

Version 0.1.0-alpha2. This is a diagnostic app, not yet a launcher feed
provider. The Supernova launcher remains unchanged.

## Build

From the repository root:

    ./gradlew :companion:testDebugUnitTest :companion:assembleProbe

The probe APK is non-debuggable and uses the build machine's temporary
debug signing key. Builds from another machine may require removing the
previous systemized APK and reinstalling. A private, persistent release key
shared between the launcher fork and companion will be configured before
integration testing or release. Never commit a private signing key.

## Device test

1. Install the probe on a rooted test device, open it and tap **Test connection**.
   For an ordinary install expect status 3 (not a system app).
2. Install this companion as a system app using the test device's chosen
   systemization method and reboot. If updating alpha1, first remove the old
   systemized companion using that same method; do not replace Nova's companion.
3. Open the app and press **Test connection**. Status 2 still indicates that
   Google returned the expected overlay Binder. Alpha2 then attaches the
   diagnostic Activity window and reports Google's API and callback status.
4. A callback with bit 0 set (for example status 1 or 3) enables **Open Discover**.
   Tap it and check whether the native feed renders. Scroll progress is shown
   separately. Use Google's usual back or swipe gesture if the feed covers the
   controls, and test **Close Discover** when the controls are accessible.
5. Tap **Disconnect**. Reconnect and repeat; also background the activity
   and return. It intentionally disconnects on stop and requires another test
   connection. Record the connection status, callback status and whether the
   feed rendered or closed. Remove the test companion after testing if desired.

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
and the Apache-2.0 [Lawnchair 16 license](https://github.com/LawnchairLauncher/lawnchair/blob/dee470c4159eaf9ed5aadaee74ae2356e8ef4aef83/LICENSE.txt).
For the wire contract, the following files were reviewed at that revision:

- [LauncherClient.java](https://github.com/LawnchairLauncher/lawnchair/blob/dee470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/LauncherClient.java):
  metadata version, window attachment bundle, lifecycle flags and readiness bit.
- [ILauncherOverlay.aidl](https://github.com/LawnchairLauncher/lawnchair/blob/dee470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/aidl/com/google/android/libraries/launcherclient/ILauncherOverlay.aidl)
  and [ILauncherOverlayCallback.aidl](https://github.com/LawnchairLauncher/lawnchair/blob/dee470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/aidl/com/google/android/libraries/launcherclient/ILauncherOverlayCallback.aidl):
  interface descriptors, parameter types, and transaction offsets.

The new session implementation and minimal, explicitly numbered AIDL
declarations were written for this diagnostic module; no third-party
implementation code was imported. The private wire contract is necessarily
compatible with the existing Google interface and may change. No Google
binary, standalone Lawnfeed, AIDL Bridge or legacy updater implementation is
redistributed.

Rendering and lifecycle compatibility require on-device testing. Launcher
integration and gesture forwarding are deliberately deferred.
