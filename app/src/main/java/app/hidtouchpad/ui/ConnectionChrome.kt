package app.hidtouchpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.KeyboardCommandKey
import androidx.compose.material.icons.outlined.Mouse
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.hid.HidController

enum class AppTab(
    val label: String,
    val icon: ImageVector,
) {
    TOUCHPAD("Touchpad", Icons.Outlined.Mouse),
    PRESENTATION("Present", Icons.Outlined.Slideshow),
    MEDIA("Media", Icons.Outlined.MusicNote),
    YOUTUBE("YouTube", Icons.Outlined.SmartDisplay),
    SHORTCUTS("Shortcuts", Icons.Outlined.KeyboardCommandKey),
    NUMPAD("Keypad", Icons.Outlined.Dialpad),
}

@Composable
fun ConnectionTopBar(
    status: HidController.Status,
    hostName: String,
    error: String?,
    onOpenDiagnostics: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
) {
    val diagnosticsEnabled = status != HidController.Status.CONNECTED
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(
            status = status,
            onClick = if (diagnosticsEnabled) onOpenDiagnostics else null,
        )
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (diagnosticsEnabled) Modifier.clickable(onClick = onOpenDiagnostics) else Modifier,
                ),
        ) {
            Text(hostName, color = SoftWhite, fontSize = 14.sp, maxLines = 1)
            Text(
                text = when (status) {
                    HidController.Status.CONNECTED -> "Connected"
                    HidController.Status.CONNECTING ->
                        (error ?: "Connecting…") + " · tap for diagnostics"
                    HidController.Status.DISCONNECTED ->
                        (error ?: "Disconnected") + " · tap for diagnostics"
                },
                color = Muted,
                fontSize = 12.sp,
                maxLines = 4,
            )
        }
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Settings",
            tint = SoftWhite,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onSettings)
                .padding(6.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "Exit",
            color = SoftWhite,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Panel)
                .clickable(onClick = onExit)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun StatusDot(status: HidController.Status, onClick: (() -> Unit)?) {
    val color = when (status) {
        HidController.Status.CONNECTED -> ConnectedGreen
        HidController.Status.CONNECTING -> ConnectingAmber
        HidController.Status.DISCONNECTED -> DisconnectedRed
    }
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    )
}

@Composable
fun AppTabBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Panel)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AppTab.entries.forEach { tab ->
            val active = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) SoftWhite else Panel)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (active) NightBlack else SoftWhite,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    tab.label,
                    color = if (active) NightBlack else SoftWhite,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
fun LargeActionButton(
    label: String,
    subtitle: String? = null,
    background: androidx.compose.ui.graphics.Color = Chip,
    foreground: androidx.compose.ui.graphics.Color = SoftWhite,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (subtitle != null) "$label, $subtitle" else label }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = foreground,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                color = foreground.copy(alpha = 0.75f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
