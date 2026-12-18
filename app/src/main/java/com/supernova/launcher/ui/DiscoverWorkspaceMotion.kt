// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.launcher.ui

import android.view.View

/**
 * Move only the home chrome, not the root window, pager's internal pages,
 * wallpaper, drawer or feed. The native Discover window stays independent.
 */
internal class DiscoverWorkspaceMotion(
    private val root: View,
    private val homeViews: List<View>
) {
    private var progress = 0f
    private var baselines: FloatArray? = null

    // A resized window (e.g. multi-window) must use its new width even if the
    // overlay is already fully open and sends no further scroll callback.
    private val layoutListener = View.OnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
        if (right - left != oldRight - oldLeft && progress > 0f) applyProgress(progress)
    }

    init {
        root.addOnLayoutChangeListener(layoutListener)
    }

    fun applyProgress(value: Float) {
        progress = if (value.isFinite()) value.coerceIn(0f, 1f) else 0f
        if (progress == 0f) {
            baselines?.let { original ->
                homeViews.forEachIndexed { index, view -> view.translationX = original[index] }
            }
            baselines = null
            return
        }
        val original = baselines ?: FloatArray(homeViews.size) { homeViews[it].translationX }.also {
            baselines = it
        }
        val offset = workspaceOffset(progress, root.width)
        homeViews.forEachIndexed { index, view -> view.translationX = original[index] + offset }
    }

    fun release() {
        root.removeOnLayoutChangeListener(layoutListener)
        applyProgress(0f)
    }

    companion object {
        internal fun workspaceOffset(progress: Float, width: Int): Float =
            if (progress.isFinite() && width > 0) progress.coerceIn(0f, 1f) * width else 0f
    }
}
