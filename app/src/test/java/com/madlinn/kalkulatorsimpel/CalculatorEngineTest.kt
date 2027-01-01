package com.madlinn.kalkulatorsimpel

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CalculatorEngineTest {

    private lateinit var engine: CalculatorEngine

    @Before
    fun setUp() {
        engine = CalculatorEngine()
    }

    private fun enterNumber(text: String) {
        text.forEach { ch ->
            when (ch) {
                '.' -> engine.onDecimal()
                '-' -> engine.onToggleSign()
                else -> engine.onDigit(ch)
            }
        }
    }

    @Test
    fun addition_formatsWholeNumberWithoutDecimalZero() {
        enterNumber("12")
        engine.onOperator(CalculatorEngine.Operator.ADD)
        enterNumber("8")
        val state = engine.onEquals()

        assertEquals("20", state.value)
        assertEquals("12 + 8 =", state.expression)
        assertEquals(CalculatorEngine.ErrorType.NONE, state.error)
    }

    @Test
    fun decimalAddition_avoidsFloatingPointArtifact() {
        enterNumber("0.1")
        engine.onOperator(CalculatorEngine.Operator.ADD)
        enterNumber("0.2")
        val state = engine.onEquals()

        assertEquals("0.3", state.value)
        assertEquals(CalculatorEngine.ErrorType.NONE, state.error)
    }

    @Test
    fun subtraction_multiply_divide_workAccurately() {
        enterNumber("10")
        engine.onOperator(CalculatorEngine.Operator.SUBTRACT)
        enterNumber("3.5")
        assertEquals("6.5", engine.onEquals().value)

        engine.onClear()
        enterNumber("7")
        engine.onOperator(CalculatorEngine.Operator.MULTIPLY)
        enterNumber("6")
        assertEquals("42", engine.onEquals().value)

        engine.onClear()
        enterNumber("9")
        engine.onOperator(CalculatorEngine.Operator.DIVIDE)
        enterNumber("2")
        assertEquals("4.5", engine.onEquals().value)
    }

    @Test
    fun divisionByZero_returnsSafeErrorAndRecoversOnNewDigit() {
        enterNumber("8")
        engine.onOperator(CalculatorEngine.Operator.DIVIDE)
        enterNumber("0")
        val errState = engine.onEquals()

        assertEquals(CalculatorEngine.ErrorType.DIVIDE_BY_ZERO, errState.error)
        assertEquals("8 ÷ 0 =", errState.expression)

        val recovered = engine.onDigit('5')
        assertEquals(CalculatorEngine.ErrorType.NONE, recovered.error)
        assertEquals("5", recovered.value)
        assertEquals("", recovered.expression)
    }

    @Test
    fun preventsMultipleDecimalPoints() {
        enterNumber("1.2.3.4")
        assertEquals("1.234", engine.getDisplayState().value)
    }

    @Test
    fun percent_handlesStandaloneAndRelativeAddition() {
        enterNumber("50")
        assertEquals("0.5", engine.onPercent().value)

        engine.onClear()
        enterNumber("200")
        engine.onOperator(CalculatorEngine.Operator.ADD)
        enterNumber("10")
        assertEquals("20", engine.onPercent().value)
        assertEquals("220", engine.onEquals().value)
    }

    @Test
    fun toggleSign_andDelete_handleEdgeCases() {
        assertEquals("0", engine.onToggleSign().value)

        enterNumber("45")
        assertEquals("-45", engine.onToggleSign().value)
        assertEquals("-4", engine.onDelete().value)
        assertEquals("0", engine.onDelete().value)
    }

    @Test
    fun operatorReplacement_andRepeatedEqualsWork() {
        enterNumber("5")
        engine.onOperator(CalculatorEngine.Operator.ADD)
        val replaced = engine.onOperator(CalculatorEngine.Operator.MULTIPLY)
        assertEquals("5 ×", replaced.expression)

        enterNumber("3")
        assertEquals("15", engine.onEquals().value)
        assertEquals("45", engine.onEquals().value)
    }

    @Test
    fun snapshotAndRestore_preservesPendingCalculation() {
        enterNumber("12")
        engine.onOperator(CalculatorEngine.Operator.ADD)
        enterNumber("7")
        val saved = engine.snapshot()

        val restoredEngine = CalculatorEngine()
        restoredEngine.restore(saved)
        val result = restoredEngine.onEquals()

        assertEquals("19", result.value)
        assertEquals("12 + 7 =", result.expression)
    }
}
