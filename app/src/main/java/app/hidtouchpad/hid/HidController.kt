package app.hidtouchpad.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.gesture.MotionQuantizer
import app.hidtouchpad.gesture.PointerMath
import app.hidtouchpad.gesture.ScrollAccumulator
import app.hidtouchpad.input.AltTabCycle
import app.hidtouchpad.input.KeyMapper
import app.hidtouchpad.input.TextDiff
import app.hidtouchpad.input.WindowsShortcut
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

class HidController(
    context: Context,
    private val preferences: AppPreferences,
) {
    enum class Status { DISCONNECTED, CONNECTING, CONNECTED }

    fun interface Listener {
        fun onHidStateChanged()
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sendThread = HandlerThread("hid-send").also { it.start() }
    private val sendHandler = Handler(sendThread.looper)
    private val listeners = CopyOnWriteArrayList<Listener>()
    private val reconnectPolicy = ReconnectPolicy()
    private val motion = MotionQuantizer()
    private val verticalScroll = ScrollAccumulator(PIXELS_PER_WHEEL_TICK)
    private val horizontalScroll = ScrollAccumulator(PIXELS_PER_PAN_TICK)
    private val transitionLog = ArrayDeque<String>()

    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager.adapter

    @Volatile var status: Status = Status.DISCONNECTED
        private set
    @Volatile var hostName: String? = preferences.lastHostName
        private set
    @Volatile var lastError: String? = null
        private set
    @Volatile var lastFailure: HidFailure? = null
        private set
    @Volatile var lastDebugReason: String = "idle"
        private set
    @Volatile var hidSupported: Boolean = true
        private set
    @Volatile var registered: Boolean = false
        private set
    @Volatile var lastAppStatusRegistered: Boolean? = null
        private set
    @Volatile var lastErrorAtMs: Long? = null
        private set
    @Volatile var lastSendReport: String = "none"
        private set

    private var hidDevice: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null
    @Volatile private var connectedHost: BluetoothDevice? = null
    @Volatile private var hostConnected = false
    @Volatile private var hostConnecting = false
    private var wantForeground = false
    private var buttons = 0
    private var stickyModifiers = 0
    private var lastTypedText = ""
    private val altTabCycle = AltTabCycle()
    private val altTabReleaseRunnable = Runnable { releaseAltTabIfIdle() }
    private var proxyRequested = false
    private var registrationInFlight = false
    private var clearingStaleRegistration = false
    private var expectingUnregister = false
    private var registrationStopped = false
    private var releasing = false
    private var closingProxy = false
    private var failedRegisterAttempts = 0
    private var lastRegisterAccepted: Boolean? = null
    private var ignoreUnregisterUntilMs = 0L
    private val connecting = AtomicBoolean(false)

    private val reconnectRunnable = Runnable { attemptReconnect() }
    private val registerTimeoutRunnable = Runnable {
        if (!registered && wantForeground && !releasing && !registrationStopped) {
            registrationInFlight = false
            onRegistrationFailed(HidFailure.REGISTRATION_TIMEOUT, "onAppStatusChanged timeout")
        }
    }
    private val continueRegisterRunnable = Runnable {
        expectingUnregister = false
        clearingStaleRegistration = false
        registerAppNow()
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_ON && wantForeground) {
                        logTransition("Bluetooth on; rebinding HID proxy")
                        lastDebugReason = "bluetooth on; rebinding HID proxy"
                        registered = false
                        hostConnected = false
                        connectedHost = null
                        registrationInFlight = false
                        closeProxyQuietly()
                        ensureProxy()
                    } else if (state == BluetoothAdapter.STATE_OFF) {
                        registered = false
                        hostConnected = false
                        connectedHost = null
                        registrationInFlight = false
                        closeProxyQuietly()
                        recordFailure(HidFailure.BLUETOOTH_OFF, "Bluetooth STATE_OFF")
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = deviceFrom(intent)
                    if (device != null && device.address == (connectedHost?.address ?: host?.address)) {
                        hostConnected = false
                        hostConnecting = false
                        connectedHost = null
                        publishLinkStatus()
                        if (wantForeground && registered) scheduleReconnect()
                    }
                }
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = proxy as BluetoothHidDevice
            hidSupported = true
            proxyRequested = true
            closingProxy = false
            lastDebugReason = "HID proxy connected"
            logTransition("HID proxy connected")
            if (wantForeground && !releasing && !registrationStopped) {
                beginRegistration(clearStale = false)
            } else if (registrationStopped) {
                recordFailure(
                    HidFailure.REGISTRATION_STOPPED,
                    "registration stopped after $failedRegisterAttempts rejects",
                )
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = null
            proxyRequested = false
            registered = false
            hostConnected = false
            connectedHost = null
            registrationInFlight = false
            logTransition("HID proxy disconnected")
            if (closingProxy) {
                closingProxy = false
                return
            }
            recordFailure(HidFailure.PROXY_NOT_CONNECTED, "HID profile disconnected")
            if (wantForeground && !releasing && !registrationStopped) {
                mainHandler.postDelayed({ ensureProxy() }, 400)
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, isRegistered: Boolean) {
            mainHandler.post {
                mainHandler.removeCallbacks(registerTimeoutRunnable)
                registrationInFlight = false
                lastAppStatusRegistered = isRegistered
                lastDebugReason = "onAppStatusChanged registered=$isRegistered"
                logTransition("onAppStatusChanged registered=$isRegistered")
                if (isRegistered) {
                    registered = true
                    registrationStopped = false
                    failedRegisterAttempts = 0
                    clearingStaleRegistration = false
                    expectingUnregister = false
                    lastError = null
                    lastFailure = null
                    lastRegisterAccepted = true
                    if (pluggedDevice != null) {
                        rememberHost(pluggedDevice)
                        host = pluggedDevice
                    }
                    publishLinkStatus()
                    connectSavedHost()
                } else {
                    registered = false
                    hostConnected = false
                    connectedHost = null
                    val staleClear = expectingUnregister ||
                        clearingStaleRegistration ||
                        System.currentTimeMillis() < ignoreUnregisterUntilMs
                    if (releasing || staleClear || !wantForeground) {
                        if (expectingUnregister) {
                            expectingUnregister = false
                            clearingStaleRegistration = false
                            mainHandler.removeCallbacks(continueRegisterRunnable)
                            if (wantForeground && !releasing && !registrationStopped) {
                                mainHandler.postDelayed(
                                    continueRegisterRunnable,
                                    HidRegistrationPolicy.STALE_CLEAR_DELAY_MS,
                                )
                            }
                        } else {
                            publishLinkStatus()
                        }
                    } else {
                        onRegistrationFailed(
                            HidFailure.REGISTRATION_REJECTED,
                            "onAppStatusChanged registered=false",
                        )
                    }
                }
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            mainHandler.post {
                logTransition("host ${safeName(device)} state=${connectionStateName(state)}")
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connecting.set(false)
                        hostConnecting = false
                        hostConnected = true
                        reconnectPolicy.reset()
                        mainHandler.removeCallbacks(reconnectRunnable)
                        rememberHost(device)
                        host = device
                        connectedHost = device
                        publishLinkStatus()
                    }
                    BluetoothProfile.STATE_CONNECTING -> {
                        host = device
                        hostConnecting = true
                        publishLinkStatus()
                    }
                    BluetoothProfile.STATE_DISCONNECTING -> {
                        hostConnecting = true
                        publishLinkStatus()
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        connecting.set(false)
                        hostConnecting = false
                        if (connectedHost?.address == device.address || host?.address == device.address) {
                            hostConnected = false
                            connectedHost = null
                            publishLinkStatus()
                        }
                        if (wantForeground && registered) scheduleReconnect()
                    }
                }
            }
        }

        override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) {
            val proxy = hidDevice ?: return
            val payload = when (id.toInt()) {
                HidDescriptors.REPORT_ID_KEYBOARD -> HidReports.keyboardRelease()
                HidDescriptors.REPORT_ID_MOUSE -> HidReports.mouse(0, 0, 0)
                HidDescriptors.REPORT_ID_CONSUMER -> HidReports.consumerRelease()
                else -> {
                    proxy.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                    return
                }
            }
            proxy.replyReport(device, type, id, payload)
        }

        override fun onSetReport(device: BluetoothDevice, type: Byte, id: Byte, data: ByteArray) {
            hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
        }

        override fun onVirtualCableUnplug(device: BluetoothDevice) {
            mainHandler.post {
                connecting.set(false)
                hostConnected = false
                hostConnecting = false
                connectedHost = null
                logTransition("virtual cable unplug ${safeName(device)}")
                publishLinkStatus()
                if (wantForeground) scheduleReconnect()
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            appContext.registerReceiver(bluetoothReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            appContext.registerReceiver(bluetoothReceiver, filter)
        }
    }

    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    fun onForeground() {
        releasing = false
        wantForeground = true
        reconnectPolicy.reset()
        if (!hasHidPermissions()) {
            recordFailure(HidFailure.PERMISSION_MISSING, "BLUETOOTH_CONNECT/ADVERTISE missing")
            return
        }
        if (registrationStopped && !registered) {
            recordFailure(
                HidFailure.REGISTRATION_STOPPED,
                "registration stopped after $failedRegisterAttempts rejects",
            )
            return
        }
        ensureProxy()
        attemptReconnect()
    }

    fun onBackground() {
        wantForeground = false
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.removeCallbacks(registerTimeoutRunnable)
        mainHandler.removeCallbacks(continueRegisterRunnable)
    }

    fun retryNow() {
        reconnectPolicy.reset()
        failedRegisterAttempts = 0
        registrationStopped = false
        lastError = null
        lastFailure = null
        lastDebugReason = "retry"
        logTransition("Retry")
        if (!hasHidPermissions()) {
            recordFailure(HidFailure.PERMISSION_MISSING, "retry without permission")
            return
        }
        if (adapter?.isEnabled != true) {
            recordFailure(HidFailure.BLUETOOTH_OFF, "retry while Bluetooth off")
            return
        }
        if (hidDevice == null) {
            proxyRequested = false
            ensureProxy()
            return
        }
        if (registered) {
            connectSavedHost()
        } else {
            beginRegistration(clearStale = true)
        }
    }

    fun reportPermissionMissing() {
        recordFailure(HidFailure.PERMISSION_MISSING, "runtime permission not granted")
    }

    fun release() {
        releasing = true
        wantForeground = false
        sendHandler.removeCallbacks(altTabReleaseRunnable)
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.removeCallbacks(registerTimeoutRunnable)
        mainHandler.removeCallbacks(continueRegisterRunnable)
        unregisterQuietly()
        registered = false
        hostConnected = false
        connectedHost = null
        registrationInFlight = false
        closeProxyQuietly()
        lastDebugReason = "released"
        logTransition("released")
    }

    fun selectHost(device: BluetoothDevice) {
        rememberHost(device)
        host = device
        reconnectPolicy.reset()
        if (!registered) {
            beginRegistration(clearStale = failedRegisterAttempts > 0)
        }
        connectTo(device)
    }

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BluetoothDevice> {
        return try {
            adapter?.bondedDevices?.sortedBy { safeName(it) } ?: emptyList()
        } catch (error: SecurityException) {
            recordFailure(HidFailure.PERMISSION_MISSING, "bondedDevices SecurityException")
            emptyList()
        }
    }

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    fun hasSavedHost(): Boolean = !preferences.lastHostAddress.isNullOrBlank()

    fun savedHostLabel(): String = preferences.lastHostName ?: preferences.lastHostAddress ?: "Laptop"

    fun debugInfo(): String {
        val failure = lastFailure?.code ?: "none"
        val proxy = if (hidDevice != null) "connected" else "missing"
        val accepted = lastRegisterAccepted?.toString() ?: "n/a"
        return "code=$failure registered=$registered hostConnected=$hostConnected proxy=$proxy registerApp=$accepted attempts=$failedRegisterAttempts reason=$lastDebugReason"
    }

    @SuppressLint("MissingPermission")
    fun diagnosticsSnapshot(appVersion: String): HidDiagnosticsSnapshot {
        val permissions = runtimePermissionStates()
        val address = preferences.lastHostAddress
        val name = preferences.lastHostName ?: hostName ?: "none"
        return HidDiagnosticsSnapshot(
            bluetoothOn = adapter?.isEnabled == true,
            permissions = permissions,
            hidProxyConnected = hidDevice != null,
            registerAppResult = lastRegisterAccepted?.toString() ?: "not called yet",
            appStatusChanged = lastAppStatusRegistered?.let { "registered=$it" } ?: "no callback yet",
            lastErrorCode = lastFailure?.code ?: "none",
            lastErrorReason = lastDebugReason,
            lastErrorTimestamp = formatTimestamp(lastErrorAtMs),
            savedHostName = name,
            savedHostAddress = address ?: "none",
            hostBondState = bondStateLabel(address),
            hostConnectionState = connectionStateLabel(address),
            appVersion = appVersion,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            failure = lastFailure,
            transitionLog = snapshotTransitionLog(),
            registered = registered,
            lastSendReport = lastSendReport,
            failedRegisterAttempts = failedRegisterAttempts,
        )
    }

    fun setLeftButton(down: Boolean) {
        buttons = if (down) buttons or HidReports.BUTTON_LEFT else buttons and HidReports.BUTTON_LEFT.inv()
        sendMouse(0, 0, 0, 0)
    }

    fun click(button: Int) {
        sendHandler.post {
            sendMouseReport(button, 0, 0, 0, 0)
            sleepQuiet(CLICK_HOLD_MS)
            sendMouseReport(buttons, 0, 0, 0, 0)
        }
    }

    fun doubleClick() {
        sendHandler.post {
            repeat(2) {
                sendMouseReport(HidReports.BUTTON_LEFT, 0, 0, 0, 0)
                sleepQuiet(12)
                sendMouseReport(buttons, 0, 0, 0, 0)
                sleepQuiet(40)
            }
        }
    }

    fun moveBy(dx: Float, dy: Float, sensitivity: Float) {
        val (ax, ay) = PointerMath.accelerate(dx, dy, sensitivity)
        val (qx, qy) = motion.quantize(ax, ay)
        if (qx == 0 && qy == 0) return
        sendHandler.post {
            for ((sx, sy) in PointerMath.splitRelative(qx, qy)) {
                sendMouseReport(buttons, sx, sy, 0, 0)
            }
        }
    }

    fun scrollBy(dx: Float, dy: Float, natural: Boolean) {
        val verticalTicks = verticalScroll.add(if (natural) -dy else dy)
        val panTicks = horizontalScroll.add(if (natural) dx else -dx)
        if (verticalTicks == 0 && panTicks == 0) return
        sendHandler.post {
            var remainWheel = verticalTicks
            var remainPan = panTicks
            while (remainWheel != 0 || remainPan != 0) {
                val wheel = remainWheel.coerceIn(-8, 8)
                val pan = remainPan.coerceIn(-8, 8)
                sendMouseReport(buttons, 0, 0, wheel, pan)
                remainWheel -= wheel
                remainPan -= pan
            }
        }
    }

    fun tapKey(usage: Int, extraModifiers: Int = 0) {
        val modifiers = stickyModifiers or extraModifiers
        sendHandler.post {
            cancelAltTabHold()
            sendKeyboardReport(modifiers, usage)
            sleepQuiet(12)
            sendKeyboardReport(stickyModifiers, 0)
        }
    }

    /**
     * Sends one keyboard report with the modifier bits and key usage together,
     * then a release report. Used by the Shortcuts tab so Win+L and Ctrl+Alt+Del
     * are not split across separate modifier and key reports.
     */
    fun tapShortcut(shortcut: WindowsShortcut) {
        tapCombo(shortcut.modifiers, shortcut.usage)
    }

    fun tapCombo(modifiers: Int, usage: Int) {
        sendHandler.post {
            cancelAltTabHold()
            sendKeyboardReport(modifiers, usage)
            sleepQuiet(12)
            sendKeyboardReport(0, 0)
            if (stickyModifiers != 0) {
                sendKeyboardReport(stickyModifiers, 0)
            }
        }
    }

    fun tapAltTab() {
        sendHandler.post {
            sendHandler.removeCallbacks(altTabReleaseRunnable)
            val now = android.os.SystemClock.elapsedRealtime()
            for (report in altTabCycle.onTap(now)) {
                sendKeyboardReport(report.modifiers, report.usage)
                sleepQuiet(12)
            }
            sendHandler.postDelayed(altTabReleaseRunnable, AltTabCycle.HOLD_MS)
        }
    }

    fun releaseAltTab() {
        sendHandler.post { cancelAltTabHold() }
    }

    fun tapConsumer(usage: Int) {
        sendHandler.post {
            sendConsumerReport(usage)
            sleepQuiet(12)
            sendConsumerReport(0)
        }
    }

    fun typeText(text: String, pressEnterAfter: Boolean) {
        if (text.isEmpty() && !pressEnterAfter) return
        sendHandler.post {
            cancelAltTabHold()
            for (stroke in KeyMapper.strokesFor(text)) {
                tapStrokeBlocking(stroke)
            }
            if (pressEnterAfter) {
                tapKeyBlocking(KeyMapper.KEY_ENTER)
            }
        }
    }

    fun testMouseSquare() {
        logTransition("Test mouse: small square")
        sendHandler.post {
            val steps = listOf(16 to 0, 0 to 16, -16 to 0, 0 to -16)
            for ((dx, dy) in steps) {
                repeat(4) {
                    sendMouseReport(0, dx, dy, 0, 0, logAlways = true)
                    sleepQuiet(20)
                }
            }
        }
    }

    fun testKeyboardHidOk() {
        logTransition("Test keyboard: hid ok")
        typeText("hid ok", pressEnterAfter = false)
    }

    fun toggleModifier(mask: Int): Int {
        stickyModifiers = stickyModifiers xor mask
        val held = stickyModifiers
        sendHandler.post {
            cancelAltTabHold()
            // Press or release the modifier on the host immediately. The later
            // key report still carries the same modifier bits together with the key.
            sendKeyboardReport(held, 0)
        }
        return stickyModifiers
    }

    fun currentModifiers(): Int = stickyModifiers

    fun clearModifiers() {
        stickyModifiers = 0
    }

    fun resetTypedText() {
        lastTypedText = ""
    }

    fun onImeTextChanged(newText: String) {
        val replacement = TextDiff.diff(lastTypedText, newText)
        lastTypedText = newText
        if (replacement.isNoOp) return
        sendHandler.post {
            cancelAltTabHold()
            repeat(replacement.deleteCount) {
                tapKeyBlocking(KeyMapper.KEY_BACKSPACE)
            }
            for (stroke in KeyMapper.strokesFor(replacement.insert)) {
                tapStrokeBlocking(stroke)
            }
        }
    }

    fun sendBackspace() {
        tapKey(KeyMapper.KEY_BACKSPACE)
    }

    fun sendEnter() {
        tapKey(KeyMapper.KEY_ENTER)
        lastTypedText = ""
    }

    private fun releaseAltTabIfIdle() {
        val reports = altTabCycle.onIdle(android.os.SystemClock.elapsedRealtime())
        for (report in reports) {
            sendKeyboardReport(stickyModifiers or report.modifiers, report.usage)
        }
    }

    private fun cancelAltTabHold() {
        sendHandler.removeCallbacks(altTabReleaseRunnable)
        val reports = altTabCycle.cancel()
        for (report in reports) {
            sendKeyboardReport(stickyModifiers or report.modifiers, report.usage)
        }
    }

    private fun tapKeyBlocking(usage: Int) {
        sendKeyboardReport(stickyModifiers, usage)
        sleepQuiet(10)
        sendKeyboardReport(stickyModifiers, 0)
        sleepQuiet(8)
    }

    private fun tapStrokeBlocking(stroke: app.hidtouchpad.input.HidStroke) {
        val modifiers = stickyModifiers or stroke.modifiers
        sendKeyboardReport(modifiers, stroke.usage)
        sleepQuiet(10)
        sendKeyboardReport(stickyModifiers, 0)
        sleepQuiet(8)
    }

    private fun sendMouse(dx: Int, dy: Int, wheel: Int, pan: Int) {
        sendHandler.post { sendMouseReport(buttons, dx, dy, wheel, pan) }
    }

    @SuppressLint("MissingPermission")
    private fun sendMouseReport(
        buttonMask: Int,
        dx: Int,
        dy: Int,
        wheel: Int,
        pan: Int,
        logAlways: Boolean = false,
    ): Boolean {
        return sendHidReport(
            reportId = HidDescriptors.REPORT_ID_MOUSE,
            data = HidReports.mouse(buttonMask, dx, dy, wheel, pan),
            label = "mouse",
            logAlways = logAlways,
        )
    }

    @SuppressLint("MissingPermission")
    private fun sendConsumerReport(usage: Int): Boolean {
        return sendHidReport(
            reportId = HidDescriptors.REPORT_ID_CONSUMER,
            data = HidReports.consumer(usage),
            label = "consumer",
            logAlways = false,
        )
    }

    @SuppressLint("MissingPermission")
    private fun sendKeyboardReport(modifiers: Int, usage: Int): Boolean {
        return sendHidReport(
            reportId = HidDescriptors.REPORT_ID_KEYBOARD,
            data = HidReports.keyboard(modifiers, usage),
            label = "keyboard",
            logAlways = usage != 0,
        )
    }

    @SuppressLint("MissingPermission")
    private fun sendHidReport(
        reportId: Int,
        data: ByteArray,
        label: String,
        logAlways: Boolean,
    ): Boolean {
        val device = connectedHost
        val proxy = hidDevice
        if (!HidLinkStatus.canSendReports(registered, hostConnected) || device == null || proxy == null) {
            lastSendReport = "$label id=$reportId skipped registered=$registered hostConnected=$hostConnected"
            if (logAlways) logTransition("sendReport $lastSendReport")
            return false
        }
        return try {
            val ok = proxy.sendReport(device, reportId, data)
            lastSendReport = "$label id=$reportId bytes=${data.size} result=$ok"
            if (logAlways || !ok) {
                logTransition("sendReport $lastSendReport")
            }
            ok
        } catch (error: SecurityException) {
            lastSendReport = "$label id=$reportId SecurityException"
            logTransition("sendReport $lastSendReport")
            recordFailure(HidFailure.PERMISSION_MISSING, "sendReport SecurityException")
            false
        }
    }

    private fun ensureProxy() {
        val currentAdapter = adapter
        if (currentAdapter == null) {
            hidSupported = false
            recordFailure(HidFailure.NO_ADAPTER, "BluetoothAdapter is null")
            return
        }
        if (!currentAdapter.isEnabled) {
            recordFailure(HidFailure.BLUETOOTH_OFF, "adapter disabled")
            return
        }
        if (!hasHidPermissions()) {
            recordFailure(HidFailure.PERMISSION_MISSING, "ensureProxy missing permission")
            return
        }
        if (hidDevice != null) {
            if (!registered && !registrationStopped) {
                beginRegistration(clearStale = failedRegisterAttempts > 0)
            }
            return
        }
        if (proxyRequested) {
            lastDebugReason = "waiting for HID proxy"
            notifyListeners()
            return
        }
        proxyRequested = true
        val ok = currentAdapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HID_DEVICE)
        if (!ok) {
            proxyRequested = false
            hidSupported = false
            recordFailure(HidFailure.PROXY_UNAVAILABLE, "getProfileProxy returned false")
        } else {
            lastDebugReason = "requested HID proxy"
            logTransition("requested HID proxy")
            notifyListeners()
        }
    }

    private fun beginRegistration(clearStale: Boolean) {
        if (releasing || !wantForeground || registrationStopped) return
        if (registered || registrationInFlight) return
        if (!hasHidPermissions()) {
            recordFailure(HidFailure.PERMISSION_MISSING, "register without permission")
            return
        }
        val proxy = hidDevice
        if (proxy == null) {
            lastDebugReason = "registerApp before proxy connected"
            ensureProxy()
            return
        }
        registrationInFlight = true
        if (clearStale && HidRegistrationPolicy.shouldClearStaleRegistration(failedRegisterAttempts.coerceAtLeast(1))) {
            clearingStaleRegistration = true
            expectingUnregister = true
            ignoreUnregisterUntilMs = System.currentTimeMillis() + HidRegistrationPolicy.UNREGISTER_WAIT_MS
            lastDebugReason = "unregister stale HID app"
            logTransition("unregister stale HID registration")
            unregisterQuietly()
            mainHandler.removeCallbacks(continueRegisterRunnable)
            mainHandler.postDelayed(continueRegisterRunnable, HidRegistrationPolicy.UNREGISTER_WAIT_MS)
        } else {
            registerAppNow()
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerAppNow() {
        clearingStaleRegistration = false
        expectingUnregister = false
        if (releasing || !wantForeground || registrationStopped) {
            registrationInFlight = false
            return
        }
        if (registered) {
            registrationInFlight = false
            return
        }
        val proxy = hidDevice
        if (proxy == null) {
            registrationInFlight = false
            recordFailure(HidFailure.PROXY_NOT_CONNECTED, "proxy lost before registerApp")
            ensureProxy()
            return
        }
        try {
            val sdp = BluetoothHidDeviceAppSdpSettings(
                HidDescriptors.SDP_NAME,
                HidDescriptors.SDP_DESCRIPTION,
                HidDescriptors.SDP_PROVIDER,
                BluetoothHidDevice.SUBCLASS1_COMBO,
                HidDescriptors.DESCRIPTOR,
            )
            val accepted = proxy.registerApp(
                sdp,
                null,
                null,
                java.util.concurrent.Executor { command -> mainHandler.post(command) },
                hidCallback,
            )
            lastRegisterAccepted = accepted
            logTransition("registerApp result=$accepted")
            if (!accepted) {
                registrationInFlight = false
                val descriptorOk = HidDescriptorCheck.aospWellFormed()
                onRegistrationFailed(
                    HidFailure.REGISTRATION_REFUSED,
                    "registerApp returned false; proxy=${hidDevice != null}; " +
                        "registered=$registered; descriptorBytes=${HidDescriptors.DESCRIPTOR.size}; " +
                        "aospDescriptorOk=$descriptorOk; subclass=COMBO; qos=default",
                )
            } else {
                lastDebugReason = "registerApp accepted, waiting for callback"
                notifyListeners()
                mainHandler.removeCallbacks(registerTimeoutRunnable)
                mainHandler.postDelayed(registerTimeoutRunnable, HidRegistrationPolicy.REGISTER_TIMEOUT_MS)
            }
        } catch (error: SecurityException) {
            registrationInFlight = false
            recordFailure(
                HidFailure.PERMISSION_MISSING,
                "registerApp SecurityException: ${error.message ?: "BLUETOOTH_CONNECT missing"}",
            )
        } catch (error: IllegalArgumentException) {
            registrationInFlight = false
            onRegistrationFailed(
                HidFailure.REGISTRATION_REJECTED,
                "registerApp IllegalArgumentException: ${error.message ?: "invalid SDP settings"}",
            )
        } catch (error: Exception) {
            registrationInFlight = false
            onRegistrationFailed(
                HidFailure.REGISTRATION_REJECTED,
                "registerApp ${error.javaClass.simpleName}: ${error.message ?: "no message"}",
            )
        }
    }

    private fun onRegistrationFailed(failure: HidFailure, reason: String) {
        failedRegisterAttempts++
        registered = false
        if (HidRegistrationPolicy.shouldStop(failedRegisterAttempts)) {
            registrationStopped = true
            mainHandler.removeCallbacks(continueRegisterRunnable)
            mainHandler.removeCallbacks(registerTimeoutRunnable)
            recordFailure(
                HidFailure.REGISTRATION_STOPPED,
                "$reason; stopped after $failedRegisterAttempts rejects",
            )
            return
        }
        recordFailure(failure, "$reason; attempt=$failedRegisterAttempts")
        scheduleRegisterRetry()
    }

    private fun scheduleRegisterRetry() {
        if (!wantForeground || releasing || registered || registrationStopped) return
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.removeCallbacks(continueRegisterRunnable)
        val delay = HidRegistrationPolicy.nextDelayMs(failedRegisterAttempts.coerceAtLeast(1))
        logTransition("register retry in ${delay}ms")
        mainHandler.postDelayed({
            if (wantForeground && !registered && !releasing && !registrationStopped) {
                beginRegistration(clearStale = true)
            }
        }, delay)
    }

    @SuppressLint("MissingPermission")
    private fun unregisterQuietly() {
        val proxy = hidDevice ?: return
        try {
            proxy.unregisterApp()
        } catch (error: Exception) {
            Log.w(TAG, "unregister failed", error)
        }
    }

    private fun closeProxyQuietly() {
        val proxy = hidDevice ?: return
        closingProxy = true
        try {
            adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
        } catch (error: Exception) {
            Log.w(TAG, "closeProfileProxy failed", error)
            closingProxy = false
        }
        hidDevice = null
        proxyRequested = false
    }

    private fun attemptReconnect() {
        if (!wantForeground && status == Status.CONNECTED) return
        if (!hasHidPermissions()) {
            recordFailure(HidFailure.PERMISSION_MISSING, "reconnect without permission")
            return
        }
        if (adapter?.isEnabled != true) {
            recordFailure(HidFailure.BLUETOOTH_OFF, "reconnect while Bluetooth off")
            return
        }
        if (registrationStopped && !registered) {
            recordFailure(
                HidFailure.REGISTRATION_STOPPED,
                "registration stopped after $failedRegisterAttempts rejects",
            )
            return
        }
        if (hidDevice == null) {
            ensureProxy()
            return
        }
        if (!registered) {
            beginRegistration(clearStale = failedRegisterAttempts > 0)
            return
        }
        connectSavedHost()
    }

    @SuppressLint("MissingPermission")
    private fun connectSavedHost() {
        val address = preferences.lastHostAddress ?: return
        val live = connectedHost
        if (live != null && live.address.equals(address, ignoreCase = true) && hostConnected) {
            publishLinkStatus()
            return
        }
        val currentAdapter = adapter ?: return
        try {
            val device = live?.takeIf { it.address.equals(address, ignoreCase = true) }
                ?: currentAdapter.getRemoteDevice(address)
            host = device
            hostName = preferences.lastHostName ?: safeName(device)
            connectTo(device)
        } catch (error: IllegalArgumentException) {
            recordFailure(HidFailure.INVALID_HOST, "saved address invalid")
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectTo(device: BluetoothDevice) {
        val proxy = hidDevice ?: return
        if (!registered) {
            beginRegistration(clearStale = failedRegisterAttempts > 0)
            return
        }
        try {
            val state = proxy.getConnectionState(device)
            if (state == BluetoothProfile.STATE_CONNECTED) {
                host = device
                connectedHost = connectedHost ?: device
                hostConnected = true
                hostConnecting = false
                publishLinkStatus()
                return
            }
            if (state == BluetoothProfile.STATE_CONNECTING || connecting.get()) {
                hostConnecting = true
                publishLinkStatus()
                return
            }
            if (!connecting.compareAndSet(false, true)) return
            hostConnecting = true
            publishLinkStatus()
            logTransition("connect ${safeName(device)}")
            val started = proxy.connect(device)
            if (!started) {
                connecting.set(false)
                hostConnecting = false
                recordFailure(HidFailure.CONNECT_REJECTED, "connect() returned false")
                scheduleReconnect()
            } else {
                mainHandler.postDelayed({
                    if (!hostConnected) {
                        connecting.set(false)
                        hostConnecting = false
                        scheduleReconnect()
                    }
                }, 6_000)
            }
        } catch (error: SecurityException) {
            connecting.set(false)
            hostConnecting = false
            recordFailure(HidFailure.PERMISSION_MISSING, "connect SecurityException")
        }
    }

    private fun scheduleReconnect() {
        if (!wantForeground) return
        if (registered && hostConnected) return
        if (!hasSavedHost()) return
        if (!registered) return
        mainHandler.removeCallbacks(reconnectRunnable)
        val delay = reconnectPolicy.nextDelayMs()
        mainHandler.postDelayed(reconnectRunnable, delay)
    }

    @SuppressLint("MissingPermission")
    private fun rememberHost(device: BluetoothDevice) {
        preferences.lastHostAddress = device.address
        val name = safeName(device)
        preferences.lastHostName = name
        hostName = name
    }

    @SuppressLint("MissingPermission")
    fun safeName(device: BluetoothDevice): String {
        return try {
            device.name?.takeIf { it.isNotBlank() } ?: device.address
        } catch (error: SecurityException) {
            device.address
        }
    }

    private fun hasHidPermissions(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val connect = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
        val advertise = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.BLUETOOTH_ADVERTISE,
        ) == PackageManager.PERMISSION_GRANTED
        return connect && advertise
    }

    private fun recordFailure(failure: HidFailure, reason: String) {
        lastFailure = failure
        lastDebugReason = reason
        lastErrorAtMs = System.currentTimeMillis()
        logTransition("${failure.code}: $reason")
        setStatus(Status.DISCONNECTED, failure.message)
    }

    private fun publishLinkStatus() {
        val next = HidLinkStatus.displayStatus(
            registered = registered,
            hostConnected = hostConnected,
            hostConnecting = hostConnecting || connecting.get(),
        )
        when (next) {
            Status.CONNECTED -> setStatus(Status.CONNECTED, null)
            Status.CONNECTING -> {
                val message = when {
                    hostConnected && !registered -> "Laptop linked. Waiting for HID registration…"
                    registered && !hostConnected -> "HID registered. Connecting to laptop…"
                    else -> lastError
                }
                setStatus(Status.CONNECTING, message)
            }
            Status.DISCONNECTED -> setStatus(Status.DISCONNECTED, lastError)
        }
    }

    private fun setStatus(newStatus: Status, error: String?) {
        val previous = status
        status = newStatus
        if (error != null) lastError = error
        if (newStatus == Status.CONNECTED) {
            lastError = null
        }
        if (previous != newStatus) {
            logTransition("status $previous -> $newStatus")
        }
        notifyListeners()
    }

    private fun logTransition(message: String) {
        val line = "${formatTimestamp(System.currentTimeMillis())} $message"
        synchronized(transitionLog) {
            transitionLog.addLast(line)
            while (transitionLog.size > TRANSITION_LOG_LIMIT) {
                transitionLog.removeFirst()
            }
        }
        notifyListeners()
    }

    private fun snapshotTransitionLog(): List<String> {
        synchronized(transitionLog) {
            return transitionLog.toList()
        }
    }

    private fun runtimePermissionStates(): List<PermissionState> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return listOf(
                PermissionState("BLUETOOTH", true),
                PermissionState("BLUETOOTH_ADMIN", true),
            )
        }
        return listOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_ADVERTISE,
        ).map { permission ->
            PermissionState(
                name = permission.substringAfterLast('.'),
                granted = ContextCompat.checkSelfPermission(appContext, permission) ==
                    PackageManager.PERMISSION_GRANTED,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun bondStateLabel(address: String?): String {
        if (address.isNullOrBlank()) return "no saved host"
        val currentAdapter = adapter ?: return "unknown"
        return try {
            when (currentAdapter.getRemoteDevice(address).bondState) {
                BluetoothDevice.BOND_BONDED -> "paired"
                BluetoothDevice.BOND_BONDING -> "pairing"
                BluetoothDevice.BOND_NONE -> "not paired"
                else -> "unknown"
            }
        } catch (error: Exception) {
            "unavailable (${error.javaClass.simpleName})"
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectionStateLabel(address: String?): String {
        if (address.isNullOrBlank()) return "no saved host"
        val proxy = hidDevice ?: return "HID proxy not connected"
        val currentAdapter = adapter ?: return "unknown"
        return try {
            val device = connectedHost?.takeIf { it.address.equals(address, ignoreCase = true) }
                ?: currentAdapter.getRemoteDevice(address)
            connectionStateName(proxy.getConnectionState(device))
        } catch (error: Exception) {
            "unavailable (${error.javaClass.simpleName})"
        }
    }

    private fun connectionStateName(state: Int): String = when (state) {
        BluetoothProfile.STATE_CONNECTED -> "connected"
        BluetoothProfile.STATE_CONNECTING -> "connecting"
        BluetoothProfile.STATE_DISCONNECTING -> "disconnecting"
        BluetoothProfile.STATE_DISCONNECTED -> "disconnected"
        else -> "unknown"
    }

    private fun formatTimestamp(timeMs: Long?): String {
        if (timeMs == null) return "none"
        val formatter = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        return formatter.format(java.util.Date(timeMs))
    }

    private fun notifyListeners() {
        mainHandler.post {
            listeners.forEach { it.onHidStateChanged() }
        }
    }

    private fun deviceFrom(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun sleepQuiet(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    companion object {
        private const val TAG = "HidController"
        private const val PIXELS_PER_WHEEL_TICK = 28f
        private const val PIXELS_PER_PAN_TICK = 32f
        private const val CLICK_HOLD_MS = 24L
        private const val TRANSITION_LOG_LIMIT = 20
    }
}
