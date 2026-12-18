// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import android.os.RemoteException;
import android.view.WindowManager;

/** Narrow, authenticated launcher window API. Never exports the Google Binder. */
public final class LauncherOverlayService extends Service {
    private final Handler main = new Handler(Looper.getMainLooper());
    private NativeOverlayProbe probe;
    private NativeOverlaySession session;
    private WindowManager.LayoutParams params;
    private Configuration configuration;
    private IDiscoverOverlayCallback owner;
    private IBinder.DeathRecipient death;
    private int activityState;

    private final IDiscoverOverlay.Stub binder = new IDiscoverOverlay.Stub() {
        @Override public int getProtocolVersion() {
            enforceLauncher();
            return 2;
        }

        @Override public void attach(WindowManager.LayoutParams window, Configuration config,
                                     IDiscoverOverlayCallback client) {
            String pkg = enforceLauncher();
            if (window == null || window.token == null || config == null || client == null
                    || !pkg.equals(window.packageName)
                    || (window.type != WindowManager.LayoutParams.TYPE_BASE_APPLICATION
                        && window.type != WindowManager.LayoutParams.TYPE_APPLICATION)) {
                throw new IllegalArgumentException("Launcher application window required");
            }
            main.post(() -> begin(window, config, client));
        }

        @Override public void setActivityState(IDiscoverOverlayCallback client, int state) {
            enforceLauncher();
            if (state != 0 && state != 1 && state != 3) throw new IllegalArgumentException("Invalid state");
            main.post(() -> { if (owns(client)) updateState(state); });
        }

        @Override public void open(IDiscoverOverlayCallback client) {
            enforceLauncher();
            main.post(() -> { if (owns(client)) session.open(); });
        }

        @Override public void close(IDiscoverOverlayCallback client) {
            enforceLauncher();
            main.post(() -> { if (owns(client)) session.close(); });
        }

        @Override public void startScroll(IDiscoverOverlayCallback client) {
            enforceLauncher();
            main.post(() -> { if (owns(client) && activityState == 3) session.startScroll(); });
        }

        @Override public void updateScroll(IDiscoverOverlayCallback client, float progress) {
            enforceLauncher();
            if (!Float.isFinite(progress) || progress < 0f || progress > 1f)
                throw new IllegalArgumentException("Invalid scroll progress");
            main.post(() -> { if (owns(client)) session.updateScroll(progress); });
        }

        @Override public void finishScroll(IDiscoverOverlayCallback client, boolean open) {
            enforceLauncher();
            main.post(() -> { if (owns(client)) session.finishScroll(open); });
        }

        @Override public void detach(IDiscoverOverlayCallback client, boolean changing) {
            enforceLauncher();
            main.post(() -> { if (owns(client)) clear(changing); });
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        probe = new NativeOverlayProbe(this);
    }

    @Override public IBinder onBind(Intent intent) { return binder; }

    @Override public boolean onUnbind(Intent intent) {
        clear(false);
        return false;
    }

    @Override public void onDestroy() {
        clear(false);
        super.onDestroy();
    }

    private String enforceLauncher() {
        int uid = Binder.getCallingUid();
        enforceCallingPermission("com.supernova.discover.companion.permission.CONNECT", "Signature permission required");
        PackageManager pm = getPackageManager();
        String[] packages = pm.getPackagesForUid(uid);
        if (pm.checkSignatures(uid, Process.myUid()) != PackageManager.SIGNATURE_MATCH
                || packages == null || packages.length != 1
                || !DiscoverCompanionService.isLauncherPackage(packages[0])) {
            throw new SecurityException("Untrusted launcher");
        }
        return packages[0];
    }

    private boolean owns(IDiscoverOverlayCallback client) {
        return client != null && owner != null && owner.asBinder().equals(client.asBinder());
    }

    private void begin(WindowManager.LayoutParams window, Configuration config, IDiscoverOverlayCallback client) {
        // A different window must retire the old callback and attachment.
        if (owns(client) && params != null && params.token.equals(window.token)) {
            params = window;
            configuration = config;
            if (probe.isBound()) {
                session.retryAttachment();
                return;
            }
            clear(false);
        } else clear(false);
        params = window;
        configuration = config;
        owner = client;
        death = () -> main.post(() -> { if (owns(client)) clear(false); });
        try { client.asBinder().linkToDeath(death, 0); }
        catch (RemoteException e) { clear(false); return; }

        session = new NativeOverlaySession(new NativeOverlaySession.WindowSource() {
            @Override public WindowManager.LayoutParams params() { return LauncherOverlayService.this.params; }
            @Override public Configuration configuration() { return LauncherOverlayService.this.configuration; }
        }, new NativeOverlaySession.Listener() {
            @Override public void onOverlayState(String message, boolean ready, boolean attached) {
                if (owns(client)) notifyState(ready, message);
            }
            @Override public void onScroll(float progress) {
                if (owns(client)) try { client.onScroll(progress); } catch (RemoteException ignored) {}
            }
        });
        probe.start(new NativeOverlayProbe.Listener() {
            @Override public void onStatus(int status, String message) {
                if (!owns(client)) return;
                if (status != ProbeStatus.ACCEPTED) session.connectionLost();
                notifyState(false, "Status " + status + ": " + message);
            }
            @Override public void onConnected(IBinder remote, int version, int uid) {
                if (owns(client)) session.connect(remote, version, uid);
            }
        }, true);
    }

    private void updateState(int state) {
        if (state == activityState) return;
        if ((state & 1) != 0 && (activityState & 1) == 0) session.onStart();
        if ((state & 2) != 0 && (activityState & 2) == 0) session.onResume();
        if ((state & 2) == 0 && (activityState & 2) != 0) session.onPause();
        if ((state & 1) == 0 && (activityState & 1) != 0) session.onStop();
        activityState = state;
    }

    private void notifyState(boolean ready, String message) {
        if (owner != null) try { owner.onState(ready, message); } catch (RemoteException ignored) {}
    }

    private void clear(boolean changing) {
        IDiscoverOverlayCallback previous = owner;
        IBinder.DeathRecipient previousDeath = death;
        owner = null;
        death = null;
        if (session != null) session.disconnect(changing);
        session = null;
        if (probe != null) probe.stop();
        if (previous != null && previousDeath != null) {
            try { previous.asBinder().unlinkToDeath(previousDeath, 0); }
            catch (java.util.NoSuchElementException ignored) {}
        }
        params = null;
        configuration = null;
        activityState = 0;
    }
}
