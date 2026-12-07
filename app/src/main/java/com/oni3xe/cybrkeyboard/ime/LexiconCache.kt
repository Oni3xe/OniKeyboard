package com.oni3xe.cybrkeyboard.ime

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import java.util.concurrent.ConcurrentHashMap

/**
 * One lexicon per language for the life of the process. [request] returns the same deferred
 * and does not wait for the load. The load runs on [dispatcher], never on the caller thread.
 */
class LexiconCache(
    dispatcher: CoroutineDispatcher,
    private val load: (SuggestLanguage) -> Lexicon,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val loaded = ConcurrentHashMap<SuggestLanguage, Deferred<Lexicon>>()

    fun request(language: SuggestLanguage): Deferred<Lexicon> =
        loaded.computeIfAbsent(language) {
            scope.async {
                try {
                    load(language)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    Lexicon.empty
                }
            }
        }
}
