// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

/** Stable status codes for companion protocol version 1. */
public final class ProbeStatus {
    public static final int IDLE = 0;
    public static final int CONNECTING = 1;
    public static final int ACCEPTED = 2;
    public static final int NOT_SYSTEM_APP = 3;
    public static final int SERVICE_UNAVAILABLE = 4;
    public static final int REJECTED = 5;
    public static final int WRONG_INTERFACE = 6;
    public static final int DISCONNECTED = 7;
    public static final int TIMEOUT = 8;
    public static final int ERROR = 9;

    private ProbeStatus() {}

    public static boolean isSystemApplication(int flags) {
        // ApplicationInfo.FLAG_SYSTEM | FLAG_UPDATED_SYSTEM_APP.
        return (flags & (1 | 128)) != 0;
    }
}
