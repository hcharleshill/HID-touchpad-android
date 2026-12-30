package app.hidtouchpad.hid

import org.junit.Assert.assertTrue
import org.junit.Test

class HidDiagnosticsTest {
    @Test
    fun refusedRegistrationSuggestsClosingOtherHidApps() {
        val steps = sample(
            failure = HidFailure.REGISTRATION_REFUSED,
            registerAppResult = "false",
        ).recoverySteps()
        assertTrue(steps.any { it.contains("force stop other remote/touchpad apps") })
        assertTrue(steps.any { it.contains("Turn Bluetooth off and on") })
        assertTrue(steps.any { it.contains("remove Pixel, then pair again") })
    }

    @Test
    fun missingPermissionAsksToGrantNearbyDevices() {
        val steps = sample(
            failure = HidFailure.PERMISSION_MISSING,
            permissions = listOf(PermissionState("BLUETOOTH_CONNECT", false)),
        ).recoverySteps()
        assertTrue(steps.any { it.contains("Grant Nearby devices permission") })
    }

    @Test
    fun bluetoothOffAsksToTurnBluetoothOn() {
        val steps = sample(
            bluetoothOn = false,
            failure = HidFailure.BLUETOOTH_OFF,
        ).recoverySteps()
        assertTrue(steps.any { it.contains("Turn Bluetooth on") })
    }

    @Test
    fun copiedReportIncludesExactRegisterAppResult() {
        val text = sample(registerAppResult = "false").asPlainText()
        assertTrue(text.contains("registerApp: false"))
        assertTrue(text.contains("HID Touchpad diagnostics"))
    }

    @Test
    fun repeatedRegistrationRejectAsksToUninstallOtherAppsAndRestart() {
        val steps = sample(
            failure = HidFailure.REGISTRATION_STOPPED,
            registerAppResult = "false",
            failedRegisterAttempts = 5,
        ).recoverySteps()
        assertTrue(steps.any { it.contains("Uninstall other Bluetooth remote/touchpad/keyboard apps, then restart the phone") })
    }

    @Test
    fun firstRegistrationRefuseDoesNotYetAskForReboot() {
        val steps = sample(
            failure = HidFailure.REGISTRATION_REFUSED,
            registerAppResult = "false",
            failedRegisterAttempts = 1,
        ).recoverySteps()
        assertTrue(steps.none { it.contains("restart the phone") })
    }

    private fun sample(
        bluetoothOn: Boolean = true,
        permissions: List<PermissionState> = listOf(PermissionState("BLUETOOTH_CONNECT", true)),
        registerAppResult: String = "true",
        failure: HidFailure? = null,
        failedRegisterAttempts: Int = 0,
    ) = HidDiagnosticsSnapshot(
        bluetoothOn = bluetoothOn,
        permissions = permissions,
        hidProxyConnected = true,
        registerAppResult = registerAppResult,
        appStatusChanged = "registered=false",
        lastErrorCode = failure?.code ?: "none",
        lastErrorReason = "registerApp returned false",
        lastErrorTimestamp = "2026-12-30 18:00:00",
        savedHostName = "NV-PF5ANHBE",
        savedHostAddress = "00:11:22:33:44:55",
        hostBondState = "paired",
        hostConnectionState = "disconnected",
        appVersion = "1.3.9",
        androidVersion = "Android 16 (API 36)",
        failure = failure,
        failedRegisterAttempts = failedRegisterAttempts,
    )
}
