package app.hidtouchpad

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.hidtouchpad.ui.HidTouchpadRoot
import app.hidtouchpad.ui.HidTouchpadTheme

class MainActivity : ComponentActivity() {
    private val app get() = application as HidTouchpadApp

    var permissionGranted by mutableStateOf(false)
        private set
    var bluetoothEnabled by mutableStateOf(false)
        private set

    var captureVolumeKeys: Boolean = false
    var onVolumeKey: ((volumeUp: Boolean) -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        permissionGranted = results.values.all { it } || hasBluetoothPermissions()
        bluetoothEnabled = app.hid.isBluetoothEnabled()
        if (permissionGranted) {
            app.hid.onForeground()
        } else {
            app.hid.reportPermissionMissing()
        }
    }

    private val enableBluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        bluetoothEnabled = app.hid.isBluetoothEnabled()
        if (permissionGranted && bluetoothEnabled) {
            app.hid.onForeground()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        permissionGranted = hasBluetoothPermissions()
        bluetoothEnabled = app.hid.isBluetoothEnabled()
        if (!permissionGranted) {
            requestBluetoothPermissions()
        }
        setContent {
            HidTouchpadTheme {
                HidTouchpadRoot(
                    activity = this,
                    hid = app.hid,
                    preferences = app.preferences,
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (captureVolumeKeys && volumeKey) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                onVolumeKey?.invoke(event.keyCode == KeyEvent.KEYCODE_VOLUME_UP)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onStart() {
        super.onStart()
        permissionGranted = hasBluetoothPermissions()
        bluetoothEnabled = app.hid.isBluetoothEnabled()
        if (!permissionGranted) {
            app.hid.reportPermissionMissing()
        } else {
            app.hid.onForeground()
        }
    }

    override fun onStop() {
        app.hid.onBackground()
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            app.hid.release()
        }
        super.onDestroy()
    }

    fun requestBluetoothPermissions() {
        val needed = runtimeBluetoothPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isEmpty()) {
            permissionGranted = true
        } else {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    fun requestEnableBluetooth() {
        enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
    }

    fun requestDiscoverable() {
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
        }
        startActivity(intent)
    }

    fun openBluetoothSettings() {
        startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openAppPermissions() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    fun appVersionLabel(): String {
        return try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.4.1"
        } catch (_: Exception) {
            "1.4.1"
        }
    }

    fun exitApp() {
        app.hid.release()
        finish()
    }

    private fun hasBluetoothPermissions(): Boolean {
        return runtimeBluetoothPermissions().all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun runtimeBluetoothPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
            )
        } else {
            emptyArray()
        }
    }
}
