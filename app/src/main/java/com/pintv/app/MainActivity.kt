package com.pintv.app

import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import com.pintv.app.bridge.PinBridge
import com.pintv.app.download.ImageStore
import com.pintv.app.settings.Prefs
import com.pintv.app.ui.AppRoot
import com.pintv.app.ui.theme.PinTVTheme
import com.pintv.app.webview.HOME_URL
import com.pintv.app.webview.PinWebController

class MainActivity : ComponentActivity() {

    private lateinit var ctl: AppController
    private val state get() = ctl.state
    private val web get() = ctl.web

    private var longPressHandled = false
    private var lastBackAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        val state = AppState(prefs)
        lateinit var controller: AppController
        val web = PinWebController(this, prefs, PinBridge { pin -> controller.openPin(pin) })
        controller = AppController(state, web, ImageStore(this), prefs)
        ctl = controller

        web.onProgress = { state.progress = it }
        web.load(HOME_URL)

        setContent {
            PinTVTheme {
                AppRoot(ctl)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        android.webkit.CookieManager.getInstance().flush()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (state.splash) return true
        // After a long-press opened the menu, swallow the rest of that OK press
        // so it doesn't also click the first menu button.
        if (longPressHandled && !state.webHasControl && isOkKey(event.keyCode)) {
            if (event.action == KeyEvent.ACTION_UP) longPressHandled = false
            return true
        }
        if (state.webHasControl && handleHomeKey(event)) return true
        return super.dispatchKeyEvent(event)
    }

    /** Remote control while the Pinterest page is in front. */
    private fun handleHomeKey(e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (down) {
                    val dir = when (e.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> "up"
                        KeyEvent.KEYCODE_DPAD_DOWN -> "down"
                        KeyEvent.KEYCODE_DPAD_LEFT -> "left"
                        else -> "right"
                    }
                    if (state.cursorMode) moveCursor(dir, e.repeatCount) else movePinFocus(dir)
                }
                return true
            }

            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (down) {
                    if (e.repeatCount == 0) longPressHandled = false
                    else if (!longPressHandled) {      // OK held down -> quick menu
                        longPressHandled = true
                        ctl.openQuickMenu()
                    }
                } else if (!longPressHandled) {
                    if (state.cursorMode) web.tapAt(state.cursor.x, state.cursor.y) else web.activate()
                }
                return true
            }

            KeyEvent.KEYCODE_MENU -> {
                if (down && e.repeatCount == 0) ctl.openQuickMenu()
                return true
            }

            KeyEvent.KEYCODE_SEARCH -> {
                if (down && e.repeatCount == 0) ctl.select(Screen.SEARCH)
                return true
            }

            KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                if (down) web.scrollBy(600)
                return true
            }

            KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                if (down) web.scrollBy(-600)
                return true
            }

            KeyEvent.KEYCODE_BACK -> {
                if (!down) handleBack()
                return true
            }
        }
        return false
    }

    private fun isOkKey(code: Int) = code == KeyEvent.KEYCODE_DPAD_CENTER ||
        code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER

    private fun movePinFocus(dir: String) {
        web.move(dir) { result ->
            when (result) {
                "edge" -> ctl.enterRail()
                "none" -> {
                    // No pins on this page (login, settings…): scroll, or go to the menu.
                    when (dir) {
                        "up" -> web.scrollBy(-400)
                        "down" -> web.scrollBy(400)
                        "left" -> ctl.enterRail()
                    }
                    if (!ctl.prefs.tipShown) {
                        ctl.prefs.tipShown = true
                        ctl.toast("Tip: hold OK for the menu and turn on cursor mode")
                    }
                }
            }
        }
    }

    private fun moveCursor(dir: String, repeat: Int) {
        val density = resources.displayMetrics.density
        val w = web.webView.width.toFloat().coerceAtLeast(1f)
        val h = web.webView.height.toFloat().coerceAtLeast(1f)
        val stepDp = (8 + repeat * 3).coerceAtMost(36)  // speeds up while held
        val step = stepDp * density
        val edge = 28 * density
        var x = state.cursor.x
        var y = state.cursor.y
        when (dir) {
            "left" -> {
                if (x <= 1f) { ctl.enterRail(); return }
                x -= step
            }
            "right" -> x += step
            "up" -> {
                y -= step
                if (y < edge) web.scrollBy(-stepDp * 3, smooth = false)
            }
            "down" -> {
                y += step
                if (y > h - edge) web.scrollBy(stepDp * 3, smooth = false)
            }
        }
        state.cursor = Offset(x.coerceIn(0f, w - 1f), y.coerceIn(0f, h - 1f))
    }

    private fun handleBack() {
        if (web.webView.canGoBack()) {
            web.webView.goBack()
            return
        }
        val now = SystemClock.uptimeMillis()
        if (now - lastBackAt < 2000) finish()
        else {
            lastBackAt = now
            ctl.toast("Press Back again to exit")
        }
    }
}
