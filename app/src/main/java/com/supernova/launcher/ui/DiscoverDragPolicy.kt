// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.launcher.ui

/** Physical rightward travel, matching the existing feed's direction and settle policy. */
internal object DiscoverDragPolicy {
    fun progress(distance: Float, width: Int): Float =
        if (distance.isFinite() && width > 0) (distance / width).coerceIn(0f, 1f) else 0f

    fun shouldOpen(distance: Float, width: Int, velocity: Float, minVelocity: Float, cancelled: Boolean): Boolean =
        !cancelled && distance.isFinite() && velocity.isFinite() && width > 0 &&
            (velocity > minVelocity || (velocity >= -minVelocity && progress(distance, width) > 0.5f))
}
