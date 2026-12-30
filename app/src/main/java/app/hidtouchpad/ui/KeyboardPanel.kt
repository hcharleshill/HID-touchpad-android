package app.hidtouchpad.ui

import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.KeyMapper

@Composable
fun KeyboardPanel(
    hid: HidController,
    modifiers: Int,
    onModifiersChanged: (Int) -> Unit,
    onClose: () -> Unit,
    hint: String = "Type to the laptop",
    onFieldReady: (EditText) -> Unit = {},
    showNonce: Int = 0,
) {
    val fieldHolder = remember { arrayOfNulls<EditText>(1) }
    DisposableEffect(Unit) {
        onDispose {
            fieldHolder[0]?.let { field ->
                ImeController.hide(field)
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Panel)
            .padding(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            ExtraKey("Esc") { hid.tapKey(KeyMapper.KEY_ESC) }
            ExtraKey("Tab") { hid.tapKey(KeyMapper.KEY_TAB) }
            ExtraKey("←") { hid.tapKey(KeyMapper.KEY_LEFT) }
            ExtraKey("↑") { hid.tapKey(KeyMapper.KEY_UP) }
            ExtraKey("↓") { hid.tapKey(KeyMapper.KEY_DOWN) }
            ExtraKey("→") { hid.tapKey(KeyMapper.KEY_RIGHT) }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            ExtraKey("Ctrl", selected = modifiers and KeyMapper.MOD_LEFT_CTRL != 0) {
                onModifiersChanged(hid.toggleModifier(KeyMapper.MOD_LEFT_CTRL))
            }
            ExtraKey("Alt", selected = modifiers and KeyMapper.MOD_LEFT_ALT != 0) {
                onModifiersChanged(hid.toggleModifier(KeyMapper.MOD_LEFT_ALT))
            }
            ExtraKey("Win", selected = modifiers and KeyMapper.MOD_LEFT_GUI != 0) {
                onModifiersChanged(hid.toggleModifier(KeyMapper.MOD_LEFT_GUI))
            }
            ExtraKey("Bksp") { hid.sendBackspace() }
            ExtraKey("Enter") { hid.sendEnter() }
            ExtraKey("Hide") {
                fieldHolder[0]?.let { ImeController.hide(it) }
                onClose()
            }
        }
        Spacer(Modifier.height(8.dp))
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Chip),
            factory = { ctx ->
                EditText(ctx).apply {
                    setTextColor(android.graphics.Color.WHITE)
                    setHintTextColor(android.graphics.Color.GRAY)
                    this.hint = hint
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI
                    inputType = EditorInfo.TYPE_CLASS_TEXT or
                        EditorInfo.TYPE_TEXT_FLAG_AUTO_CORRECT or
                        EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
                    setSingleLine(false)
                    maxLines = 2
                    isFocusable = true
                    isFocusableInTouchMode = true
                    doAfterTextChanged { editable ->
                        hid.onImeTextChanged(editable?.toString().orEmpty())
                    }
                    setOnEditorActionListener { _, actionId, _ ->
                        if (actionId == EditorInfo.IME_ACTION_SEND) {
                            hid.sendEnter()
                            setText("")
                            hid.resetTypedText()
                            true
                        } else {
                            false
                        }
                    }
                    setOnKeyListener { _, keyCode, event ->
                        if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                            keyCode == android.view.KeyEvent.KEYCODE_DEL &&
                            text.isNullOrEmpty()
                        ) {
                            hid.sendBackspace()
                            true
                        } else {
                            false
                        }
                    }
                    fieldHolder[0] = this
                    onFieldReady(this)
                    post { ImeController.show(this) }
                }
            },
            update = { field ->
                fieldHolder[0] = field
                onFieldReady(field)
                if (showNonce > 0 && !field.hasFocus()) {
                    field.post { ImeController.show(field) }
                }
            },
        )
        Text(
            "Autocorrect is applied on the laptop by sending Backspace plus the replacement text.",
            color = Muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun ExtraKey(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) SoftWhite else Chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, color = if (selected) NightBlack else SoftWhite, fontSize = 13.sp, maxLines = 1)
    }
}
