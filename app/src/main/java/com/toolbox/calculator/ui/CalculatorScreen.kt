package com.toolbox.calculator.ui

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.toolbox.calculator.R
import com.toolbox.calculator.engine.CalcState
import com.toolbox.calculator.engine.Calculator
import com.toolbox.calculator.engine.HistoryEntry
import com.toolbox.calculator.engine.Key

/**
 * Picks a layout from the space the window actually has, so it works on
 * phones, tablets, foldables, landscape and split-screen:
 *
 * - Tall (portrait phone, tablet or foldable in portrait): one column, at most
 *   [MaxColumnWidth] wide, scientific keys behind the chevron.
 * - Wide or squat (landscape, or a short split-screen window): display on top,
 *   scientific keys beside the number pad, both always visible.
 *
 * Keys and text scale with the space they get.
 */
@Composable
fun CalculatorScreen(
    state: CalcState,
    onKey: (Key) -> Unit,
    onRecall: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
) {
    // Null until the user taps the chevron: tall screens then start with the rows open.
    var scientificChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    val preview = remember(state) { Calculator.preview(state) }
    val openHistory = { historyOpen = true }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Toolbox.Ink50)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth > maxHeight * 1.05f || maxHeight < 480.dp
        val gap = if (maxWidth < 360.dp || maxHeight < 420.dp) 8.dp else 12.dp
        if (wide) {
            WideLayout(state, preview, gap, onKey, openHistory)
        } else {
            val scientificOpen = scientificChoice ?: (maxHeight >= 900.dp)
            TallLayout(state, preview, gap, scientificOpen, { scientificChoice = !scientificOpen }, onKey, openHistory)
        }
    }

    if (historyOpen) {
        HistorySheet(
            history = state.history,
            onDismiss = { historyOpen = false },
            onRecall = {
                onRecall(it)
                historyOpen = false
            },
            onClear = onClearHistory,
        )
    }
}

private val MaxColumnWidth = 560.dp
private val MaxWideWidth = 1280.dp
private val HeaderHeight = 48.dp
private val SciRowHeight = 44.dp

// region Layouts

@Composable
private fun TallLayout(
    state: CalcState,
    preview: String?,
    gap: Dp,
    scientificOpen: Boolean,
    onToggleScientific: () -> Unit,
    onKey: (Key) -> Unit,
    onHistory: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = MaxColumnWidth)
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    ) {
        // Short windows drop the title row; the history button moves into the display.
        val showHeader = maxHeight >= 640.dp
        val minDisplay = if (showHeader) 168.dp else 112.dp
        val section = 16.dp
        val scientific = if (scientificOpen) SciRowHeight * 3 + 16.dp else SciRowHeight
        val fixed = (if (showHeader) HeaderHeight + section else 0.dp) + section * 2 + scientific + gap * 4
        val keyWidth = (maxWidth - gap * 3) / 4
        val keyHeight = min((maxHeight - fixed - minDisplay) / 5, keyWidth * 0.9f).coerceIn(40.dp, 112.dp)

        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(section)) {
            if (showHeader) Header(onHistory)
            Display(
                state = state,
                preview = preview,
                onHistory = if (showHeader) null else onHistory,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            ScientificKeys(state, scientificOpen, onToggleScientific, onKey)
            Keypad(onKey, gap, Modifier.fillMaxWidth().height(keyHeight * 5 + gap * 4))
        }
    }
}

@Composable
private fun WideLayout(
    state: CalcState,
    preview: String?,
    gap: Dp,
    onKey: (Key) -> Unit,
    onHistory: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = MaxWideWidth)
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
    ) {
        val showHeader = maxHeight >= 560.dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
            if (showHeader) Header(onHistory)
            Display(
                state = state,
                preview = preview,
                onHistory = if (showHeader) null else onHistory,
                modifier = Modifier.weight(0.34f).fillMaxWidth(),
            )
            // Three scientific columns beside four number-pad columns, all the same width.
            Row(Modifier.weight(0.66f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                ScientificGrid(state, onKey, gap, Modifier.weight(3f).fillMaxHeight())
                Keypad(onKey, gap, Modifier.weight(4f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun Header(onHistory: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(HeaderHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "CALCULATOR",
            modifier = Modifier.semantics { heading() },
            style = TextStyle(
                fontFamily = Fonts.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = 0.26.sp,
                color = Toolbox.Ink950,
            ),
        )
        HistoryButton(onHistory)
    }
}

@Composable
private fun HistoryButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_history), contentDescription = "History", tint = Toolbox.Ink950)
    }
}

// endregion

// region Display

private val TopStrip = 40.dp

@Composable
private fun Display(state: CalcState, preview: String?, onHistory: (() -> Unit)?, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val big = if (state.expr.isEmpty()) "0" else Calculator.group(state.expr)
    val showPreview = preview != null && state.error == null
    val hasSecondLine = state.fresh || showPreview || state.error != null

    // Hard "sticker" shadow: a solid ink copy of the card offset by 4dp.
    Box(modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(Modifier.matchParentSize().offset(4.dp, 4.dp).background(Toolbox.Ink950, shape))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Toolbox.White)
                .border(2.dp, Toolbox.Ink950, shape)
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.BottomEnd,
        ) {
            // Fit the number to the card: JetBrains Mono glyphs are 0.6em wide.
            val byWidth = (maxWidth - 8.dp) / (big.length * 0.6f)
            // The top 40dp is kept for the chips and (in short layouts) the history button.
            val byHeight = (maxHeight - TopStrip) / (if (hasSecondLine) 1.75f else 1.15f)
            val cap = if (maxWidth < 500.dp) 64.dp else 88.dp
            val bigDp = min(min(byWidth, byHeight), cap).coerceAtLeast(24.dp)
            val smallDp = (bigDp * 0.42f).coerceIn(14.dp, 28.dp)
            val density = LocalDensity.current
            val bigSize = with(density) { bigDp.toSp() }
            val smallSize = with(density) { smallDp.toSp() }

            // Chips and the history button sit over the top corners so the number keeps the full height.
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(if (state.degrees) "DEG" else "RAD", Toolbox.Ink100, Toolbox.Ink800)
                if (state.inverse) Chip("INV", Toolbox.Yellow500, Toolbox.Ink950)
            }
            if (onHistory != null) {
                Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-8).dp)) { HistoryButton(onHistory) }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = TopStrip, end = 8.dp)
                    .verticalScroll(rememberScrollState(), reverseScrolling = true),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (state.fresh) {
                    DisplayText(Calculator.group(state.prev) + " =", smallSize, Toolbox.Ink500)
                }
                DisplayText(big, bigSize, Toolbox.Ink950, FontWeight.Medium, lineHeight = bigSize * 1.1f)
                if (showPreview) {
                    DisplayText("= " + Calculator.group(preview), smallSize, Toolbox.Ink500)
                }
                state.error?.let {
                    Text(
                        text = it.message,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        style = TextStyle(
                            fontFamily = Fonts.Sans,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Toolbox.Red500,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplayText(
    text: String,
    size: TextUnit,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.End,
        style = TextStyle(
            fontFamily = Fonts.Mono,
            fontSize = size,
            fontWeight = weight,
            lineHeight = lineHeight,
            color = color,
        ),
    )
}

@Composable
private fun Chip(text: String, background: Color, color: Color) {
    Text(
        text = text,
        modifier = Modifier
            .background(background, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = TextStyle(
            fontFamily = Fonts.Mono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = color,
        ),
    )
}

// endregion

// region Scientific keys

private data class SciSpec(
    val label: String,
    val description: String?,
    val key: Key,
    val active: Boolean = false,
    val stateDescription: String? = null,
)

/** The 12 scientific keys, labelled for the current INV and angle state. */
private fun scientificKeys(state: CalcState): List<SciSpec> {
    val inv = state.inverse
    return listOf(
        SciSpec(
            if (state.degrees) "RAD" else "DEG",
            if (state.degrees) "Switch to radians" else "Switch to degrees",
            Key.ToggleAngle,
        ),
        SciSpec("INV", "Inverse functions", Key.ToggleInverse, active = inv, stateDescription = if (inv) "On" else "Off"),
        SciSpec(if (inv) "x²" else "√", if (inv) "Square" else "Square root", Key.Function("√")),
        SciSpec(if (inv) "sin⁻¹" else "sin", null, Key.Function("sin")),
        SciSpec(if (inv) "cos⁻¹" else "cos", null, Key.Function("cos")),
        SciSpec(if (inv) "tan⁻¹" else "tan", null, Key.Function("tan")),
        SciSpec(if (inv) "eˣ" else "ln", null, Key.Function("ln")),
        SciSpec(if (inv) "10ˣ" else "log", null, Key.Function("log")),
        SciSpec("!", "Factorial", Key.Factorial),
        SciSpec("π", "Pi", Key.Constant('π')),
        SciSpec("e", "Euler's number", Key.Constant('e')),
        SciSpec("^", "Power", Key.Operator('^')),
    )
}

/** Tall layout: a row of common keys, with the rest behind the chevron. */
@Composable
private fun ScientificKeys(state: CalcState, open: Boolean, onToggle: () -> Unit, onKey: (Key) -> Unit) {
    val keys = scientificKeys(state).associateBy { it.key }
    val chevronTurn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val rowModifier = Modifier.fillMaxWidth().height(SciRowHeight)

    @Composable
    fun Row5(vararg specs: SciSpec?) {
        Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            specs.forEach { spec ->
                if (spec == null) Spacer(Modifier.weight(1f))
                else SciKey(spec, Modifier.weight(1f).fillMaxHeight(), onKey)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Key.Function("√"), Key.Constant('π'), Key.Operator('^'), Key.Factorial).forEach {
                SciKey(keys.getValue(it), Modifier.weight(1f).fillMaxHeight(), onKey)
            }
            FlatKey(
                description = if (open) "Hide scientific keys" else "Show scientific keys",
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = onToggle,
            ) {
                Icon(
                    painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = Toolbox.Ink950,
                    modifier = Modifier.rotate(chevronTurn),
                )
            }
        }
        AnimatedVisibility(visible = open) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row5(keys[Key.ToggleAngle], keys[Key.Function("sin")], keys[Key.Function("cos")], keys[Key.Function("tan")], null)
                Row5(keys[Key.ToggleInverse], keys[Key.Constant('e')], keys[Key.Function("ln")], keys[Key.Function("log")], null)
            }
        }
    }
}

/** Wide layout: all 12 scientific keys as a 3 × 4 grid beside the number pad. */
@Composable
private fun ScientificGrid(state: CalcState, onKey: (Key) -> Unit, gap: Dp, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        scientificKeys(state).chunked(3).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { SciKey(it, Modifier.weight(1f).fillMaxHeight(), onKey, tinted = true) }
            }
        }
    }
}

@Composable
private fun SciKey(spec: SciSpec, modifier: Modifier, onKey: (Key) -> Unit, tinted: Boolean = false) {
    FlatKey(
        description = spec.description,
        modifier = modifier.then(
            if (spec.stateDescription != null) Modifier.semantics { stateDescription = spec.stateDescription } else Modifier,
        ),
        background = when {
            spec.active -> Toolbox.Yellow500
            tinted -> Toolbox.Ink100
            else -> Color.Transparent
        },
        onClick = { onKey(spec.key) },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val sizeDp = min(min(maxHeight * 0.4f, maxWidth / (spec.label.length.coerceAtLeast(2) * 0.62f)), 20.dp)
                .coerceAtLeast(12.dp)
            Text(
                text = spec.label,
                style = TextStyle(
                    fontFamily = Fonts.Sans,
                    fontSize = with(LocalDensity.current) { sizeDp.toSp() },
                    fontWeight = if (spec.key is Key.ToggleAngle || spec.key is Key.ToggleInverse) FontWeight.Bold else FontWeight.Medium,
                    color = if (spec.active) Toolbox.Ink950 else Toolbox.Ink800,
                ),
            )
        }
    }
}

@Composable
private fun FlatKey(
    description: String?,
    modifier: Modifier,
    background: Color = Color.Transparent,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(role = Role.Button) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// endregion

// region Keypad

private enum class KeyStyle { Number, Function, Operator, Equals }

private data class KeySpec(
    val label: String,
    val key: Key,
    val style: KeyStyle,
    val description: String? = null,
    @param:DrawableRes val icon: Int? = null,
)

private val keypadRows: List<List<KeySpec>> = listOf(
    listOf(
        KeySpec("AC", Key.Clear, KeyStyle.Function, "All clear"),
        KeySpec("( )", Key.Paren, KeyStyle.Function, "Parentheses"),
        KeySpec("%", Key.Percent, KeyStyle.Function, "Percent"),
        KeySpec("÷", Key.Operator('÷'), KeyStyle.Operator, "Divide"),
    ),
    listOf(digit('7'), digit('8'), digit('9'), KeySpec("×", Key.Operator('×'), KeyStyle.Operator, "Multiply")),
    listOf(digit('4'), digit('5'), digit('6'), KeySpec("−", Key.Operator('−'), KeyStyle.Operator, "Minus")),
    listOf(digit('1'), digit('2'), digit('3'), KeySpec("+", Key.Operator('+'), KeyStyle.Operator, "Plus")),
    listOf(
        digit('0'),
        KeySpec(".", Key.Dot, KeyStyle.Number, "Decimal point"),
        KeySpec("", Key.Backspace, KeyStyle.Number, "Backspace", R.drawable.ic_backspace),
        KeySpec("=", Key.Equals, KeyStyle.Equals, "Equals"),
    ),
)

private fun digit(d: Char) = KeySpec(d.toString(), Key.Digit(d), KeyStyle.Number)

/** Five rows of four keys that fill whatever size [modifier] gives them. */
@Composable
private fun Keypad(onKey: (Key) -> Unit, gap: Dp, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        keypadRows.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { spec -> KeypadKey(spec, Modifier.weight(1f).fillMaxHeight(), onKey) }
            }
        }
    }
}

@Composable
private fun KeypadKey(spec: KeySpec, modifier: Modifier, onKey: (Key) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    val shape = RoundedCornerShape(12.dp)

    val (container, content) = when (spec.style) {
        KeyStyle.Number -> Toolbox.White to Toolbox.Ink950
        KeyStyle.Function -> Toolbox.Ink100 to Toolbox.Ink950
        KeyStyle.Operator -> Toolbox.Ink950 to Toolbox.Yellow500
        KeyStyle.Equals -> Toolbox.Yellow500 to Toolbox.Ink950
    }
    val shadow: Dp = if (spec.style == KeyStyle.Equals) 4.dp else 2.dp
    // Pressing pushes the key into its shadow, like a machine button.
    val shift = if (pressed) shadow else 0.dp
    val (scale, weight) = when (spec.style) {
        KeyStyle.Number -> 0.42f to if (spec.key == Key.Dot) FontWeight.Bold else FontWeight.Medium
        KeyStyle.Function -> (if (spec.key == Key.Clear) 0.33f else 0.36f) to
            (if (spec.key == Key.Clear) FontWeight.Bold else FontWeight.SemiBold)
        KeyStyle.Operator -> 0.46f to FontWeight.Medium
        KeyStyle.Equals -> 0.48f to FontWeight.Bold
    }

    Box(modifier) {
        if (!pressed) {
            Box(Modifier.matchParentSize().offset(shadow, shadow).background(Toolbox.Ink950, shape))
        }
        BoxWithConstraints(
            modifier = Modifier
                .matchParentSize()
                .offset(shift, shift)
                .clip(shape)
                .background(container)
                .border(2.dp, Toolbox.Ink950, shape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(color = content),
                    role = Role.Button,
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onKey(spec.key)
                }
                .then(if (spec.description != null) Modifier.semantics { contentDescription = spec.description } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            // Labels scale with the key, capped by its width for short, wide keys.
            // Short keys (landscape) get a slightly larger share of their height.
            val boost = if (maxHeight < 56.dp) 1.2f else 1f
            val sizeDp = min(maxHeight * scale * boost, maxWidth * 0.36f).coerceIn(14.dp, 44.dp)
            if (spec.icon != null) {
                Icon(painterResource(spec.icon), contentDescription = null, tint = content, modifier = Modifier.size(sizeDp * 0.95f))
            } else {
                Text(
                    spec.label,
                    style = TextStyle(
                        fontFamily = Fonts.Sans,
                        fontSize = with(LocalDensity.current) { sizeDp.toSp() },
                        fontWeight = weight,
                        color = content,
                    ),
                )
            }
        }
    }
}

// endregion

// region History

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistorySheet(
    history: List<HistoryEntry>,
    onDismiss: () -> Unit,
    onRecall: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        containerColor = Toolbox.White,
        contentColor = Toolbox.Ink950,
        scrimColor = Toolbox.Scrim,
        dragHandle = { HazardStripe() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "HISTORY",
                modifier = Modifier.weight(1f).semantics { heading() },
                style = TextStyle(fontFamily = Fonts.Display, fontWeight = FontWeight.Bold, fontSize = 22.sp),
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClear) {
                    Text(
                        "CLEAR",
                        style = TextStyle(
                            fontFamily = Fonts.Sans,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = Toolbox.Ink950,
                        ),
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = "Close", tint = Toolbox.Ink950)
            }
        }

        if (history.isEmpty()) {
            Text(
                text = "No calculations yet. Results show here after you press =.",
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 48.dp),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = Fonts.Sans, fontSize = 16.sp, color = Toolbox.Ink500),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(history) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = "Use this result") { onRecall(entry) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DisplayText(Calculator.group(entry.expression), 15.sp, Toolbox.Ink500)
                        DisplayText("= " + Calculator.group(entry.result), 24.sp, Toolbox.Ink950, FontWeight.Medium)
                    }
                    HorizontalDivider(color = Toolbox.Ink200)
                }
            }
        }
    }
}

/** The Toolbox hazard stripe, used as the sheet's top edge. */
@Composable
private fun HazardStripe() {
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            drawRect(Toolbox.Yellow500)
            val stripe = 14.dp.toPx()
            val h = size.height
            var x = -h
            while (x < size.width) {
                val path = Path().apply {
                    moveTo(x, h)
                    lineTo(x + h, 0f)
                    lineTo(x + h + stripe, 0f)
                    lineTo(x + stripe, h)
                    close()
                }
                drawPath(path, Toolbox.Ink950)
                x += stripe * 2
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(Toolbox.Ink950))
    }
}

// endregion

// region Previews

private val previewState = CalcState(expr = "50×385")

@Preview(name = "Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Small phone", widthDp = 360, heightDp = 640, showBackground = true)
@Preview(name = "Phone landscape", widthDp = 915, heightDp = 412, showBackground = true)
@Preview(name = "Foldable", widthDp = 673, heightDp = 841, showBackground = true)
@Preview(name = "Tablet landscape", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun CalculatorPreview() {
    CalculatorScreen(state = previewState, onKey = {}, onRecall = {}, onClearHistory = {})
}

// endregion
