package app.hidtouchpad.input

import app.hidtouchpad.hid.HidReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowsShortcutsTest {
    @Test
    fun winLPressReportUsesGuiModifierAndLUsageTogether() {
        val report = HidReports.keyboard(WindowsShortcuts.lock.modifiers, WindowsShortcuts.lock.usage)
        assertEquals(8, report.size)
        assertEquals(0x08, report[0].toInt() and 0xFF)
        assertEquals(0, report[1].toInt() and 0xFF)
        assertEquals(0x0F, report[2].toInt() and 0xFF)
        assertEquals(0x0F, WindowsShortcuts.KEY_L)
        assertEquals(KeyMapper.MOD_LEFT_GUI, WindowsShortcuts.lock.modifiers)
    }

    @Test
    fun ctrlAltDelPressReportUsesBothModifiersAndDeleteTogether() {
        val report = HidReports.keyboard(
            WindowsShortcuts.ctrlAltDel.modifiers,
            WindowsShortcuts.ctrlAltDel.usage,
        )
        assertEquals(0x05, report[0].toInt() and 0xFF)
        assertEquals(0x4C, report[2].toInt() and 0xFF)
        assertEquals(0x05, KeyMapper.MOD_LEFT_CTRL or KeyMapper.MOD_LEFT_ALT)
        assertEquals(0x4C, WindowsShortcuts.KEY_DELETE)
    }

    @Test
    fun releaseReportClearsModifiersAndKeys() {
        val report = HidReports.keyboardRelease()
        assertEquals(8, report.size)
        report.forEach { byte -> assertEquals(0, byte.toInt() and 0xFF) }
    }

    @Test
    fun startSendsGuiModifierWithNoKeyUsage() {
        val report = HidReports.keyboard(WindowsShortcuts.start.modifiers, WindowsShortcuts.start.usage)
        assertEquals(0x08, report[0].toInt() and 0xFF)
        assertEquals(0, report[2].toInt() and 0xFF)
    }

    @Test
    fun everyShortcutFitsTheKeyboardUsageRange() {
        WindowsShortcuts.all.forEach { shortcut ->
            assertTrue(shortcut.id, shortcut.usage in 0..0x65)
            assertTrue(shortcut.id, shortcut.modifiers in 0..0x0F)
        }
        assertEquals(37, WindowsShortcuts.all.size)
    }

    @Test
    fun stickyGuiAndLetterCombineIntoOneWinLReport() {
        val stroke = KeyMapper.strokeFor('l')!!
        val modifiers = KeyMapper.MOD_LEFT_GUI or stroke.modifiers
        val report = HidReports.keyboard(modifiers, stroke.usage)
        assertEquals(0x08, report[0].toInt() and 0xFF)
        assertEquals(0x0F, report[2].toInt() and 0xFF)
    }
}
