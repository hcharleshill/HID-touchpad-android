package app.hidtouchpad.hid

import app.hidtouchpad.hid.HidReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HidDescriptorCheckTest {
    @Test
    fun descriptorIsBalancedAndUsesReportIdsOneTwoThree() {
        val result = HidDescriptorCheck.inspect()
        assertTrue(result.errors.joinToString(), result.valid)
        assertEquals(setOf(1, 2, 3), result.reports.keys)
        assertEquals(HidDescriptors.REPORT_ID_KEYBOARD, 1)
        assertEquals(HidDescriptors.REPORT_ID_MOUSE, 2)
        assertEquals(HidDescriptors.REPORT_ID_CONSUMER, 3)
    }

    @Test
    fun reportPayloadSizesMatchHidReports() {
        val result = HidDescriptorCheck.inspect()
        assertEquals(8, result.reports.getValue(HidDescriptors.REPORT_ID_KEYBOARD).inputBytes)
        assertEquals(1, result.reports.getValue(HidDescriptors.REPORT_ID_KEYBOARD).outputBytes)
        assertEquals(5, result.reports.getValue(HidDescriptors.REPORT_ID_MOUSE).inputBytes)
        assertEquals(2, result.reports.getValue(HidDescriptors.REPORT_ID_CONSUMER).inputBytes)
        assertEquals(8, HidReports.keyboardRelease().size)
        assertEquals(5, HidReports.mouse(0, 0, 0).size)
        assertEquals(2, HidReports.consumerRelease().size)
    }

    @Test
    fun sdpStringsFitAndroidFiftyByteLimit() {
        assertTrue(HidDescriptors.SDP_NAME.toByteArray().size <= 50)
        assertTrue(HidDescriptors.SDP_DESCRIPTION.toByteArray().size <= 50)
        assertTrue(HidDescriptors.SDP_PROVIDER.toByteArray().size <= 50)
        assertTrue(HidDescriptors.DESCRIPTOR.size < 2048)
    }

    @Test
    fun descriptorPassesAndroidNativeWellFormedCheck() {
        assertTrue(HidDescriptorCheck.aospWellFormed())
    }

    @Test
    fun keyboardDescriptorIncludesLeftGuiModifier() {
        assertTrue(HidDescriptorCheck.keyboardSupportsLeftGui())
    }
}
