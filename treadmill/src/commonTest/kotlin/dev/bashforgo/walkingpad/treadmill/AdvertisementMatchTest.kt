package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Bluetooth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AdvertisementMatchTest {
    private val fe00 = Bluetooth.BaseUuid + 0xfe00
    private val fee7 = Bluetooth.BaseUuid + 0xfee7

    @Test
    fun singleServiceIsLikely() {
        assertEquals(AdvertisementMatch.LIKELY, matchAdvertisement(null, listOf(fe00)))
        assertEquals(AdvertisementMatch.LIKELY, matchAdvertisement("anything", listOf(fee7)))
    }

    @Test
    fun treadmillNameWithoutServiceIsPossible() {
        assertEquals(AdvertisementMatch.POSSIBLE, matchAdvertisement("KS-ST-A1P", emptyList()))
        assertEquals(AdvertisementMatch.POSSIBLE, matchAdvertisement("WalkingPad", emptyList()))
        assertEquals(AdvertisementMatch.POSSIBLE, matchAdvertisement("my DynaMax", emptyList()))
    }

    @Test
    fun otherStackServicesAreRejected() {
        for (shortUuid in listOf(0x1234L, 0x0001_1234L, 0x0002_1234L, 0x1826L, 0xfdf0L)) {
            val service = Bluetooth.BaseUuid + shortUuid
            assertNull(matchAdvertisement("WalkingPad", listOf(fe00, service)), "$service")
        }
    }

    @Test
    fun nonTreadmillNamesAreRejected() {
        assertNull(matchAdvertisement("KS-H1", listOf(fe00)))
        assertNull(matchAdvertisement("KS-Dumbell 2", listOf(fe00)))
        assertNull(matchAdvertisement("HM-J-01", emptyList()))
    }

    @Test
    fun nonTreadmillNameFragmentsAreCaseSensitive() {
        assertEquals(AdvertisementMatch.POSSIBLE, matchAdvertisement("ks-h1", emptyList()))
    }

    @Test
    fun unrelatedDevicesAreRejected() {
        assertNull(matchAdvertisement(null, emptyList()))
        assertNull(matchAdvertisement("Headphones", listOf(Bluetooth.BaseUuid + 0x180a)))
    }
}
