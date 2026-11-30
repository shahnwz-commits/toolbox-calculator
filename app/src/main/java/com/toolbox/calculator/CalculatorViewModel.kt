package com.toolbox.calculator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.toolbox.calculator.engine.CalcState
import com.toolbox.calculator.engine.Calculator
import com.toolbox.calculator.engine.HistoryEntry
import com.toolbox.calculator.engine.Key

class CalculatorViewModel : ViewModel() {
    var state by mutableStateOf(CalcState())
        private set

    fun press(key: Key) {
        state = Calculator.press(state, key)
    }

    fun recall(entry: HistoryEntry) {
        state = Calculator.recall(state, entry)
    }

    fun clearHistory() {
        state = state.copy(history = emptyList())
    }
}
