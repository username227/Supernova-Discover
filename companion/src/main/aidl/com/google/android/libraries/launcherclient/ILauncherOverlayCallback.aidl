// SPDX-License-Identifier: Apache-2.0
// Copyright (c) 2005-2008, The Android Open Source Project
// Copyright (c) 2024, Lawnchair
// Modified: minimal interoperability subset with explicit transaction IDs.
// See licenses/THIRD-PARTY.md and licenses/Lawnchair-Apache-2.0.txt.
// Private interoperability contract; the callback is scoped to one window.
package com.google.android.libraries.launcherclient;

interface ILauncherOverlayCallback {
    oneway void overlayScrollChanged(float progress) = 0;
    oneway void overlayStatusChanged(int status) = 1;
}
