package com.oni3xe.cybrkeyboard.ime

import android.content.Context

/** Keyboard settings that are not theme tokens. No typed text is stored here. */
object KeyboardPrefs {
    const val FILE = "cybr_keyboard"
    const val WALLPAPER = "keyboard_wallpaper"
    const val TICKER = "idle_ticker"
    private const val SUGGEST_LANGUAGE = "suggest_language"

    fun wallpaper(context: Context): Boolean = prefs(context).getBoolean(WALLPAPER, false)

    fun setWallpaper(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(WALLPAPER, on).apply()
    }

    fun ticker(context: Context): Boolean = prefs(context).getBoolean(TICKER, true)

    fun setTicker(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(TICKER, on).apply()
    }

    /** The language-box choice. A preference, not a record of what was typed. */
    fun suggestLanguage(context: Context): SuggestLanguage? {
        val raw = prefs(context).getString(SUGGEST_LANGUAGE, null) ?: return null
        return SuggestLanguage.entries.firstOrNull { it.name == raw }
    }

    fun setSuggestLanguage(context: Context, language: SuggestLanguage) {
        prefs(context).edit().putString(SUGGEST_LANGUAGE, language.name).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
