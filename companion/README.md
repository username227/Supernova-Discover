# Supernova Discover Companion — alpha10

The optional headless companion provides the native Google Discover overlay to
the Alpha7 launcher. It has no launcher Activity or Internet permission.
The Google app supplies the feed. Magisk installs the companion as a normal
system app, without privileged permission grants or boot scripts.

## Install and test

Download the versioned Magisk ZIP from the Actions artifact (extract the
outer artifact archive first). Install it in the Magisk app and reboot.
If upgrading from a manually systemized copy, remove only that old companion
and its associated whitelist from the old systemization module first. Never
disable unrelated apps or remove the whole Lucky Patcher module.
Use the existing Alpha7 launcher signed with the same certificate; no launcher APK update is needed.
Check `adb shell pm path com.supernova.discover.companion` and
`adb shell dumpsys package com.supernova.discover.companion` for version 10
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
CI builds the companion APK with the existing key and checks package/version, headlessness and absence of Internet permission.

Protocol 2 adds authenticated start, progress and finish scroll calls; the original open/close API remains. Alpha10 retains protocol 2 and works with the Alpha7 launcher. Alpha4 launcher requires protocol 1. The old probe service is retained for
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
  separate service binding lifetime from Activity visibility. Alpha9 uses a retained low-priority binding and a second foreground priority binding. It retires callbacks on detachment/loss and health-triggered reconnection rather than on every stop. The private protocol remains unchanged.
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

## Alpha9 lifecycle and recovery

Alpha9 is based directly on Alpha7 (9543c67664b7a5adf688c057c4891c953211ea66).
Only the companion changes. The system module ID, signature permission, window
authentication, protocol and gesture implementation are retained.
The binding architecture uses the documented Android binding flags and the
licensed Lawnchair lifecycle references above, not copied proprietary code.
The primary binding survives ordinary stop/start; the foreground priority
binding is released on stop and restored on start. If the Google Binder dies,
the readiness callback times out, or an open gesture produces no positive
scroll callback within 2 seconds, a fresh session is scheduled with bounded
250 ms, 1 s, 3 s, 10 s and 30 s retry delays. Retries are foreground-only,
cancelled on owner/window destruction, and budgeted per foreground visit.
A healthy scroll resets the budget. A cancelled swipe does not trigger recovery.
Recovery does not replay the open gesture or kill Google or competing launchers.

Test on Android 17: open/close Discover; launch a regular app and return;
open Nova without changing the default launcher, use its Discover feed, then
return to Supernova and swipe. If the first swipe fails, allow recovery and swipe
again. Repeat several times, check screen-off and rotations, gather logs.
Expected: a stale session triggers a refresh without manually restarting apps.
CI exercises the pure-Java policy; actual competing launcher behaviour must
be tested on-device.
