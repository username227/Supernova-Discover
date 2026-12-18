// SPDX-License-Identifier: AGPL-3.0-only
package com.supernova.launcher.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Binder
import android.os.IBinder
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import com.supernova.discover.companion.IDiscoverOverlay
import com.supernova.discover.companion.IDiscoverOverlayCallback
import com.supernova.launcher.R

/** Owns only the launcher side of the authenticated, typed companion connection. */
class DiscoverClient(
    private val activity: Activity,
    private val onWorkspaceProgress: (Float) -> Unit = {}
) {
    private val decor = activity.window.decorView
    private var remote: IDiscoverOverlay? = null
    private var connection: ServiceConnection? = null
    private var callback: IDiscoverOverlayCallback? = null
    private var enabled = false
    private var activityState = 0
    private var ready = false
    private var protocolVersion = 0
    private var scrolling = false
    // Google's reported position is authoritative, including its settle animation.
    private var overlayProgress = 0f
    var isOpen = false
        private set

    private val windowListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) = attach()
        override fun onViewDetachedFromWindow(view: View) = detach()
    }

    init {
        decor.addOnAttachStateChangeListener(windowListener)
    }

    fun setEnabled(value: Boolean) {
        if (value == enabled) return
        enabled = value
        if (value) connect() else disconnect()
    }

    fun onStart() {
        activityState = activityState or 1
        if (enabled && connection == null) connect()
        sendState()
        renderWorkspaceProgress()
    }

    fun onResume() {
        activityState = activityState or 3
        if (enabled && connection == null) connect()
        sendState()
        renderWorkspaceProgress()
    }

    fun onPause() {
        finishScroll(false)
        activityState = activityState and 2.inv()
        sendState()
    }

    fun onStop() {
        activityState = 0
        sendState()
        renderWorkspaceProgress()
    }

    fun destroy() {
        enabled = false
        decor.removeOnAttachStateChangeListener(windowListener)
        disconnect()
    }

    fun open() {
        val client = callback
        val service = remote
        if (!ready || service == null || client == null) {
            if (enabled && connection == null) connect()
            Toast.makeText(activity, R.string.discover_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        if (call { service.open(client) }) isOpen = true
    }

    fun close() {
        if (scrolling) { finishScroll(false); return }
        val client = callback ?: return
        val service = remote ?: return
        call { service.close(client) }
        isOpen = false
    }

    /** False means the caller should retain the alpha4/5 release-to-open path. */
    fun startScroll(): Boolean {
        val client = callback ?: return false
        val service = remote ?: return false
        if (!enabled || !ready || protocolVersion < 2 || scrolling || isOpen || activityState != 3) return false
        scrolling = call { service.startScroll(client) }
        return scrolling
    }

    fun updateScroll(progress: Float) {
        if (!scrolling || !progress.isFinite()) return
        val client = callback ?: return
        val service = remote ?: return
        call { service.updateScroll(client, progress.coerceIn(0f, 1f)) }
    }

    fun finishScroll(open: Boolean) {
        if (!scrolling) return
        scrolling = false
        val client = callback ?: return
        val service = remote ?: return
        if (call { service.finishScroll(client, open) }) isOpen = open
    }

    private fun connect() {
        if (!enabled || connection != null) return
        val pm = activity.packageManager
        val pkg = COMPANION
        if (pm.checkSignatures(activity.packageName, pkg) != PackageManager.SIGNATURE_MATCH) {
            Log.w(TAG, "Companion missing or signed with a different certificate")
            return
        }
        val uid = runCatching { pm.getApplicationInfo(pkg, 0).uid }.getOrNull() ?: return
        val pending = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                if (connection !== this) return
                remote = IDiscoverOverlay.Stub.asInterface(binder)
                if (!call {
                    protocolVersion = remote?.protocolVersion ?: 0
                    check(protocolVersion in 1..2)
                }) return
                callback = object : IDiscoverOverlayCallback.Stub() {
                    override fun onState(value: Boolean, message: String) {
                        if (Binder.getCallingUid() != uid) return
                        activity.runOnUiThread {
                            if (callback === this) {
                                ready = value
                                if (!value) {
                                    isOpen = false
                                    scrolling = false
                                    resetWorkspaceProgress()
                                }
                                Log.d(TAG, message)
                            }
                        }
                    }
                    override fun onScroll(progress: Float) {
                        if (Binder.getCallingUid() != uid || !progress.isFinite()) return
                        activity.runOnUiThread {
                            if (callback === this && ready && enabled) {
                                overlayProgress = progress.coerceIn(0f, 1f)
                                // Do not let partial scroll callbacks steal the active touch stream.
                                if (!scrolling) isOpen = overlayProgress > 0f
                                renderWorkspaceProgress()
                            }
                        }
                    }
                }
                attach()
            }
            override fun onServiceDisconnected(name: ComponentName) {
                if (connection === this) clearRemote()
            }
            override fun onBindingDied(name: ComponentName) {
                if (connection === this) disconnect()
            }
            override fun onNullBinding(name: ComponentName) {
                if (connection === this) disconnect()
            }
        }
        connection = pending
        val intent = Intent().setComponent(ComponentName(pkg, "$pkg.LauncherOverlayService"))
        try {
            if (!activity.bindService(intent, pending, Context.BIND_AUTO_CREATE)) {
                disconnect()
            }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Unable to bind companion", e)
            disconnect()
        }
    }

    private fun attach() {
        val client = callback ?: return
        val service = remote ?: return
        if (!decor.isAttachedToWindow) return
        val params = WindowManager.LayoutParams().apply {
            copyFrom(activity.window.attributes)
            token = token ?: decor.applicationWindowToken
            packageName = activity.packageName
        }
        if (params.token == null) return
        if (call { service.attach(params, Configuration(activity.resources.configuration), client) }) sendState()
    }

    private fun sendState() {
        val client = callback ?: return
        val service = remote ?: return
        call { service.setActivityState(client, activityState) }
    }

    private fun renderWorkspaceProgress() {
        onWorkspaceProgress(if (enabled && ready && (activityState and 1) != 0) overlayProgress else 0f)
    }

    private fun resetWorkspaceProgress() {
        overlayProgress = 0f
        renderWorkspaceProgress()
    }

    private fun detach() {
        resetWorkspaceProgress()
        val client = callback ?: return
        val service = remote ?: return
        // Don't recurse through disconnect on a failed teardown.
        if (scrolling) runCatching { service.finishScroll(client, false) }
        scrolling = false
        runCatching { service.detach(client, activity.isChangingConfigurations) }
        ready = false
        isOpen = false
    }

    private fun clearRemote() {
        remote = null
        scrolling = false
        protocolVersion = 0
        callback = null
        ready = false
        isOpen = false
        resetWorkspaceProgress()
    }

    private fun disconnect() {
        detach()
        val previous = connection
        connection = null
        clearRemote()
        if (previous != null) runCatching { activity.unbindService(previous) }
    }

    private fun call(block: () -> Unit): Boolean = try {
        block()
        true
    } catch (e: Exception) {
        Log.w(TAG, "Companion transaction failed", e)
        disconnect()
        false
    }

    private companion object {
        const val TAG = "SupernovaDiscover"
        const val COMPANION = "com.supernova.discover.companion"
    }
}
