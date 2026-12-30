package app.hidtouchpad.hid

/**
 * Combined USB HID report descriptor:
 * - keyboard (report 1)
 * - mouse with wheel and AC Pan (report 2)
 * - consumer control / media keys (report 3)
 *
 * Windows binds keyboard and pointer drivers when the Bluetooth HID Device
 * SDP subclass is combo. The consumer collection adds media keys without
 * changing the mouse or keyboard report layouts.
 *
 * Hosts cache the descriptor at pairing time. After upgrading from 1.0.0,
 * re-pair if media buttons do nothing.
 */
object HidDescriptors {
    const val REPORT_ID_KEYBOARD: Int = 1
    const val REPORT_ID_MOUSE: Int = 2
    const val REPORT_ID_CONSUMER: Int = 3

    const val SDP_NAME = "HID Touchpad"
    const val SDP_DESCRIPTION = "Phone touchpad, keyboard, and media remote"
    const val SDP_PROVIDER = "HID Touchpad"

    val DESCRIPTOR: ByteArray = byteArrayOf(
        // Keyboard
        0x05, 0x01, // Usage Page (Generic Desktop)
        0x09, 0x06, // Usage (Keyboard)
        0xA1.toByte(), 0x01, // Collection (Application)
        0x85.toByte(), REPORT_ID_KEYBOARD.toByte(), // Report ID
        0x05, 0x07, // Usage Page (Key Codes)
        0x19, 0xE0.toByte(), // Usage Minimum (224)
        0x29, 0xE7.toByte(), // Usage Maximum (231)
        0x15, 0x00, // Logical Minimum (0)
        0x25, 0x01, // Logical Maximum (1)
        0x75, 0x01, // Report Size (1)
        0x95.toByte(), 0x08, // Report Count (8)
        0x81.toByte(), 0x02, // Input (Data, Variable, Absolute) ; modifiers
        0x95.toByte(), 0x01, // Report Count (1)
        0x75, 0x08, // Report Size (8)
        0x81.toByte(), 0x01, // Input (Constant) ; reserved
        0x95.toByte(), 0x05, // Report Count (5)
        0x75, 0x01, // Report Size (1)
        0x05, 0x08, // Usage Page (LEDs)
        0x19, 0x01, // Usage Minimum (Num Lock)
        0x29, 0x05, // Usage Maximum (Kana)
        0x91.toByte(), 0x02, // Output (Data, Variable, Absolute)
        0x95.toByte(), 0x01, // Report Count (1)
        0x75, 0x03, // Report Size (3)
        0x91.toByte(), 0x01, // Output (Constant) ; padding
        0x95.toByte(), 0x06, // Report Count (6)
        0x75, 0x08, // Report Size (8)
        0x15, 0x00, // Logical Minimum (0)
        0x25, 0x65, // Logical Maximum (101)
        0x05, 0x07, // Usage Page (Key Codes)
        0x19, 0x00, // Usage Minimum (0)
        0x29, 0x65, // Usage Maximum (101)
        0x81.toByte(), 0x00, // Input (Data, Array) ; 6 key slots
        0xC0.toByte(), // End Collection

        // Mouse
        0x05, 0x01, // Usage Page (Generic Desktop)
        0x09, 0x02, // Usage (Mouse)
        0xA1.toByte(), 0x01, // Collection (Application)
        0x85.toByte(), REPORT_ID_MOUSE.toByte(), // Report ID
        0x09, 0x01, // Usage (Pointer)
        0xA1.toByte(), 0x00, // Collection (Physical)
        0x05, 0x09, // Usage Page (Buttons)
        0x19, 0x01, // Usage Minimum (1)
        0x29, 0x03, // Usage Maximum (3)
        0x15, 0x00, // Logical Minimum (0)
        0x25, 0x01, // Logical Maximum (1)
        0x95.toByte(), 0x03, // Report Count (3)
        0x75, 0x01, // Report Size (1)
        0x81.toByte(), 0x02, // Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01, // Report Count (1)
        0x75, 0x05, // Report Size (5)
        0x81.toByte(), 0x01, // Input (Constant) ; padding
        0x05, 0x01, // Usage Page (Generic Desktop)
        0x09, 0x30, // Usage (X)
        0x09, 0x31, // Usage (Y)
        0x15, 0x81.toByte(), // Logical Minimum (-127)
        0x25, 0x7F, // Logical Maximum (127)
        0x75, 0x08, // Report Size (8)
        0x95.toByte(), 0x02, // Report Count (2)
        0x81.toByte(), 0x06, // Input (Data, Variable, Relative)
        0x09, 0x38, // Usage (Wheel)
        0x15, 0x81.toByte(),
        0x25, 0x7F,
        0x75, 0x08,
        0x95.toByte(), 0x01,
        0x81.toByte(), 0x06,
        0x05, 0x0C, // Usage Page (Consumer)
        0x0A, 0x38, 0x02, // Usage (AC Pan)
        0x15, 0x81.toByte(),
        0x25, 0x7F,
        0x75, 0x08,
        0x95.toByte(), 0x01,
        0x81.toByte(), 0x06,
        0xC0.toByte(), // End Physical
        0xC0.toByte(), // End Application

        // Consumer Control (media keys)
        0x05, 0x0C, // Usage Page (Consumer)
        0x09, 0x01, // Usage (Consumer Control)
        0xA1.toByte(), 0x01, // Collection (Application)
        0x85.toByte(), REPORT_ID_CONSUMER.toByte(), // Report ID
        0x15, 0x00, // Logical Minimum (0)
        0x26, 0xFF.toByte(), 0x03, // Logical Maximum (0x03FF)
        0x19, 0x00, // Usage Minimum (0)
        0x2A, 0xFF.toByte(), 0x03, // Usage Maximum (0x03FF)
        0x75, 0x10, // Report Size (16)
        0x95.toByte(), 0x01, // Report Count (1)
        0x81.toByte(), 0x00, // Input (Data, Array)
        0xC0.toByte(), // End Collection
    )
}
