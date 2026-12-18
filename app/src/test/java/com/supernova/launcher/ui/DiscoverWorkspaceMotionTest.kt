package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoverWorkspaceMotionTest {
    @Test fun pageTranslationMatchesNativeProgress() {
        assertEquals(0f, DiscoverWorkspaceMotion.workspaceOffset(0f, 1080), 0f)
        assertEquals(540f, DiscoverWorkspaceMotion.workspaceOffset(0.5f, 1080), 0f)
        assertEquals(1080f, DiscoverWorkspaceMotion.workspaceOffset(1f, 1080), 0f)
        assertEquals(360f, DiscoverWorkspaceMotion.workspaceOffset(0.5f, 720), 0f)
    }

    @Test fun clampsAndRejectsInvalidValues() {
        assertEquals(0f, DiscoverWorkspaceMotion.workspaceOffset(-0.1f, 1080), 0f)
        assertEquals(1080f, DiscoverWorkspaceMotion.workspaceOffset(1.1f, 1080), 0f)
        assertEquals(0f, DiscoverWorkspaceMotion.workspaceOffset(Float.NaN, 1080), 0f)
        assertEquals(0f, DiscoverWorkspaceMotion.workspaceOffset(1f, 0), 0f)
    }
}
