package com.oni3xe.cybrkeyboard

import android.text.InputType
import com.oni3xe.cybrkeyboard.ime.SuggestLanguage
import com.oni3xe.cybrkeyboard.ime.Suggestions
import com.oni3xe.cybrkeyboard.ime.WordLists
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SuggestionsTest {
    private val words = listOf("the", "été", "etre", "être", "ete", "eternal", "letter", "cœur", "coeur")

    @Test fun prefixRankFollowsFrequencyAndFoldsAccents() {
        val hits = Suggestions.rank(words, "ete", 3)
        assertEquals(listOf("été", "ete", "eternal"), hits.map { it.text })
        assertEquals(3, hits.first().highlight)
        assertEquals(listOf("etre", "être"), Suggestions.rank(words, "etr", 3).map { it.text })
        assertEquals(listOf("eternal"), Suggestions.rank(words, "etern", 3).map { it.text })
        assertTrue(Suggestions.rank(words, "", 3).isEmpty())
    }

    @Test fun highlightCoversTheFoldedPrefix() {
        assertEquals(3, Suggestions.highlightEnd("été", Suggestions.fold("ete")))
        assertEquals(2, Suggestions.highlightEnd("cœur", Suggestions.fold("coe")))
        assertEquals("ete", Suggestions.fold("Été"))
        assertEquals("etre", Suggestions.fold("être"))
        assertEquals("coeur", Suggestions.fold("cœur"))
    }

    @Test fun currentWordStopsAtSpaceAndApostrophe() {
        assertEquals("ete", Suggestions.currentWord("l'ete"))
        assertEquals("été", Suggestions.currentWord("un été"))
        assertEquals("", Suggestions.currentWord("hello "))
        assertEquals("", Suggestions.currentWord(null))
    }

    @Test fun suggestionsHideForPasswordNumberPhoneAndTheNoSuggestionsFlag() {
        val text = InputType.TYPE_CLASS_TEXT
        assertEquals(Suggestions.FieldStrip.Words, Suggestions.fieldStrip(text))
        assertEquals(Suggestions.FieldStrip.Words, Suggestions.fieldStrip(text or InputType.TYPE_TEXT_VARIATION_URI))
        assertEquals(Suggestions.FieldStrip.Words, Suggestions.fieldStrip(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        listOf(
            InputType.TYPE_NULL,
            0,
            text or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            text or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            text or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            text or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            InputType.TYPE_CLASS_PHONE,
        ).forEach { type ->
            assertEquals(Suggestions.FieldStrip.Chrome, Suggestions.fieldStrip(type))
            assertFalse(Suggestions.allowed(type))
        }
    }

    @Test fun languageFollowsTheSubtypeTag() {
        assertEquals(SuggestLanguage.French, SuggestLanguage.fromTag("fr-FR"))
        assertEquals(SuggestLanguage.French, SuggestLanguage.fromTag("fr_CA"))
        assertEquals(SuggestLanguage.English, SuggestLanguage.fromTag("en-US"))
        assertEquals(SuggestLanguage.English, SuggestLanguage.fromTag(null))
    }

    @Test fun bundledListsAreFrequencyOrderAndWithinBudget() {
        val en = File("src/main/assets/words/en.txt")
        val fr = File("src/main/assets/words/fr.txt")
        val enLines = en.readLines()
        val frLines = fr.readLines()
        assertEquals("the", enLines.first())
        assertEquals("de", frLines.first())
        assertTrue(frLines.contains("été"))
        assertEquals(WordLists.KEEP, enLines.size)
        assertEquals(WordLists.KEEP, frLines.size)
        assertTrue(en.length() < 160_000)
        assertTrue(fr.length() < 160_000)
        assertTrue(Suggestions.rank(frLines, "ete", 3).first().text == "été")
    }
}
