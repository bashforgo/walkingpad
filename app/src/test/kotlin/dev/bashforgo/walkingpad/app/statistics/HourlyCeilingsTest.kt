package dev.bashforgo.walkingpad.app.statistics

import kotlin.test.Test
import kotlin.test.assertEquals

class HourlyCeilingsTest {
    @Test
    fun `keeps a non-default ceiling`() {
        assertEquals(HourlyCeilings(meters = 5000), HourlyCeilings.DEFAULT.withMeters(5000))
        assertEquals(
            HourlyCeilings(numberOfSteps = 7000),
            HourlyCeilings.DEFAULT.withNumberOfSteps(7000),
        )
    }

    @Test
    fun `stores the default value as the default`() {
        val nonDefault = HourlyCeilings(meters = 5000, numberOfSteps = 7000)

        assertEquals(HourlyCeilings(numberOfSteps = 7000), nonDefault.withMeters(4000))
        assertEquals(HourlyCeilings(meters = 5000), nonDefault.withNumberOfSteps(6000))
    }
}
