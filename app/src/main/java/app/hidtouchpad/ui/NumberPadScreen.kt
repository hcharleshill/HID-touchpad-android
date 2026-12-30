package app.hidtouchpad.ui

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.CodeSanitizer
import app.hidtouchpad.input.KeyMapper

@Composable
fun NumberPadScreen(
    hid: HidController,
    preferences: AppPreferences,
    headerExpanded: Boolean,
    onHeaderExpandedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var field by remember { mutableStateOf("") }
    var stripSeparators by remember { mutableStateOf(preferences.stripCodeSeparators) }
    var enterAfterSend by remember { mutableStateOf(preferences.pressEnterAfterSend) }
    var pasteMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TabHeader(
            title = "Number pad",
            explainer = "Type digits on the laptop, or paste a 2FA code from the phone clipboard and send it. Codes are not saved.",
            expanded = headerExpanded,
            onExpandedChange = onHeaderExpandedChange,
            bottomSpacing = 12.dp,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Panel)
                .padding(14.dp),
        ) {
            Text(
                text = field.ifEmpty { "Paste or type a code" },
                color = if (field.isEmpty()) Muted else SoftWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallPadButton("Paste", Modifier.weight(1f)) {
                val pasted = readClipboardText(context)
                if (pasted.isBlank()) {
                    pasteMessage = "Clipboard is empty. Copy the code on the phone, keep this app open, then tap Paste."
                } else {
                    field = CodeSanitizer.sanitize(pasted, stripSeparators)
                    pasteMessage = null
                }
            }
            SmallPadButton("Clear", Modifier.weight(1f)) {
                field = ""
                pasteMessage = null
            }
            SmallPadButton("Send", Modifier.weight(1f), emphasized = true) {
                val payload = CodeSanitizer.sanitize(field, stripSeparators)
                hid.typeText(payload, enterAfterSend)
                pasteMessage = if (payload.isEmpty() && !enterAfterSend) {
                    "Nothing to send"
                } else {
                    "Sent to the laptop"
                }
            }
        }
        if (pasteMessage != null) {
            Text(pasteMessage!!, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            label = "Strip spaces and dashes",
            checked = stripSeparators,
            onChecked = {
                stripSeparators = it
                preferences.stripCodeSeparators = it
                if (field.isNotEmpty()) {
                    field = CodeSanitizer.sanitize(field, it)
                }
            },
        )
        ToggleRow(
            label = "Press Enter after sending",
            checked = enterAfterSend,
            onChecked = {
                enterAfterSend = it
                preferences.pressEnterAfterSend = it
            },
        )
        Spacer(Modifier.height(10.dp))
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "Tab"),
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { label ->
                    KeypadKey(label, Modifier.weight(1f)) {
                        when (label) {
                            "Tab" -> hid.tapKey(KeyMapper.KEY_TAB)
                            "." -> hid.tapKey(KeyMapper.KEY_PERIOD)
                            else -> hid.tapKey(KeyMapper.topRowDigit(label.toInt()).usage)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeypadKey("Backspace", Modifier.weight(1f)) { hid.sendBackspace() }
            KeypadKey("Enter", Modifier.weight(1f), emphasized = true) { hid.tapKey(KeyMapper.KEY_ENTER) }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = SoftWhite, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun SmallPadButton(
    label: String,
    modifier: Modifier,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (emphasized) SoftWhite else Chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (emphasized) NightBlack else SoftWhite,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun KeypadKey(
    label: String,
    modifier: Modifier,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (emphasized) SoftWhite else Chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (emphasized) NightBlack else SoftWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

private fun readClipboardText(context: Context): String {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = clipboard.primaryClip ?: return ""
    if (clip.itemCount <= 0) return ""
    return clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
}
