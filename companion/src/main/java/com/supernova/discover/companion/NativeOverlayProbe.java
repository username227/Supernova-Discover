// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import android.os.RemoteException;
import android.util.Log;

/**
 * Native overlay eligibility probe. All state belongs to the main thread.
 * No root command, network operation, touch capture or raw Binder forwarding.
 */
final class NativeOverlayProbe {
    private static final String TAG = "DiscoverProbe";
    private static final String GOOGLE = "com.google.android.googlequicksearchbox";
    private static final String ACTION = "com.android.launcher3.WINDOW_OVERLAY";
    private static final String DESCRIPTOR =
            "com.google.android.libraries.launcherclient.ILauncherOverlay";
    private static final long TIMEOUT_MS = 15_000;

    interface Listener {
        void onStatus(int status, String message);
        // Only an in-process listener receives this. The exported probe API never
        // receives a Google Binder or a window token.
        default void onConnected(IBinder binder, int apiVersion, int serviceUid) {}
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private ServiceConnection connection;
    private ServiceConnection priorityConnection;
    private Intent boundIntent;
    private Runnable timeout;
    private Listener listener;

    NativeOverlayProbe(Context context) {
        this.context = context.getApplicationContext();
    }

    boolean isBound() { return connection != null; }

    void start(Listener listener) { start(listener, false); }

    void start(Listener listener, boolean keepAlive) {
        requireMain();
        stop();
        this.listener = listener;
        int flags = context.getApplicationInfo().flags;
        if (!ProbeStatus.isSystemApplication(flags)) {
            report(ProbeStatus.NOT_SYSTEM_APP,
                    "Not installed as a system app. This probe intentionally requires system status.");
            return;
        }

        // Use the companion's actual identity and the native overlay protocol.
        Uri uri = new Uri.Builder()
                .scheme("app")
                .encodedAuthority(context.getPackageName() + ":" + Process.myUid())
                .appendQueryParameter("v", "7")
                .appendQueryParameter("cv", "9")
                .build();
        Intent intent = new Intent(ACTION).setPackage(GOOGLE).setData(uri);

        final int apiVersion;
        final int serviceUid;
        try {
            ResolveInfo resolved = context.getPackageManager().resolveService(
                    intent, PackageManager.GET_META_DATA);
            if (resolved == null || resolved.serviceInfo == null
                    || !GOOGLE.equals(resolved.serviceInfo.packageName)) {
                report(ProbeStatus.SERVICE_UNAVAILABLE, "Google overlay service unavailable.");
                return;
            }
            intent.setComponent(new ComponentName(GOOGLE, resolved.serviceInfo.name));
            apiVersion = resolved.serviceInfo.metaData == null ? 1
                    : resolved.serviceInfo.metaData.getInt("service.api.version", 1);
            serviceUid = resolved.serviceInfo.applicationInfo.uid;
        } catch (RuntimeException e) {
            report(ProbeStatus.ERROR, "Service lookup failed: " + e.getClass().getSimpleName());
            return;
        }

        report(ProbeStatus.CONNECTING, "Connecting to the native Google overlay...");
        ServiceConnection pending = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                if (connection != this) return;
                clearTimeout();
                try {
                    if (GOOGLE.equals(name.getPackageName())
                            && DESCRIPTOR.equals(binder.getInterfaceDescriptor())) {
                        report(ProbeStatus.ACCEPTED,
                                "Google returned the expected native overlay Binder (API "
                                        + apiVersion + ").");
                        if (connection == this && NativeOverlayProbe.this.listener != null) {
                            NativeOverlayProbe.this.listener.onConnected(binder, apiVersion, serviceUid);
                        }
                    } else {
                        finish(ProbeStatus.WRONG_INTERFACE, "Unexpected overlay interface.");
                    }
                } catch (RemoteException | RuntimeException e) {
                    finish(ProbeStatus.ERROR, "Binder inspection failed: " + e.getClass().getSimpleName());
                }
            }

            @Override public void onNullBinding(ComponentName name) {
                if (connection == this) {
                    finish(ProbeStatus.REJECTED, "Google returned a null Binder (connection rejected).");
                }
            }

            @Override public void onBindingDied(ComponentName name) {
                if (connection == this) {
                    finish(ProbeStatus.DISCONNECTED, "Google binding died.");
                }
            }

            @Override public void onServiceDisconnected(ComponentName name) {
                if (connection == this) {
                    if (keepAlive) {
                        report(ProbeStatus.CONNECTING, "Google disconnected; waiting for Android to reconnect.");
                        clearTimeout();
                        timeout = () -> {
                            if (connection == this) finish(ProbeStatus.TIMEOUT, "Google reconnection timed out.");
                        };
                        main.postDelayed(timeout, TIMEOUT_MS);
                    } else {
                        finish(ProbeStatus.DISCONNECTED, "Google disconnected.");
                    }
                }
            }
        };
        connection = pending;
        boundIntent = intent;
        try {
            if (!context.bindService(intent, pending, Context.BIND_AUTO_CREATE
                    | (keepAlive ? Context.BIND_WAIVE_PRIORITY : 0))) {
                connection = null;
                boundIntent = null;
                try { context.unbindService(pending); } catch (IllegalArgumentException ignored) {}
                report(ProbeStatus.SERVICE_UNAVAILABLE, "Android refused to bind to the overlay service.");
                return;
            }
        } catch (RuntimeException e) {
            connection = null;
            boundIntent = null;
            report(ProbeStatus.ERROR, "Binding failed: " + e.getClass().getSimpleName());
            return;
        }
        timeout = () -> {
            if (connection == pending) {
                finish(ProbeStatus.TIMEOUT, "Timed out waiting for Google to return a Binder.");
            }
        };
        main.postDelayed(timeout, TIMEOUT_MS);
    }

    /** Optional foreground priority binding; only the primary delivers a Binder. */
    void setForegroundPriority(boolean foreground) {
        requireMain();
        if (!foreground) {
            releasePriority();
            return;
        }
        if (connection == null || boundIntent == null || priorityConnection != null) return;
        ServiceConnection candidate = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {}
            @Override public void onServiceDisconnected(ComponentName name) {}
            @Override public void onBindingDied(ComponentName name) {
                if (priorityConnection == this) releasePriority();
            }
            @Override public void onNullBinding(ComponentName name) {
                if (priorityConnection == this) releasePriority();
            }
        };
        priorityConnection = candidate;
        try {
            if (!context.bindService(boundIntent, candidate,
                    Context.BIND_AUTO_CREATE | Context.BIND_IMPORTANT)) {
                releasePriority();
                Log.w(TAG, "Foreground priority bind refused; retaining primary");
            } else Log.d(TAG, "Foreground priority binding acquired");
        } catch (RuntimeException e) {
            releasePriority();
            Log.w(TAG, "Foreground priority bind failed; retaining primary", e);
        }
    }

    private void releasePriority() {
        ServiceConnection old = priorityConnection;
        priorityConnection = null;
        if (old != null) {
            try { context.unbindService(old); } catch (IllegalArgumentException ignored) {}
            Log.d(TAG, "Foreground priority binding released");
        }
    }

    void stop() {
        requireMain();
        clearTimeout();
        releasePriority();
        boundIntent = null;
        ServiceConnection old = connection;
        connection = null;
        listener = null;
        if (old != null) {
            Log.d(TAG, "unbindService");
            try {
                context.unbindService(old);
            } catch (IllegalArgumentException ignored) {
                // Android may already have removed the binding.
            }
        }
    }

    private void finish(int code, String message) {
        report(code, message);
        stop();
    }

    private void clearTimeout() {
        if (timeout != null) {
            main.removeCallbacks(timeout);
            timeout = null;
        }
    }

    private void report(int code, String message) {
        Log.d(TAG, "connection status=" + code + " " + message);
        if (listener != null) listener.onStatus(code, message);
    }

    private static void requireMain() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            throw new IllegalStateException("Overlay probe must run on the main thread");
        }
    }
}
