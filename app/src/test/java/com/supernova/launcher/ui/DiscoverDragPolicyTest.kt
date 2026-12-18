package com.supernova.launcher.ui

import org.junit.Assert.*
import org.junit.Test

class DiscoverDragPolicyTest {
    @Test fun normalizedProgressIsBounded() {
        assertEquals(0f, DiscoverDragPolicy.progress(-50f, 100), 0f)
        assertEquals(0.35f, DiscoverDragPolicy.progress(35f, 100), 0.001f)
        assertEquals(1f, DiscoverDragPolicy.progress(150f, 100), 0f)
        assertEquals(0f, DiscoverDragPolicy.progress(Float.NaN, 100), 0f)
        assertEquals(0f, DiscoverDragPolicy.progress(50f, 0), 0f)
    }

    private fun open(distance: Float, speed: Float = 0f, cancel: Boolean = false) =
        DiscoverDragPolicy.shouldOpen(distance, 100, speed, 40f, cancel)

    @Test fun releaseThresholdAndFling() {
        assertFalse(open(49f))
        assertFalse(open(50f))
        assertTrue(open(51f))
        assertTrue(open(10f, 41f))
        assertFalse(open(90f, -41f))
    }
    @Test fun cancellationAlwaysCloses() {
        assertFalse(open(90f, 100f, true))
        assertFalse(open(100f, cancel = true))
        assertFalse(open(Float.NaN, 100f))
    }
}
