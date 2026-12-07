package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.Lexicon
import com.oni3xe.cybrkeyboard.ime.LexiconCache
import com.oni3xe.cybrkeyboard.ime.SuggestLanguage
import com.oni3xe.cybrkeyboard.ime.Suggestion
import com.oni3xe.cybrkeyboard.ime.Suggestions
import com.oni3xe.cybrkeyboard.ime.WordLists
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class LexiconTest {
    private val words = listOf("apple", "the", "them", "then", "there", "zoo")

    @Test fun binarySearchEdges() {
        val lexicon = Lexicon.build(words, words.size)
        assertEquals(0, lexicon.lower("a"))
        assertEquals(1, lexicon.upper("a"))
        assertEquals(1, lexicon.lower("th"))
        assertEquals(5, lexicon.upper("th"))
        assertEquals(5, lexicon.lower("zoo"))
        assertEquals(6, lexicon.upper("zoo"))
        assertEquals(6, lexicon.lower("zzz"))
        assertEquals(6, lexicon.upper("zzz"))
        assertEquals(lexicon.lower("b"), lexicon.upper("b"))
        assertEquals(1, lexicon.lower("the"))
        assertEquals(5, lexicon.upper("the"))
        assertTrue(lexicon.suggest("").isEmpty())
        assertTrue(lexicon.suggest("qq").isEmpty())
    }

    @Test fun topThreeFollowRankInsideTheRange() {
        val lexicon = Lexicon.build(words, words.size)
        assertEquals(listOf("the", "them", "then"), lexicon.suggest("th").map { it.text })
        assertEquals(listOf("there"), lexicon.suggest("there").map { it.text })
        assertEquals(3, lexicon.suggest("the").first().highlight)
    }

    @Test fun frenchAccentsMatchTheFoldedPrefix() {
        val lexicon = Lexicon.build(listOf("été", "ete", "être", "etre", "cœur"), 10)
        assertEquals(listOf("été", "ete"), lexicon.suggest("ete").map { it.text })
        assertEquals(listOf("être", "etre"), lexicon.suggest("etr").map { it.text })
        assertEquals(listOf("cœur"), lexicon.suggest("coe").map { it.text })
        assertEquals(2, lexicon.suggest("coe").first().highlight)
    }

    @Test fun bundledListsHoldExactlyTheIndexedWords() {
        for (name in listOf("en", "fr")) {
            val lines = File("src/main/assets/words/$name.txt").readLines()
            assertEquals(name, WordLists.KEEP, lines.size)
            assertTrue(name, lines.none { it.isEmpty() })
        }
    }

    @Test fun bundledFrenchStillFindsEteInsideTheKeptList() {
        val lines = File("src/main/assets/words/fr.txt").readLines()
        val lexicon = Lexicon.build(lines, WordLists.KEEP)
        assertEquals("été", lexicon.suggest("ete").first().text)
        assertTrue(lexicon.suggest("zzzzzzzz").isEmpty())
    }

    @Test fun loadIsOffTheCallerThreadAndHappensOnce() {
        val caller = Thread.currentThread()
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val threads = mutableListOf<Thread>()
        var calls = 0
        val dispatcher = Executors.newSingleThreadExecutor { Thread(it, "lexicon-load") }.asCoroutineDispatcher()
        val cache = LexiconCache(dispatcher) {
            synchronized(threads) {
                calls++
                threads.add(Thread.currentThread())
            }
            started.countDown()
            assertTrue(release.await(5, TimeUnit.SECONDS))
            Lexicon.build(listOf("the", "then"), 10)
        }
        val first = cache.request(SuggestLanguage.English)
        val second = cache.request(SuggestLanguage.English)
        assertSame(first, second)
        assertFalse(first.isCompleted)
        assertTrue(started.await(5, TimeUnit.SECONDS))
        assertEquals(1, calls)
        assertTrue(threads.single() !== caller)
        assertTrue(threads.single().name.startsWith("lexicon-load"))
        release.countDown()
        val lexicon = runBlocking { withTimeout(5_000) { first.await() } }
        assertEquals(listOf("the", "then"), lexicon.suggest("th").map { it.text })
        assertSame(first, cache.request(SuggestLanguage.English))
        dispatcher.close()
    }
}

class LexiconBenchmarkTest {
    @Test fun measureLoadAndLookup() {
        val file = File("src/main/assets/words/en.txt")
        val samples = listOf("t", "th", "the", "inter", "qqqq", "s", "and")
        val report = StringBuilder()
        for (keep in listOf(WordLists.KEEP)) {
            var lexicon = Lexicon.empty
            val loadNs = measure {
                lexicon = Lexicon.build(file.readLines(), keep)
            }
            val lookupNs = measure {
                repeat(200) { samples.forEach { lexicon.suggest(it) } }
            }
            val lookups = 200 * samples.size
            report.append("keep=$keep loadMs=${"%.2f".format(loadNs / 1_000_000.0)} lookupUs=${"%.2f".format(lookupNs / lookups / 1_000.0)}\n")
            assertTrue(lookupNs / lookups < 1_000_000)
        }
        println(report.toString().trim())
        assertTrue(WordLists.KEEP in 10_000..15_000)
    }

    private fun measure(block: () -> Unit): Long {
        block()
        val start = System.nanoTime()
        block()
        return System.nanoTime() - start
    }
}

class LanguageBoxTest {
    @Test fun boxShowsOnlyTheActiveCodeAndATapSwapsIt() {
        assertEquals("EN", SuggestLanguage.English.label)
        assertEquals("FR", SuggestLanguage.French.label)
        assertFalse(SuggestLanguage.English.label.contains("FR"))
        assertFalse(SuggestLanguage.French.label.contains("EN"))
        assertFalse(SuggestLanguage.English.label.contains("/"))
        assertFalse(SuggestLanguage.French.label.contains("/"))
        assertEquals(SuggestLanguage.French, SuggestLanguage.English.other())
        assertEquals("FR", SuggestLanguage.English.other().label)
        assertEquals(SuggestLanguage.English, SuggestLanguage.French.other())
        assertEquals("EN", SuggestLanguage.French.other().label)
        assertEquals(SuggestLanguage.French, SuggestLanguage.resolve(SuggestLanguage.French, "en-US"))
        assertEquals(SuggestLanguage.English, SuggestLanguage.resolve(null, "en-US"))
        val source = File("src/main/java/com/oni3xe/cybrkeyboard/ui/KeyboardView.kt").readText()
        assertTrue(source.contains("SuggestionFrame("))
        assertTrue(source.contains("language.label"))
        assertFalse(source.contains("EN/FR"))
    }

    @Test fun longWordsTruncateWithTwoDotsAndKeepTheirSlot() {
        val fitted = Suggestions.clipSlot(Suggestion("international", 5))
        assertEquals("internatio..", fitted.text)
        assertEquals(5, fitted.highlight)
        assertFalse(fitted.text.contains("…"))
        val whole = Suggestions.clipSlot(Suggestion("hello", 2))
        assertEquals("hello", whole.text)
        assertEquals(2, whole.highlight)
        val clippedHighlight = Suggestions.clipSlot(Suggestion("internationalization", 20))
        assertTrue(clippedHighlight.text.endsWith(".."))
        assertEquals(Suggestions.SLOT_CHARS - 2, clippedHighlight.highlight)
    }
}
