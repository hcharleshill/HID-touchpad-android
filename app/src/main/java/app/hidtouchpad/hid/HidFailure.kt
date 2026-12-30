package app.hidtouchpad.hid

/**
 * User-facing HID registration and connection failures. Codes stay stable so
 * the optional debug line can name the last reason.
 */
enum class HidFailure(
    val code: String,
    val message: String,
) {
    PERMISSION_MISSING(
        "PERMISSION_MISSING",
        "Bluetooth permission missing. Allow Nearby devices (connect and advertise), then tap Retry.",
    ),
    BLUETOOTH_OFF(
        "BLUETOOTH_OFF",
        "Bluetooth is off. Turn Bluetooth on, then tap Retry.",
    ),
    NO_ADAPTER(
        "NO_ADAPTER",
        "This phone has no Bluetooth adapter.",
    ),
    PROXY_UNAVAILABLE(
        "PROXY_UNAVAILABLE",
        "Bluetooth HID Device profile is unavailable on this phone.",
    ),
    PROXY_NOT_CONNECTED(
        "PROXY_NOT_CONNECTED",
        "HID profile is not connected yet. Wait a moment, then tap Retry.",
    ),
    REGISTRATION_REFUSED(
        "REGISTRATION_REFUSED",
        "registerApp returned false. Another app, or a leftover registration from this app, may hold Bluetooth keyboard/mouse mode.",
    ),
    REGISTRATION_REJECTED(
        "REGISTRATION_REJECTED",
        "Bluetooth rejected HID registration. Toggle Bluetooth off and on, then tap Retry.",
    ),
    REGISTRATION_STOPPED(
        "REGISTRATION_STOPPED",
        "HID registration stopped after several rejects. Uninstall other Bluetooth remote/touchpad/keyboard apps, then restart the phone, and tap Retry in Diagnostics.",
    ),
    REGISTRATION_TIMEOUT(
        "REGISTRATION_TIMEOUT",
        "HID registration timed out. Tap Retry, or toggle Bluetooth if it keeps failing.",
    ),
    CONNECT_REJECTED(
        "CONNECT_REJECTED",
        "Connect request was rejected. Tap Retry.",
    ),
    INVALID_HOST(
        "INVALID_HOST",
        "Saved laptop address is invalid. Choose the laptop again.",
    ),
}
