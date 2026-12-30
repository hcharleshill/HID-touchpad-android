package app.hidtouchpad.ui

import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import app.hidtouchpad.MainActivity
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.gesture.GestureEngine
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.hid.HidReports
import app.hidtouchpad.input.KeyMapper

@Composable
fun TouchpadScreen(
    activity: MainActivity,
    hid: HidController,
    preferences: AppPreferences,
    showSettings: Boolean,
    onShowSettings: (Boolean) -> Unit,
    onChangeHost: () -> Unit,
    onExit: () -> Unit,
) {
    var keyboardOpen by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(!preferences.seenGestureHelp) }
    var sensitivity by remember { mutableFloatStateOf(preferences.sensitivity) }
    var naturalScroll by remember { mutableStateOf(preferences.naturalScroll) }
    var modifiers by remember { mutableIntStateOf(hid.currentModifiers()) }
    var dragLocked by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBlack)
            .systemBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        TopBar(
            status = hid.status,
            hostName = hid.hostName ?: hid.savedHostLabel(),
            error = hid.lastError,
            onRetry = { hid.retryNow() },
            onSettings = { onShowSettings(true) },
            onExit = onExit,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(TouchSurface),
        ) {
            TouchpadSurface(
                hid = hid,
                sensitivity = sensitivity,
                naturalScroll = naturalScroll,
                onDragLockChanged = { dragLocked = it },
            )
            if (showHelp) {
                GestureHelpOverlay(
                    onDismiss = {
                        showHelp = false
                        preferences.seenGestureHelp = true
                    },
                )
            }
            if (dragLocked) {
                Text(
                    "Drag lock",
                    color = SoftWhite,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Chip)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (keyboardOpen) {
            Spacer(Modifier.height(8.dp))
            KeyboardPanel(
                hid = hid,
                modifiers = modifiers,
                onModifiersChanged = { modifiers = it },
                onClose = { keyboardOpen = false },
            )
        }
        Spacer(Modifier.height(10.dp))
        BottomBar(
            keyboardOpen = keyboardOpen,
            onLeftClick = { hid.click(HidReports.BUTTON_LEFT) },
            onRightClick = { hid.click(HidReports.BUTTON_RIGHT) },
            onKeyboard = { keyboardOpen = !keyboardOpen },
        )
    }

    if (showSettings) {
        SettingsSheet(
            sensitivity = sensitivity,
            naturalScroll = naturalScroll,
            onSensitivity = {
                sensitivity = it
                preferences.sensitivity = it
            },
            onNaturalScroll = {
                naturalScroll = it
                preferences.naturalScroll = it
            },
            onShowHelp = {
                showHelp = true
                onShowSettings(false)
            },
            onChangeHost = {
                onShowSettings(false)
                onChangeHost()
            },
            onClose = { onShowSettings(false) },
        )
    }
}

@Composable
private fun TopBar(
    status: HidController.Status,
    hostName: String,
    error: String?,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(status = status, onClick = onRetry)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(hostName, color = SoftWhite, fontSize = 14.sp, maxLines = 1)
            Text(
                text = when (status) {
                    HidController.Status.CONNECTED -> "Connected"
                    HidController.Status.CONNECTING -> "Connecting…"
                    HidController.Status.DISCONNECTED -> error ?: "Disconnected · tap dot to retry"
                },
                color = Muted,
                fontSize = 12.sp,
                maxLines = 1,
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
private fun StatusDot(status: HidController.Status, onClick: () -> Unit) {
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
            .clickable(onClick = onClick),
    )
}

@Composable
private fun BottomBar(
    keyboardOpen: Boolean,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onKeyboard: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ClickButton(
            label = "Left Click",
            background = SoftWhite,
            foreground = NightBlack,
            modifier = Modifier.weight(1f),
            onClick = onLeftClick,
        )
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (keyboardOpen) SoftWhite else Chip)
                .clickable(onClick = onKeyboard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Keyboard,
                contentDescription = "Keyboard",
                tint = if (keyboardOpen) NightBlack else SoftWhite,
            )
        }
        ClickButton(
            label = "Right Click",
            background = Chip,
            foreground = SoftWhite,
            modifier = Modifier.weight(1f),
            onClick = onRightClick,
        )
    }
}

@Composable
private fun ClickButton(
    label: String,
    background: Color,
    foreground: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = foreground, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
private fun TouchpadSurface(
    hid: HidController,
    sensitivity: Float,
    naturalScroll: Boolean,
    onDragLockChanged: (Boolean) -> Unit,
) {
    val engine = remember { GestureEngine() }
    val latestSensitivity = remember { floatArrayOf(sensitivity) }
    val latestNatural = remember { booleanArrayOf(naturalScroll) }
    latestSensitivity[0] = sensitivity
    latestNatural[0] = naturalScroll
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            View(context).apply {
                isClickable = true
                val handler = Handler(Looper.getMainLooper())
                val longPress = Runnable {
                    handleOutputs(
                        engine.onTick(System.currentTimeMillis()),
                        hid,
                        latestSensitivity[0],
                        latestNatural[0],
                        this,
                        onDragLockChanged,
                    )
                }
                setOnTouchListener { view, event ->
                    val mapped = mapTouch(event) ?: return@setOnTouchListener true
                    if (mapped.action == GestureEngine.Action.DOWN) {
                        handler.removeCallbacks(longPress)
                        handler.postDelayed(longPress, 450)
                    }
                    if (mapped.action == GestureEngine.Action.UP || mapped.action == GestureEngine.Action.CANCEL) {
                        handler.removeCallbacks(longPress)
                    }
                    val outputs = engine.onTouch(mapped)
                    if (outputs.any { it is GestureEngine.Output.Move || it is GestureEngine.Output.Scroll }) {
                        handler.removeCallbacks(longPress)
                    }
                    handleOutputs(
                        outputs,
                        hid,
                        latestSensitivity[0],
                        latestNatural[0],
                        view,
                        onDragLockChanged,
                    )
                    true
                }
            }
        },
    )
}

private fun handleOutputs(
    outputs: List<GestureEngine.Output>,
    hid: HidController,
    sensitivity: Float,
    naturalScroll: Boolean,
    view: View,
    onDragLockChanged: (Boolean) -> Unit,
) {
    for (output in outputs) {
        when (output) {
            is GestureEngine.Output.Move -> hid.moveBy(output.dx, output.dy, sensitivity)
            is GestureEngine.Output.Scroll -> hid.scrollBy(output.dx, output.dy, naturalScroll)
            GestureEngine.Output.LeftClick -> {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                hid.click(HidReports.BUTTON_LEFT)
            }
            GestureEngine.Output.RightClick -> {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                hid.click(HidReports.BUTTON_RIGHT)
            }
            GestureEngine.Output.MiddleClick -> {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                hid.click(HidReports.BUTTON_MIDDLE)
            }
            GestureEngine.Output.DragLockEngaged -> {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                hid.setLeftButton(true)
                onDragLockChanged(true)
            }
            GestureEngine.Output.DragLockReleased -> {
                hid.setLeftButton(false)
                onDragLockChanged(false)
            }
        }
    }
}

private fun mapTouch(event: MotionEvent): GestureEngine.TouchEvent? {
    val action = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> GestureEngine.Action.DOWN
        MotionEvent.ACTION_POINTER_DOWN -> GestureEngine.Action.POINTER_DOWN
        MotionEvent.ACTION_MOVE -> GestureEngine.Action.MOVE
        MotionEvent.ACTION_POINTER_UP -> GestureEngine.Action.POINTER_UP
        MotionEvent.ACTION_UP -> GestureEngine.Action.UP
        MotionEvent.ACTION_CANCEL -> GestureEngine.Action.CANCEL
        else -> return null
    }
    val pointers = ArrayList<GestureEngine.Pointer>(event.pointerCount)
    for (i in 0 until event.pointerCount) {
        if (action == GestureEngine.Action.POINTER_UP && i == event.actionIndex) continue
        pointers += GestureEngine.Pointer(event.getPointerId(i), event.getX(i), event.getY(i))
    }
    return GestureEngine.TouchEvent(action, pointers, event.eventTime)
}

@Composable
private fun GestureHelpOverlay(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC1C1C1E))
            .clickable(onClick = onDismiss)
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Panel)
                .padding(16.dp),
        ) {
            Text("TRACKPAD GESTURES", color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            HelpRow("Left Click", "1-Finger Tap")
            HelpRow("Right Click", "2-Finger Tap")
            HelpRow("Double Click", "Double Tap")
            HelpRow("Middle Click", "3-Finger Tap")
            HelpRow("Drag Lock", "Long Press")
            HelpRow("Vertical Scroll", "2-Finger Scroll")
            HelpRow("Horizontal Scroll", "2-Finger Pan")
            Spacer(Modifier.height(12.dp))
            Text(
                "Tap anywhere to dismiss",
                color = Muted,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HelpRow(label: String, gesture: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = SoftWhite, fontSize = 15.sp)
        Text(
            gesture,
            color = SoftWhite,
            fontSize = 13.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Chip)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun KeyboardPanel(
    hid: HidController,
    modifiers: Int,
    onModifiersChanged: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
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
            ExtraKey("Hide", onClick = onClose)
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
                    hint = "Type to the laptop"
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI
                    inputType = EditorInfo.TYPE_CLASS_TEXT or
                        EditorInfo.TYPE_TEXT_FLAG_AUTO_CORRECT or
                        EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
                    setSingleLine(false)
                    maxLines = 2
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
                    post {
                        requestFocus()
                        val imm = ctx.getSystemService(InputMethodManager::class.java)
                        imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                    }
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
        Text(label, color = if (selected) NightBlack else SoftWhite, fontSize = 13.sp)
    }
}

@Composable
private fun SettingsSheet(
    sensitivity: Float,
    naturalScroll: Boolean,
    onSensitivity: (Float) -> Unit,
    onNaturalScroll: (Boolean) -> Unit,
    onShowHelp: () -> Unit,
    onChangeHost: () -> Unit,
    onClose: () -> Unit,
) {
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
                .systemBarsPadding(),
        ) {
            Text("Settings", color = SoftWhite, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(16.dp))
            Text("Pointer sensitivity", color = SoftWhite)
            Slider(value = sensitivity, onValueChange = onSensitivity, valueRange = 0.4f..3.0f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Natural scrolling", color = SoftWhite)
                Switch(checked = naturalScroll, onCheckedChange = onNaturalScroll)
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Show gesture help", onShowHelp)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Change laptop", onChangeHost)
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Done", onClose)
        }
    }
}
