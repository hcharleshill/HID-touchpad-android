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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    imeVisible: Boolean,
    onVolumeSeekChange: (Boolean) -> Unit,
) {
    var moreOpen by remember { mutableStateOf(false) }
    var searchKeyboardOpen by remember { mutableStateOf(false) }
    var searchImeSeen by remember { mutableStateOf(false) }

    LaunchedEffect(imeVisible, searchKeyboardOpen) {
        if (searchKeyboardOpen && imeVisible) {
            searchImeSeen = true
        } else if (searchKeyboardOpen && searchImeSeen && !imeVisible) {
            searchKeyboardOpen = false
            searchImeSeen = false
        }
    }
    var searchSession by remember { mutableIntStateOf(0) }
    var modifiers by remember { mutableIntStateOf(hid.currentModifiers()) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
        }
        Spacer(Modifier.height(12.dp))
        Text("Jump", color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text("0% restarts the video. Other buttons jump to that point.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        JumpRow(hid, 0..4)
        Spacer(Modifier.height(6.dp))
        JumpRow(hid, 5..9)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Panel)
                .clickable { moreOpen = !moreOpen }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("More", color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(if (moreOpen) "Hide" else "Show", color = Muted, fontSize = 13.sp)
        }
        if (moreOpen) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtButton("Start", "Home", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.start)
                }
                YtButton("End", "End", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.end)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtButton("Frame −", ",", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.frameBack)
                }
                YtButton("Frame +", ".", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.frameForward)
                }
            }
            Text("Frame step works while the video is paused.", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtButton("Prev chapter", "Ctrl+←", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.previousChapter)
                }
                YtButton("Next chapter", "Ctrl+→", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.nextChapter)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtButton("Miniplayer", "I", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.miniplayer)
                }
                SearchIconButton(Modifier.weight(1f).height(58.dp)) {
                    hid.resetTypedText()
                    hid.tapStroke(YouTubeShortcuts.search)
                    searchSession += 1
                    searchImeSeen = false
                    searchKeyboardOpen = true
                }
                YtButton("Exit full", "Esc", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.exitFullscreen)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtButton("Caption −", "−", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.captionSmaller)
                }
                YtButton("Caption +", "Shift+=", Modifier.weight(1f).height(58.dp)) {
                    hid.tapStroke(YouTubeShortcuts.captionBigger)
                }
            }
            Spacer(Modifier.height(8.dp))
            YtButton("Show shortcuts", "Shift+/", Modifier.fillMaxWidth().height(58.dp)) {
                hid.tapStroke(YouTubeShortcuts.showShortcuts)
            }
        }
        Spacer(Modifier.height(10.dp))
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
        Spacer(Modifier.height(8.dp))
    }
        if (searchKeyboardOpen) {
            Spacer(Modifier.height(8.dp))
            key(searchSession) {
                KeyboardPanel(
                    hid = hid,
                    modifiers = modifiers,
                    onModifiersChanged = { modifiers = it },
                    onClose = { searchKeyboardOpen = false },
                )
            }
        }
    }
}

@Composable
private fun JumpRow(hid: HidController, digits: IntRange) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        digits.forEach { digit ->
            YtButton(
                label = "${digit * 10}%",
                shortcut = digit.toString(),
                modifier = Modifier.weight(1f).height(52.dp),
            ) { hid.tapStroke(YouTubeShortcuts.jumpToTenth(digit)) }
        }
    }
}

@Composable
private fun SearchIconButton(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Chip)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search",
            tint = SoftWhite,
            modifier = Modifier.size(28.dp),
        )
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
