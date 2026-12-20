# Supernova Discover 0.1.0

Initial public version of this independent Supernova Launcher fork with optional native Google Discover integration.

## Features

- Swipe right from the home screen to open Google's native Discover feed.
- Interactive swipe progress, reversal and gesture cancellation.
- Automatic foreground connection recovery, including after returning from another launcher.
- Google overlay protocol negotiation using version 9.
- Headless companion installed systemlessly through Magisk, without privileged permission grants or boot scripts.
- No Internet permission in either the launcher or the companion. Discover content and network access are handled by the Google app.
- Separate launcher package so the official Supernova Launcher can remain installed.

## Installation

Download both the launcher APK and companion Magisk ZIP; install the APK, install the ZIP in Magisk, reboot, select Supernova Discover as the home app and enable Use Google Discover in Feed settings. See the [README](README.md) for installation, updating and removal instructions.

| Asset | Purpose |
| --- | --- |
| `Supernova-Discover-Launcher-0.1.0.apk` | Launcher |
| `Supernova-Discover-Companion-Magisk-0.1.0.zip` | Systemless companion |
| `SHA256SUMS` | Download verification |
| `SIGNING.txt`, `LAUNCHER_SIGNING.txt` | APK signing verification |

## Compatibility and limitations

Tested during development on a Motorola Moto G84 5G running LineageOS 24 (Android 17). Root and Magisk are required for Discover. Other devices, Android releases and Google app versions have not been extensively tested. A brief recovery delay may occur when switching launchers; Nova Google Companion may stop working after such a switch. The undocumented Google overlay interface may change in future updates.

Report integration problems with device, ROM, Android version, Google app version and relevant logs on the [issue tracker](https://github.com/username227/Supernova-Discover/issues).

Thanks to the original Supernova developer and contributors, Lawnchair and Magisk. This is an unofficial project, not affiliated with or endorsed by Google.
