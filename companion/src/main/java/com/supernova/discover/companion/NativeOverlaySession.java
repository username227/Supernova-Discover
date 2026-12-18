// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.app.Activity;
import android.content.res.Configuration;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.view.View;
import android.view.WindowManager;

import com.google.android.libraries.launcherclient.ILauncherOverlay;
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback;

/**
 * Diagnostic-only Google overlay session. The host is our own Activity,
 * never an arbitrary window provided by an external Binder caller.
 * State and listener notifications are confined to the main thread.
 */
final class NativeOverlaySession {
    private static final int CLIENT_FEED = 1;
    private static final int ANIMATE = 1;
    private static final long READY_TIMEOUT_MS = 15_000;

    interface Listener {
        void onOverlayState(String message, boolean canOpen, boolean canClose);
        void onScroll(float progress);
    }

    private final Activity activity;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private ILauncherOverlay overlay;
    private ILauncherOverlayCallback callback;
    private int apiVersion;
    private int serviceUid;
    private int activityState;
    private int serviceState;
    private boolean attached;
    private Runnable readyTimeout;

    NativeOverlaySession(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    void connect(IBinder binder, int version, int uid) {
        disconnect(false);
        overlay = ILauncherOverlay.Stub.asInterface(binder);
        apiVersion = Math.max(1, version);
        serviceUid = uid;
        attachIfReady();
    }

    void onWindowAttached() {
        attachIfReady();
    }

    void onWindowDetached(boolean changingConfigurations) {
        detach(changingConfigurations);
    }

    void onStart() {
        setActivityState(activityState | 1);
        attachIfReady();
    }

    void onResume() {
        setActivityState(activityState | 2);
        attachIfReady();
    }

    void onPause() {
        setActivityState(activityState & ~2);
    }

    void onStop() {
        setActivityState(0);
    }

    private void attachIfReady() {
        if (overlay == null || attached || (activityState & 1) == 0) return;
        View decor = activity.getWindow().getDecorView();
        if (!decor.isAttachedToWindow() || decor.getApplicationWindowToken() == null) {
            report("Waiting for the diagnostic Activity window.");
            return;
        }

        WindowManager.LayoutParams params = new WindowManager.LayoutParams();
        params.copyFrom(activity.getWindow().getAttributes());
        if (params.token == null) params.token = decor.getApplicationWindowToken();

        final int expectedUid = serviceUid;
        ILauncherOverlayCallback next = new ILauncherOverlayCallback.Stub() {
            @Override public void overlayScrollChanged(float progress) {
                if (Binder.getCallingUid() != expectedUid || !Float.isFinite(progress)) return;
                main.post(() -> {
                    if (callback == this && attached) listener.onScroll(progress);
                });
            }

            @Override public void overlayStatusChanged(int status) {
                if (Binder.getCallingUid() != expectedUid) return;
                main.post(() -> {
                    if (callback != this || !attached) return;
                    serviceState = status;
                    if (OverlayProtocol.isAvailable(status)) clearReadyTimeout();
                    report("Overlay callback status: " + status
                            + (OverlayProtocol.isAvailable(status) ? " (ready)" : " (not ready)"));
                });
            }
        };
        callback = next;
        try {
            if (apiVersion >= 3) {
                Bundle config = new Bundle();
                config.putParcelable("layout_params", params);
                config.putParcelable("configuration",
                        new Configuration(activity.getResources().getConfiguration()));
                config.putInt("client_options", CLIENT_FEED);
                overlay.windowAttached2(config, next);
            } else {
                overlay.windowAttached(params, next, CLIENT_FEED);
            }
            attached = true;
            sendActivityState();
            report("Window attachment sent (API " + apiVersion + "); waiting for Google callback.");
            readyTimeout = () -> {
                if (callback == next && attached && !OverlayProtocol.isAvailable(serviceState)) {
                    report("No ready callback after 15 seconds. Disconnect and retry.");
                }
            };
            main.postDelayed(readyTimeout, READY_TIMEOUT_MS);
        } catch (RemoteException | RuntimeException e) {
            fail("Window attachment", e);
        }
    }

    private void setActivityState(int state) {
        if (activityState == state) return;
        activityState = state;
        if (!attached) return;
        try {
            sendActivityState();
        } catch (RemoteException | RuntimeException e) {
            fail("Lifecycle update", e);
        }
    }

    private void sendActivityState() throws RemoteException {
        if (apiVersion >= 4) overlay.setActivityState(activityState);
        else if ((activityState & 2) != 0) overlay.onResume();
        else overlay.onPause();
    }

    void open() {
        if (!attached || !OverlayProtocol.isAvailable(serviceState)) return;
        try {
            overlay.openOverlay(ANIMATE);
            report("Open Discover requested; waiting for overlay scroll callback.");
        } catch (RemoteException | RuntimeException e) {
            fail("Open Discover", e);
        }
    }

    void close() {
        if (!attached) return;
        try {
            overlay.closeOverlay(ANIMATE);
            report("Close Discover requested.");
        } catch (RemoteException | RuntimeException e) {
            fail("Close Discover", e);
        }
    }

    void disconnect(boolean changingConfigurations) {
        detach(changingConfigurations);
        overlay = null;
        report("No attached overlay.");
    }

    private void detach(boolean changingConfigurations) {
        clearReadyTimeout();
        boolean wasAttached = attached;
        attached = false;
        callback = null;
        serviceState = 0;
        if (wasAttached && overlay != null) {
            try {
                overlay.closeOverlay(0);
            } catch (RemoteException | RuntimeException ignored) {
                // Still attempt to detach if the close failed.
            }
            try {
                overlay.windowDetached(changingConfigurations);
            } catch (RemoteException | RuntimeException ignored) {
                // The remote service might already have died.
            }
        }
        listener.onScroll(0);
        report("No attached overlay.");
    }

    private void fail(String operation, Exception error) {
        disconnect(false);
        report(operation + " failed: " + error.getClass().getSimpleName());
    }

    private void clearReadyTimeout() {
        if (readyTimeout != null) {
            main.removeCallbacks(readyTimeout);
            readyTimeout = null;
        }
    }

    private void report(String message) {
        listener.onOverlayState(message,
                attached && OverlayProtocol.isAvailable(serviceState), attached);
    }
}
