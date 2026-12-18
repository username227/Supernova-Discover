// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.content.res.Configuration;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import android.view.WindowManager;

import com.google.android.libraries.launcherclient.ILauncherOverlay;
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback;
import java.lang.ref.WeakReference;

/** Launcher-window overlay. All mutable state is main-thread confined. */
final class NativeOverlaySession {
    private static final String TAG = "DiscoverProbe";
    private static final int CLIENT_FEED = 1;
    private static final int ANIMATE = 1;
    private static final long READY_TIMEOUT_MS = 15_000;
    private static final long SCROLL_TIMEOUT_MS = 2_000;

    interface Listener {
        void onOverlayState(String message, boolean canOpen, boolean canClose);
        void onScroll(float progress);
        default void onUnresponsive(String reason) {}
    }

    interface WindowSource {
        WindowManager.LayoutParams params();
        Configuration configuration();
    }

    private final WindowSource source;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final OverlayLifecycle lifecycle = new OverlayLifecycle();
    private ILauncherOverlay overlay;
    private SessionCallback callback;
    private int apiVersion;
    private int serviceUid;
    private int generation;
    private boolean scrolling;
    private Runnable readyTimeout;
    private Runnable scrollTimeout;
    private final OverlayRecovery.Gesture gesture = new OverlayRecovery.Gesture();

    NativeOverlaySession(WindowSource source, Listener listener) {
        this.source = source;
        this.listener = listener;
    }

    void connect(IBinder binder, int version, int uid) {
        if (overlay != null && overlay.asBinder() == binder) {
            Log.d(TAG, "Existing Binder returned again; keeping session");
            retryAttachment();
            return;
        }
        // A newly connected Binder is independent of the previous endpoint.
        connectionLost();
        overlay = ILauncherOverlay.Stub.asInterface(binder);
        apiVersion = Math.max(1, version);
        serviceUid = uid;
        Log.d(TAG, "Google Binder connected, API=" + apiVersion + " uid=" + uid);
        attachIfReady();
    }

    void onWindowAttached() {
        Log.d(TAG, "window attached");
        attachIfReady();
    }

    void onWindowDetached(boolean changingConfigurations) {
        Log.d(TAG, "window detached, configuration=" + changingConfigurations);
        detach(changingConfigurations);
    }

    void onStart() {
        int before = lifecycle.activity();
        lifecycle.start();
        activityChanged("onStart", before);
        attachIfReady();
    }

    void onResume() {
        int before = lifecycle.activity();
        lifecycle.resume();
        activityChanged("onResume", before);
        attachIfReady();
        armReadyTimeout();
    }

    void onPause() {
        finishScroll(false);
        int before = lifecycle.activity();
        lifecycle.pause();
        activityChanged("onPause", before);
        clearReadyTimeout();
        cancelScrollWatch();
    }

    void onStop() {
        finishScroll(false);
        int before = lifecycle.activity();
        lifecycle.stop();
        activityChanged("onStop", before);
        clearReadyTimeout();
        cancelScrollWatch();
        // An ordinary stop does not destroy the window or service binding.
    }

    private void activityChanged(String event, int before) {
        Log.d(TAG, event + " activity=" + before + "->" + lifecycle.activity());
        if (before == lifecycle.activity() || !lifecycle.attached()) return;
        try {
            sendActivityState(lifecycle.activity());
        } catch (RemoteException | RuntimeException e) {
            fail("Lifecycle update", e);
        }
    }

    private void attachIfReady() {
        if (overlay == null || lifecycle.attached() || !lifecycle.started()) return;
        WindowManager.LayoutParams params = source.params();
        if (params == null) {
            report("Waiting for the launcher window.");
            return;
        }
        callback = new SessionCallback(this, serviceUid, ++generation);
        lifecycle.attach();
        exchangeWindow(params, false);
    }

    /** Re-test without unbinding or replacing an already working callback. */
    boolean retryAttachment() {
        if (overlay == null) return false;
        if (lifecycle.ready()) {
            report("Existing overlay is ready (status " + lifecycle.status() + ").");
            return true;
        }
        if (!lifecycle.attached()) {
            attachIfReady();
            return true;
        }
        WindowManager.LayoutParams params = source.params();
        if (params != null && lifecycle.started()) exchangeWindow(params, true);
        return true;
    }

    private void exchangeWindow(WindowManager.LayoutParams params, boolean retry) {
        try {
            Log.d(TAG, (retry ? "refresh" : "attach") + " generation=" + generation
                    + " API=" + apiVersion);
            if (apiVersion >= 3) {
                Bundle config = new Bundle();
                config.putParcelable("layout_params", params);
                config.putParcelable("configuration",
                        new Configuration(source.configuration()));
                config.putInt("client_options", CLIENT_FEED);
                overlay.windowAttached2(config, callback);
            } else {
                overlay.windowAttached(params, callback, CLIENT_FEED);
            }
            sendActivityState(lifecycle.activity());
            report((retry ? "Window attachment refreshed" : "Window attachment sent")
                    + " (API " + apiVersion + "); waiting for Google callback.");
            armReadyTimeout();
        } catch (RemoteException | RuntimeException e) {
            fail("Window attachment", e);
        }
    }

    private void sendActivityState(int state) throws RemoteException {
        Log.d(TAG, "send activity state=" + state + " generation=" + generation);
        if (apiVersion >= 4) overlay.setActivityState(state);
        else if ((state & OverlayLifecycle.RESUMED) != 0) overlay.onResume();
        else overlay.onPause();
    }

    private void acceptStatus(SessionCallback from, int status) {
        if (callback != from || !lifecycle.attached()) {
            Log.d(TAG, "Ignoring stale status callback generation=" + from.generation);
            return;
        }
        if (!OverlayProtocol.isAvailable(status)) {
            finishScroll(false);
            if (callback != from || !lifecycle.attached()) return;
        }
        lifecycle.status(status);
        if (lifecycle.ready()) clearReadyTimeout();
        else if (readyTimeout == null) armReadyTimeout();
        report("Overlay callback status: " + status
                + (lifecycle.ready() ? " (ready)" : " (not ready)"));
    }

    private void acceptScroll(SessionCallback from, float progress) {
        if (callback != from || !lifecycle.attached()) return;
        // Log endpoints only, not every animation frame.
        if (progress <= 0f || progress >= 1f) Log.d(TAG, "scroll endpoint=" + progress);
        gesture.progress(progress);
        if (progress > 0f) clearScrollTimeout();
        listener.onScroll(progress);
    }

    // The authenticated launcher owns the touch stream. Google owns the
    // native overlay animation; send only a bounded fraction of window width.
    void startScroll() {
        if (scrolling || !lifecycle.ready() || lifecycle.activity() != 3) return;
        try {
            cancelScrollWatch();
            gesture.start();
            overlay.startScroll();
            scrolling = true;
            Log.d(TAG, "startScroll generation=" + generation);
        } catch (RemoteException | RuntimeException e) {
            fail("Start Discover scroll", e);
        }
    }

    void updateScroll(float progress) {
        if (!scrolling || !lifecycle.ready() || !Float.isFinite(progress)) return;
        try {
            overlay.onScroll(Math.max(0f, Math.min(1f, progress)));
        } catch (RemoteException | RuntimeException e) {
            fail("Update Discover scroll", e);
        }
    }

    void finishScroll(boolean open) {
        if (!scrolling) return;
        scrolling = false;
        try {
            // End the native interaction before requesting its final position.
            overlay.endScroll();
            if (open) overlay.openOverlay(ANIMATE);
            else overlay.closeOverlay(ANIMATE);
            Log.d(TAG, "endScroll open=" + open + " generation=" + generation);
            if (gesture.commit(open)) armScrollTimeout();
            else clearScrollTimeout();
        } catch (RemoteException | RuntimeException e) {
            fail("Finish Discover scroll", e);
        }
    }

    void open() {
        if (!lifecycle.ready()) return;
        if (scrolling) { finishScroll(true); return; }
        try {
            cancelScrollWatch();
            gesture.start();
            Log.d(TAG, "openOverlay generation=" + generation);
            overlay.openOverlay(ANIMATE);
            if (gesture.commit(true)) armScrollTimeout();
            report("Open Discover requested; waiting for overlay scroll callback.");
        } catch (RemoteException | RuntimeException e) {
            fail("Open Discover", e);
        }
    }

    void close() {
        cancelScrollWatch();
        if (!lifecycle.attached()) return;
        if (scrolling) { finishScroll(false); return; }
        try {
            Log.d(TAG, "closeOverlay generation=" + generation);
            overlay.closeOverlay(ANIMATE);
            report("Close Discover requested; keeping attachment.");
        } catch (RemoteException | RuntimeException e) {
            fail("Close Discover", e);
        }
    }

    /** Explicit teardown or real launcher window destruction. */
    void disconnect(boolean changingConfigurations) {
        detach(changingConfigurations);
        overlay = null;
        report("No attached overlay.");
    }

    /** A dead or replaced service cannot be told to detach; invalidate locally. */
    void connectionLost() {
        invalidateAttachment();
        overlay = null;
        report("No attached overlay.");
    }

    private void detach(boolean changingConfigurations) {
        // Best effort on teardown; never recursively fail/disconnect.
        if (scrolling && overlay != null) {
            scrolling = false;
            try { overlay.endScroll(); overlay.closeOverlay(ANIMATE); }
            catch (RemoteException | RuntimeException e) { Log.w(TAG, "Scroll teardown failed", e); }
        }
        boolean wasAttached = lifecycle.attached();
        // Retire the callback before sending anything; a stale queued callback
        // cannot re-enable the buttons after a detach.
        invalidateAttachment();
        if (wasAttached && overlay != null) {
            try {
                if (lifecycle.activity() != 0) sendActivityState(0);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "Unable to mark window inactive", e);
            }
            try {
                Log.d(TAG, "windowDetached generation=" + generation
                        + " configuration=" + changingConfigurations);
                overlay.windowDetached(changingConfigurations);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "Window detach failed", e);
            }
        }
        report("No attached overlay.");
    }

    private void invalidateAttachment() {
        clearReadyTimeout();
        cancelScrollWatch();
        scrolling = false;
        lifecycle.detach();
        if (callback != null) callback.owner.clear();
        callback = null;
        listener.onScroll(0);
    }

    private void fail(String operation, Exception error) {
        Log.w(TAG, operation + " failed", error);
        disconnect(false);
        report(operation + " failed: " + error.getClass().getSimpleName()
                + ". Scheduling recovery if foreground.");
        listener.onUnresponsive(operation + " failed");
    }

    private void armReadyTimeout() {
        clearReadyTimeout();
        if (!lifecycle.waiting()) return;
        final SessionCallback expected = callback;
        readyTimeout = () -> {
            readyTimeout = null;
            if (callback == expected && lifecycle.waiting()) {
                report("No ready callback after 15 seconds in foreground.");
                listener.onUnresponsive("Readiness timeout");
            }
        };
        main.postDelayed(readyTimeout, READY_TIMEOUT_MS);
    }

    private void armScrollTimeout() {
        clearScrollTimeout();
        final SessionCallback expected = callback;
        scrollTimeout = () -> {
            scrollTimeout = null;
            if (callback == expected && lifecycle.activity() == 3 && gesture.waiting()) {
                gesture.cancel();
                listener.onUnresponsive("Committed open received no positive scroll callback");
            }
        };
        main.postDelayed(scrollTimeout, SCROLL_TIMEOUT_MS);
    }

    private void clearScrollTimeout() {
        if (scrollTimeout != null) {
            main.removeCallbacks(scrollTimeout);
            scrollTimeout = null;
        }
    }

    private void cancelScrollWatch() {
        clearScrollTimeout();
        gesture.cancel();
    }

    private void clearReadyTimeout() {
        if (readyTimeout != null) {
            main.removeCallbacks(readyTimeout);
            readyTimeout = null;
        }
    }

    private void report(String message) {
        Log.d(TAG, message);
        listener.onOverlayState(message, lifecycle.ready(), lifecycle.attached());
    }

    /** A remote peer holding an old callback cannot retain a launcher window. */
    private static final class SessionCallback extends ILauncherOverlayCallback.Stub {
        final WeakReference<NativeOverlaySession> owner;
        final int expectedUid;
        final int generation;

        SessionCallback(NativeOverlaySession session, int uid, int generation) {
            owner = new WeakReference<>(session);
            expectedUid = uid;
            this.generation = generation;
        }

        @Override public void overlayStatusChanged(int status) {
            if (Binder.getCallingUid() != expectedUid) {
                Log.w(TAG, "Rejected status callback from unexpected UID");
                return;
            }
            NativeOverlaySession session = owner.get();
            if (session != null) session.main.post(() -> session.acceptStatus(this, status));
        }

        @Override public void overlayScrollChanged(float progress) {
            if (Binder.getCallingUid() != expectedUid || !Float.isFinite(progress)) return;
            NativeOverlaySession session = owner.get();
            if (session != null) session.main.post(() -> session.acceptScroll(this, progress));
        }
    }
}
