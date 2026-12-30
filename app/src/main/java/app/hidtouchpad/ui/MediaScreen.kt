package app.hidtouchpad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.ConsumerControl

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
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LargeActionButton(
                label = "Previous",
                subtitle = "Track",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 96.dp),
                onClick = { hid.tapConsumer(ConsumerControl.PREVIOUS_TRACK) },
            )
            LargeActionButton(
                label = "Play / Pause",
                background = SoftWhite,
                foreground = NightBlack,
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 96.dp),
                onClick = { hid.tapConsumer(ConsumerControl.PLAY_PAUSE) },
            )
            LargeActionButton(
                label = "Next",
                subtitle = "Track",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 96.dp),
                onClick = { hid.tapConsumer(ConsumerControl.NEXT_TRACK) },
            )
        }
        Spacer(Modifier.height(10.dp))
        LargeActionButton(
            label = "Stop",
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            onClick = { hid.tapConsumer(ConsumerControl.STOP) },
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LargeActionButton(
                label = "Vol −",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 80.dp),
                onClick = { hid.tapConsumer(ConsumerControl.VOLUME_DOWN) },
            )
            LargeActionButton(
                label = "Mute",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 80.dp),
                onClick = { hid.tapConsumer(ConsumerControl.MUTE) },
            )
            LargeActionButton(
                label = "Vol +",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 80.dp),
                onClick = { hid.tapConsumer(ConsumerControl.VOLUME_UP) },
            )
        }
    }
}
