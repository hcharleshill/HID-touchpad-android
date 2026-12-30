package app.hidtouchpad.hid

/**
 * The status dot is green only when this app holds HID registration and the
 * laptop HID link is connected. A host connection callback alone is not enough.
 */
object HidLinkStatus {
    fun displayStatus(
        registered: Boolean,
        hostConnected: Boolean,
        hostConnecting: Boolean,
    ): HidController.Status {
        if (registered && hostConnected) return HidController.Status.CONNECTED
        if (hostConnecting || registered || hostConnected) return HidController.Status.CONNECTING
        return HidController.Status.DISCONNECTED
    }

    fun canSendReports(registered: Boolean, hostConnected: Boolean): Boolean {
        return registered && hostConnected
    }
}
