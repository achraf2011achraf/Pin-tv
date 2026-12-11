package com.pintv.app

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.pintv.app.bridge.PinInfo
import com.pintv.app.download.ImageStore
import com.pintv.app.settings.Prefs
import com.pintv.app.webview.HOME_URL
import com.pintv.app.webview.PinWebController
import com.pintv.app.webview.searchUrl

enum class Screen { HOME, SEARCH, DOWNLOADS, SETTINGS }

/** Where the remote is pointing on the Home screen: the side menu or the pins. */
enum class Area { RAIL, CONTENT }

data class ViewerState(val items: List<Uri>, val start: Int, val play: Boolean)

class AppState(prefs: Prefs) {
    var screen by mutableStateOf(Screen.HOME)
    var area by mutableStateOf(Area.CONTENT)
    var pin by mutableStateOf<PinInfo?>(null)
    var viewer by mutableStateOf<ViewerState?>(null)
    var quickMenu by mutableStateOf(false)
    var splash by mutableStateOf(true)

    var cursorMode by mutableStateOf(prefs.cursorMode)
    var darkMode by mutableStateOf(prefs.darkMode)
    var slideshowSeconds by mutableIntStateOf(prefs.slideshowSeconds)
    var cursor by mutableStateOf(Offset(500f, 300f))
    var progress by mutableIntStateOf(0)

    var toast by mutableStateOf<String?>(null)
    var toastId by mutableIntStateOf(0)
    var railFocusTick by mutableIntStateOf(0)
    var downloadsVersion by mutableIntStateOf(0)

    /** True when the remote should drive the Pinterest page directly. */
    val webHasControl: Boolean
        get() = screen == Screen.HOME && area == Area.CONTENT && pin == null &&
            viewer == null && !quickMenu && !splash
}

class AppController(
    val state: AppState,
    val web: PinWebController,
    val store: ImageStore,
    val prefs: Prefs,
) {
    fun focusWeb() {
        web.webView.isFocusable = true
        web.webView.isFocusableInTouchMode = true
        web.webView.requestFocus()
        if (!state.cursorMode) web.ensureFocus()
    }

    fun goHome() {
        state.screen = Screen.HOME
        state.area = Area.CONTENT
        focusWeb()
    }

    fun select(screen: Screen) {
        if (screen == Screen.HOME) goHome() else {
            state.screen = screen
            state.area = Area.CONTENT
        }
    }

    fun enterRail() {
        state.area = Area.RAIL
        state.railFocusTick++
    }

    /** Right arrow pressed on the side menu. Returns true if handled. */
    fun railRight(): Boolean {
        if (state.screen != Screen.HOME) return false
        state.area = Area.CONTENT
        focusWeb()
        return true
    }

    fun openPin(pin: PinInfo) {
        state.quickMenu = false
        state.pin = pin
    }

    fun closePin() {
        state.pin = null
        restoreFocus()
    }

    fun openPinPage(pin: PinInfo) {
        state.pin = null
        web.load(pin.pageUrl)
        goHome()
    }

    fun openViewer(items: List<Uri>, start: Int, play: Boolean) {
        if (items.isNotEmpty()) state.viewer = ViewerState(items, start, play)
    }

    fun closeViewer() {
        state.viewer = null
        state.railFocusTick++
    }

    fun openQuickMenu() {
        state.quickMenu = true
    }

    fun closeQuickMenu() {
        state.quickMenu = false
        restoreFocus()
    }

    private fun restoreFocus() {
        if (state.screen == Screen.HOME && state.area == Area.CONTENT) focusWeb()
        else state.railFocusTick++
    }

    fun toggleCursor() {
        state.cursorMode = !state.cursorMode
        prefs.cursorMode = state.cursorMode
        if (state.cursorMode) {
            state.cursor = Offset(web.webView.width / 2f, web.webView.height / 2f)
        }
        toast(if (state.cursorMode) "Cursor mode on — arrows move the pointer" else "Cursor mode off")
    }

    fun toggleDark() {
        state.darkMode = !state.darkMode
        prefs.darkMode = state.darkMode
        web.applyDark(reload = true)
        toast(if (state.darkMode) "Dark mode on" else "Dark mode off")
    }

    fun cycleSlideshow() {
        val options = listOf(5, 8, 12, 20)
        val i = options.indexOf(prefs.slideshowSeconds)
        prefs.slideshowSeconds = options[(i + 1) % options.size]
        state.slideshowSeconds = prefs.slideshowSeconds
    }

    fun reload() {
        web.webView.reload()
        toast("Reloading…")
    }

    fun homeFeed() {
        web.load(HOME_URL)
        goHome()
    }

    fun search(query: String) {
        if (query.isBlank()) return
        web.load(searchUrl(query))
        goHome()
    }

    fun clearLogin() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        web.webView.clearCache(true)
        web.webView.clearHistory()
        web.load(HOME_URL)
        toast("Signed out and data cleared")
    }

    fun toast(message: String) {
        state.toast = message
        state.toastId++
    }
}
