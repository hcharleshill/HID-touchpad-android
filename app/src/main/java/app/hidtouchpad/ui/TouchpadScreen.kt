package app.hidtouchpad.ui

import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.gesture.GestureEngine
import app.hidtouchpad.gesture.WheelStripMath
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.hid.HidReports
import kotlin.math.abs

@Composable
fun TouchpadScreen(
    hid: HidController,
    preferences: AppPreferences,
    showHelp: Boolean,
    onShowHelpChange: (Boolean) -> Unit,
    keyboardOpen: Boolean,
    imeVisible: Boolean,
    keyboardShowNonce: Int,
    onShowKeyboard: () -> Unit,
    onHideKeyboard: () -> Unit,
) {
    val sensitivity = preferences.sensitivity
    val naturalScroll = preferences.naturalScroll
    var modifiers by remember { mutableIntStateOf(hid.currentModifiers()) }
    var dragLocked by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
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
                        onShowHelpChange(false)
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
                onClose = onHideKeyboard,
                showNonce = keyboardShowNonce,
            )
        }
        Spacer(Modifier.height(10.dp))
        BottomBar(
            naturalScroll = naturalScroll,
            onLeftClick = { hid.click(HidReports.BUTTON_LEFT) },
            onRightClick = { hid.click(HidReports.BUTTON_RIGHT) },
            onMiddleClick = { hid.click(HidReports.BUTTON_MIDDLE) },
            onScroll = { dy -> hid.scrollBy(0f, dy, naturalScroll) },
        )
        Spacer(Modifier.height(8.dp))
        KeyboardToggleBar(
            imeVisible = imeVisible,
            onToggle = {
                if (imeVisible) onHideKeyboard() else onShowKeyboard()
            },
        )
    }
}

@Composable
private fun BottomBar(
    naturalScroll: Boolean,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onMiddleClick: () -> Unit,
    onScroll: (Float) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp),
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
        ScrollStrip(
            naturalScroll = naturalScroll,
            onScroll = onScroll,
            onMiddleClick = onMiddleClick,
        )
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
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = foreground,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ScrollStrip(
    naturalScroll: Boolean,
    onScroll: (Float) -> Unit,
    onMiddleClick: () -> Unit,
) {
    var lastY by remember { mutableStateOf(0f) }
    var lastTime by remember { mutableLongStateOf(0L) }
    Box(
        modifier = Modifier
            .width(40.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(Chip)
            .pointerInput(naturalScroll) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    lastY = down.position.y
                    lastTime = down.uptimeMillis
                    var dragged = false
                    var travel = 0f
                    val slop = viewConfiguration.touchSlop
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            val dy = change.position.y - lastY
                            val dt = (change.uptimeMillis - lastTime).coerceAtLeast(1L)
                            lastY = change.position.y
                            lastTime = change.uptimeMillis
                            travel += abs(dy)
                            if (travel > slop) dragged = true
                            if (dragged && dy != 0f) {
                                onScroll(WheelStripMath.accelerate(dy, dt))
                            }
                            change.consume()
                        } else {
                            if (!dragged) onMiddleClick()
                            break
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 14.dp, horizontal = 10.dp)) {
            val ridges = 7
            val gap = size.height / (ridges + 1)
            for (i in 1..ridges) {
                val y = gap * i
                drawLine(
                    color = SoftWhite.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 3f,
                )
            }
        }
    }
}

@Composable
fun KeyboardToggleBar(
    imeVisible: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (imeVisible) SoftWhite else Panel)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (imeVisible) Icons.Outlined.KeyboardHide else Icons.Outlined.Keyboard,
            contentDescription = if (imeVisible) "Hide keyboard" else "Keyboard",
            tint = if (imeVisible) NightBlack else SoftWhite,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (imeVisible) "Hide keyboard" else "Keyboard",
            color = if (imeVisible) NightBlack else SoftWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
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
    if (action == GestureEngine.Action.UP || action == GestureEngine.Action.CANCEL) {
        return GestureEngine.TouchEvent(action, emptyList(), event.eventTime)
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
fun SettingsSheet(
    sensitivity: Float,
    naturalScroll: Boolean,
    onSensitivity: (Float) -> Unit,
    onNaturalScroll: (Boolean) -> Unit,
    onShowHelp: () -> Unit,
    onChangeHost: () -> Unit,
    onFixConnection: () -> Unit,
    onRetry: () -> Unit,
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
            SecondaryButton("Diagnostics", onFixConnection)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Retry", onRetry)
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Done", onClose)
        }
    }
}
