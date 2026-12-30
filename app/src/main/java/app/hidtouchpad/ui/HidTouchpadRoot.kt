package app.hidtouchpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import app.hidtouchpad.MainActivity
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.hid.StatusHold
import app.hidtouchpad.input.KeyMapper

private enum class Screen { PAIRING, MAIN }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HidTouchpadRoot(
    activity: MainActivity,
    hid: HidController,
    preferences: AppPreferences,
) {
    var tick by remember { mutableIntStateOf(0) }
    var screen by remember {
        mutableStateOf(if (hid.hasSavedHost()) Screen.MAIN else Screen.PAIRING)
    }
    var tab by remember { mutableStateOf(AppTab.TOUCHPAD) }
    var showSettings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(!preferences.seenGestureHelp) }
    var headerTips by remember {
        mutableStateOf(TabHeaderTips.fromStored(preferences.collapsedTabHeaders))
    }
    var sensitivity by remember { mutableFloatStateOf(preferences.sensitivity) }
    var naturalScroll by remember { mutableStateOf(preferences.naturalScroll) }
    var showDiagnostics by remember { mutableStateOf(false) }
    val statusHold = remember { StatusHold() }
    var displayedStatus by remember { mutableStateOf(hid.status) }
    var displayedError by remember { mutableStateOf(hid.lastError) }
    var keyboardSession by remember { mutableStateOf(KeyboardSession()) }
    val density = LocalDensity.current
    val view = LocalView.current
    val imeVisible = WindowInsets.isImeVisible || WindowInsets.ime.getBottom(density) > 0

    fun retryConnection() {
        if (!activity.permissionGranted) {
            activity.requestBluetoothPermissions()
        } else if (!activity.bluetoothEnabled) {
            activity.requestEnableBluetooth()
        } else {
            hid.retryNow()
        }
    }

    DisposableEffect(hid) {
        val listener = HidController.Listener { tick++ }
        hid.addListener(listener)
        onDispose { hid.removeListener(listener) }
    }

    DisposableEffect(tab, screen) {
        val presenting = screen == Screen.MAIN && tab == AppTab.PRESENTATION
        activity.captureVolumeKeys = presenting
        activity.onVolumeKey = if (presenting) {
            { volumeUp ->
                hid.tapKey(if (volumeUp) KeyMapper.KEY_PAGE_DOWN else KeyMapper.KEY_PAGE_UP)
            }
        } else {
            null
        }
        onDispose {
            activity.captureVolumeKeys = false
            activity.onVolumeKey = null
            if (tab == AppTab.SHORTCUTS) {
                hid.releaseAltTab()
            }
        }
    }

    // Read tick so status changes recompose.
    @Suppress("UNUSED_VARIABLE")
    val unused = tick

    var keyboardShowNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(imeVisible) {
        val next = KeyboardSessionReducer.reduce(
            keyboardSession,
            KeyboardEvent.ImeVisibility(imeVisible),
        )
        keyboardSession = next
        if (!imeVisible && !next.awaitingShow) {
            view.clearFocus()
        }
    }

    fun showKeyboard() {
        keyboardSession = KeyboardSessionReducer.reduce(
            keyboardSession,
            KeyboardEvent.ShowRequested,
        )
        keyboardShowNonce += 1
    }

    fun hideKeyboard() {
        keyboardSession = KeyboardSessionReducer.reduce(
            keyboardSession,
            KeyboardEvent.HideRequested,
        )
        ImeController.hide(view)
    }

    LaunchedEffect(tick, hid.status, hid.lastError) {
        val now = SystemClock.elapsedRealtime()
        val frame = statusHold.submit(now, StatusHold.Frame(hid.status, hid.lastError))
        displayedStatus = frame.status
        displayedError = frame.error
        val waitMs = statusHold.millisUntilFlush(now)
        if (waitMs > 0L) {
            delay(waitMs)
            val flushed = statusHold.flush(SystemClock.elapsedRealtime())
            if (flushed != null) {
                displayedStatus = flushed.status
                displayedError = flushed.error
            }
        }
    }

    when (screen) {
        Screen.PAIRING -> PairingScreen(
            activity = activity,
            hid = hid,
            onHostSelected = {
                screen = Screen.MAIN
            },
        )
        Screen.MAIN -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightBlack)
                    .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                ConnectionTopBar(
                    status = displayedStatus,
                    hostName = hid.hostName ?: hid.savedHostLabel(),
                    error = displayedError,
                    onOpenDiagnostics = { showDiagnostics = true },
                    onSettings = { showSettings = true },
                    onExit = { activity.exitApp() },
                )
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        AppTab.TOUCHPAD -> TouchpadScreen(
                            hid = hid,
                            preferences = preferences,
                            showHelp = showHelp,
                            onShowHelpChange = { showHelp = it },
                            keyboardOpen = keyboardSession.fieldVisible,
                            imeVisible = imeVisible,
                            keyboardShowNonce = keyboardShowNonce,
                            onShowKeyboard = { showKeyboard() },
                            onHideKeyboard = { hideKeyboard() },
                        )
                        AppTab.PRESENTATION -> PresentationScreen(
                            hid = hid,
                            headerExpanded = headerTips.isExpanded(TabHeaderId.PRESENTATION),
                            onHeaderExpandedChange = { expanded ->
                                headerTips = headerTips.setExpanded(TabHeaderId.PRESENTATION, expanded)
                                preferences.collapsedTabHeaders = headerTips.stored()
                            },
                        )
                        AppTab.MEDIA -> MediaScreen(
                            hid = hid,
                            headerExpanded = headerTips.isExpanded(TabHeaderId.MEDIA),
                            onHeaderExpandedChange = { expanded ->
                                headerTips = headerTips.setExpanded(TabHeaderId.MEDIA, expanded)
                                preferences.collapsedTabHeaders = headerTips.stored()
                            },
                        )
                        AppTab.YOUTUBE -> YouTubeScreen(
                            hid = hid,
                            imeVisible = imeVisible,
                            headerExpanded = headerTips.isExpanded(TabHeaderId.YOUTUBE),
                            onHeaderExpandedChange = { expanded ->
                                headerTips = headerTips.setExpanded(TabHeaderId.YOUTUBE, expanded)
                                preferences.collapsedTabHeaders = headerTips.stored()
                            },
                        )
                        AppTab.SHORTCUTS -> ShortcutsScreen(
                            hid = hid,
                            headerExpanded = headerTips.isExpanded(TabHeaderId.SHORTCUTS),
                            onHeaderExpandedChange = { expanded ->
                                headerTips = headerTips.setExpanded(TabHeaderId.SHORTCUTS, expanded)
                                preferences.collapsedTabHeaders = headerTips.stored()
                            },
                        )
                        AppTab.NUMPAD -> NumberPadScreen(
                            hid = hid,
                            preferences = preferences,
                            headerExpanded = headerTips.isExpanded(TabHeaderId.KEYPAD),
                            onHeaderExpandedChange = { expanded ->
                                headerTips = headerTips.setExpanded(TabHeaderId.KEYPAD, expanded)
                                preferences.collapsedTabHeaders = headerTips.stored()
                            },
                        )
                    }
                }
                if (keyboardSession.tabBarVisible) {
                    Spacer(Modifier.height(10.dp))
                    AppTabBar(
                        selected = tab,
                        onSelect = {
                            hideKeyboard()
                            tab = it
                        },
                    )
                }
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
                        tab = AppTab.TOUCHPAD
                        showSettings = false
                    },
                    onChangeHost = {
                        showSettings = false
                        screen = Screen.PAIRING
                    },
                    onFixConnection = {
                        showSettings = false
                        showDiagnostics = true
                    },
                    onRetry = {
                        showSettings = false
                        retryConnection()
                    },
                    onClose = { showSettings = false },
                )
            }

            if (showDiagnostics) {
                DiagnosticsSheet(
                    snapshot = hid.diagnosticsSnapshot(activity.appVersionLabel()),
                    onRetry = {
                        showDiagnostics = false
                        retryConnection()
                    },
                    onOpenBluetoothSettings = { activity.openBluetoothSettings() },
                    onOpenAppPermissions = { activity.openAppPermissions() },
                    onTestMouse = { hid.testMouseSquare() },
                    onTestKeyboard = { hid.testKeyboardHidOk() },
                    onClose = { showDiagnostics = false },
                )
            }
        }
    }
}
