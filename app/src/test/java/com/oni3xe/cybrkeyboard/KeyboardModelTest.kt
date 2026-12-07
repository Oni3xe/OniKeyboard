package com.oni3xe.cybrkeyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.oni3xe.cybrkeyboard.ime.CaseMode
import com.oni3xe.cybrkeyboard.ime.EnterKey
import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.KeyboardModel
import com.oni3xe.cybrkeyboard.ime.Layer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardModelTest {
    @Test fun shiftCyclesOneShotThenCapsThenOff() {
        val lower = KeyboardModel()
        val once = lower.shift()
        val twice = once.shift()
        val thrice = twice.shift()
        assertEquals(CaseMode.Shifted, once.caseMode)
        assertEquals(CaseMode.Caps, twice.caseMode)
        assertEquals(CaseMode.Lower, thrice.caseMode)
    }

    @Test fun oneShotClearsAfterACommitAndCapsStays() {
        assertEquals(CaseMode.Lower, KeyboardModel(caseMode = CaseMode.Shifted).afterCommit().caseMode)
        assertEquals(CaseMode.Caps, KeyboardModel(caseMode = CaseMode.Caps).afterCommit().caseMode)
        assertEquals(CaseMode.Lower, KeyboardModel().afterCommit().caseMode)
    }

    @Test fun layersMoveBetweenLettersAndBothSymbolPages() {
        val symbols = KeyboardModel().layerKey(KeyRole.LayerSymbols)
        val more = symbols.layerKey(KeyRole.LayerMore)
        val back = more.layerKey(KeyRole.LayerMore)
        val letters = more.layerKey(KeyRole.LayerLetters)
        assertEquals(Layer.Symbols, symbols.layer)
        assertEquals(Layer.SymbolsMore, more.layer)
        assertEquals(Layer.Symbols, back.layer)
        assertEquals(Layer.Letters, letters.layer)
    }

    @Test fun capsSurvivesATripThroughSymbols() {
        val back = KeyboardModel(caseMode = CaseMode.Caps)
            .layerKey(KeyRole.LayerSymbols)
            .layerKey(KeyRole.LayerLetters)
        assertEquals(Layer.Letters, back.layer)
        assertEquals(CaseMode.Caps, back.caseMode)
    }

    @Test fun aNewTextFieldResetsCaseAndLetters() {
        val start = KeyboardModel(layer = Layer.SymbolsMore, caseMode = CaseMode.Caps)
        val next = start.bindField(InputType.TYPE_CLASS_TEXT, EditorInfo.IME_ACTION_DONE, 0, null, restarting = false)
        assertEquals(Layer.Letters, next.layer)
        assertEquals(CaseMode.Lower, next.caseMode)
        assertEquals("DONE", (next.enter as EnterKey.Action).label)
    }

    @Test fun restartingKeepsCaseAndLayer() {
        val start = KeyboardModel(layer = Layer.Symbols, caseMode = CaseMode.Shifted)
        val next = start.bindField(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            EditorInfo.IME_ACTION_UNSPECIFIED,
            0,
            null,
            restarting = true,
        )
        assertEquals(Layer.Symbols, next.layer)
        assertEquals(CaseMode.Shifted, next.caseMode)
        assertTrue(next.enter is EnterKey.Newline)
    }

    @Test fun hidingReturnsToLettersAndKeepsShift() {
        val symbols = KeyboardModel(layer = Layer.SymbolsMore, caseMode = CaseMode.Caps, enter = EnterKey.Action(4, "GO"))
        val next = symbols.retracted()
        assertEquals(Layer.Letters, next.layer)
        assertEquals(CaseMode.Caps, next.caseMode)
        assertEquals(symbols.enter, next.enter)
        assertEquals(Layer.Letters, KeyboardModel(caseMode = CaseMode.Shifted).retracted().layer)
        assertEquals(CaseMode.Shifted, KeyboardModel(caseMode = CaseMode.Shifted).retracted().caseMode)
    }

    @Test fun numberAndPhoneFieldsOpenOnSymbols() {
        val number = KeyboardModel().bindField(InputType.TYPE_CLASS_NUMBER, 0, 0, null, restarting = false)
        val phone = KeyboardModel().bindField(InputType.TYPE_CLASS_PHONE, 0, 0, null, restarting = false)
        assertEquals(Layer.Symbols, number.layer)
        assertEquals(Layer.Symbols, phone.layer)
    }
}
