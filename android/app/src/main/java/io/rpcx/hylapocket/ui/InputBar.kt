package io.rpcx.hylapocket.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.rpcx.hylapocket.R
import io.rpcx.hylapocket.core.KeyModifiers
import io.rpcx.hylapocket.core.KeyPress
import io.rpcx.hylapocket.core.Latch
import io.rpcx.hylapocket.core.Mod
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

// The compact 2-row toolbar docked under the terminal: the modifiers and arrows a phone keyboard
// lacks in Row 1 with a fixed keyboard toggle on the right, and terminal/agent actions in Row 2.

/**
 * The docked key bar under the terminal. Row 1 holds `Esc`, latched modifiers (`Ctrl`, `Alt`,
 * `Shift`), `Tab`, and repeatable directional arrows (`↑ ↓ ← →`) with the keyboard toggle pinned on
 * the right. Row 2 holds `Ctrl+C` (red while busy), `Paste`, `Enter` (long-press sends
 * Shift+Enter newline), `/`, navigation keys (`Home`, `End`, `PgUp`, `PgDn`, `Del`), and common
 * shell symbols (`|`, `-`, `~`). Both key strips scroll horizontally when wider than the screen.
 */
@Composable
internal fun KeyBar(
    mods: KeyModifiers,
    /** True while the program in the pane works or waits: Ctrl+C is then the key that stops it. */
    busy: Boolean,
    imeUp: Boolean,
    onMod: (Mod) -> Unit,
    onKey: (key: KeyPress, own: String) -> Unit,
    onNewLine: () -> Unit,
    onPaste: () -> Unit,
    onKeyboard: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scroll1 = rememberScrollState()
    val scroll2 = rememberScrollState()

    Column(Modifier.fillMaxWidth().background(Colors.raised)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.line))
        Column(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(ROW_GAP),
        ) {
            Row(
                Modifier.fillMaxWidth().height(ROW_HEIGHT),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScrollableKeyRow(scroll1, Modifier.weight(1f)) {
                    Key(stringResource(R.string.key_escape)) { onKey(KeyPress("escape", 0), "") }
                    CtrlKey(mods[Mod.Ctrl], onTap = { onMod(Mod.Ctrl) }) { letter ->
                        onKey(KeyPress("key_$letter", letter.code, text = letter.toString()), "ctrl")
                    }
                    ModKey(stringResource(R.string.key_alt), mods[Mod.Alt]) { onMod(Mod.Alt) }
                    ModKey(stringResource(R.string.key_shift), mods[Mod.Shift]) { onMod(Mod.Shift) }
                    Key(stringResource(R.string.key_tab)) { onKey(KeyPress("tab", 0), "") }
                    RepeatableKey("↑", stringResource(R.string.key_up)) { onKey(KeyPress("up", 0), "") }
                    RepeatableKey("↓", stringResource(R.string.key_down)) { onKey(KeyPress("down", 0), "") }
                    RepeatableKey("←", stringResource(R.string.key_left)) { onKey(KeyPress("left", 0), "") }
                    RepeatableKey("→", stringResource(R.string.key_right)) { onKey(KeyPress("right", 0), "") }
                }
                Box(Modifier.width(1.dp).height(22.dp).background(Colors.line))
                Key(
                    stringResource(R.string.key_keyboard),
                    Modifier.padding(start = 2.dp, end = 6.dp).width(44.dp),
                    icon = if (imeUp) R.drawable.ic_keyboard_hide else R.drawable.ic_keyboard,
                ) { onKeyboard() }
            }

            ScrollableKeyRow(scroll2, Modifier.fillMaxWidth()) {
                // Always named for the chord it sends; red says the program would take it as a stop.
                Key(stringResource(R.string.key_ctrl_c), color = if (busy) Colors.danger else Colors.ink) {
                    onKey(KeyPress("key_c", 'c'.code, text = "c"), "ctrl")
                }
                Key(stringResource(R.string.key_paste)) { onPaste() }
                Key(
                    stringResource(R.string.action_enter),
                    icon = R.drawable.ic_return,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNewLine()
                    },
                ) { onKey(KeyPress("enter", 0), "") }
                // A slash opens an agent's command menu.
                Key("/") { onKey(KeyPress("slash", '/'.code, text = "/"), "") }
                Key(stringResource(R.string.key_home)) { onKey(KeyPress("home", 0), "") }
                Key(stringResource(R.string.key_end)) { onKey(KeyPress("end", 0), "") }
                Key(stringResource(R.string.key_page_up)) { onKey(KeyPress("page_up", 0), "") }
                Key(stringResource(R.string.key_page_down)) { onKey(KeyPress("page_down", 0), "") }
                Key(stringResource(R.string.key_delete)) { onKey(KeyPress("delete", 0), "") }
                Key("|") { onKey(KeyPress("backslash", '\\'.code, shifted = true, text = "\\"), "") }
                Key("-") { onKey(KeyPress("minus", '-'.code, text = "-"), "") }
                Key("~") { onKey(KeyPress("backquote", '`'.code, shifted = true, text = "`"), "") }
            }
        }
    }
}

@Composable
private fun ScrollableKeyRow(
    scroll: ScrollState,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Box(modifier.height(ROW_HEIGHT)) {
        Row(
            Modifier.fillMaxSize().horizontalScroll(scroll).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(KEY_GAP),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        if (scroll.canScrollForward) {
            Box(
                Modifier.align(Alignment.CenterEnd).width(EDGE_FADE_WIDTH).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Colors.clear, Colors.raised))),
            )
        }
        if (scroll.canScrollBackward) {
            Box(
                Modifier.align(Alignment.CenterStart).width(EDGE_FADE_WIDTH).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Colors.raised, Colors.clear))),
            )
        }
    }
}

/**
 * A modifier key such as `Alt` or `Shift`: one tap turns it on for the next key, a quick second
 * tap locks it on, and tapping again turns it off.
 */
@Composable
private fun ModKey(label: String, latch: Latch, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val state = modState(latch)
    Box(
        modifier.height(KEY_HEIGHT).widthIn(min = KEY_MIN_WIDTH)
            .clip(RoundedCornerShape(KEY_CORNER))
            .background(modPlate(latch))
            .clickable(role = Role.Button, onClick = onTap)
            .semantics { stateDescription = state }
            .padding(horizontal = KEY_H_PAD),
        contentAlignment = Alignment.Center,
    ) {
        KeyText(label, modInk(latch))
    }
}

/**
 * A key that fires once on tap and repeats while held, without blocking horizontal scroll when
 * the finger slides across the row.
 */
@Composable
private fun RepeatableKey(
    symbol: String,
    spoken: String,
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val action by rememberUpdatedState(onPress)
    val scope = rememberCoroutineScope()
    val config = LocalViewConfiguration.current
    val haptics = LocalHapticFeedback.current

    Box(
        modifier.height(KEY_HEIGHT).widthIn(min = ARROW_MIN_WIDTH)
            .clip(RoundedCornerShape(KEY_CORNER))
            .background(if (pressed) Colors.keyOn else Colors.clear)
            .semantics {
                contentDescription = spoken
                role = Role.Button
                onClick { action(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    var moved = false
                    var repeated = false
                    val repeater = scope.launch {
                        delay(REPEAT_DELAY_MS)
                        repeated = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        action()
                        while (isActive) {
                            delay(REPEAT_MS)
                            action()
                        }
                    }
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val dx = abs(change.position.x - down.position.x)
                            val dy = abs(change.position.y - down.position.y)
                            if (!repeated && (dx > config.touchSlop || dy > config.touchSlop)) {
                                // A drag before repeat starts is the row scrolling; let it take the gesture.
                                moved = true
                                repeater.cancel()
                                break
                            }
                            if (repeated) {
                                change.consume()
                            }
                            if (!change.pressed) {
                                repeater.cancel()
                                if (!repeated && !moved) {
                                    change.consume()
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    action()
                                }
                                break
                            }
                        }
                    } finally {
                        repeater.cancel()
                        pressed = false
                    }
                }
            }
            .padding(horizontal = KEY_H_PAD),
        contentAlignment = Alignment.Center,
    ) {
        KeyText(symbol, if (pressed) Colors.accent else Colors.ink)
    }
}

/**
 * The control chords a shell and an agent use, behind a held `ctrl`: end of input, suspend, history
 * search, clear, line start and end, delete a word, delete to the line start, and a newline.
 * Interrupt is not here: Ctrl+C has a key of its own in the row.
 */
internal val CTRL_CHORDS = listOf('d', 'z', 'r', 'l', 'a', 'e', 'w', 'u', 'j')

private val ROW_HEIGHT = 40.dp
private val KEY_HEIGHT = 40.dp
private val KEY_MIN_WIDTH = 38.dp
private val ARROW_MIN_WIDTH = 36.dp
private val KEY_H_PAD = 8.dp
private val KEY_GAP = 2.dp
private val KEY_CORNER = 8.dp
private val ROW_GAP = 2.dp
private val EDGE_FADE_WIDTH = 20.dp
private const val REPEAT_DELAY_MS = 350L
private const val REPEAT_MS = 90L
private val CHORD_KEY_HEIGHT = 44.dp

@Composable
private fun modState(latch: Latch): String = stringResource(
    when (latch) {
        Latch.Off -> R.string.mod_off
        Latch.Once -> R.string.mod_once
        Latch.Locked -> R.string.mod_locked
    },
)

private fun modInk(latch: Latch): Color = when (latch) {
    Latch.Locked -> Colors.onAccent
    Latch.Once -> Colors.accent
    Latch.Off -> Colors.ink
}

private fun modPlate(latch: Latch): Color = when (latch) {
    Latch.Locked -> Colors.accent
    Latch.Once -> Colors.keyOn
    Latch.Off -> Colors.clear
}

/**
 * `ctrl`: a tap turns it on for the next key, like the other modifiers. Held, it opens a grid of the
 * control chords; sliding onto one and lifting sends it, lifting anywhere else sends nothing.
 */
@Composable
private fun CtrlKey(latch: Latch, modifier: Modifier = Modifier, onTap: () -> Unit, onChord: (Char) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var highlighted by remember { mutableIntStateOf(-1) }
    var anchor by remember { mutableStateOf(Rect.Zero) }
    var popup by remember { mutableStateOf(IntRect.Zero) }
    val tap by rememberUpdatedState(onTap)
    val chord by rememberUpdatedState(onChord)
    val scope = rememberCoroutineScope()
    val config = LocalViewConfiguration.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val pad = with(density) { CHORD_PAD.toPx() }
    val gap = with(density) { CHORD_GAP.toPx() }
    val state = modState(latch)
    val label = stringResource(R.string.key_ctrl)
    val chordsLabel = stringResource(R.string.key_ctrl_chords)

    fun dismiss() {
        open = false
        highlighted = -1
    }

    fun choose(index: Int) {
        if (index in CTRL_CHORDS.indices) chord(CTRL_CHORDS[index])
        dismiss()
    }

    /** The chord under a point in window coordinates, or -1 off the grid. */
    fun hit(x: Float, y: Float): Int {
        val px = x - popup.left - pad
        val py = y - popup.top - pad
        val w = (popup.width - 2 * pad - 2 * gap) / 3
        val h = (popup.height - 2 * pad - 2 * gap) / 3
        if (w <= 0 || h <= 0 || px < 0 || py < 0) return -1
        val col = (px / (w + gap)).toInt()
        val row = (py / (h + gap)).toInt()
        val inside = col in 0..2 && row in 0..2 && px - col * (w + gap) < w && py - row * (h + gap) < h
        return if (inside) row * 3 + col else -1
    }

    val placement = remember(pad) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val edge = pad.toInt()
                val x = (anchorBounds.center.x - popupContentSize.width / 2)
                    .coerceIn(edge, maxOf(edge, windowSize.width - popupContentSize.width - edge))
                val above = anchorBounds.top - popupContentSize.height - edge
                val y = (if (above >= edge) above else anchorBounds.bottom + edge)
                    .coerceIn(edge, maxOf(edge, windowSize.height - popupContentSize.height - edge))
                return IntOffset(x, y).also { popup = IntRect(it, popupContentSize) }
            }
        }
    }

    Box(
        modifier.height(KEY_HEIGHT).widthIn(min = KEY_MIN_WIDTH)
            .onGloballyPositioned { anchor = it.boundsInWindow() }
            .clip(RoundedCornerShape(KEY_CORNER))
            .background(if (pressed || open) Colors.keyOn else modPlate(latch))
            .semantics {
                contentDescription = label
                stateDescription = state
                role = Role.Button
                onClick { tap(); true }
                onLongClick(label = chordsLabel) { open = true; true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    var held = false
                    var moved = false
                    var released = false
                    val timer = scope.launch {
                        delay(config.longPressTimeoutMillis)
                        held = true
                        open = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val dx = abs(change.position.x - down.position.x)
                            val dy = abs(change.position.y - down.position.y)
                            if (!held && (dx > config.touchSlop || dy > config.touchSlop)) {
                                // A drag before the hold is the row scrolling; let it have the gesture.
                                moved = true
                                timer.cancel()
                                break
                            }
                            if (held) {
                                change.consume()
                                val at = hit(change.position.x + anchor.left, change.position.y + anchor.top)
                                if (at != highlighted && at >= 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                highlighted = at
                            }
                            if (!change.pressed) {
                                released = true
                                timer.cancel()
                                if (held) {
                                    choose(highlighted)
                                } else {
                                    change.consume()
                                    tap()
                                }
                                break
                            }
                        }
                    } finally {
                        timer.cancel()
                        pressed = false
                        // Cancelled mid-hold, such as by the sheet coming up: nothing is sent.
                        if (held && !released) dismiss()
                        if (moved) dismiss()
                    }
                }
            }
            .padding(horizontal = KEY_H_PAD),
        contentAlignment = Alignment.Center,
    ) {
        KeyText(label, modInk(latch))
        if (open) {
            Popup(
                popupPositionProvider = placement,
                onDismissRequest = { dismiss() },
                properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
            ) {
                Column(
                    Modifier.width(CHORD_GRID_WIDTH).floating(RoundedCornerShape(Radius.card))
                        .padding(CHORD_PAD)
                        .semantics { contentDescription = chordsLabel },
                    verticalArrangement = Arrangement.spacedBy(CHORD_GAP),
                ) {
                    for (row in 0 until 3) {
                        Row(Modifier.fillMaxWidth().height(CHORD_KEY_HEIGHT), horizontalArrangement = Arrangement.spacedBy(CHORD_GAP)) {
                            for (col in 0 until 3) {
                                val index = row * 3 + col
                                val on = index == highlighted
                                val name = chordLabel(CTRL_CHORDS[index])
                                Box(
                                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(Radius.chip))
                                        .background(if (on) Colors.accent else Colors.key)
                                        .clickable(role = Role.Button) { choose(index) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    KeyText(name, if (on) Colors.onAccent else Colors.ink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** C-r, as a terminal user writes the chord. */
internal fun chordLabel(letter: Char): String = "C-$letter"

private val CHORD_PAD = 8.dp
private val CHORD_GAP = 4.dp
private val CHORD_GRID_WIDTH = 232.dp

/**
 * One key, flat in its row. Icon keys (Return, Keyboard) show their glyph and speak [label];
 * text keys adapt to their label's width with horizontal padding.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Key(
    label: String,
    modifier: Modifier = Modifier,
    color: Color = Colors.ink,
    plate: Color = Colors.clear,
    icon: Int? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier.height(KEY_HEIGHT).widthIn(min = KEY_MIN_WIDTH)
            .clip(RoundedCornerShape(KEY_CORNER))
            .background(plate)
            .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .then(if (icon != null) Modifier.semantics { contentDescription = label } else Modifier)
            .padding(horizontal = if (icon != null) 0.dp else KEY_H_PAD),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Glyph(icon, color, size = 20.dp) else KeyText(label, color)
    }
}

@Composable
private fun KeyText(label: String, color: Color) {
    Text(
        label,
        color = color,
        fontSize = TextStyles.label,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
    )
}
