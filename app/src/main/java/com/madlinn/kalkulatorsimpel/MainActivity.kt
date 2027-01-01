package com.madlinn.kalkulatorsimpel

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private val engine = CalculatorEngine()

    private lateinit var tvExpression: AppCompatTextView
    private lateinit var tvResult: AppCompatTextView

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        applySystemBarInsets()

        tvExpression = findViewById(R.id.tvExpression)
        tvResult = findViewById(R.id.tvResult)

        if (savedInstanceState != null) {
            val snapshot = CalculatorEngine.Snapshot(
                currentInput = savedInstanceState.getString(KEY_CURRENT_INPUT, "0"),
                expressionText = savedInstanceState.getString(KEY_EXPRESSION_TEXT, ""),
                firstOperand = savedInstanceState.getString(KEY_FIRST_OPERAND),
                pendingOperator = savedInstanceState.getString(KEY_PENDING_OPERATOR),
                lastOperator = savedInstanceState.getString(KEY_LAST_OPERATOR),
                lastOperand = savedInstanceState.getString(KEY_LAST_OPERAND),
                shouldResetInput = savedInstanceState.getBoolean(KEY_SHOULD_RESET_INPUT, false),
                justEvaluated = savedInstanceState.getBoolean(KEY_JUST_EVALUATED, false),
                errorType = savedInstanceState.getString(
                    KEY_ERROR_TYPE,
                    CalculatorEngine.ErrorType.NONE.name
                )
            )
            render(engine.restore(snapshot))
        } else {
            render(engine.getDisplayState())
        }

        bindButtons()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val snapshot = engine.snapshot()
        outState.putString(KEY_CURRENT_INPUT, snapshot.currentInput)
        outState.putString(KEY_EXPRESSION_TEXT, snapshot.expressionText)
        outState.putString(KEY_FIRST_OPERAND, snapshot.firstOperand)
        outState.putString(KEY_PENDING_OPERATOR, snapshot.pendingOperator)
        outState.putString(KEY_LAST_OPERATOR, snapshot.lastOperator)
        outState.putString(KEY_LAST_OPERAND, snapshot.lastOperand)
        outState.putBoolean(KEY_SHOULD_RESET_INPUT, snapshot.shouldResetInput)
        outState.putBoolean(KEY_JUST_EVALUATED, snapshot.justEvaluated)
        outState.putString(KEY_ERROR_TYPE, snapshot.errorType)
    }

    private fun applySystemBarInsets() {
        val rootView = findViewById<android.view.View>(R.id.rootContainer)
        val baseLeft = rootView.paddingLeft
        val baseTop = rootView.paddingTop
        val baseRight = rootView.paddingRight
        val baseBottom = rootView.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(
                left = baseLeft + bars.left,
                top = baseTop + bars.top,
                right = baseRight + bars.right,
                bottom = baseBottom + bars.bottom
            )
            insets
        }
    }

    private fun bindButtons() {
        val digitButtons = mapOf(
            R.id.btn0 to '0',
            R.id.btn1 to '1',
            R.id.btn2 to '2',
            R.id.btn3 to '3',
            R.id.btn4 to '4',
            R.id.btn5 to '5',
            R.id.btn6 to '6',
            R.id.btn7 to '7',
            R.id.btn8 to '8',
            R.id.btn9 to '9'
        )
        digitButtons.forEach { (id, digit) ->
            findViewById<MaterialButton>(id).setOnClickListener {
                render(engine.onDigit(digit))
            }
        }

        findViewById<MaterialButton>(R.id.btnDecimal).setOnClickListener {
            render(engine.onDecimal())
        }
        findViewById<MaterialButton>(R.id.btnClear).setOnClickListener {
            render(engine.onClear())
        }
        findViewById<MaterialButton>(R.id.btnDelete).setOnClickListener {
            render(engine.onDelete())
        }
        findViewById<MaterialButton>(R.id.btnPercent).setOnClickListener {
            render(engine.onPercent())
        }
        findViewById<MaterialButton>(R.id.btnSign).setOnClickListener {
            render(engine.onToggleSign())
        }
        findViewById<MaterialButton>(R.id.btnAdd).setOnClickListener {
            render(engine.onOperator(CalculatorEngine.Operator.ADD))
        }
        findViewById<MaterialButton>(R.id.btnSubtract).setOnClickListener {
            render(engine.onOperator(CalculatorEngine.Operator.SUBTRACT))
        }
        findViewById<MaterialButton>(R.id.btnMultiply).setOnClickListener {
            render(engine.onOperator(CalculatorEngine.Operator.MULTIPLY))
        }
        findViewById<MaterialButton>(R.id.btnDivide).setOnClickListener {
            render(engine.onOperator(CalculatorEngine.Operator.DIVIDE))
        }
        findViewById<MaterialButton>(R.id.btnEquals).setOnClickListener {
            render(engine.onEquals())
        }
    }

    private fun render(state: CalculatorEngine.DisplayState) {
        tvExpression.text = state.expression

        when (state.error) {
            CalculatorEngine.ErrorType.DIVIDE_BY_ZERO -> {
                tvResult.setTextColor(ContextCompat.getColor(this, R.color.calc_error_text))
                tvResult.text = getString(R.string.error_divide_by_zero)
            }
            CalculatorEngine.ErrorType.INVALID -> {
                tvResult.setTextColor(ContextCompat.getColor(this, R.color.calc_error_text))
                tvResult.text = getString(R.string.error_invalid_operation)
            }
            CalculatorEngine.ErrorType.NONE -> {
                tvResult.setTextColor(ContextCompat.getColor(this, R.color.calc_result_text))
                tvResult.text = state.value
            }
        }
    }

    companion object {
        private const val KEY_CURRENT_INPUT = "state_current_input"
        private const val KEY_EXPRESSION_TEXT = "state_expression_text"
        private const val KEY_FIRST_OPERAND = "state_first_operand"
        private const val KEY_PENDING_OPERATOR = "state_pending_operator"
        private const val KEY_LAST_OPERATOR = "state_last_operator"
        private const val KEY_LAST_OPERAND = "state_last_operand"
        private const val KEY_SHOULD_RESET_INPUT = "state_should_reset_input"
        private const val KEY_JUST_EVALUATED = "state_just_evaluated"
        private const val KEY_ERROR_TYPE = "state_error_type"
    }
}
