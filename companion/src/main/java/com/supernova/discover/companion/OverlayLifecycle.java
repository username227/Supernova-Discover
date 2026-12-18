// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

/** Main-thread lifecycle policy, independent of Android Binder and views. */
final class OverlayLifecycle {
    static final int STARTED = 1;
    static final int RESUMED = 2;
    private int activity;
    private int status;
    private boolean attached;

    int activity() { return activity; }
    int status() { return status; }
    boolean attached() { return attached; }
    boolean started() { return (activity & STARTED) != 0; }
    void start() { activity |= STARTED; }
    void resume() { activity |= STARTED | RESUMED; }
    void pause() { activity &= ~RESUMED; }
    /** End visibility; tell the session whether it must release the native window.
     * The caller still sends activity state 0 before detaching. */
    boolean stop() {
        activity = 0;
        return attached;
    }

    void attach() { attached = true; status = 0; }
    void detach() { attached = false; status = 0; }
    void status(int value) { if (attached) status = value; }

    boolean ready() { return attached && OverlayProtocol.isAvailable(status); }
    boolean waiting() { return attached && (activity & RESUMED) != 0 && !ready(); }
}
