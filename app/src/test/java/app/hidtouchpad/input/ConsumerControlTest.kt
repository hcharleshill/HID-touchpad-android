package app.hidtouchpad.input

import app.hidtouchpad.hid.HidDescriptors
import app.hidtouchpad.hid.HidReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsumerControlTest {
    @Test
    fun mediaUsagesMatchHidConsumerPage() {
        assertEquals(0xCD, ConsumerControl.PLAY_PAUSE)
        assertEquals(0xB5, ConsumerControl.NEXT_TRACK)
        assertEquals(0xB6, ConsumerControl.PREVIOUS_TRACK)
        assertEquals(0xB7, ConsumerControl.STOP)
        assertEquals(0xE9, ConsumerControl.VOLUME_UP)
        assertEquals(0xEA, ConsumerControl.VOLUME_DOWN)
        assertEquals(0xE2, ConsumerControl.MUTE)
    }

    @Test
    fun consumerReportIsLittleEndianUsage() {
        val report = HidReports.consumer(ConsumerControl.PLAY_PAUSE)
        assertEquals(2, report.size)
        assertEquals(0xCD, report[0].toInt() and 0xFF)
        assertEquals(0x00, report[1].toInt() and 0xFF)
        assertEquals(0, HidReports.consumerRelease()[0].toInt())
        assertEquals(0, HidReports.consumerRelease()[1].toInt())
    }

    @Test
    fun descriptorKeepsMouseAndKeyboardAndAddsConsumerReport() {
        val descriptor = HidDescriptors.DESCRIPTOR
        assertTrue(containsReportId(descriptor, HidDescriptors.REPORT_ID_KEYBOARD))
        assertTrue(containsReportId(descriptor, HidDescriptors.REPORT_ID_MOUSE))
        assertTrue(containsReportId(descriptor, HidDescriptors.REPORT_ID_CONSUMER))
        assertTrue(containsSequence(descriptor, byteArrayOf(0x05, 0x0C, 0x09, 0x01)))
        assertEquals(5, HidReports.mouse(0, 0, 0).size)
        assertEquals(8, HidReports.keyboardRelease().size)
    }

    private fun containsReportId(descriptor: ByteArray, reportId: Int): Boolean {
        for (i in 0 until descriptor.size - 1) {
            if (descriptor[i] == 0x85.toByte() && descriptor[i + 1] == reportId.toByte()) {
                return true
            }
        }
        return false
    }

    private fun containsSequence(haystack: ByteArray, needle: ByteArray): Boolean {
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }
}
