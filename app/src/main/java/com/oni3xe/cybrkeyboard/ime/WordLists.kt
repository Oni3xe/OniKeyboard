package com.oni3xe.cybrkeyboard.ime

import android.content.Context
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers

/**
 * The bundled lists, read once per language on a background dispatcher.
 * [request] returns immediately. Each asset holds exactly the [KEEP] most frequent words,
 * which is what the running index keeps.
 */
object WordLists {
    const val KEEP = 12_000

    @Volatile private var app: Context? = null

    private val cache = LexiconCache(Dispatchers.IO) { language ->
        val context = app ?: return@LexiconCache Lexicon.empty
        val lines = context.assets.open(language.asset).bufferedReader().use { it.readLines() }
        Lexicon.build(lines, KEEP)
    }

    fun request(context: Context, language: SuggestLanguage): Deferred<Lexicon> {
        app = context.applicationContext
        return cache.request(language)
    }
}
