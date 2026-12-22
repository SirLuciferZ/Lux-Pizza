package com.lux.app.domain.dough

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoughUnitsTest {

    @Test
    fun sixtyFahrenheitRoundsDownToFifteenCelsiusForUnder() {
        assertEquals(15, DoughUnits.fahrenheitToCelsiusUnder(60.0))
    }

    @Test
    fun gramsConvertToOuncesWithOneDecimalSplit() {
        val flour = DoughUnits.ouncesToPoundsOunces(DoughUnits.gramsToOunces(853.0))
        assertTrue(flour.isPoundsAndOunces)
        assertEquals(1, flour.pounds)
        assertEquals(14.1, flour.ounces, 0.0001)

        val oil = DoughUnits.ouncesToPoundsOunces(DoughUnits.gramsToOunces(28.0))
        assertFalse(oil.isPoundsAndOunces)
        assertEquals(0, oil.pounds)
        assertEquals(1.0, oil.ounces, 0.0001)
    }

    @Test
    fun ounceRoundingCarriesIntoTheNextPound() {
        val result = DoughUnits.ouncesToPoundsOunces(31.96)
        assertTrue(result.isPoundsAndOunces)
        assertEquals(2, result.pounds)
        assertEquals(0.0, result.ounces, 0.0)
    }

    @Test
    fun inchesCanBeConvertedForLaterCentimeterSupport() {
        assertEquals(40.64, DoughUnits.inchesToCentimeters(16), 0.0001)
    }
}
