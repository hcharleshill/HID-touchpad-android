package app.hidtouchpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.WebAsset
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
import app.hidtouchpad.input.WindowsShortcut
import app.hidtouchpad.input.WindowsShortcuts

@Composable
fun ShortcutsScreen(
    hid: HidController,
    headerExpanded: Boolean,
    onHeaderExpandedChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TabHeader(
            title = "Shortcuts",
            explainer = "Each button sends one Windows shortcut. Alt+Tab keeps Alt held so more taps cycle windows, then releases Alt after a second with no taps.",
            expanded = headerExpanded,
            onExpandedChange = onHeaderExpandedChange,
            bottomSpacing = 12.dp,
        )
        ShortcutSection("System", WindowsShortcuts.system, hid)
        ShortcutSection("Window", WindowsShortcuts.window, hid)
        ShortcutSection("Edit", WindowsShortcuts.edit, hid)
        ShortcutSection("Browser", WindowsShortcuts.browser, hid)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ShortcutSection(
    title: String,
    shortcuts: List<WindowsShortcut>,
    hid: HidController,
) {
    Text(
        title,
        color = Muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 8.dp, top = 4.dp),
    )
    shortcuts.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            row.forEach { shortcut ->
                ShortcutButton(
                    shortcut = shortcut,
                    icon = iconFor(shortcut.id),
                    modifier = Modifier.weight(1f),
                ) {
                    if (shortcut.id == WindowsShortcuts.altTab.id) {
                        hid.tapAltTab()
                    } else {
                        hid.tapShortcut(shortcut)
                    }
                }
            }
            if (row.size == 1) {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ShortcutButton(
    shortcut: WindowsShortcut,
    icon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val description = "${shortcut.label}, ${shortcut.chord}"
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Chip)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = SoftWhite,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            shortcut.label,
            color = SoftWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun iconFor(id: String): ImageVector = when (id) {
    "lock" -> Icons.Filled.Lock
    "desktop" -> Icons.Filled.DesktopWindows
    "task_view" -> Icons.Filled.WebAsset
    "alt_tab" -> Icons.AutoMirrored.Filled.KeyboardTab
    "task_manager" -> Icons.Filled.Speed
    "ctrl_alt_del" -> Icons.Filled.Security
    "run" -> Icons.AutoMirrored.Filled.Launch
    "settings" -> Icons.Filled.Settings
    "explorer" -> Icons.Filled.Folder
    "snip" -> Icons.Filled.Crop
    "clipboard" -> Icons.Filled.ContentPaste
    "emoji" -> Icons.Filled.EmojiEmotions
    "start" -> Icons.Filled.Apps
    "print_screen" -> Icons.Filled.Screenshot
    "close" -> Icons.Filled.Close
    "maximize" -> Icons.Filled.OpenInFull
    "minimize" -> Icons.Filled.KeyboardArrowDown
    "snap_left" -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
    "snap_right" -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    "monitor_left" -> Icons.Filled.Monitor
    "monitor_right" -> Icons.Filled.Monitor
    "copy" -> Icons.Filled.ContentCopy
    "cut" -> Icons.Filled.ContentCut
    "paste" -> Icons.Filled.ContentPaste
    "undo" -> Icons.AutoMirrored.Filled.Undo
    "redo" -> Icons.AutoMirrored.Filled.Redo
    "select_all" -> Icons.Filled.SelectAll
    "find" -> Icons.Filled.Search
    "save" -> Icons.Filled.Save
    "new_tab" -> Icons.Filled.Tab
    "close_tab" -> Icons.Filled.Close
    "reopen_tab" -> Icons.Filled.Refresh
    "next_tab" -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    "prev_tab" -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
    "refresh" -> Icons.Filled.Refresh
    "address" -> Icons.Filled.FindInPage
    "escape" -> Icons.Filled.KeyboardArrowUp
    else -> Icons.Filled.Apps
}
