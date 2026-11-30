package com.toolbox.calculator.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {

    /** Presses keys written as text: digits, . + − × ÷ ^ ( % ! π e, and = for equals. */
    private fun type(keys: String, start: CalcState = CalcState()): CalcState =
        keys.fold(start) { s, c ->
            val key = when (c) {
                in '0'..'9' -> Key.Digit(c)
                '.' -> Key.Dot
                '+', '−', '×', '÷', '^' -> Key.Operator(c)
                '(' -> Key.Paren
                '%' -> Key.Percent
                '!' -> Key.Factorial
                'π', 'e' -> Key.Constant(c)
                '=' -> Key.Equals
                '<' -> Key.Backspace
                else -> error("no key for $c")
            }
            Calculator.press(s, key)
        }

    private fun eval(expr: String, degrees: Boolean = true) =
        Calculator.format(Calculator.evaluate(expr, degrees))

    @Test fun basicArithmetic() {
        assertEquals("19250", type("50×385=").expr)
        assertEquals("1475", type("1250×1.18=").expr)
        assertEquals("0.3", type("0.1+0.2=").expr)
    }

    @Test fun precedence() {
        assertEquals("14", eval("2+3×4"))
        assertEquals("20", eval("(2+3)×4"))
        assertEquals("−4", eval("−2^2"))
        assertEquals("0.5", eval("2^−1"))
        assertEquals("512", eval("2^3^2"))
    }

    @Test fun implicitMultiplicationAndConstants() {
        assertEquals("6.28318530718", eval("2π"))
        assertEquals("10", eval("2(5)"))
        assertEquals("2.71828182846", eval("e"))
    }

    @Test fun percentFactorialAndRoots() {
        assertEquals("175", eval("70%×250"))
        assertEquals("120", eval("5!"))
        assertEquals("12", eval("√(144)"))
    }

    @Test fun trigUsesDegreesByDefault() {
        assertEquals("0.5", eval("sin(30)"))
        assertEquals("0", eval("sin(180)"))
        assertEquals("30", eval("sin⁻¹(0.5)"))
        assertEquals("1", eval("sin(π÷2)", degrees = false))
    }

    @Test fun logs() {
        assertEquals("3", eval("log(1000)"))
        assertEquals("1", eval("ln(e)"))
    }

    @Test fun openBracketsCloseThemselves() {
        assertEquals("14", eval("(2+3×4"))
        assertEquals("5", eval("√(25"))
        assertEquals("20", type("(2+3)×4=".replace(')', '(')).expr)
    }

    @Test fun parenKeyOpensOrClosesByContext() {
        assertEquals("(2+3)", type("(2+3(").expr)
        assertEquals("(2+(", type("(2+(").expr)
        assertEquals("(2+(3)", type("(2+(3(").expr)
        assertEquals("5(", type("5(").expr)
    }

    @Test fun errors() {
        assertEquals(CalcError.DivideByZero, type("5÷0=").error)
        assertEquals(CalcError.NotReal, Calculator.press(
            Calculator.press(Calculator.press(CalcState(), Key.Function("√")), Key.Operator('−')),
            Key.Digit('1'),
        ).let { Calculator.press(it, Key.Equals) }.error)
        assertEquals(CalcError.NotReal, type("3.5!=").error)
        assertEquals(CalcError.TooLarge, type("171!=").error)
    }

    @Test fun errorKeepsExpressionAndClearsOnNextKey() {
        val s = type("5÷0=")
        assertEquals("5÷0", s.expr)
        assertNull(type("<", s).error)
    }

    @Test fun operatorReplacesOperatorButAllowsNegativeSign() {
        assertEquals("5×", type("5+×").expr)
        assertEquals("5×−", type("5×−").expr)
        assertEquals("5+", type("5×−+").expr)
        assertEquals("", type("×").expr)
        assertEquals("−", type("−").expr)
    }

    @Test fun numberInputRules() {
        assertEquals("7", type("07").expr)
        assertEquals("0.5", type(".5").expr)
        assertEquals("1.5", type("1.5.").expr)
        assertEquals("123456789012345", type("1234567890123456").expr)
    }

    @Test fun afterEqualsOperatorsContinueAndDigitsStartOver() {
        val done = type("2+3=")
        assertTrue(done.fresh)
        assertEquals("2+3", done.prev)
        assertEquals("5×2", type("×2", done).expr)
        assertEquals("9", type("9", done).expr)
        assertEquals("10", type("×2=", done).expr)
    }

    @Test fun inverseKeys() {
        val inv = Calculator.press(CalcState(), Key.ToggleInverse)
        assertEquals("sin⁻¹(", Calculator.press(inv, Key.Function("sin")).expr)
        assertEquals("e^(", Calculator.press(inv, Key.Function("ln")).expr)
        assertEquals("10^(", Calculator.press(inv, Key.Function("log")).expr)
        val nine = type("9", inv)
        assertEquals("9^2", Calculator.press(nine, Key.Function("√")).expr)
    }

    @Test fun backspaceRemovesWholeFunctionName() {
        val s = Calculator.press(type("2+"), Key.Function("sin"))
        assertEquals("2+sin(", s.expr)
        assertEquals("2+", type("<", s).expr)
        val inv = Calculator.press(Calculator.press(CalcState(), Key.ToggleInverse), Key.Function("cos"))
        assertEquals("", type("<", inv).expr)
    }

    @Test fun backspaceAfterResultClears() {
        val s = type("<", type("2+3="))
        assertEquals("", s.expr)
        assertFalse(s.fresh)
    }

    @Test fun historyNewestFirstAndRecall() {
        val s = type("1+1=", type("2×3="))
        assertEquals(listOf(HistoryEntry("1+1", "2"), HistoryEntry("2×3", "6")), s.history)
        val recalled = Calculator.recall(type("9"), s.history[1])
        assertEquals("6", recalled.expr)
        assertTrue(recalled.fresh)
    }

    @Test fun preview() {
        assertEquals("14", Calculator.preview(type("2+3×4")))
        assertNull(Calculator.preview(type("2+")))
        assertNull(Calculator.preview(type("25")))
        assertNull(Calculator.preview(type("2+3=")))
    }

    @Test fun formatting() {
        assertEquals("1E+20", Calculator.format(1e20))
        assertEquals("1.234E+20", Calculator.format(1.234e20))
        assertEquals("1.5E-07", Calculator.format(1.5e-7))
        assertEquals("−5", Calculator.format(-5.0))
        assertEquals("0", Calculator.format(-0.0))
        assertEquals("10000000", Calculator.format(1e7))
        assertNull(Calculator.format(Double.POSITIVE_INFINITY))
    }

    @Test fun resultsInScientificNotationKeepCalculating() {
        val big = type("100000000×100000000=")
        assertEquals("1E+16", big.expr)
        assertEquals("2E+16", type("×2=", big).expr)
    }

    @Test fun indianGrouping() {
        assertEquals("999", Calculator.group("999"))
        assertEquals("1,000", Calculator.group("1000"))
        assertEquals("12,50,000", Calculator.group("1250000"))
        assertEquals("1,23,45,678.125", Calculator.group("12345678.125"))
        assertEquals("50×1,250 + 1E+20", Calculator.group("50×1250 + 1E+20"))
    }
}
