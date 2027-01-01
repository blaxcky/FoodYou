package com.maksimowiczm.foodyou.app.ui.home.meals.card

import com.maksimowiczm.foodyou.common.domain.measurement.Measurement
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickCaptureStateTest {
    @Test
    fun weighedAmountsStepToRoundValues() {
        fun up(value: Double) = Measurement.Gram(value).stepUp()
        fun down(value: Double) = Measurement.Gram(value).stepDown()

        assertEquals(Measurement.Gram(15.0), up(10.0))
        assertEquals(Measurement.Gram(40.0), up(37.0))
        assertEquals(Measurement.Gram(60.0), up(50.0))
        assertEquals(Measurement.Gram(210.0), up(200.0))
        assertEquals(Measurement.Gram(5.0), down(10.0))
        assertEquals(Measurement.Gram(35.0), down(37.0))
        assertEquals(Measurement.Gram(45.0), down(50.0))
        assertEquals(Measurement.Gram(50.0), down(60.0))
        assertEquals(null, down(5.0))
        assertEquals(null, down(3.0))
        assertEquals(Measurement.Milliliter(15.0), Measurement.Milliliter(10.0).stepUp())
    }

    @Test
    fun countedAmountsStepByOneDownToAHalf() {
        fun up(value: Double) = Measurement.Serving(value).stepUp()
        fun down(value: Double) = Measurement.Serving(value).stepDown()

        assertEquals(Measurement.Serving(1.0), up(0.5))
        assertEquals(Measurement.Serving(2.0), up(1.0))
        assertEquals(Measurement.Serving(2.0), up(1.5))
        assertEquals(Measurement.Serving(1.0), down(2.0))
        assertEquals(Measurement.Serving(1.0), down(1.5))
        assertEquals(Measurement.Serving(0.5), down(1.0))
        assertEquals(null, down(0.5))
        assertEquals(Measurement.Package(2.0), Measurement.Package(1.0).stepUp())
    }
}
