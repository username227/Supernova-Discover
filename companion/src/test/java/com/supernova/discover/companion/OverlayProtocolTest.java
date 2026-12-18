// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import org.junit.Test;
import static org.junit.Assert.*;

public class OverlayProtocolTest {
    @Test public void onlyAvailabilityBitMatters() {
        assertFalse(OverlayProtocol.isAvailable(0));
        assertFalse(OverlayProtocol.isAvailable(2));
        assertTrue(OverlayProtocol.isAvailable(1));
        assertTrue(OverlayProtocol.isAvailable(3));
        assertTrue(OverlayProtocol.isAvailable(9));
    }
}
