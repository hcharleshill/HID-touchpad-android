package app.hidtouchpad.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.HidStroke
import app.hidtouchpad.input.YouTubeJumpRuler
import app.hidtouchpad.input.YouTubeShortcuts
import kotlinx.coroutines.delay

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
                YtIconButton(
                    icon = Icons.Filled.Replay10,
                    contentDescription = "Back 10 seconds",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.back10Seconds) }
                YtIconButton(
                    icon = Icons.Filled.PlayArrow,
                    contentDescription = "Play or pause",
                    emphasized = true,
                    modifier = Modifier.weight(1.4f),
                ) { hid.tapStroke(YouTubeShortcuts.playPause) }
                YtIconButton(
                    icon = Icons.Filled.Forward10,
                    contentDescription = "Forward 10 seconds",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.forward10Seconds) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtIconButton(
                    icon = Icons.Filled.Replay5,
                    contentDescription = "Back 5 seconds",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.back5Seconds) }
                YtIconButton(
                    icon = Icons.Filled.Forward5,
                    contentDescription = "Forward 5 seconds",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.forward5Seconds) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtIconButton(
                    icon = Icons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = "Volume down",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.volumeDown) }
                YtIconButton(
                    icon = Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Mute",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.mute) }
                YtIconButton(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume up",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.volumeUp) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtIconButton(
                    icon = Icons.Filled.Fullscreen,
                    contentDescription = "Fullscreen",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.fullscreen) }
                YtTextButton(
                    label = "Theater",
                    contentDescription = "Theater mode",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.theaterMode) }
                YtIconButton(
                    icon = Icons.Filled.ClosedCaption,
                    contentDescription = "Captions",
                    label = "CC",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.captions) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtIconButton(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = "Previous video",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.previousVideo) }
                YtIconButton(
                    icon = Icons.Filled.SkipNext,
                    contentDescription = "Next video",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.nextVideo) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YtEmojiButton(
                    emoji = "🐢",
                    label = "Slower",
                    contentDescription = "Slower",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.slower) }
                YtEmojiButton(
                    emoji = "🐇",
                    label = "Faster",
                    contentDescription = "Faster",
                    modifier = Modifier.weight(1f),
                ) { hid.tapStroke(YouTubeShortcuts.faster) }
            }
            Spacer(Modifier.height(12.dp))
            Text("Jump", color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                "Tap or drag the ruler. 0 restarts, 100 jumps to the end.",
                color = Muted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(6.dp))
            JumpRuler(hid)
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
                    YtTextButton("Start", "Start of video", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.start)
                    }
                    YtTextButton("End", "End of video", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.end)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtTextButton("Frame −", "Previous frame", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.frameBack)
                    }
                    YtIconButton(
                        icon = Icons.Filled.PlayArrow,
                        contentDescription = "Play or pause",
                        emphasized = true,
                        modifier = Modifier.weight(1f),
                    ) { hid.tapStroke(YouTubeShortcuts.playPause) }
                    YtTextButton("Frame +", "Next frame", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.frameForward)
                    }
                }
                Text("Frame step works while the video is paused.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtTextButton("Prev chapter", "Previous chapter", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.previousChapter)
                    }
                    YtTextButton("Next chapter", "Next chapter", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.nextChapter)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtTextButton("Miniplayer", "Miniplayer", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.miniplayer)
                    }
                    SearchIconButton(Modifier.weight(1f)) {
                        hid.resetTypedText()
                        hid.tapStroke(YouTubeShortcuts.search)
                        searchSession += 1
                        searchImeSeen = false
                        searchKeyboardOpen = true
                    }
                    YtIconButton(
                        icon = Icons.Filled.FullscreenExit,
                        contentDescription = "Exit fullscreen",
                        modifier = Modifier.weight(1f),
                    ) { hid.tapStroke(YouTubeShortcuts.exitFullscreen) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtTextButton("Caption −", "Smaller captions", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.captionSmaller)
                    }
                    YtTextButton("Caption +", "Larger captions", Modifier.weight(1f)) {
                        hid.tapStroke(YouTubeShortcuts.captionBigger)
                    }
                }
                Spacer(Modifier.height(8.dp))
                YtTextButton("Show shortcuts", "Show shortcuts", Modifier.fillMaxWidth()) {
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
private fun JumpRuler(hid: HidController) {
    var selected by remember { mutableIntStateOf(-1) }
    var highlightToken by remember { mutableIntStateOf(0) }
    LaunchedEffect(highlightToken) {
        if (selected >= 0) {
            delay(700)
            selected = -1
        }
    }
    val insetPx = with(LocalDensity.current) { 18.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Chip)
            .semantics { contentDescription = "Jump ruler, 0 to 100 percent" }
            .pointerInput(insetPx) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var lastX = down.position.x
                    selected = tickAt(lastX, size.width.toFloat(), insetPx)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        lastX = change.position.x
                        selected = tickAt(lastX, size.width.toFloat(), insetPx)
                        change.consume()
                        if (!change.pressed) {
                            hid.tapStroke(YouTubeJumpRuler.strokeForPercent(selected))
                            highlightToken += 1
                            break
                        }
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 28.dp)) {
            val baseline = size.height * 0.55f
            YouTubeJumpRuler.ticks.forEach { percent ->
                val x = size.width * (percent / 100f)
                val major = YouTubeJumpRuler.isMajorTick(percent)
                val tickHeight = if (major) size.height * 0.9f else size.height * 0.48f
                val active = selected == percent
                drawLine(
                    color = if (active) SoftWhite else SoftWhite.copy(alpha = 0.72f),
                    start = Offset(x, baseline - tickHeight / 2f),
                    end = Offset(x, baseline + tickHeight / 2f),
                    strokeWidth = if (active) 7f else if (major) 4.5f else 3f,
                )
            }
        }
        Text(
            "0",
            color = SoftWhite,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 8.dp),
        )
        Text(
            "50",
            color = SoftWhite,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
        Text(
            "100",
            color = SoftWhite,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp),
        )
    }
}

private fun tickAt(x: Float, width: Float, inset: Float): Int {
    val track = (width - inset * 2f).coerceAtLeast(1f)
    val fraction = ((x - inset) / track).coerceIn(0f, 1f)
    return YouTubeJumpRuler.nearestPercent(fraction)
}

@Composable
private fun YtIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier,
    label: String? = null,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (emphasized) SoftWhite else Chip)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (emphasized) NightBlack else SoftWhite,
            modifier = Modifier.size(28.dp),
        )
        if (label != null) {
            Text(
                label,
                color = if (emphasized) NightBlack else SoftWhite,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun YtEmojiButton(
    emoji: String,
    label: String,
    contentDescription: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Chip)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 22.sp, maxLines = 1)
        Text(
            label,
            color = SoftWhite,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun YtTextButton(
    label: String,
    contentDescription: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Chip)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = SoftWhite,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SearchIconButton(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Chip)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Search" },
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

private fun HidController.tapStroke(stroke: HidStroke) {
    tapKey(stroke.usage, stroke.modifiers)
}
