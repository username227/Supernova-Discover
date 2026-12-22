# Supernova Discover integration test

## Setup

Use the matching 0.1.1 launcher APK and Magisk companion ZIP from a single verified build. The launcher package is `com.supernova.launcher.debug`, separate from upstream `com.supernova.launcher`. The companion is `com.supernova.discover.companion`. Both APKs must have the same signer.

Install the launcher and companion, reboot, and set Supernova Discover as Home. Follow the [installation instructions](../README.md#installation). Leave the upstream launcher installed if desired; its data and widget host are separate. Back up the current layout before testing.

Record device model, ROM/build, Android version, Google app version, companion version and launcher version. The development builds were tested on a Moto G84 5G with LineageOS 24 (Android 17); compatibility elsewhere is not established.

```bash
adb shell pm path com.supernova.discover.companion
adb shell dumpsys package com.supernova.discover.companion | grep -E 'version(Name|Code)'
adb shell dumpsys package com.supernova.launcher.debug | grep -E 'version(Name|Code)'
adb shell dumpsys package com.google.android.googlequicksearchbox | grep -E 'version(Name|Code)'
adb logcat -v threadtime -s DiscoverProbe:D SupernovaDiscover:D
```

Expected companion version: 0.1.1 (code 11), installed under a system app path.

## Gesture and lifecycle checklist

| Test | Expected behavior |
| --- | --- |
| Enable Feed and Use Google Discover; swipe right from the first home page | Google's native overlay opens and can be scrolled |
| Slowly drag partway into Discover, reverse, release | Overlay follows the gesture and cancels without getting stuck |
| Complete a slow swipe or a short committed fling | Overlay settles open |
| Swipe back to Home, or use Back/Home | Launcher becomes usable again |
| Cancel a short swipe, reverse direction, introduce a second touch, or press Home mid-drag | No stranded overlay; subsequent gestures work |
| Open a normal app and return to Home; repeat after screen off/on | Discover remains usable or recovers after a brief delay |
| Change orientation where supported and return to Home | No persistent stale window or unusable feed |
| Switch off Use Google Discover | Supernova's native feed returns |
| Re-enable Discover and swipe again | Native Google overlay returns |
| Invoke the configured OPEN_FEED action | Selected feed opens |
| Reboot with the module active | Companion remains installed and usable |

## Competing launcher recovery

With another compatible launcher such as Nova installed, open and use its Discover overlay, then return to Supernova Discover and swipe. Repeat several times, including switching the default home app.

If the first swipe is unsuccessful, allow a few seconds for recovery and swipe again. Expected: Supernova re-establishes its connection without force-stopping Google. A brief delay has been observed. Nova's own companion can stop working after switching; restoring competing launchers is outside Supernova Discover's recovery behavior.

## Reporting

Record the exact reproduction steps, expected and observed behavior, and whether a subsequent swipe recovers the session. Capture the diagnostic logs above while reproducing the issue, review them for personal information before sharing, and report integration-specific problems at the [issue tracker](https://github.com/username227/Supernova-Discover/issues).

CI exercises the unit policies and package checks; it does not establish real-device overlay compatibility. This checklist describes expected behavior, not a certification that every test has passed.
