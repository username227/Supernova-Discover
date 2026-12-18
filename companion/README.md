# Supernova Discover Companion — alpha8

The optional headless companion provides the native Google Discover overlay to
the alpha7 launcher. It has no launcher Activity or Internet permission.
The Google app supplies the feed. Magisk installs the companion as a normal
system app, without privileged permission grants or boot scripts.

## Install and test

Download the versioned Magisk ZIP from the Actions artifact (extract the
outer artifact archive first). Install it in the Magisk app and reboot.
If upgrading from a manually systemized copy, remove only that old companion
and its associated whitelist from the old systemization module first. Never
disable unrelated apps or remove the whole Lucky Patcher module.
Use the alpha7 launcher signed with the same certificate.
Check `adb shell pm path com.supernova.discover.companion` and
`adb shell dumpsys package com.supernova.discover.companion` for version 8
and the system path. Enable Discover in launcher feed settings; test slow drags, partial cancellation, short flings, reversal, multitouch,
Home during drag, and repeated open/close, Home/Back, resume, and switching feed providers. Logs:
`adb logcat -v threadtime -s DiscoverProbe:D SupernovaDiscover:D`.

Future updates install a new ZIP under the same Magisk module ID; reboot.
To uninstall, switch to the native feed, remove this module in Magisk and reboot.

## Build and signing

The CI workflow tests the companion and builds its non-debuggable APK with
the persistent repository signing secrets COMPANION_KEYSTORE_B64 and
COMPANION_KEYSTORE_PASSWORD, never committing the private key.
Local builds use COMPANION_SIGNING_STORE and COMPANION_SIGNING_PASSWORD.
Run `./gradlew :companion:testDebugUnitTest :companion:assembleProbe`.
CI builds only the companion, checks package/version, persistent signing, headlessness and absence of Internet permission. The tested alpha7 launcher is unchanged.

Protocol 2 adds authenticated start, progress and finish scroll calls; the original open/close API remains. Keep the alpha7 launcher installed before updating the companion module (alpha6 and alpha7 support protocol 1 fallback). Alpha4 launcher requires protocol 1. Alpha8 keeps protocol 2 and tests releasing the Google window on full activity stop while retaining the service binding; a fresh callback generation attaches on start. A pause/resume without a full stop preserves the existing window. Test opening another launcher and its Discover feed, then returning to Supernova without changing the Home role. No process is force-stopped. The old probe service is retained for
compatibility, but no diagnostic screen is exposed.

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

The session implementation was written for this module. The minimal, explicitly
numbered AIDL declarations reproduce the necessary subset of the Lawnchair
wire-interface declarations; see [third-party notices](../licenses/THIRD-PARTY.md)
for attribution and the retained Apache-2.0 license. The private wire contract is necessarily
compatible with the existing Google interface and may change. No Google
binary, standalone Lawnfeed, AIDL Bridge or legacy updater implementation is
redistributed.

Alpha4 launcher integration was tested on Android 17; alpha6 systemless installation requires its own on-device test.
