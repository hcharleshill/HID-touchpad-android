package app.hidtouchpad.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.hid.HidDiagnosticsSnapshot

@Composable
fun DiagnosticsSheet(
    snapshot: HidDiagnosticsSnapshot,
    onRetry: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onTestMouse: () -> Unit,
    onTestKeyboard: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Panel)
                .clickable(enabled = false, onClick = {})
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("Diagnostics", color = SoftWhite, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "This screen shows why the phone is not acting as the laptop mouse and keyboard.",
                color = Muted,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(14.dp))
            DiagnosticRow("Bluetooth", if (snapshot.bluetoothOn) "On" else "Off")
            snapshot.permissions.forEach { permission ->
                DiagnosticRow(
                    permissionLabel(permission.name),
                    if (permission.granted) "Granted" else "Denied",
                )
            }
            DiagnosticRow("HID service", if (snapshot.hidProxyConnected) "Ready" else "Not ready")
            DiagnosticRow("Register result", snapshot.registerAppResult)
            DiagnosticRow("Registration callback", snapshot.appStatusChanged)
            DiagnosticRow("Registered", if (snapshot.registered) "Yes" else "No")
            DiagnosticRow("Register attempts failed", snapshot.failedRegisterAttempts.toString())
            DiagnosticRow("Last error", snapshot.lastErrorCode)
            DiagnosticRow("Last reason", snapshot.lastErrorReason)
            DiagnosticRow("Last error time", snapshot.lastErrorTimestamp)
            DiagnosticRow("Laptop name", snapshot.savedHostName)
            DiagnosticRow("Laptop address", snapshot.savedHostAddress)
            DiagnosticRow("Laptop pairing", snapshot.hostBondState)
            DiagnosticRow("Laptop connection", snapshot.hostConnectionState)
            DiagnosticRow("Last sendReport", snapshot.lastSendReport)
            DiagnosticRow("App version", snapshot.appVersion)
            DiagnosticRow("Android", snapshot.androidVersion)
            Spacer(Modifier.height(14.dp))
            Text("Recent state changes", color = SoftWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (snapshot.transitionLog.isEmpty()) {
                Text("No state changes yet.", color = Muted, fontSize = 13.sp)
            } else {
                snapshot.transitionLog.forEach { line ->
                    Text(line, color = SoftWhite, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("What to try", color = SoftWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            snapshot.recoverySteps().forEachIndexed { index, step ->
                Text(
                    "${index + 1}. $step",
                    color = SoftWhite,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Retry", onRetry)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Test mouse", onTestMouse)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Test keyboard", onTestKeyboard)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Open Bluetooth settings", onOpenBluetoothSettings)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Open app permissions", onOpenAppPermissions)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Copy diagnostics") {
                copyDiagnostics(context, snapshot.asPlainText())
            }
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Close", onClose)
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = SoftWhite, fontSize = 14.sp)
    }
}

private fun permissionLabel(name: String): String = when (name) {
    "BLUETOOTH_CONNECT" -> "Nearby devices: connect"
    "BLUETOOTH_SCAN" -> "Nearby devices: scan"
    "BLUETOOTH_ADVERTISE" -> "Nearby devices: advertise"
    else -> name
}

private fun copyDiagnostics(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("HID Touchpad diagnostics", text))
}
