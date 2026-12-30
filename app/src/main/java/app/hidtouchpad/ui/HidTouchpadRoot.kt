package app.hidtouchpad.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.hidtouchpad.MainActivity
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.hid.HidController

private enum class Screen { PAIRING, TOUCHPAD }

@Composable
fun HidTouchpadRoot(
    activity: MainActivity,
    hid: HidController,
    preferences: AppPreferences,
) {
    var tick by remember { mutableIntStateOf(0) }
    var screen by remember {
        mutableStateOf(if (hid.hasSavedHost()) Screen.TOUCHPAD else Screen.PAIRING)
    }
    var showSettings by remember { mutableStateOf(false) }

    DisposableEffect(hid) {
        val listener = HidController.Listener { tick++ }
        hid.addListener(listener)
        onDispose { hid.removeListener(listener) }
    }

    // Read tick so status changes recompose.
    @Suppress("UNUSED_VARIABLE")
    val unused = tick

    when (screen) {
        Screen.PAIRING -> PairingScreen(
            activity = activity,
            hid = hid,
            onHostSelected = {
                screen = Screen.TOUCHPAD
            },
        )
        Screen.TOUCHPAD -> TouchpadScreen(
            activity = activity,
            hid = hid,
            preferences = preferences,
            showSettings = showSettings,
            onShowSettings = { showSettings = it },
            onChangeHost = { screen = Screen.PAIRING },
            onExit = { activity.finish() },
        )
    }
}
