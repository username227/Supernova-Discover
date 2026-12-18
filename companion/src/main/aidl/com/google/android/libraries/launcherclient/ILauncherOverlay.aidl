// SPDX-License-Identifier: Apache-2.0
// Copyright (c) 2005-2008, The Android Open Source Project
// Copyright (c) 2024, Lawnchair
// Modified: minimal interoperability subset with explicit transaction IDs.
// See licenses/THIRD-PARTY.md and licenses/Lawnchair-Apache-2.0.txt.
// Private interoperability contract: explicit transaction offsets preserve the
// Google interface's existing wire IDs, including gaps for unused operations.
package com.google.android.libraries.launcherclient;

import android.os.Bundle;
import android.view.WindowManager.LayoutParams;
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback;

interface ILauncherOverlay {
    oneway void startScroll() = 0;
    oneway void onScroll(float progress) = 1;
    oneway void endScroll() = 2;
    oneway void windowAttached(in LayoutParams params, in ILauncherOverlayCallback callback, int options) = 3;
    oneway void windowDetached(boolean changingConfigurations) = 4;
    oneway void closeOverlay(int flags) = 5;
    oneway void onPause() = 6;
    oneway void onResume() = 7;
    oneway void openOverlay(int flags) = 8;
    oneway void windowAttached2(in Bundle options, in ILauncherOverlayCallback callback) = 13;
    oneway void setActivityState(int state) = 15;
}
