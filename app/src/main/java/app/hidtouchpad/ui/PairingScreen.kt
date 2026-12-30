package app.hidtouchpad.ui

import android.bluetooth.BluetoothDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.MainActivity
import app.hidtouchpad.hid.HidController

@Composable
fun PairingScreen(
    activity: MainActivity,
    hid: HidController,
    onHostSelected: (BluetoothDevice) -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    val devices = remember(refresh, activity.permissionGranted, activity.bluetoothEnabled) {
        if (activity.permissionGranted) hid.bondedDevices() else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text("HID Touchpad", color = SoftWhite, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Use this phone as a Bluetooth mouse and keyboard for a Windows laptop. No companion app is required on the laptop.",
            color = Muted,
            fontSize = 15.sp,
        )
        Spacer(Modifier.height(20.dp))

        if (!activity.permissionGranted) {
            InfoCard("Bluetooth permission is required so the phone can advertise as an input device and reconnect to your laptop.")
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Allow Bluetooth") { activity.requestBluetoothPermissions() }
            Spacer(Modifier.height(16.dp))
        }

        if (activity.permissionGranted && !activity.bluetoothEnabled) {
            InfoCard("Turn Bluetooth on to pair or reconnect.")
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Turn on Bluetooth") { activity.requestEnableBluetooth() }
            Spacer(Modifier.height(16.dp))
        }

        if (!hid.hidSupported) {
            InfoCard(hid.lastError ?: "This phone does not support Bluetooth HID Device mode.")
            Spacer(Modifier.height(16.dp))
        } else if (hid.lastError != null) {
            InfoCard(hid.lastError ?: "")
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Retry") { hid.retryNow() }
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Open Bluetooth settings") { activity.openBluetoothSettings() }
            Spacer(Modifier.height(16.dp))
        }

        Text("Paired devices", color = SoftWhite, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        if (devices.isEmpty()) {
            InfoCard("No paired computers yet. Make this phone discoverable, then add it from Windows Bluetooth settings.")
        } else {
            devices.forEach { device ->
                DeviceRow(
                    name = hid.safeName(device),
                    address = device.address,
                    onClick = {
                        hid.selectHost(device)
                        onHostSelected(device)
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton("Make phone discoverable") {
            if (!activity.permissionGranted) {
                activity.requestBluetoothPermissions()
            } else if (!activity.bluetoothEnabled) {
                activity.requestEnableBluetooth()
            } else {
                activity.requestDiscoverable()
            }
        }
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Refresh paired list") { refresh++ }
        Spacer(Modifier.height(20.dp))
        Text(
            "On Windows: Settings → Bluetooth & devices → Add device → Bluetooth. Choose this phone, then return here and tap the laptop in the list.",
            color = Muted,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun DeviceRow(name: String, address: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Panel)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Text(name, color = SoftWhite, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(address, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun InfoCard(text: String) {
    Text(
        text = text,
        color = SoftWhite,
        fontSize = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Panel)
            .padding(14.dp),
    )
}

@Composable
fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SoftWhite, contentColor = NightBlack),
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Chip, contentColor = SoftWhite),
    ) {
        Text(label)
    }
}
