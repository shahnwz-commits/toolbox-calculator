package com.toolbox.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** One finished calculation, newest first in [CalcState.history]. */
data class HistoryEntry(val expression: String, val result: String)

enum class CalcError(val message: String) {
    DivideByZero("Can’t divide by 0"),
    NotReal("Not a real number"),
    Syntax("Check the expression"),
    TooLarge("Number too large"),
}

class CalcException(val error: CalcError) : Exception(error.message)

/**
 * Everything the screen shows.
 *
 * [expr] uses display symbols (− × ÷ π √ sin⁻¹ …). After `=`, [fresh] is true,
 * [expr] holds the result and [prev] the expression that produced it.
 */
data class CalcState(
    val expr: String = "",
    val prev: String = "",
    val fresh: Boolean = false,
    val error: CalcError? = null,
    val degrees: Boolean = true,
    val inverse: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
)

sealed interface Key {
    data class Digit(val digit: Char) : Key
    data object Dot : Key
    /** One of + − × ÷ ^ */
    data class Operator(val symbol: Char) : Key
    data object Paren : Key
    data object Percent : Key
    data object Factorial : Key
    /** sin, cos, tan, ln, log or √ — the inverse toggle changes what each one inserts. */
    data class Function(val name: String) : Key
    /** π or e */
    data class Constant(val symbol: Char) : Key
    data object Clear : Key
    data object Backspace : Key
    data object Equals : Key
    data object ToggleAngle : Key
    data object ToggleInverse : Key
}

object Calculator {
    private const val OPERATORS = "+−×÷^"
    private const val MAX_DIGITS = 15
    private const val MAX_HISTORY = 50
    private val FUNCTION_TOKENS =
        listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "ln(", "log(", "√(")
    private val VALUE_END = Regex("[0-9.)!%πe]$")
    private val TRAILING_NUMBER = Regex("[0-9.]+$")
    private val PLAIN_NUMBER = Regex("^[0-9.]+$")
    private val NUMBER_IN_TEXT = Regex("""\d+(\.\d*)?(E[+-]?\d+)?""")

    fun press(state: CalcState, key: Key): CalcState = when (key) {
        is Key.Digit -> digit(state, key.digit)
        Key.Dot -> dot(state)
        is Key.Operator -> operator(state, key.symbol)
        Key.Paren -> paren(state)
        Key.Percent -> postfix(state, "%")
        Key.Factorial -> postfix(state, "!")
        is Key.Function -> function(state, key.name)
        is Key.Constant -> append(state, key.symbol.toString())
        Key.Clear -> state.copy(expr = "", prev = "", fresh = false, error = null)
        Key.Backspace -> backspace(state)
        Key.Equals -> equals(state)
        Key.ToggleAngle -> state.copy(degrees = !state.degrees)
        Key.ToggleInverse -> state.copy(inverse = !state.inverse)
    }

    /** Load a past result so the next key continues from it. */
    fun recall(state: CalcState, entry: HistoryEntry): CalcState =
        state.copy(expr = entry.result, prev = entry.expression, fresh = true, error = null)

    /** The live answer shown under the expression while typing, or null. */
    fun preview(state: CalcState): String? {
        val e = state.expr
        if (state.fresh || e.isEmpty() || PLAIN_NUMBER.matches(e)) return null
        return try {
            format(evaluate(e, state.degrees))?.takeIf { it != e }
        } catch (_: CalcException) {
            null
        }
    }

    // region Input

    private fun edit(state: CalcState, expr: String) =
        state.copy(expr = expr, fresh = false, error = null)

    /** Keys that start a new number discard a shown result. */
    private fun base(state: CalcState) = if (state.fresh) "" else state.expr

    private fun append(state: CalcState, text: String) = edit(state, base(state) + text)

    private fun digit(state: CalcState, d: Char): CalcState {
        var e = base(state)
        val number = TRAILING_NUMBER.find(e)?.value
        if (number == "0") e = e.dropLast(1)
        else if (number != null && number.replace(".", "").length >= MAX_DIGITS) return state
        return edit(state, e + d)
    }

    private fun dot(state: CalcState): CalcState {
        var e = base(state)
        val number = TRAILING_NUMBER.find(e)?.value
        if (number != null && '.' in number) return state
        if (number == null) e += "0"
        return edit(state, "$e.")
    }

    /** Operators continue from a shown result. */
    private fun operator(state: CalcState, op: Char): CalcState {
        var e = state.expr
        if (e.isEmpty()) return if (op == '−') edit(state, "−") else state
        val last = e.last()
        when {
            last in OPERATORS -> {
                // Allow a negative sign after × ÷ ^, otherwise replace the operator.
                if (op == '−' && last != '−' && last != '+') {
                    e += op
                } else {
                    e = e.trimEnd { it in OPERATORS }
                    if (e.isEmpty()) return edit(state, if (op == '−') "−" else "")
                    e += op
                }
            }
            last == '(' -> {
                if (op != '−') return state
                e += op
            }
            else -> e += op
        }
        return edit(state, e)
    }

    /** One key for both: closes a bracket when one is open and a value precedes it. */
    private fun paren(state: CalcState): CalcState {
        val e = state.expr
        val open = e.count { it == '(' } - e.count { it == ')' }
        return edit(state, e + if (open > 0 && VALUE_END.containsMatchIn(e)) ")" else "(")
    }

    private fun postfix(state: CalcState, suffix: String): CalcState =
        if (VALUE_END.containsMatchIn(state.expr)) edit(state, state.expr + suffix) else state

    private fun function(state: CalcState, name: String): CalcState {
        if (!state.inverse) return append(state, "$name(")
        return when (name) {
            "sin", "cos", "tan" -> append(state, "$name⁻¹(")
            "ln" -> append(state, "e^(")
            "log" -> append(state, "10^(")
            "√" -> postfix(state, "^2")
            else -> append(state, "$name(")
        }
    }

    private fun backspace(state: CalcState): CalcState {
        if (state.fresh) return state.copy(expr = "", prev = "", fresh = false, error = null)
        val e = state.expr
        val token = FUNCTION_TOKENS.firstOrNull { e.endsWith(it) }
        return state.copy(expr = if (token != null) e.dropLast(token.length) else e.dropLast(1), error = null)
    }

    private fun equals(state: CalcState): CalcState {
        if (state.expr.isEmpty() || state.fresh) return state
        val value = try {
            evaluate(state.expr, state.degrees)
        } catch (e: CalcException) {
            return state.copy(error = e.error)
        }
        if (value.isNaN()) return state.copy(error = CalcError.NotReal)
        val result = format(value) ?: return state.copy(error = CalcError.TooLarge)
        return state.copy(
            prev = state.expr,
            expr = result,
            fresh = true,
            error = null,
            history = (listOf(HistoryEntry(state.expr, result)) + state.history).take(MAX_HISTORY),
        )
    }

    // endregion

    // region Evaluation

    private sealed interface Token {
        data class Num(val value: Double) : Token
        data class Fn(val name: String) : Token
        data class Sym(val symbol: Char) : Token
    }

    /** Evaluates a display expression. Open brackets are closed automatically. */
    fun evaluate(input: String, degrees: Boolean = true): Double {
        val open = input.count { it == '(' } - input.count { it == ')' }
        val text = if (open > 0) input + ")".repeat(open) else input
        return Parser(tokenize(text), degrees).parse()
    }

    private fun tokenize(s: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c.isDigit() || c == '.') {
                var j = i
                while (j < s.length && (s[j].isDigit() || s[j] == '.')) j++
                if (j < s.length && s[j] == 'E') {
                    j++
                    if (j < s.length && (s[j] == '+' || s[j] == '-')) j++
                    while (j < s.length && s[j].isDigit()) j++
                }
                val value = s.substring(i, j).toDoubleOrNull() ?: throw CalcException(CalcError.Syntax)
                tokens += Token.Num(value)
                i = j
                continue
            }
            val fn = FUNCTION_TOKENS.firstOrNull { s.startsWith(it, i) }
            if (fn != null) {
                tokens += Token.Fn(fn.dropLast(1))
                tokens += Token.Sym('(')
                i += fn.length
                continue
            }
            tokens += when (c) {
                'π' -> Token.Num(PI)
                'e' -> Token.Num(E)
                in "+−×÷^!%()" -> Token.Sym(c)
                else -> throw CalcException(CalcError.Syntax)
            }
            i++
        }
        return tokens
    }

    /**
     * expr    = term (("+" | "−") term)*
     * term    = unary (("×" | "÷") unary | implicit-multiply unary)*
     * unary   = ("−" | "+") unary | power
     * power   = postfix ("^" unary)?
     * postfix = primary ("!" | "%")*
     * primary = number | fn "(" expr ")" | "(" expr ")"
     */
    private class Parser(private val tokens: List<Token>, private val degrees: Boolean) {
        private var p = 0

        fun parse(): Double {
            val v = expr()
            if (p != tokens.size) syntax()
            return v
        }

        private fun peek() = tokens.getOrNull(p)
        private fun at(c: Char) = (peek() as? Token.Sym)?.symbol == c
        private fun syntax(): Nothing = throw CalcException(CalcError.Syntax)
        private fun expect(c: Char) {
            if (!at(c)) syntax()
            p++
        }

        private fun expr(): Double {
            var v = term()
            while (at('+') || at('−')) {
                val op = (tokens[p++] as Token.Sym).symbol
                val r = term()
                v = if (op == '+') v + r else v - r
            }
            return v
        }

        private fun term(): Double {
            var v = unary()
            while (true) {
                val k = peek() ?: break
                when {
                    k is Token.Sym && (k.symbol == '×' || k.symbol == '÷') -> {
                        p++
                        val r = unary()
                        if (k.symbol == '÷' && r == 0.0) throw CalcException(CalcError.DivideByZero)
                        v = if (k.symbol == '×') v * r else v / r
                    }
                    k is Token.Num || k is Token.Fn || (k is Token.Sym && k.symbol == '(') -> v *= unary()
                    else -> break
                }
            }
            return v
        }

        private fun unary(): Double = when {
            at('−') -> { p++; -unary() }
            at('+') -> { p++; unary() }
            else -> power()
        }

        private fun power(): Double {
            val base = postfix()
            if (at('^')) {
                p++
                return base.pow(unary())
            }
            return base
        }

        private fun postfix(): Double {
            var v = primary()
            while (at('!') || at('%')) {
                v = if ((tokens[p++] as Token.Sym).symbol == '!') factorial(v) else v / 100
            }
            return v
        }

        private fun primary(): Double = when (val k = peek()) {
            is Token.Num -> { p++; k.value }
            is Token.Fn -> {
                p++
                expect('(')
                val v = expr()
                expect(')')
                apply(k.name, v)
            }
            is Token.Sym -> {
                if (k.symbol != '(') syntax()
                p++
                val v = expr()
                expect(')')
                v
            }
            null -> syntax()
        }

        private fun toRad(x: Double) = if (degrees) x * PI / 180 else x
        private fun fromRad(x: Double) = if (degrees) x * 180 / PI else x
        /** sin(180°) is 1.2e-16 in floating point; show it as 0. */
        private fun clean(x: Double) = if (abs(x) < 1e-12) 0.0 else x

        private fun apply(name: String, x: Double): Double = when (name) {
            "sin" -> clean(sin(toRad(x)))
            "cos" -> clean(cos(toRad(x)))
            "tan" -> clean(tan(toRad(x)))
            "sin⁻¹" -> fromRad(asin(x))
            "cos⁻¹" -> fromRad(acos(x))
            "tan⁻¹" -> fromRad(atan(x))
            "ln" -> ln(x)
            "log" -> log10(x)
            "√" -> sqrt(x)
            else -> syntax()
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n != floor(n)) throw CalcException(CalcError.NotReal)
            if (n > 170) return Double.POSITIVE_INFINITY
            var r = 1.0
            var i = 2
            while (i <= n) r *= i++
            return r
        }
    }

    // endregion

    // region Formatting

    /**
     * A result as text to keep calculating with: 12 significant digits, plain
     * notation, or `1.234E+20` when very large or small. Null if not finite.
     */
    fun format(value: Double): String? {
        if (!value.isFinite()) return null
        var n = BigDecimal(value).round(MathContext(12)).toDouble()
        if (n == 0.0) n = 0.0 // drop the sign of −0
        val a = abs(n)
        val text = if (a != 0.0 && (a >= 1e15 || a < 1e-6)) {
            String.format(Locale.US, "%.8E", n).replace(Regex("""\.?0+E"""), "E")
        } else {
            BigDecimal(n.toString()).stripTrailingZeros().toPlainString()
        }
        return if (text.startsWith("-")) "−" + text.drop(1) else text
    }

    /** Adds Indian digit grouping (12,50,000) to every number in [text]. */
    fun group(text: String): String = NUMBER_IN_TEXT.replace(text) { m ->
        val s = m.value
        if ('E' in s) return@replace s
        val dot = s.indexOf('.')
        val whole = if (dot < 0) s else s.substring(0, dot)
        val fraction = if (dot < 0) "" else s.substring(dot)
        indianGrouping(whole) + fraction
    }

    private fun indianGrouping(digits: String): String {
        if (digits.length <= 3) return digits
        val parts = ArrayDeque<String>()
        var rest = digits.dropLast(3)
        while (rest.length > 2) {
            parts.addFirst(rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) parts.addFirst(rest)
        return parts.joinToString(",") + "," + digits.takeLast(3)
    }

    // endregion
}
