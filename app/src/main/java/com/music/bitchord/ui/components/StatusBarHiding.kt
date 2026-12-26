package com.music.bitchord.ui.components

import android.os.Build
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.theme.StatusBarChoice
import com.music.bitchord.ui.theme.findWindow

/**
 * Hides the status bar as Settings asks: everywhere, or only while the player is
 * up. Set on the app's own window, and set again each time the app or the window
 * comes back to the front, since Android brings the bar back on its own then.
 */
@Composable
fun StatusBarHiding(playerUp: Boolean) {
    val view = LocalView.current
    val everywhere by Customize.hideStatusBarAll.collectAsStateWithLifecycle()
    val onPlayer by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
    val hidden = everywhere == 1 || (onPlayer && playerUp)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(hidden, lifecycle) {
        StatusBarChoice.hidden = hidden
        val window = findWindow(view) ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        fun apply() {
            if (hidden) {
                // Before Android 15 the window is only let up beside the camera if asked.
                if (Build.VERSION.SDK_INT >= 28 && Build.VERSION.SDK_INT < 35) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        apply()
        val resumed = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) apply() }
        val focused = ViewTreeObserver.OnWindowFocusChangeListener { if (it && hidden) apply() }
        lifecycle.addObserver(resumed)
        view.viewTreeObserver.addOnWindowFocusChangeListener(focused)
        onDispose {
            lifecycle.removeObserver(resumed)
            view.viewTreeObserver.removeOnWindowFocusChangeListener(focused)
        }
    }
}
