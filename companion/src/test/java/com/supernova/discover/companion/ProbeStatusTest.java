// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProbeStatusTest {
    @Test public void ordinaryAndDebugAppsAreNotEligible() {
        assertFalse(ProbeStatus.isSystemApplication(0));
        assertFalse(ProbeStatus.isSystemApplication(2));
    }

    @Test public void bothSystemFlagsAreEligible() {
        assertTrue(ProbeStatus.isSystemApplication(1));
        assertTrue(ProbeStatus.isSystemApplication(128));
        assertTrue(ProbeStatus.isSystemApplication(129 | 2));
    }
}
