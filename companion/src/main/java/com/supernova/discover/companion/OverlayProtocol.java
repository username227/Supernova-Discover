// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

final class OverlayProtocol {
    private OverlayProtocol() {}

    static boolean isAvailable(int status) {
        return (status & 1) != 0;
    }
}
