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
import app.hidtouchpad.input.KeyMapper
import app.hidtouchpad.input.TextDiff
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

    private var hidDevice: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null
    private var wantForeground = false
    private var buttons = 0
    private var stickyModifiers = 0
    private var lastTypedText = ""
    private var proxyRequested = false
    private var registrationInFlight = false
    private var clearingStaleRegistration = false
    private var releasing = false
    private var failedRegisterAttempts = 0
    private var lastRegisterAccepted: Boolean? = null
    private var ignoreUnregisterUntilMs = 0L
    private val connecting = AtomicBoolean(false)

    private val reconnectRunnable = Runnable { attemptReconnect() }
    private val registerTimeoutRunnable = Runnable {
        if (!registered && wantForeground && !releasing) {
            registrationInFlight = false
            recordFailure(HidFailure.REGISTRATION_TIMEOUT, "onAppStatusChanged timeout")
            scheduleRegisterRetry()
        }
    }
    private val continueRegisterRunnable = Runnable { registerAppNow() }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_ON && wantForeground) {
                        lastDebugReason = "bluetooth on; rebinding HID proxy"
                        closeProxyQuietly()
                        registered = false
                        registrationInFlight = false
                        ensureProxy()
                        attemptReconnect()
                    } else if (state == BluetoothAdapter.STATE_OFF) {
                        registered = false
                        registrationInFlight = false
                        closeProxyQuietly()
                        recordFailure(HidFailure.BLUETOOTH_OFF, "Bluetooth STATE_OFF")
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = deviceFrom(intent)
                    if (device != null && device.address == host?.address) {
                        setStatus(Status.DISCONNECTED, null)
                        scheduleReconnect()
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
            lastDebugReason = "HID proxy connected"
            if (wantForeground && !releasing) {
                beginRegistration(clearStale = false)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = null
            proxyRequested = false
            registered = false
            registrationInFlight = false
            recordFailure(HidFailure.PROXY_NOT_CONNECTED, "HID profile disconnected")
            if (wantForeground && !releasing) {
                mainHandler.postDelayed({ ensureProxy() }, 400)
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, isRegistered: Boolean) {
            mainHandler.post {
                mainHandler.removeCallbacks(registerTimeoutRunnable)
                registrationInFlight = false
                registered = isRegistered
                lastAppStatusRegistered = isRegistered
                lastDebugReason = "onAppStatusChanged registered=$isRegistered"
                if (isRegistered) {
                    failedRegisterAttempts = 0
                    clearingStaleRegistration = false
                    lastError = null
                    lastRegisterAccepted = true
                    if (pluggedDevice != null) {
                        rememberHost(pluggedDevice)
                        host = pluggedDevice
                    }
                    connectSavedHost()
                } else {
                    val staleClear = clearingStaleRegistration ||
                        System.currentTimeMillis() < ignoreUnregisterUntilMs
                    if (releasing || staleClear || !wantForeground) {
                        setStatus(Status.DISCONNECTED, lastError)
                    } else {
                        recordFailure(
                            HidFailure.REGISTRATION_REJECTED,
                            "onAppStatusChanged registered=false",
                        )
                        scheduleRegisterRetry()
                    }
                }
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            mainHandler.post {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connecting.set(false)
                        reconnectPolicy.reset()
                        mainHandler.removeCallbacks(reconnectRunnable)
                        rememberHost(device)
                        host = device
                        setStatus(Status.CONNECTED, null)
                    }
                    BluetoothProfile.STATE_CONNECTING -> {
                        host = device
                        setStatus(Status.CONNECTING, null)
                    }
                    BluetoothProfile.STATE_DISCONNECTING -> {
                        setStatus(Status.CONNECTING, null)
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        connecting.set(false)
                        if (host?.address == device.address) {
                            setStatus(Status.DISCONNECTED, lastError)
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
                setStatus(Status.DISCONNECTED, null)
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
        lastError = null
        lastFailure = null
        lastDebugReason = "retry"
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
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.removeCallbacks(registerTimeoutRunnable)
        mainHandler.removeCallbacks(continueRegisterRunnable)
        unregisterQuietly()
        registered = false
        registrationInFlight = false
        closeProxyQuietly()
        lastDebugReason = "released"
    }

    fun selectHost(device: BluetoothDevice) {
        rememberHost(device)
        host = device
        reconnectPolicy.reset()
        if (!registered) {
            beginRegistration(clearStale = true)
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
        return "code=$failure registered=$registered proxy=$proxy registerApp=$accepted attempts=$failedRegisterAttempts reason=$lastDebugReason"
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
        )
    }

    fun setLeftButton(down: Boolean) {
        buttons = if (down) buttons or HidReports.BUTTON_LEFT else buttons and HidReports.BUTTON_LEFT.inv()
        sendMouse(0, 0, 0, 0)
    }

    fun click(button: Int) {
        sendHandler.post {
            sendMouseReport(button, 0, 0, 0, 0)
            sleepQuiet(12)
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
            sendKeyboardReport(modifiers, usage)
            sleepQuiet(12)
            sendKeyboardReport(stickyModifiers, 0)
        }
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
            for (stroke in KeyMapper.strokesFor(text)) {
                tapStrokeBlocking(stroke)
            }
            if (pressEnterAfter) {
                tapKeyBlocking(KeyMapper.KEY_ENTER)
            }
        }
    }

    fun toggleModifier(mask: Int): Int {
        stickyModifiers = stickyModifiers xor mask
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
    private fun sendMouseReport(buttonMask: Int, dx: Int, dy: Int, wheel: Int, pan: Int) {
        val device = host ?: return
        val proxy = hidDevice ?: return
        if (status != Status.CONNECTED) return
        try {
            proxy.sendReport(
                device,
                HidDescriptors.REPORT_ID_MOUSE,
                HidReports.mouse(buttonMask, dx, dy, wheel, pan),
            )
        } catch (error: SecurityException) {
            recordFailure(HidFailure.PERMISSION_MISSING, "sendReport SecurityException")
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendConsumerReport(usage: Int) {
        val device = host ?: return
        val proxy = hidDevice ?: return
        if (status != Status.CONNECTED) return
        try {
            proxy.sendReport(
                device,
                HidDescriptors.REPORT_ID_CONSUMER,
                HidReports.consumer(usage),
            )
        } catch (error: SecurityException) {
            recordFailure(HidFailure.PERMISSION_MISSING, "sendConsumer SecurityException")
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendKeyboardReport(modifiers: Int, usage: Int) {
        val device = host ?: return
        val proxy = hidDevice ?: return
        if (status != Status.CONNECTED) return
        try {
            proxy.sendReport(
                device,
                HidDescriptors.REPORT_ID_KEYBOARD,
                HidReports.keyboard(modifiers, usage),
            )
        } catch (error: SecurityException) {
            recordFailure(HidFailure.PERMISSION_MISSING, "sendKeyboard SecurityException")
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
            if (!registered) beginRegistration(clearStale = failedRegisterAttempts > 0)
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
            notifyListeners()
        }
    }

    private fun beginRegistration(clearStale: Boolean) {
        if (releasing || !wantForeground) return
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
        if (clearStale && HidRegistrationPolicy.shouldClearStaleRegistration(failedRegisterAttempts)) {
            clearingStaleRegistration = true
            ignoreUnregisterUntilMs = System.currentTimeMillis() + 800L
            lastDebugReason = "unregister stale HID app"
            unregisterQuietly()
            mainHandler.removeCallbacks(continueRegisterRunnable)
            mainHandler.postDelayed(continueRegisterRunnable, HidRegistrationPolicy.STALE_CLEAR_DELAY_MS)
        } else {
            registerAppNow()
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerAppNow() {
        clearingStaleRegistration = false
        if (releasing || !wantForeground) {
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
            if (!accepted) {
                registrationInFlight = false
                failedRegisterAttempts++
                val descriptorOk = HidDescriptorCheck.aospWellFormed()
                recordFailure(
                    HidFailure.REGISTRATION_REFUSED,
                    "registerApp returned false; proxy=${hidDevice != null}; " +
                        "registered=$registered; descriptorBytes=${HidDescriptors.DESCRIPTOR.size}; " +
                        "aospDescriptorOk=$descriptorOk; attempt=$failedRegisterAttempts",
                )
                rebindProxyAfterRefusal()
                scheduleRegisterRetry()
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
            recordFailure(
                HidFailure.REGISTRATION_REJECTED,
                "registerApp IllegalArgumentException: ${error.message ?: "invalid SDP settings"}",
            )
        } catch (error: Exception) {
            registrationInFlight = false
            recordFailure(
                HidFailure.REGISTRATION_REJECTED,
                "registerApp ${error.javaClass.simpleName}: ${error.message ?: "no message"}",
            )
        }
    }

    private fun rebindProxyAfterRefusal() {
        lastDebugReason = "$lastDebugReason; rebinding HID proxy"
        closeProxyQuietly()
        registered = false
        if (wantForeground && !releasing) {
            mainHandler.postDelayed({ ensureProxy() }, 250)
        }
    }

    private fun scheduleRegisterRetry() {
        if (!wantForeground || releasing || registered) return
        mainHandler.removeCallbacks(reconnectRunnable)
        val delay = HidRegistrationPolicy.nextDelayMs(failedRegisterAttempts.coerceAtLeast(1))
        mainHandler.postDelayed({
            if (wantForeground && !registered && !releasing) {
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
        try {
            adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
        } catch (error: Exception) {
            Log.w(TAG, "closeProfileProxy failed", error)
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
        val currentAdapter = adapter ?: return
        try {
            val device = currentAdapter.getRemoteDevice(address)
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
                setStatus(Status.CONNECTED, null)
                return
            }
            if (state == BluetoothProfile.STATE_CONNECTING) {
                setStatus(Status.CONNECTING, null)
                return
            }
            if (!connecting.compareAndSet(false, true)) return
            setStatus(Status.CONNECTING, null)
            val started = proxy.connect(device)
            if (!started) {
                connecting.set(false)
                recordFailure(HidFailure.CONNECT_REJECTED, "connect() returned false")
                scheduleReconnect()
            } else {
                mainHandler.postDelayed({
                    if (status != Status.CONNECTED) {
                        connecting.set(false)
                        scheduleReconnect()
                    }
                }, 6_000)
            }
        } catch (error: SecurityException) {
            connecting.set(false)
            recordFailure(HidFailure.PERMISSION_MISSING, "connect SecurityException")
        }
    }

    private fun scheduleReconnect() {
        if (!wantForeground) return
        if (status == Status.CONNECTED) return
        if (!hasSavedHost()) return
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
        setStatus(Status.DISCONNECTED, "${failure.message} Reason: $reason")
    }

    private fun setStatus(newStatus: Status, error: String?) {
        status = newStatus
        if (error != null) lastError = error
        if (newStatus == Status.CONNECTED) {
            lastError = null
        }
        notifyListeners()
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
            when (proxy.getConnectionState(currentAdapter.getRemoteDevice(address))) {
                BluetoothProfile.STATE_CONNECTED -> "connected"
                BluetoothProfile.STATE_CONNECTING -> "connecting"
                BluetoothProfile.STATE_DISCONNECTING -> "disconnecting"
                BluetoothProfile.STATE_DISCONNECTED -> "disconnected"
                else -> "unknown"
            }
        } catch (error: Exception) {
            "unavailable (${error.javaClass.simpleName})"
        }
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
    }
}
