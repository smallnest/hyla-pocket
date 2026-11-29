package io.rpcx.hylapocket.terminal

import android.view.KeyEvent
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class KeyEncodeFallbackTest {

    @Test
    fun kittyModeRecoversDroppedCtrlAndAltChords() {
        assertArrayEquals(
            "\u001b[99;5u".toByteArray(Charsets.US_ASCII),
            fixEncodedKey("c".toByteArray(), KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON, "c") { true },
        )
        assertArrayEquals(
            "\u001b[100;5u".toByteArray(Charsets.US_ASCII),
            fixEncodedKey("d".toByteArray(), KeyEvent.KEYCODE_D, KeyEvent.META_CTRL_ON, "d") { true },
        )
        assertArrayEquals(
            "\u001b[98;3u".toByteArray(Charsets.US_ASCII),
            fixEncodedKey("b".toByteArray(), KeyEvent.KEYCODE_B, KeyEvent.META_ALT_ON, "b") { true },
        )
        assertArrayEquals(
            "\u001b[99;6u".toByteArray(Charsets.US_ASCII),
            fixEncodedKey(
                "C".toByteArray(),
                KeyEvent.KEYCODE_C,
                KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON,
                "C",
            ) { true },
        )
        assertArrayEquals(
            "\u001b[99;7u".toByteArray(Charsets.US_ASCII),
            fixEncodedKey(
                "c".toByteArray(),
                KeyEvent.KEYCODE_C,
                KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON,
                "c",
            ) { true },
        )
        assertArrayEquals(
            "\u001b[45;6u".toByteArray(Charsets.US_ASCII),
            fixEncodedKey(
                "_".toByteArray(),
                KeyEvent.KEYCODE_MINUS,
                KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON,
                "_",
            ) { true },
        )
    }

    @Test
    fun alreadyEncodedSequencesAreKeptUntouched() {
        val ctrlC = byteArrayOf(0x03)
        assertArrayEquals(
            ctrlC,
            fixEncodedKey(ctrlC, KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON, "c") { false },
        )
        val ctrlLeft = "\u001b[1;5D".toByteArray(Charsets.US_ASCII)
        assertArrayEquals(
            ctrlLeft,
            fixEncodedKey(ctrlLeft, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.META_CTRL_ON, null) { false },
        )
    }

    @Test
    fun legacyModeFallbackEncodesCtrlAndAltWhenNativeReturnsNullOrPlain() {
        assertArrayEquals(
            byteArrayOf(0x03),
            fixEncodedKey(null, KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON, "c") { false },
        )
        assertArrayEquals(
            byteArrayOf(0x04),
            fixEncodedKey("d".toByteArray(), KeyEvent.KEYCODE_D, KeyEvent.META_CTRL_ON, "d") { false },
        )
        assertArrayEquals(
            byteArrayOf(0x1b, 0x03),
            fixEncodedKey(null, KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON, "c") { false },
        )
        assertArrayEquals(
            "\u001bb".toByteArray(Charsets.UTF_8),
            fixEncodedKey(null, KeyEvent.KEYCODE_B, KeyEvent.META_ALT_ON, "b") { false },
        )
        assertArrayEquals(
            byteArrayOf(0x00),
            fixEncodedKey(null, KeyEvent.KEYCODE_SPACE, KeyEvent.META_CTRL_ON, " ") { false },
        )
        assertArrayEquals(
            byteArrayOf(0x1d),
            fixEncodedKey(null, KeyEvent.KEYCODE_RIGHT_BRACKET, KeyEvent.META_CTRL_ON, "]") { false },
        )
        assertArrayEquals(
            byteArrayOf(0x1f),
            fixEncodedKey(null, KeyEvent.KEYCODE_MINUS, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON, "_") { false },
        )
        assertArrayEquals(
            byteArrayOf(0x1e),
            fixEncodedKey(null, KeyEvent.KEYCODE_6, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON, "^") { false },
        )
        assertArrayEquals(
            "\u001b<".toByteArray(Charsets.UTF_8),
            fixEncodedKey(null, KeyEvent.KEYCODE_COMMA, KeyEvent.META_ALT_ON or KeyEvent.META_SHIFT_ON, "<") { false },
        )
    }

    @Test
    fun unmodifiedKeysPassThroughUntouched() {
        val plain = "c".toByteArray()
        assertArrayEquals(
            plain,
            fixEncodedKey(plain, KeyEvent.KEYCODE_C, 0, "c") { true },
        )
    }
}
