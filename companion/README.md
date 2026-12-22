# Supernova Discover Companion

The optional headless companion provides the Google Discover overlay to Supernova Discover. The Google app renders the feed. Magisk installs the companion as a normal system app without privileged permission grants or boot scripts. The companion has no launcher Activity or Internet permission.

## Installation

Install the matching launcher APK and companion Magisk ZIP from [Releases](https://github.com/username227/Supernova-Discover/releases), then reboot and enable **Use Google Discover** in the launcher's Feed settings. See the [main README](../README.md) for complete instructions.

If upgrading from a manually systemized experimental copy, remove only that old companion and its associated permission whitelist from the old systemization module first. Do not remove unrelated apps or modules.

The companion package is `com.supernova.discover.companion`; the Magisk module ID is `supernova_discover_companion`. For 0.1.2, its version code is 12. Subsequent updates install the matching ZIP using the same module ID and require a reboot. To uninstall, switch to the native feed, remove the companion module in Magisk and reboot.

## Interfaces and lifecycle

The launcher uses the private companion protocol 2, which supports authenticated start, progress and finish scroll calls while retaining the open/close API. Google overlay negotiation is a separate interface: 0.1.2 requests `v=9` without a `cv` query parameter.

The service authenticates the launcher by package and signing certificate, accepts its window attachment and callback, and does not expose Google's Binder directly. Both applications must be signed with the same certificate. The old probe service is retained for compatibility, but no diagnostic screen is exposed.

The primary Google binding survives ordinary stop/start; a second foreground priority binding is released on stop and restored on start. Binder death, readiness timeout or an open gesture without positive scroll feedback within two seconds schedules a fresh session. Foreground-only recovery uses bounded retry delays of 250 ms, 1 s, 3 s, 10 s and 30 s. Retries are cancelled on owner/window destruction and budgeted per foreground visit. Healthy scroll resets the retry budget, and a cancelled swipe does not trigger recovery. Recovery does not replay a gesture or kill Google or competing launchers.

## Build and verification

See [BUILDING.md](../BUILDING.md) for the actual Gradle build, signing and packaging instructions and [INTEGRATION-TEST.md](INTEGRATION-TEST.md) for the device test checklist.

The CI workflow verifies matching persistent signing certificates, package names, companion version, absence of a companion launcher Activity and absence of Internet permission in both APKs. It tests the gesture and recovery policies and checks the Magisk archive layout. Device and Google app compatibility still require real-device testing.

## Source provenance

New source in this module is AGPL-3.0-only, subject to the repository LICENSE.
The architecture was reviewed against GPL-3.0
[Lawnchair V1](https://github.com/LawnchairLauncher/Lawnchair-V1/tree/alpha/lawnfeed)
and the Apache-2.0 [Lawnchair 16 license](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/LICENSE.txt).
For the wire contract, the following files were reviewed at that revision:

- [LauncherClient.java](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/LauncherClient.java):
  metadata version, window attachment bundle, lifecycle flags and readiness bit.
- [LauncherClientService.java](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/LauncherClientService.java) and [BaseClientService.java](https://github.com/LawnchairLauncher/lawnchair/blob/e470c4159eaf9ed5aadaee74ae2356e8ef4aef83/lawnchair/src/com/google/android/libraries/launcherclient/BaseClientService.java):
  separate service binding lifetime from Activity visibility. The companion uses a retained low-priority binding and a second foreground priority binding. It retires callbacks on detachment/loss and health-triggered reconnection rather than on every stop. The private launcher-to-companion protocol is independent of the Google overlay negotiation.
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
