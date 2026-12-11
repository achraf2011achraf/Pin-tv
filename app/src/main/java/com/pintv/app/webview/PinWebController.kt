package com.pintv.app.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.pintv.app.bridge.PinBridge
import com.pintv.app.settings.Prefs
import org.json.JSONObject
import java.net.URLEncoder

const val HOME_URL = "https://www.pinterest.com/"
const val REFERER = "https://www.pinterest.com/"

/** Desktop Chrome user-agent so Pinterest serves its big-screen layout. */
const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

fun searchUrl(query: String): String =
    "https://www.pinterest.com/search/pins/?q=" + URLEncoder.encode(query.trim(), "UTF-8")

class PinWebController(
    context: Context,
    private val prefs: Prefs,
    bridge: PinBridge,
) {
    val webView: WebView = WebView(context)

    var onProgress: (Int) -> Unit = {}

    private val script: String = buildScript(context)

    init {
        configure(bridge)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(bridge: PinBridge) {
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = DESKTOP_UA
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.setBackgroundColor(Color.rgb(11, 11, 16))
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.addJavascriptInterface(bridge, "PinTVBridge")

        // Inject as early as possible on Pinterest pages; onPageFinished covers other domains/fallback.
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            runCatching {
                WebViewCompat.addDocumentStartJavaScript(
                    webView, script,
                    setOf("https://pinterest.com", "https://*.pinterest.com")
                )
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                // Block intent:// and market:// "open in app" redirects; keep http(s) inside the TV app.
                val scheme = request.url.scheme ?: return true
                return scheme != "http" && scheme != "https"
            }

            override fun onPageFinished(view: WebView, url: String?) {
                inject()
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                inject() // Pinterest is a single-page app; re-check after in-page navigation.
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                onProgress(newProgress)
            }

            // Removes the grey "play" placeholder WebView shows before videos start.
            override fun getDefaultVideoPoster(): Bitmap =
                Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
    }

    private fun buildScript(context: Context): String {
        val css = context.assets.open("pintv.css").bufferedReader().use { it.readText() }
        val js = context.assets.open("pintv.js").bufferedReader().use { it.readText() }
        return "window.__PINTV_CSS=" + JSONObject.quote(css) + ";\n" + js
    }

    fun inject() {
        webView.evaluateJavascript(script, null)
        applyDark(reload = false)
    }

    fun load(url: String) = webView.loadUrl(url)

    /** Dark mode: native WebView darkening when available, CSS invert fallback otherwise. */
    fun applyDark(reload: Boolean) {
        val dark = prefs.darkMode
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, dark)
            js("window.PinTV && PinTV.setDark(false)")
        } else {
            js("window.PinTV && PinTV.setDark($dark)")
        }
        if (reload) webView.reload()
    }

    /** Moves the pin focus. Result: ok | edge | scrolled | end | none */
    fun move(dir: String, result: (String) -> Unit) {
        webView.evaluateJavascript("window.PinTV ? PinTV.move('$dir') : 'none'") {
            result(it?.trim('"') ?: "none")
        }
    }

    fun activate(result: (String) -> Unit = {}) {
        webView.evaluateJavascript("window.PinTV ? PinTV.activate() : 'none'") {
            result(it?.trim('"') ?: "none")
        }
    }

    fun ensureFocus() = js("window.PinTV && PinTV.ensure()")

    fun scrollBy(dy: Int, smooth: Boolean = true) = js("window.PinTV && PinTV.scroll($dy, $smooth)")

    /** Simulates a finger tap — used by cursor mode. */
    fun tapAt(x: Float, y: Float) {
        webView.requestFocus()
        val t = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        val up = MotionEvent.obtain(t, t + 60, MotionEvent.ACTION_UP, x, y, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        webView.dispatchTouchEvent(down)
        webView.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun js(code: String) = webView.evaluateJavascript(code, null)
}
