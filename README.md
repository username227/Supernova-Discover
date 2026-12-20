# Supernova Discover

**Supernova Launcher with native Google Discover integration.**

Supernova Discover is an independent fork of [Supernova Launcher](https://github.com/tanujnotes/Supernova) that adds optional Google Discover integration directly to the Android home screen.

Supernova is a highly customizable, free and open-source Android launcher with no ads or tracking. This project aims to retain the original Supernova experience while providing native Google Discover functionality for users who want it.

The Discover integration is implemented through a separate, systemless companion application installed using Magisk. Neither the modified launcher nor the companion requests Internet permission.

## Features

- Native Google Discover feed by swiping right on the home screen.
- Seamless, interactive swipe transitions, including partial swipes and gesture cancellation.
- Automatic connection recovery when returning to the launcher.
- Optional Discover integration.
- No Internet permission in either the launcher or companion.
- No additional launcher icon or companion application interface.
- Systemless installation through Magisk.
- Retains Supernova's existing customization features.
- Can coexist with the official Supernova Launcher.

## Requirements

- A rooted Android device with Magisk installed.
- The Google app installed and enabled.
- The modified Supernova Launcher APK provided by this project.
- The Supernova Discover Companion Magisk module.

The initial release has been tested on a Motorola Moto G84 5G running LineageOS 24 (Android 17).

Compatibility with other devices, Android versions and custom ROMs has not yet been extensively tested.

Non-root installation is not currently supported.

## Download

Download both files from the [Releases](https://github.com/username227/Supernova-Discover/releases) page.

| File | Purpose |
| --- | --- |
| `Supernova-Discover-Launcher-0.1.0.apk` | Modified Supernova Launcher |
| `Supernova-Discover-Companion-Magisk-0.1.0.zip` | Google Discover companion module |
| `SHA256SUMS` | Download integrity verification |

Both components are required for Google Discover functionality.

## Installation

1. Install the Supernova Discover Launcher APK.
2. Open Magisk and navigate to the Modules section.
3. Select **Install from storage** and choose the companion Magisk ZIP.
4. Reboot your device.
5. Set Supernova Discover as your default home application.
6. Enable Discover in the launcher's feed settings.
7. Swipe right on the home screen to access Google Discover.

If you previously installed an experimental, manually systemized version of the companion, remove that copy before installing the Magisk module.

The official Supernova Launcher does not need to be uninstalled. Supernova Discover uses a separate application ID, allowing both launchers to remain installed simultaneously.

## Privacy and Internet Access

One of the defining features of Supernova is its commitment to operating offline.

This project preserves that approach within the launcher itself.

Neither Supernova Discover nor its companion requests the Android `INTERNET` permission. The companion communicates locally with the Google app through Android's Binder interfaces.

The Google app remains responsible for retrieving, displaying and managing Discover content, including personalization and network communication.

Consequently, Google's own privacy policies and settings apply when using Google Discover.

The companion is installed as a normal system application through Magisk. It does not require privileged permission grants, background boot scripts or modifications to the physical system partition.

## How It Works

The integration consists of three components:

- **Supernova Discover Launcher:** Handles home screen gestures and communicates with the companion.
- **Supernova Discover Companion:** Establishes and manages the connection to the Google Discover overlay service.
- **Google app:** Provides the native Discover feed.

The companion manages the overlay connection, window attachment, gesture progress and lifecycle events.

Automatic recovery is implemented to handle stale connections, service disconnections and launcher switching without requiring the Google app to be forcibly restarted.

The feed is rendered by Google itself. It is not a web-based recreation of Google Discover.

## Updating

To update an existing installation:

1. Install the updated launcher APK over the existing installation.
2. Install the updated companion ZIP through Magisk.
3. Reboot.

The launcher and companion use persistent signing certificates, and the Magisk module retains the same module ID across updates.

Launcher settings should be preserved when updating normally.

## Known Limitations

- Root and Magisk are currently required.
- Google Discover relies on Google's undocumented overlay interface. Future Google app updates may affect compatibility.
- A brief delay may occur when returning to Supernova after using another launcher.
- Nova Google Companion may stop functioning when switching between Nova Launcher and Supernova Discover. Supernova Discover's own recovery mechanism is designed to restore its connection, but does not manage or repair other launchers' companion connections.
- Compatibility has not been established across all Android versions and devices.

## Troubleshooting

### Google Discover does not open

- Confirm that the Google app is installed and enabled.
- Confirm that the companion module is enabled in Magisk.
- Ensure that the device was rebooted after installing the module.
- Verify that Discover is enabled in Supernova's feed settings.
- Allow a few seconds for the connection to recover, then swipe again.

### Collecting diagnostic logs

With ADB available, the companion installation can be checked using:

```bash
adb shell pm path com.supernova.discover.companion
```

Relevant diagnostic logs can be collected using:

```bash
adb logcat -v threadtime -s DiscoverProbe:D SupernovaDiscover:D
```

When reporting an issue, please include your device model, Android version, ROM, Google app version and relevant diagnostic logs.

Report issues specific to this integration on the project's [issue tracker](https://github.com/username227/Supernova-Discover/issues).

## Uninstallation

1. Disable Discover or switch to Supernova's native feed.
2. Remove the Supernova Discover Companion module through Magisk.
3. Reboot.
4. Uninstall the modified Supernova Launcher if no longer needed.

Removing the companion does not require uninstalling or modifying the Google app.

## Relationship to Supernova

This is an independent, unofficial fork of Supernova Launcher.

Google Discover integration is not part of the official Supernova project. The upstream developer has chosen to keep Supernova fully offline, and this project respects that decision by maintaining Discover integration separately.

Users who do not require Google Discover are encouraged to use the [official Supernova Launcher](https://github.com/tanujnotes/Supernova).

## Credits

- [Tanuj](https://github.com/tanujnotes) — original developer of Supernova Launcher.
- [Supernova contributors](https://github.com/tanujnotes/Supernova/graphs/contributors).
- [Lawnchair](https://github.com/LawnchairLauncher/lawnchair) — reference implementation and licensed interface declarations used in developing the Discover companion.
- [Magisk](https://github.com/topjohnwu/Magisk) — systemless installation framework.

## License

Supernova Discover is free and open-source software licensed under the GNU Affero General Public License v3.0.

See [LICENSE](LICENSE) and [third-party notices](licenses/THIRD-PARTY.md) for licensing and attribution details.

Google Discover is a Google service. This project is not affiliated with or endorsed by Google.
