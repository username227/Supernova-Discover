// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import org.junit.Test;
import static org.junit.Assert.*;

public class OverlayRecoveryTest {
    @Test public void healthyStopAndResumeDoNotReconnect() {
        OverlayRecovery r = new OverlayRecovery();
        r.activity(1);
        r.activity(3);
        r.activity(1);
        r.activity(0);
        r.activity(1);
        r.activity(3);
        assertFalse(r.needed());
        assertEquals(-1L, r.nextDelay());
    }

    @Test public void failureWaitsUntilResumedAndNeverRetriesWhileHidden() {
        OverlayRecovery r = new OverlayRecovery();
        r.activity(1);
        r.failed();
        assertEquals(-1L, r.nextDelay());
        r.activity(3);
        assertEquals(250L, r.nextDelay());
        r.activity(1);
        assertFalse(r.consumeAttempt());
        r.activity(0);
        assertFalse(r.consumeAttempt());
        r.activity(3);
        assertEquals(250L, r.nextDelay());
        assertTrue(r.consumeAttempt());
        assertFalse(r.needed());
    }

    @Test public void backoffIsBoundedAndResetsAfterNewForegroundVisit() {
        OverlayRecovery r = new OverlayRecovery();
        r.activity(3);
        for (long delay : new long[]{250, 1000, 3000, 10000, 30000}) {
            r.failed();
            assertEquals(delay, r.nextDelay());
            assertTrue(r.consumeAttempt());
        }
        r.failed();
        assertEquals(-1L, r.nextDelay());
        assertFalse(r.consumeAttempt());
        r.activity(1);
        r.activity(3);
        assertEquals(-1L, r.nextDelay());
        r.activity(0);
        r.activity(3);
        assertEquals(250L, r.nextDelay());
    }

    @Test public void successfulScrollRestoresRetryBudgetAndDetachResetsState() {
        OverlayRecovery r = new OverlayRecovery();
        r.activity(3);
        r.failed();
        assertTrue(r.consumeAttempt());
        r.healthyScroll();
        r.failed();
        assertEquals(250L, r.nextDelay());
        r.reset();
        assertFalse(r.needed());
        assertFalse(r.foreground());
        assertFalse(r.consumeAttempt());
    }

    @Test public void missingPositiveScrollAfterCommittedOpenIsSuspicious() {
        OverlayRecovery.Gesture g = new OverlayRecovery.Gesture();
        g.start();
        g.progress(0f);
        assertTrue(g.commit(true));
        assertTrue(g.waiting());
        g.progress(0.3f);
        assertFalse(g.waiting());
    }

    @Test public void successfulOrCancelledGestureDoesNotTriggerRecovery() {
        OverlayRecovery.Gesture g = new OverlayRecovery.Gesture();
        g.start();
        g.progress(0.2f);
        assertFalse(g.commit(true));
        g.start();
        assertFalse(g.commit(false));
        g.start();
        assertTrue(g.commit(true));
        g.cancel();
        assertFalse(g.waiting());
    }
}
