package com.lux.app.timer

import kotlin.math.abs

/**
 * Timer keys. Dough maker steps use their step number (1..N). Recipe steps use negative keys
 * so they never clash with Dough maker steps: dough steps -101.., pizza steps -201...
 */
object TimerKeys {
    fun recipeDoughStep(stepNumber: Int): Int = -(100 + stepNumber)

    fun recipePizzaStep(stepNumber: Int): Int = -(200 + stepNumber)

    fun displayStep(key: Int): Int = if (key > 0) key else abs(key) % 100
}
