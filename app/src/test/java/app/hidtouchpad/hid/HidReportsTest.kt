package app.hidtouchpad.hid

import org.junit.Assert.assertEquals
import org.junit.Test

class HidReportsTest {
    @Test
    fun mouseReportIsFiveBytesWithButtonsFirstAndSignedAxes() {
        val report = HidReports.mouse(buttons = HidReports.BUTTON_LEFT, dx = -12, dy = 7, wheel = -1, pan = 2)
        assertEquals(5, report.size)
        assertEquals(HidReports.BUTTON_LEFT, report[0].toInt() and 0xFF)
        assertEquals(-12, report[1].toInt())
        assertEquals(7, report[2].toInt())
        assertEquals(-1, report[3].toInt())
        assertEquals(2, report[4].toInt())
        assertEquals(HidDescriptors.REPORT_ID_MOUSE, 2)
    }
}
