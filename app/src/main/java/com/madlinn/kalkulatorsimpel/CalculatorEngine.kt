package com.madlinn.kalkulatorsimpel

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Mesin kalkulasi murni (tanpa ketergantungan Android) untuk operasi aritmatika dasar
 * menggunakan BigDecimal agar hasil desimal akurat dan bebas bug floating-point.
 */
class CalculatorEngine {

    enum class Operator(val symbol: String) {
        ADD("+"),
        SUBTRACT("−"),
        MULTIPLY("×"),
        DIVIDE("÷")
    }

    data class DisplayState(
        val expression: String,
        val value: String,
        val error: ErrorType = ErrorType.NONE
    )

    enum class ErrorType {
        NONE,
        DIVIDE_BY_ZERO,
        INVALID
    }

    data class Snapshot(
        val currentInput: String,
        val expressionText: String,
        val firstOperand: String?,
        val pendingOperator: String?,
        val lastOperator: String?,
        val lastOperand: String?,
        val shouldResetInput: Boolean,
        val justEvaluated: Boolean,
        val errorType: String
    )

    private var currentInput: String = "0"
    private var expressionText: String = ""
    private var firstOperand: BigDecimal? = null
    private var pendingOperator: Operator? = null
    private var lastOperator: Operator? = null
    private var lastOperand: BigDecimal? = null
    private var shouldResetInput: Boolean = false
    private var justEvaluated: Boolean = false
    private var errorType: ErrorType = ErrorType.NONE

    fun getDisplayState(): DisplayState {
        return DisplayState(
            expression = expressionText,
            value = currentInput,
            error = errorType
        )
    }

    fun onDigit(digit: Char): DisplayState {
        if (digit !in '0'..'9') return getDisplayState()

        if (errorType != ErrorType.NONE) {
            clearAll()
        }

        if (shouldResetInput) {
            if (justEvaluated) {
                expressionText = ""
                firstOperand = null
                pendingOperator = null
                lastOperator = null
                lastOperand = null
                justEvaluated = false
            }
            currentInput = digit.toString()
            shouldResetInput = false
            return getDisplayState()
        }

        if (countDigits(currentInput) >= MAX_INPUT_DIGITS) {
            return getDisplayState()
        }

        currentInput = when {
            currentInput == "0" -> digit.toString()
            currentInput == "-0" -> "-$digit"
            else -> currentInput + digit
        }
        return getDisplayState()
    }

    fun onDecimal(): DisplayState {
        if (errorType != ErrorType.NONE) {
            clearAll()
        }

        if (shouldResetInput) {
            if (justEvaluated) {
                expressionText = ""
                firstOperand = null
                pendingOperator = null
                lastOperator = null
                lastOperand = null
                justEvaluated = false
            }
            currentInput = "0."
            shouldResetInput = false
            return getDisplayState()
        }

        if (!currentInput.contains('.')) {
            currentInput += "."
        }
        return getDisplayState()
    }

    fun onOperator(operator: Operator): DisplayState {
        if (errorType != ErrorType.NONE) {
            return getDisplayState()
        }

        val currentNumber = parseCurrentInput() ?: return setError(ErrorType.INVALID)

        if (pendingOperator != null && !shouldResetInput) {
            val left = firstOperand ?: currentNumber
            val result = compute(left, currentNumber, pendingOperator!!)
                ?: return getDisplayState()
            firstOperand = result
            currentInput = formatNumber(result)
        } else {
            firstOperand = currentNumber
        }

        pendingOperator = operator
        lastOperator = null
        lastOperand = null
        shouldResetInput = true
        justEvaluated = false
        expressionText = "${formatNumber(firstOperand!!)} ${operator.symbol}"
        return getDisplayState()
    }

    fun onEquals(): DisplayState {
        if (errorType != ErrorType.NONE) {
            return getDisplayState()
        }

        val activeOperator = pendingOperator
        if (activeOperator != null && firstOperand != null) {
            val right = parseCurrentInput() ?: return setError(ErrorType.INVALID)
            val left = firstOperand!!
            val expression = "${formatNumber(left)} ${activeOperator.symbol} ${formatNumber(right)} ="
            val result = compute(left, right, activeOperator) ?: return getDisplayState(expression)

            currentInput = formatNumber(result)
            expressionText = expression
            firstOperand = result
            lastOperator = activeOperator
            lastOperand = right
            pendingOperator = null
            shouldResetInput = true
            justEvaluated = true
            return getDisplayState()
        }

        // Repeat last operation when pressing '=' consecutively
        if (justEvaluated && lastOperator != null && lastOperand != null) {
            val left = parseCurrentInput() ?: return setError(ErrorType.INVALID)
            val op = lastOperator!!
            val right = lastOperand!!
            val expression = "${formatNumber(left)} ${op.symbol} ${formatNumber(right)} ="
            val result = compute(left, right, op) ?: return getDisplayState(expression)

            currentInput = formatNumber(result)
            expressionText = expression
            firstOperand = result
            shouldResetInput = true
            justEvaluated = true
            return getDisplayState()
        }

        val currentNumber = parseCurrentInput() ?: return setError(ErrorType.INVALID)
        val formatted = formatNumber(currentNumber)
        expressionText = "$formatted ="
        currentInput = formatted
        shouldResetInput = true
        justEvaluated = true
        return getDisplayState()
    }

    fun onPercent(): DisplayState {
        if (errorType != ErrorType.NONE) {
            return getDisplayState()
        }

        val currentNumber = parseCurrentInput() ?: return setError(ErrorType.INVALID)
        val percentValue = when (pendingOperator) {
            Operator.ADD, Operator.SUBTRACT -> {
                val base = firstOperand ?: BigDecimal.ZERO
                base.multiply(currentNumber, MATH_CONTEXT)
                    .divide(HUNDRED, MATH_CONTEXT)
            }
            else -> currentNumber.divide(HUNDRED, MATH_CONTEXT)
        }

        currentInput = formatNumber(percentValue)
        if (justEvaluated) {
            expressionText = ""
            justEvaluated = false
        }
        shouldResetInput = false
        return getDisplayState()
    }

    fun onToggleSign(): DisplayState {
        if (errorType != ErrorType.NONE) {
            clearAll()
            return getDisplayState()
        }

        val currentNumber = parseCurrentInput() ?: return getDisplayState()
        if (currentNumber.compareTo(BigDecimal.ZERO) == 0 && !currentInput.endsWith('.')) {
            currentInput = "0"
            return getDisplayState()
        }

        currentInput = if (currentInput.startsWith("-")) {
            currentInput.substring(1)
        } else {
            "-$currentInput"
        }

        if (justEvaluated) {
            firstOperand = parseCurrentInput()
            expressionText = ""
            justEvaluated = false
            shouldResetInput = false
        }
        return getDisplayState()
    }

    fun onDelete(): DisplayState {
        if (errorType != ErrorType.NONE) {
            clearAll()
            return getDisplayState()
        }

        if (justEvaluated) {
            expressionText = ""
            justEvaluated = false
            shouldResetInput = false
        } else if (shouldResetInput) {
            return getDisplayState()
        }

        currentInput = when {
            currentInput.length <= 1 -> "0"
            currentInput.length == 2 && currentInput.startsWith("-") -> "0"
            else -> {
                val trimmed = currentInput.dropLast(1)
                if (trimmed == "-" || trimmed == "-0") "0" else trimmed
            }
        }
        return getDisplayState()
    }

    fun onClear(): DisplayState {
        clearAll()
        return getDisplayState()
    }

    fun snapshot(): Snapshot {
        return Snapshot(
            currentInput = currentInput,
            expressionText = expressionText,
            firstOperand = firstOperand?.toPlainString(),
            pendingOperator = pendingOperator?.name,
            lastOperator = lastOperator?.name,
            lastOperand = lastOperand?.toPlainString(),
            shouldResetInput = shouldResetInput,
            justEvaluated = justEvaluated,
            errorType = errorType.name
        )
    }

    fun restore(snapshot: Snapshot): DisplayState {
        currentInput = snapshot.currentInput
        expressionText = snapshot.expressionText
        firstOperand = snapshot.firstOperand?.toBigDecimalOrNull()
        pendingOperator = snapshot.pendingOperator?.let { runCatching { Operator.valueOf(it) }.getOrNull() }
        lastOperator = snapshot.lastOperator?.let { runCatching { Operator.valueOf(it) }.getOrNull() }
        lastOperand = snapshot.lastOperand?.toBigDecimalOrNull()
        shouldResetInput = snapshot.shouldResetInput
        justEvaluated = snapshot.justEvaluated
        errorType = runCatching { ErrorType.valueOf(snapshot.errorType) }.getOrDefault(ErrorType.NONE)
        return getDisplayState()
    }

    private fun clearAll() {
        currentInput = "0"
        expressionText = ""
        firstOperand = null
        pendingOperator = null
        lastOperator = null
        lastOperand = null
        shouldResetInput = false
        justEvaluated = false
        errorType = ErrorType.NONE
    }

    private fun parseCurrentInput(): BigDecimal? {
        val normalized = if (currentInput.endsWith(".")) {
            currentInput.dropLast(1)
        } else {
            currentInput
        }
        return normalized.toBigDecimalOrNull()
    }

    private fun compute(left: BigDecimal, right: BigDecimal, operator: Operator): BigDecimal? {
        return try {
            when (operator) {
                Operator.ADD -> left.add(right, MATH_CONTEXT)
                Operator.SUBTRACT -> left.subtract(right, MATH_CONTEXT)
                Operator.MULTIPLY -> left.multiply(right, MATH_CONTEXT)
                Operator.DIVIDE -> {
                    if (right.compareTo(BigDecimal.ZERO) == 0) {
                        setError(ErrorType.DIVIDE_BY_ZERO)
                        null
                    } else {
                        left.divide(right, MATH_CONTEXT)
                    }
                }
            }
        } catch (_: ArithmeticException) {
            setError(ErrorType.INVALID)
            null
        }
    }

    private fun setError(type: ErrorType, expressionOverride: String? = null): DisplayState {
        errorType = type
        if (expressionOverride != null) {
            expressionText = expressionOverride
        }
        firstOperand = null
        pendingOperator = null
        lastOperator = null
        lastOperand = null
        shouldResetInput = true
        justEvaluated = false
        return getDisplayState()
    }

    private fun getDisplayState(expressionOverride: String): DisplayState {
        expressionText = expressionOverride
        return getDisplayState()
    }

    private fun countDigits(text: String): Int {
        return text.count { it in '0'..'9' }
    }

    companion object {
        private const val MAX_INPUT_DIGITS = 15
        private const val MAX_PLAIN_DIGITS = 16
        private val HUNDRED = BigDecimal("100")
        private val MATH_CONTEXT = MathContext(16, RoundingMode.HALF_UP)

        fun formatNumber(value: BigDecimal): String {
            if (value.compareTo(BigDecimal.ZERO) == 0) {
                return "0"
            }

            val stripped = value.stripTrailingZeros()
            val plain = stripped.toPlainString()
            val digitCount = plain.count { it in '0'..'9' }

            return if (digitCount <= MAX_PLAIN_DIGITS && plain.length <= 20) {
                plain
            } else {
                stripped.round(MathContext(10, RoundingMode.HALF_UP))
                    .stripTrailingZeros()
                    .toString()
            }
        }
    }
}
