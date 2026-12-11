package com.pintv.app.settings

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("pintv", Context.MODE_PRIVATE)

    var darkMode: Boolean
        get() = sp.getBoolean("dark", true)
        set(v) = sp.edit().putBoolean("dark", v).apply()

    var cursorMode: Boolean
        get() = sp.getBoolean("cursor", false)
        set(v) = sp.edit().putBoolean("cursor", v).apply()

    var slideshowSeconds: Int
        get() = sp.getInt("slide", 8)
        set(v) = sp.edit().putInt("slide", v).apply()

    var tipShown: Boolean
        get() = sp.getBoolean("tip", false)
        set(v) = sp.edit().putBoolean("tip", v).apply()
}
