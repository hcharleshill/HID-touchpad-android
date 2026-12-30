package app.hidtouchpad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.HidStroke
import app.hidtouchpad.input.YouTubeShortcuts

@Composable
fun YouTubeScreen(
    hid: HidController,
    volumeSeekEnabled: Boolean,
    onVolumeSeekChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text("YouTube", color = SoftWhite, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Focus the YouTube window in the laptop browser. These buttons send YouTube’s keyboard shortcuts.",
            color = Muted,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YtButton("−10s", "J", Modifier.weight(1f).height(72.dp)) {
                hid.tapStroke(YouTubeShortcuts.back10Seconds)
            }
            YtButton(
                "Play / Pause",
                "K",
                Modifier.weight(1.6f).height(96.dp),
                emphasized = true,
            ) { hid.tapStroke(YouTubeShortcuts.playPause) }
            YtButton("+10s", "L", Modifier.weight(1f).height(72.dp)) {
                hid.tapStroke(YouTubeShortcuts.forward10Seconds)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YtButton("−5s", "←", Modifier.weight(1f).height(64.dp)) {
                hid.tapStroke(YouTubeShortcuts.back5Seconds)
            }
            YtButton("+5s", "→", Modifier.weight(1f).height(64.dp)) {
                hid.tapStroke(YouTubeShortcuts.forward5Seconds)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YtButton("Vol −", "↓", Modifier.weight(1f).height(60.dp)) {
                hid.tapStroke(YouTubeShortcuts.volumeDown)
            }
            YtButton("Mute", "M", Modifier.weight(1f).height(60.dp)) {
                hid.tapStroke(YouTubeShortcuts.mute)
            }
            YtButton("Vol +", "↑", Modifier.weight(1f).height(60.dp)) {
                hid.tapStroke(YouTubeShortcuts.volumeUp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YtButton("Fullscreen", "F", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.fullscreen)
            }
            YtButton("Theater", "T", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.theaterMode)
            }
            YtButton("Captions", "C", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.captions)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YtButton("Previous", "Shift+P", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.previousVideo)
            }
            YtButton("Next", "Shift+N", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.nextVideo)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YtButton("Slower", "Shift+,", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.slower)
            }
            YtButton("Faster", "Shift+.", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.faster)
            }
            YtButton("Restart", "0", Modifier.weight(1f).height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.restart)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Volume keys seek ±10s", color = SoftWhite, fontSize = 14.sp)
                Text("Off by default. Volume up sends L, volume down sends J.", color = Muted, fontSize = 12.sp)
            }
            Switch(checked = volumeSeekEnabled, onCheckedChange = onVolumeSeekChange)
        }
    }
}

@Composable
private fun YtButton(
    label: String,
    shortcut: String,
    modifier: Modifier,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    LargeActionButton(
        label = label,
        subtitle = shortcut,
        background = if (emphasized) SoftWhite else Chip,
        foreground = if (emphasized) NightBlack else SoftWhite,
        modifier = modifier,
        onClick = onClick,
    )
}

private fun HidController.tapStroke(stroke: HidStroke) {
    tapKey(stroke.usage, stroke.modifiers)
}
