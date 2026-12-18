// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import android.os.RemoteException;

/**
 * Initial versioned launcher-facing interface. Every Binder call is checked
 * independently, even after a client obtains a reference to this Binder.
 */
public final class DiscoverCompanionService extends Service {
    private final Handler main = new Handler(Looper.getMainLooper());
    private NativeOverlayProbe probe;
    private IProbeCallback activeCallback;
    private IBinder.DeathRecipient activeDeath;

    private final IDiscoverCompanion.Stub binder = new IDiscoverCompanion.Stub() {
        @Override public int getProtocolVersion() {
            enforceCaller();
            return 1;
        }

        @Override public void probe(IProbeCallback callback) {
            enforceCaller();
            if (callback == null) throw new IllegalArgumentException("Callback required");
            main.post(() -> beginProbe(callback));
        }

        @Override public void disconnect() {
            enforceCaller();
            main.post(DiscoverCompanionService.this::stopProbe);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        probe = new NativeOverlayProbe(this);
    }

    @Override public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override public boolean onUnbind(Intent intent) {
        stopProbe();
        return false;
    }

    @Override public void onDestroy() {
        stopProbe();
        probe = null;
        super.onDestroy();
    }

    private void enforceCaller() {
        int uid = Binder.getCallingUid();
        if (uid == Process.myUid()) return;
        enforceCallingPermission(
                "com.supernova.discover.companion.permission.CONNECT",
                "Signature permission required");
        PackageManager pm = getPackageManager();
        if (pm.checkSignatures(uid, Process.myUid()) != PackageManager.SIGNATURE_MATCH) {
            throw new SecurityException("Untrusted signing certificate");
        }
        String[] packages = pm.getPackagesForUid(uid);
        // Do not allow other applications sharing a caller's UID.
        if (packages == null || packages.length != 1
                || !isLauncherPackage(packages[0])) {
            throw new SecurityException("Untrusted launcher");
        }
    }

    static boolean isLauncherPackage(String name) {
        return "com.supernova.launcher".equals(name)
                || "com.supernova.launcher.debug".equals(name);
    }

    private void beginProbe(IProbeCallback callback) {
        stopProbe();
        if (probe == null) return;
        activeCallback = callback;
        activeDeath = () -> main.post(() -> {
            if (activeCallback == callback) stopProbe();
        });
        try {
            callback.asBinder().linkToDeath(activeDeath, 0);
        } catch (RemoteException e) {
            activeCallback = null;
            activeDeath = null;
            return;
        }
        probe.start((status, message) -> {
            if (activeCallback != callback) return;
            try {
                callback.onStatus(status, message);
            } catch (RemoteException e) {
                main.post(() -> {
                    if (activeCallback == callback) stopProbe();
                });
            }
        });
    }

    private void stopProbe() {
        if (probe != null) probe.stop();
        if (activeCallback != null && activeDeath != null) {
            try {
                activeCallback.asBinder().unlinkToDeath(activeDeath, 0);
            } catch (java.util.NoSuchElementException ignored) {
                // The caller is already gone.
            }
        }
        activeCallback = null;
        activeDeath = null;
    }
}
