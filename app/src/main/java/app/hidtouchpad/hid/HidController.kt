package app.hidtouchpad.hid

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
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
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
    @Volatile var hidSupported: Boolean = true
        private set
    @Volatile var registered: Boolean = false
        private set

    private var hidDevice: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null
    private var wantForeground = false
    private var buttons = 0
    private var stickyModifiers = 0
    private var lastTypedText = ""
    private val connecting = AtomicBoolean(false)
    private val reregistering = AtomicBoolean(false)

    private val reconnectRunnable = Runnable { attemptReconnect(forceReregister = false) }
    private val registerTimeoutRunnable = Runnable {
        if (!registered && wantForeground) {
            lastError = "HID registration timed out"
            notifyListeners()
            scheduleReconnect()
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_ON && wantForeground) {
                        ensureProxy()
                        attemptReconnect(forceReregister = true)
                    } else if (state == BluetoothAdapter.STATE_OFF) {
                        setStatus(Status.DISCONNECTED, "Bluetooth is off")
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
            if (wantForeground) {
                registerApp()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = null
            registered = false
            setStatus(Status.DISCONNECTED, "HID profile disconnected")
            if (wantForeground) {
                mainHandler.postDelayed({ ensureProxy() }, 400)
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, isRegistered: Boolean) {
            mainHandler.post {
                reregistering.set(false)
                registered = isRegistered
                val registered = isRegistered
                mainHandler.removeCallbacks(registerTimeoutRunnable)
                if (registered) {
                    lastError = null
                    if (pluggedDevice != null) {
                        rememberHost(pluggedDevice)
                        host = pluggedDevice
                    }
                    connectSavedHost()
                } else {
                    setStatus(Status.DISCONNECTED, null)
                    if (wantForeground) scheduleReconnect()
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
                            setStatus(Status.DISCONNECTED, null)
                        }
                        if (wantForeground) scheduleReconnect()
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
        wantForeground = true
        reconnectPolicy.reset()
        ensureProxy()
        attemptReconnect(forceReregister = status != Status.CONNECTED)
    }

    fun onBackground() {
        wantForeground = false
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.removeCallbacks(registerTimeoutRunnable)
    }

    fun retryNow() {
        reconnectPolicy.reset()
        lastError = null
        attemptReconnect(forceReregister = true)
    }

    fun selectHost(device: BluetoothDevice) {
        rememberHost(device)
        host = device
        reconnectPolicy.reset()
        attemptReconnect(forceReregister = registered.not())
        connectTo(device)
    }

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BluetoothDevice> {
        return try {
            adapter?.bondedDevices?.sortedBy { safeName(it) } ?: emptyList()
        } catch (error: SecurityException) {
            lastError = "Bluetooth permission required"
            emptyList()
        }
    }

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    fun hasSavedHost(): Boolean = !preferences.lastHostAddress.isNullOrBlank()

    fun savedHostLabel(): String = preferences.lastHostName ?: preferences.lastHostAddress ?: "Laptop"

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
            lastError = "Bluetooth permission required"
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
            lastError = "Bluetooth permission required"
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
            lastError = "Bluetooth permission required"
        }
    }

    private fun ensureProxy() {
        val currentAdapter = adapter
        if (currentAdapter == null) {
            hidSupported = false
            lastError = "This phone has no Bluetooth adapter"
            notifyListeners()
            return
        }
        if (!currentAdapter.isEnabled) {
            lastError = "Bluetooth is off"
            setStatus(Status.DISCONNECTED, lastError)
            return
        }
        if (hidDevice != null) {
            if (!registered) registerApp()
            return
        }
        val ok = currentAdapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HID_DEVICE)
        if (!ok) {
            hidSupported = false
            lastError = "Bluetooth HID Device is not supported on this phone"
            notifyListeners()
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerApp() {
        val proxy = hidDevice ?: return
        if (registered || reregistering.get()) return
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
            if (!accepted) {
                lastError = "Could not register HID app"
                notifyListeners()
                scheduleReconnect()
            } else {
                mainHandler.removeCallbacks(registerTimeoutRunnable)
                mainHandler.postDelayed(registerTimeoutRunnable, 4_000)
            }
        } catch (error: SecurityException) {
            lastError = "Bluetooth permission required"
            notifyListeners()
        }
    }

    @SuppressLint("MissingPermission")
    private fun unregisterThenRegister() {
        val proxy = hidDevice ?: run {
            ensureProxy()
            return
        }
        if (!reregistering.compareAndSet(false, true)) return
        try {
            registered = false
            proxy.unregisterApp()
        } catch (error: Exception) {
            Log.w(TAG, "unregister failed", error)
        }
        mainHandler.postDelayed({
            reregistering.set(false)
            registerApp()
        }, 350)
    }

    private fun attemptReconnect(forceReregister: Boolean) {
        if (!wantForeground && status == Status.CONNECTED) return
        if (adapter?.isEnabled != true) {
            setStatus(Status.DISCONNECTED, "Bluetooth is off")
            return
        }
        if (hidDevice == null) {
            ensureProxy()
            return
        }
        if (forceReregister || !registered) {
            if (registered) unregisterThenRegister() else registerApp()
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
            lastError = "Saved laptop address is invalid"
            notifyListeners()
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectTo(device: BluetoothDevice) {
        val proxy = hidDevice ?: return
        if (!registered) {
            registerApp()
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
                setStatus(Status.DISCONNECTED, "Connect request was rejected")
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
            lastError = "Bluetooth permission required"
            notifyListeners()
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

    private fun setStatus(newStatus: Status, error: String?) {
        status = newStatus
        if (error != null) lastError = error
        if (newStatus == Status.CONNECTED) lastError = null
        notifyListeners()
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
