package app.hidtouchpad.hid

data class PermissionState(
    val name: String,
    val granted: Boolean,
)

data class HidDiagnosticsSnapshot(
    val bluetoothOn: Boolean,
    val permissions: List<PermissionState>,
    val hidProxyConnected: Boolean,
    val registerAppResult: String,
    val appStatusChanged: String,
    val lastErrorCode: String,
    val lastErrorReason: String,
    val lastErrorTimestamp: String,
    val savedHostName: String,
    val savedHostAddress: String,
    val hostBondState: String,
    val hostConnectionState: String,
    val appVersion: String,
    val androidVersion: String,
    val failure: HidFailure?,
    val transitionLog: List<String> = emptyList(),
    val registered: Boolean = false,
    val lastSendReport: String = "none",
    val failedRegisterAttempts: Int = 0,
) {
    fun asPlainText(): String = buildString {
        appendLine("HID Touchpad diagnostics")
        appendLine("App version: $appVersion")
        appendLine("Android: $androidVersion")
        appendLine("Bluetooth: ${if (bluetoothOn) "on" else "off"}")
        permissions.forEach { permission ->
            appendLine("${permission.name}: ${if (permission.granted) "granted" else "denied"}")
        }
        appendLine("HID proxy connected: ${if (hidProxyConnected) "yes" else "no"}")
        appendLine("registerApp: $registerAppResult")
        appendLine("onAppStatusChanged: $appStatusChanged")
        appendLine("Last error: $lastErrorCode")
        appendLine("Last reason: $lastErrorReason")
        appendLine("Last error time: $lastErrorTimestamp")
        appendLine("Saved host: $savedHostName")
        appendLine("Saved address: $savedHostAddress")
        appendLine("Host bond state: $hostBondState")
        appendLine("Host connection: $hostConnectionState")
        appendLine("Registered: ${if (registered) "yes" else "no"}")
        appendLine("Last sendReport: $lastSendReport")
        appendLine()
        appendLine("Recent state changes:")
        if (transitionLog.isEmpty()) {
            appendLine("(none)")
        } else {
            transitionLog.forEach { appendLine(it) }
        }
        appendLine()
        appendLine("What to try:")
        recoverySteps().forEachIndexed { index, step ->
            appendLine("${index + 1}. $step")
        }
    }

    fun recoverySteps(): List<String> {
        val steps = mutableListOf<String>()
        val denied = permissions.filterNot { it.granted }
        when {
            !bluetoothOn || failure == HidFailure.BLUETOOTH_OFF -> {
                steps += "Turn Bluetooth on. If it is already on, turn Bluetooth off and on."
            }
            denied.isNotEmpty() || failure == HidFailure.PERMISSION_MISSING -> {
                steps += "Grant Nearby devices permission. Tap Open app permissions, then allow Nearby devices."
            }
            failure == HidFailure.REGISTRATION_REFUSED ||
                registerAppResult == "false" ||
                !hidProxyConnected && bluetoothOn -> {
                steps += "Another app may hold Bluetooth keyboard/mouse mode: force stop other remote/touchpad apps."
                steps += "Turn Bluetooth off and on."
                if (registrationRejectedRepeatedly()) {
                    steps += REPEATED_REJECT_REBOOT_STEP
                }
                steps += "On Windows: Settings > Bluetooth & devices > remove Pixel, then pair again."
            }
            failure == HidFailure.REGISTRATION_STOPPED ||
                failure == HidFailure.REGISTRATION_REJECTED ||
                failure == HidFailure.REGISTRATION_TIMEOUT ||
                appStatusChanged == "registered=false" -> {
                steps += "Another app may hold Bluetooth keyboard/mouse mode: force stop other remote/touchpad apps."
                steps += "Turn Bluetooth off and on."
                if (registrationRejectedRepeatedly()) {
                    steps += REPEATED_REJECT_REBOOT_STEP
                }
                steps += "On Windows: Settings > Bluetooth & devices > remove Pixel, then pair again."
            }
            registered && hostConnectionState == "connected" -> {
                steps += "The phone is registered and the laptop is connected. Tap Test mouse. If the pointer still does not move, remove the phone on Windows and pair again so Windows reloads the HID descriptor."
            }
            failure == HidFailure.PROXY_UNAVAILABLE || failure == HidFailure.PROXY_NOT_CONNECTED -> {
                steps += "Turn Bluetooth off and on, then tap Retry."
            }
            failure == HidFailure.CONNECT_REJECTED || hostConnectionState == "disconnected" -> {
                steps += "On Windows: Settings > Bluetooth & devices > remove Pixel, then pair again."
                steps += "Keep the laptop awake and tap Retry."
            }
            else -> {
                steps += "Tap Retry. If the red or amber status stays, turn Bluetooth off and on."
            }
        }
        if (steps.none { it.startsWith("Tap Retry") }) {
            steps += "Then tap Retry."
        }
        return steps
    }

    private fun registrationRejectedRepeatedly(): Boolean {
        return failure == HidFailure.REGISTRATION_STOPPED || failedRegisterAttempts >= 2
    }

    companion object {
        const val REPEATED_REJECT_REBOOT_STEP =
            "Uninstall other Bluetooth remote/touchpad/keyboard apps, then restart the phone"
    }
}
