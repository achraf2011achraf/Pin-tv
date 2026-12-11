package com.pintv.app.bridge

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface

/** A pin the user opened on the page. */
data class PinInfo(
    val pageUrl: String,
    val imageUrl: String,
    val fallbackUrl: String,
    val title: String,
)

/**
 * Exposed to the page as window.PinTVBridge.
 * JavaScript calls arrive on a background thread, so we hop to the main thread.
 */
class PinBridge(private val onPin: (PinInfo) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun openPin(pageUrl: String?, imageUrl: String?, fallbackUrl: String?, title: String?) {
        val page = pageUrl.orEmpty()
        if (page.isBlank()) return
        val pin = PinInfo(
            pageUrl = page,
            imageUrl = imageUrl.orEmpty(),
            fallbackUrl = fallbackUrl.orEmpty(),
            title = title.orEmpty().trim(),
        )
        main.post { onPin(pin) }
    }
}
