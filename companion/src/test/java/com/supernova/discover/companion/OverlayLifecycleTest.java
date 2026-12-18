// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.discover.companion;

import org.junit.Test;
import static org.junit.Assert.*;

public class OverlayLifecycleTest {
    @Test public void pauseAlonePreservesAttachmentAndReadiness() {
        OverlayLifecycle s = new OverlayLifecycle();
        s.start();
        assertEquals(1, s.activity());
        s.resume();
        assertEquals(3, s.activity());
        s.attach();
        s.status(3);
        s.pause();
        assertEquals(1, s.activity());
        assertTrue(s.attached());
        assertTrue(s.ready());
        s.resume();
        assertTrue(s.ready());
        assertFalse(s.waiting());
    }

    @Test public void fullStopRequestsFreshWindowOnNextStart() {
        OverlayLifecycle s = new OverlayLifecycle();
        s.resume();
        s.attach();
        s.status(3);
        for (int i = 0; i < 3; i++) {
            s.pause();
            assertTrue(s.stop());
            assertEquals(0, s.activity());
            // The session sends stopped state then releases the native window.
            s.detach();
            assertFalse(s.attached());
            assertFalse(s.ready());
            assertFalse(s.stop());
            s.status(3);
            assertFalse(s.ready());
            s.start();
            assertTrue(s.started());
            s.attach();
            assertFalse(s.ready());
            s.resume();
            assertTrue(s.waiting());
            s.status(3);
            assertTrue(s.ready());
        }
    }

    @Test public void waitOnlyForForegroundAttachedUnreadyWindow() {
        OverlayLifecycle s = new OverlayLifecycle();
        s.resume();
        assertFalse(s.waiting());
        s.attach();
        assertTrue(s.waiting());
        s.pause();
        assertFalse(s.waiting());
        assertTrue(s.stop());
        s.detach();
        s.resume();
        assertFalse(s.waiting());
        s.attach();
        assertTrue(s.waiting());
        s.status(1);
        assertFalse(s.waiting());
        s.status(0);
        assertTrue(s.waiting());
    }

    @Test public void detachAndReconnectDoNotCarryOldReadiness() {
        OverlayLifecycle s = new OverlayLifecycle();
        s.resume();
        for (int i = 0; i < 3; i++) {
            s.attach();
            assertFalse(s.ready());
            s.status(1);
            assertTrue(s.ready());
            s.detach();
            s.status(1);
            assertFalse(s.ready());
            assertFalse(s.waiting());
            assertEquals(0, s.status());
            assertEquals(3, s.activity());
        }
    }
}
