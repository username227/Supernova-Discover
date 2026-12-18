// SPDX-License-Identifier: AGPL-3.0-only
// Private interoperability contract; the callback is scoped to one window.
package com.google.android.libraries.launcherclient;

interface ILauncherOverlayCallback {
    oneway void overlayScrollChanged(float progress) = 0;
    oneway void overlayStatusChanged(int status) = 1;
}
