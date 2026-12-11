package com.pintv.app.ui

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pintv.app.AppController
import com.pintv.app.Area
import com.pintv.app.Screen
import com.pintv.app.ui.components.ToastHost
import com.pintv.app.ui.screens.CursorOverlay
import com.pintv.app.ui.screens.DownloadsScreen
import com.pintv.app.ui.screens.ImageViewer
import com.pintv.app.ui.screens.PinDetailScreen
import com.pintv.app.ui.screens.QuickMenu
import com.pintv.app.ui.screens.SearchScreen
import com.pintv.app.ui.screens.SettingsScreen
import com.pintv.app.ui.screens.SplashScreen
import com.pintv.app.ui.theme.PinColors
import kotlinx.coroutines.delay

@Composable
fun AppRoot(ctl: AppController) {
    val state = ctl.state
    val view = LocalView.current
    val railRequesters = remember { Screen.entries.associateWith { FocusRequester() } }

    // The WebView must not steal D-pad focus while another screen is on top of it.
    SideEffect {
        val canFocus = state.screen == Screen.HOME && state.pin == null &&
            state.viewer == null && !state.quickMenu
        ctl.web.webView.isFocusable = canFocus
        ctl.web.webView.isFocusableInTouchMode = canFocus
    }

    LaunchedEffect(state.railFocusTick) {
        if (state.railFocusTick > 0) {
            delay(30)
            view.requestFocus()
            runCatching { railRequesters.getValue(state.screen).requestFocus() }
        }
    }

    BackHandler(enabled = state.screen == Screen.HOME && state.area == Area.RAIL) {
        ctl.goHome()
    }

    Box(Modifier.fillMaxSize().background(PinColors.Bg)) {

        // Content area (right of the collapsed rail)
        Box(Modifier.fillMaxSize().padding(start = RAIL_COLLAPSED)) {
            AndroidView(
                factory = {
                    (ctl.web.webView.parent as? ViewGroup)?.removeView(ctl.web.webView)
                    ctl.web.webView
                },
                modifier = Modifier.fillMaxSize()
            )

            if (state.screen == Screen.HOME && state.cursorMode && state.pin == null) {
                CursorOverlay(state.cursor)
            }

            if (state.screen == Screen.HOME && state.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    color = PinColors.Accent,
                    trackColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.TopStart)
                )
            }

            when (state.screen) {
                Screen.SEARCH -> SearchScreen(ctl)
                Screen.DOWNLOADS -> DownloadsScreen(ctl)
                Screen.SETTINGS -> SettingsScreen(ctl)
                Screen.HOME -> Unit
            }
        }

        NavRail(
            current = state.screen,
            suppressExpand = state.screen == Screen.HOME && state.area == Area.CONTENT,
            requesters = railRequesters,
            onSelect = { ctl.select(it) },
            onRight = { ctl.railRight() },
        )

        state.pin?.let { PinDetailScreen(it, ctl) }
        state.viewer?.let { ImageViewer(it, ctl) }
        if (state.quickMenu) QuickMenu(ctl)

        ToastHost(state.toast, state.toastId) { state.toast = null }

        if (state.splash) {
            SplashScreen {
                state.splash = false
                ctl.focusWeb()
            }
        }
    }
}
