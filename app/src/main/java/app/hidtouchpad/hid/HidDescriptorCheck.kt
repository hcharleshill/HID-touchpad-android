package app.hidtouchpad.hid

/**
 * Minimal HID report-descriptor walker used to keep report IDs and payload
 * sizes aligned with [HidReports].
 */
object HidDescriptorCheck {
    data class ReportLayout(
        val reportId: Int,
        val inputBits: Int,
        val outputBits: Int,
    ) {
        val inputBytes: Int get() = (inputBits + 7) / 8
        val outputBytes: Int get() = (outputBits + 7) / 8
    }

    data class Result(
        val balancedCollections: Boolean,
        val reports: Map<Int, ReportLayout>,
        val errors: List<String>,
    ) {
        val valid: Boolean get() = balancedCollections && errors.isEmpty()
    }

    fun inspect(descriptor: ByteArray = HidDescriptors.DESCRIPTOR): Result {
        val errors = mutableListOf<String>()
        val inputBits = mutableMapOf<Int, Int>()
        val outputBits = mutableMapOf<Int, Int>()
        var collectionDepth = 0
        var reportId = 0
        var reportSize = 0
        var reportCount = 0
        var index = 0

        while (index < descriptor.size) {
            val prefix = descriptor[index].toInt() and 0xFF
            if (prefix == 0xFE) {
                errors += "Long HID items are not used in this descriptor"
                break
            }
            val sizeCode = prefix and 0x03
            val size = when (sizeCode) {
                0 -> 0
                1 -> 1
                2 -> 2
                else -> 4
            }
            val type = (prefix shr 2) and 0x03
            val tag = (prefix shr 4) and 0x0F
            if (index + 1 + size > descriptor.size) {
                errors += "Truncated HID item at offset $index"
                break
            }
            var data = 0
            for (offset in 0 until size) {
                data = data or ((descriptor[index + 1 + offset].toInt() and 0xFF) shl (8 * offset))
            }
            index += 1 + size

            when (type) {
                0 -> when (tag) {
                    0x0A -> collectionDepth++
                    0x0C -> {
                        collectionDepth--
                        if (collectionDepth < 0) {
                            errors += "Collection end without a matching start"
                            collectionDepth = 0
                        }
                    }
                    0x08 -> inputBits[reportId] = (inputBits[reportId] ?: 0) + reportSize * reportCount
                    0x09 -> outputBits[reportId] = (outputBits[reportId] ?: 0) + reportSize * reportCount
                }
                1 -> when (tag) {
                    0x07 -> reportSize = data
                    0x08 -> reportId = data
                    0x09 -> reportCount = data
                }
            }
        }

        if (collectionDepth != 0) {
            errors += "Unbalanced HID collections"
        }

        val ids = (inputBits.keys + outputBits.keys).toSortedSet()
        val reports = ids.associateWith { id ->
            ReportLayout(
                reportId = id,
                inputBits = inputBits[id] ?: 0,
                outputBits = outputBits[id] ?: 0,
            )
        }
        return Result(
            balancedCollections = collectionDepth == 0 && errors.none { it.startsWith("Collection") },
            reports = reports,
            errors = errors,
        )
    }

    /**
     * Same well-formedness walk Android's Bluetooth stack uses before it
     * accepts a HID Device report descriptor.
     */
    /**
     * Keyboard modifiers are usages 0xE0..0xE7. Left GUI (Windows key) is 0xE3,
     * which is bit 3 of the modifier byte (0x08).
     */
    fun keyboardSupportsLeftGui(descriptor: ByteArray = HidDescriptors.DESCRIPTOR): Boolean {
        var index = 0
        var usagePage = 0
        var modifierMin = -1
        var modifierMax = -1
        var sawKeyboard = false
        while (index < descriptor.size) {
            val prefix = descriptor[index].toInt() and 0xFF
            if (prefix == 0xFE) break
            val sizeCode = prefix and 0x03
            val size = when (sizeCode) {
                0 -> 0
                1 -> 1
                2 -> 2
                else -> 4
            }
            val type = (prefix shr 2) and 0x03
            val tag = (prefix shr 4) and 0x0F
            if (index + 1 + size > descriptor.size) return false
            var data = 0
            for (offset in 0 until size) {
                data = data or ((descriptor[index + 1 + offset].toInt() and 0xFF) shl (8 * offset))
            }
            index += 1 + size
            when (type) {
                0 -> if (tag == 0x0C && sawKeyboard) break
                1 -> if (tag == 0x00) usagePage = data
                2 -> when (tag) {
                    0x00 -> if (usagePage == 0x01 && data == 0x06) sawKeyboard = true
                    0x01 -> if (usagePage == 0x07 && modifierMin < 0) modifierMin = data
                    0x02 -> if (usagePage == 0x07 && modifierMax < 0) modifierMax = data
                }
            }
        }
        return sawKeyboard && modifierMin == 0xE0 && modifierMax == 0xE7 && 0xE3 in modifierMin..modifierMax
    }

    fun aospWellFormed(descriptor: ByteArray = HidDescriptors.DESCRIPTOR): Boolean {
        var index = 0
        while (index < descriptor.size) {
            val item = descriptor[index].toInt() and 0xFF
            index++
            if (item == 0xFE) {
                if (index >= descriptor.size) return false
                index += (descriptor[index].toInt() and 0xFF) + 2
            } else {
                index += item and 0x03
            }
        }
        return index == descriptor.size
    }
}
