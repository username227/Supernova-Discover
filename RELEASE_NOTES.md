# Supernova Discover 0.1.1

Maintenance release based on Supernova 0.3.5.

## Changes

- Removed LeakCanary, the debug-only memory-leak detector inherited from Supernova, including its initialization provider. The misleading **Leaks** app drawer entry is gone.
- Preserved the existing launcher application ID and signing certificate so the APK can update 0.1.0 in place without uninstalling it.
- No change to the native Discover integration, gesture behavior, recovery logic or companion permissions. The companion version was incremented for consistent release packaging.
- Simplified the public release assets; signing verification remains part of CI.

## Updating

Install `Supernova-Discover-Launcher-0.1.1.apk` over the existing Supernova Discover installation. Do not uninstall the launcher. If you already have the working 0.1.0 companion installed, it is compatible with this launcher update; new installations should use the matching 0.1.1 Magisk ZIP.

For installation instructions and known limitations, see the [README](https://github.com/username227/Supernova-Discover/blob/v0.1.1/README.md).

Root and Magisk are still required for Discover. Neither the launcher nor its companion requests Internet permission.
