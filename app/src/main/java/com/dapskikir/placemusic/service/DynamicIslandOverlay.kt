package com.dapskikir.placemusic.service

import android.annotation.SuppressLint
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dapskikir.placemusic.data.player.IslandState
import com.dapskikir.placemusic.ui.components.IslandActions
import com.dapskikir.placemusic.ui.components.SystemIslandContent

/**
 * System-overlay Dynamic Island (iOS-style floating pill), rendered with
 * Compose through a WindowManager overlay window. Requires the
 * "Display over other apps" permission, toggled from Settings.
 *
 * Overlay windows have no Activity, so a manual LifecycleOwner +
 * SavedStateRegistryOwner is attached to the ComposeView.
 */
object DynamicIslandOverlay {

    @SuppressLint("StaticFieldLeak")
    private var view: android.view.View? = null
    private var windowManager: WindowManager? = null
    private var composeHost: androidx.compose.ui.platform.ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun onCreate() {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }

    fun show(context: android.content.Context) {
        if (view != null) return
        val wm =
            context.getSystemService(android.content.Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val windowParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 40
        }

        val owner = OverlayLifecycleOwner()
        owner.onCreate()
        lifecycleOwner = owner

        val container = android.widget.FrameLayout(context)
        val host = androidx.compose.ui.platform.ComposeView(context)
        host.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        host.setViewCompositionStrategy(
            androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool
        )
        host.setViewTreeLifecycleOwner(owner)
        host.setViewTreeSavedStateRegistryOwner(owner)
        host.setContent {
            SystemIslandContent(
                snapshot = IslandState.snapshot,
                actions = IslandActions(
                    onTogglePlay = { },
                    onNext = { },
                    onPrev = { },
                    onOpenPlayer = { }
                )
            )
        }
        container.addView(host)

        wm.addView(container, windowParams)
        view = container
        composeHost = host
    }

    fun hide() {
        try {
            composeHost?.disposeComposition()
            view?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
        }
        lifecycleOwner?.onDestroy()
        view = null
        composeHost = null
        windowManager = null
        lifecycleOwner = null
    }

    fun isShowing(): Boolean = view != null
}
