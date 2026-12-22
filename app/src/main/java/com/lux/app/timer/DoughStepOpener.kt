package com.lux.app.timer

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A ringing notification asks the app to open one Dough Maker step.
 * MainActivity writes the step number. The Dough Maker page opens the step sheet, then clears it.
 */
@Singleton
class DoughStepOpener @Inject constructor() {

    private val _requestedStep = MutableStateFlow<Int?>(null)
    val requestedStep: StateFlow<Int?> = _requestedStep.asStateFlow()

    fun request(stepNumber: Int) {
        if (stepNumber > 0) _requestedStep.value = stepNumber
    }

    fun consume() {
        _requestedStep.value = null
    }

    companion object {
        const val EXTRA_STEP = "com.lux.app.extra.DOUGH_STEP"
    }
}
