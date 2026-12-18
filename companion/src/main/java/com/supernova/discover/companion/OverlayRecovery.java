// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

/** Main-thread recovery policy; no timers or Android dependencies. */
final class OverlayRecovery {
    private static final long[] DELAYS_MS = {250, 1000, 3000, 10000, 30000};
    private int state;
    private int attempts;
    private boolean unhealthy;

    void activity(int next) {
        if (state == 0 && next != 0) attempts = 0;
        state = next;
    }

    boolean foreground() { return state == 3; }
    boolean needed() { return unhealthy; }
    void failed() { unhealthy = true; }
    void beginAttempt() { unhealthy = false; }
    void healthyScroll() { unhealthy = false; attempts = 0; }

    long nextDelay() {
        return foreground() && unhealthy && attempts < DELAYS_MS.length
                ? DELAYS_MS[attempts] : -1;
    }

    boolean consumeAttempt() {
        if (nextDelay() < 0) return false;
        attempts++;
        beginAttempt();
        return true;
    }

    void reset() {
        state = 0;
        attempts = 0;
        unhealthy = false;
    }

    /** A cancelled gesture is not evidence of a broken overlay. */
    static final class Gesture {
        private boolean positive;
        private boolean expecting;
        void start() { positive = false; expecting = false; }
        void progress(float value) {
            if (value > 0f) { positive = true; expecting = false; }
        }
        boolean commit(boolean open) {
            expecting = open && !positive;
            return expecting;
        }
        boolean waiting() { return expecting; }
        void cancel() { expecting = false; positive = false; }
    }
}
