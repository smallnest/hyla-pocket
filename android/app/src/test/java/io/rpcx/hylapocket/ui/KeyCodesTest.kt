package io.rpcx.hylapocket.ui

import android.view.KeyEvent
import io.rpcx.hylapocket.core.KeyModifiers
import io.rpcx.hylapocket.core.KeyPress
import io.rpcx.hylapocket.core.Mod
import io.rpcx.hylapocket.core.keyPressFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class KeyCodesTest {

    @Test
    fun androidKeyCodeMapsArrowsAndNavigationKeys() {
        assertEquals(KeyEvent.KEYCODE_DPAD_UP, androidKeyCode("up"))
        assertEquals(KeyEvent.KEYCODE_DPAD_UP, androidKeyCode("arrow_up"))
        assertEquals(KeyEvent.KEYCODE_DPAD_DOWN, androidKeyCode("down"))
        assertEquals(KeyEvent.KEYCODE_DPAD_DOWN, androidKeyCode("arrow_down"))
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT, androidKeyCode("left"))
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT, androidKeyCode("arrow_left"))
        assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, androidKeyCode("right"))
        assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, androidKeyCode("arrow_right"))

        assertEquals(KeyEvent.KEYCODE_MOVE_HOME, androidKeyCode("home"))
        assertEquals(KeyEvent.KEYCODE_MOVE_END, androidKeyCode("end"))
        assertEquals(KeyEvent.KEYCODE_PAGE_UP, androidKeyCode("page_up"))
        assertEquals(KeyEvent.KEYCODE_PAGE_DOWN, androidKeyCode("page_down"))
        assertEquals(KeyEvent.KEYCODE_FORWARD_DEL, androidKeyCode("delete"))

        assertEquals(KeyEvent.KEYCODE_ESCAPE, androidKeyCode("escape"))
        assertEquals(KeyEvent.KEYCODE_TAB, androidKeyCode("tab"))
        assertEquals(KeyEvent.KEYCODE_ENTER, androidKeyCode("enter"))
        assertEquals(KeyEvent.KEYCODE_SLASH, androidKeyCode("slash"))
        assertEquals(KeyEvent.KEYCODE_BACKSLASH, androidKeyCode("backslash"))
        assertEquals(KeyEvent.KEYCODE_MINUS, androidKeyCode("minus"))
        assertEquals(KeyEvent.KEYCODE_GRAVE, androidKeyCode("backquote"))
        assertEquals(KeyEvent.KEYCODE_C, androidKeyCode("key_c"))
        assertEquals(KeyEvent.KEYCODE_1, androidKeyCode("digit_1"))
        assertEquals(0, androidKeyCode("unknown_key"))
    }

    @Test
    fun metaStateCombinesModifiers() {
        assertEquals(0, metaState(""))
        assertEquals(KeyEvent.META_CTRL_ON, metaState("ctrl"))
        assertEquals(KeyEvent.META_ALT_ON, metaState("alt"))
        assertEquals(KeyEvent.META_SHIFT_ON, metaState("shift"))
        assertEquals(
            KeyEvent.META_SHIFT_ON or KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON,
            metaState("shift+ctrl+alt"),
        )
    }

    @Test
    fun shiftedSymbolsProduceExpectedTextAndConsumedShift() {
        val pipe = KeyModifiers().event(KeyPress("backslash", '\\'.code, shifted = true, text = "\\"))
        assertEquals("backslash", pipe.code)
        assertEquals("|", pipe.text)
        assertEquals("shift", pipe.mods)
        assertEquals("shift", pipe.consumedMods)

        val tilde = KeyModifiers().event(KeyPress("backquote", '`'.code, shifted = true, text = "`"))
        assertEquals("backquote", tilde.code)
        assertEquals("~", tilde.text)
        assertEquals("shift", tilde.mods)
        assertEquals("shift", tilde.consumedMods)
    }

    @Test
    fun normalizeTypedForModsLowercasesAutoCapWhenCtrlOrAltArmedWithoutShift() {
        val ctrlOnly = KeyModifiers().tap(Mod.Ctrl, 0L)
        assertEquals("c", normalizeTypedForMods("C", ctrlOnly))

        val ctrlAndShift = ctrlOnly.tap(Mod.Shift, 0L)
        assertEquals("C", normalizeTypedForMods("C", ctrlAndShift))

        val altOnly = KeyModifiers().tap(Mod.Alt, 0L)
        assertEquals("b", normalizeTypedForMods("B", altOnly))

        val altAndShift = altOnly.tap(Mod.Shift, 0L)
        assertEquals("B", normalizeTypedForMods("B", altAndShift))

        val shiftOnly = KeyModifiers().tap(Mod.Shift, 0L)
        assertEquals("B", normalizeTypedForMods("B", shiftOnly))
    }

    @Test
    fun keyPressForSupportsShiftedSymbolsForCtrlAndAltChords() {
        val underscore = keyPressFor("_")
        assertNotNull(underscore)
        val ctrlUnderscore = KeyModifiers().tap(Mod.Ctrl, 0L).event(underscore!!)
        assertEquals("minus", ctrlUnderscore.code)
        assertEquals("_", ctrlUnderscore.text)
        assertEquals("shift+ctrl", ctrlUnderscore.mods)

        val caret = keyPressFor("^")
        assertNotNull(caret)
        val ctrlCaret = KeyModifiers().tap(Mod.Ctrl, 0L).event(caret!!)
        assertEquals("digit_6", ctrlCaret.code)
        assertEquals("^", ctrlCaret.text)
        assertEquals("shift+ctrl", ctrlCaret.mods)

        val atSign = keyPressFor("@")
        assertNotNull(atSign)
        val ctrlAt = KeyModifiers().tap(Mod.Ctrl, 0L).event(atSign!!)
        assertEquals("digit_2", ctrlAt.code)
        assertEquals("@", ctrlAt.text)
        assertEquals("shift+ctrl", ctrlAt.mods)

        val lessThan = keyPressFor("<")
        assertNotNull(lessThan)
        val altLess = KeyModifiers().tap(Mod.Alt, 0L).event(lessThan!!)
        assertEquals("comma", altLess.code)
        assertEquals("<", altLess.text)
        assertEquals("shift+alt", altLess.mods)
    }
}
