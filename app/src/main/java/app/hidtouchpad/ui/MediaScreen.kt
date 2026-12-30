package app.hidtouchpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.R
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.ConsumerControl

private val MediaButtonHeight = 72.dp
private val MediaTransportHeight = 152.dp
private const val MediaIconFillFraction = 0.66f

@Composable
fun MediaScreen(hid: HidController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text("Media remote", color = SoftWhite, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Sends standard media keys to the laptop. If these buttons do nothing after upgrading, unpair and pair the phone again so Windows reloads the HID descriptor.",
            color = Muted,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MediaTransportHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MediaIconButton(
                icon = Icons.Filled.SkipPrevious,
                contentDescription = "Previous track",
                modifier = Modifier.weight(1f).fillMaxSize(),
                buttonHeight = MediaTransportHeight,
            ) { hid.tapConsumer(ConsumerControl.PREVIOUS_TRACK) }
            MediaPainterButton(
                painter = painterResource(R.drawable.ic_play_pause),
                contentDescription = "Play or pause",
                emphasized = true,
                modifier = Modifier.weight(1.15f).fillMaxSize(),
                buttonHeight = MediaTransportHeight,
            ) { hid.tapConsumer(ConsumerControl.PLAY_PAUSE) }
            MediaIconButton(
                icon = Icons.Filled.SkipNext,
                contentDescription = "Next track",
                modifier = Modifier.weight(1f).fillMaxSize(),
                buttonHeight = MediaTransportHeight,
            ) { hid.tapConsumer(ConsumerControl.NEXT_TRACK) }
        }
        Spacer(Modifier.height(8.dp))
        MediaIconButton(
            icon = Icons.Filled.Stop,
            contentDescription = "Stop",
            modifier = Modifier.fillMaxWidth(),
        ) { hid.tapConsumer(ConsumerControl.STOP) }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MediaIconButton(
                icon = Icons.AutoMirrored.Filled.VolumeDown,
                contentDescription = "Volume down",
                modifier = Modifier.weight(1f),
            ) { hid.tapConsumer(ConsumerControl.VOLUME_DOWN) }
            MediaIconButton(
                icon = Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = "Mute",
                modifier = Modifier.weight(1f),
            ) { hid.tapConsumer(ConsumerControl.MUTE) }
            MediaIconButton(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Volume up",
                modifier = Modifier.weight(1f),
            ) { hid.tapConsumer(ConsumerControl.VOLUME_UP) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MediaIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier,
    emphasized: Boolean = false,
    buttonHeight: Dp = MediaButtonHeight,
    onClick: () -> Unit,
) {
    MediaPainterButton(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        modifier = modifier,
        emphasized = emphasized,
        buttonHeight = buttonHeight,
        onClick = onClick,
    )
}

@Composable
private fun MediaPainterButton(
    painter: Painter,
    contentDescription: String,
    modifier: Modifier,
    emphasized: Boolean = false,
    buttonHeight: Dp = MediaButtonHeight,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(if (emphasized) SoftWhite else Chip)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = if (emphasized) NightBlack else SoftWhite,
            modifier = Modifier.size(buttonHeight * MediaIconFillFraction),
        )
    }
}
