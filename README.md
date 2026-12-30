# HID Touchpad for Android

Turn an Android phone into a Bluetooth mouse, keyboard, presentation clicker, media remote, and YouTube remote for a Windows laptop. The phone advertises itself as a standard Bluetooth HID combo device, so Windows uses its built-in drivers. No companion software is installed on the laptop.

This project is meant to replace a typical third-party “phone as touchpad” app: same large dark touch surface and bottom click buttons, without ads, upgrade prompts, or analytics.

## Features

- Combined HID mouse + keyboard + media keys using Android `BluetoothHidDevice` (Android 9 / API 28 and newer)
- Auto-reconnect to the last laptop when the app opens or returns to the foreground, with exponential backoff if the link drops
- Status dot on every tab: green only when HID registration succeeded and the laptop is connected; amber connecting; red disconnected. When the status is red or amber, tap the dot or status text to open Diagnostics. Each status line stays on screen for at least 1.5 seconds so a reconnect does not flicker the label
- First-run pairing screen: pick a bonded computer or make the phone discoverable
- Bottom tabs: **Touchpad**, **Present**, **Media**, **YouTube**, **Shortcuts**, **Keypad**
- Touchpad gestures:
  - 1-finger move: cursor, with pointer acceleration
  - 1-finger tap: left click
  - 2-finger tap: right click
  - double tap: double click
  - 3-finger tap: middle click
  - long press: drag lock
  - 2-finger vertical scroll: HID wheel
  - 2-finger horizontal pan: HID AC Pan
- Tall Left Click and Right Click buttons, with a vertical scroll strip between them. Drag the strip to scroll; tap it for middle click
- A Keyboard bar above the tab bar opens the phone keyboard. The bar follows the real keyboard visibility: Hide keyboard while the IME is up, Keyboard after it closes, including when Gboard dismisses it
- Soft keyboard sends HID key reports, including Backspace and Enter
- IME / autocorrect handled with a code-point diff (Backspaces + replacement text)
- Extra keys: Esc, Tab, arrows, sticky Ctrl / Alt / Win. Tapping a sticky modifier sends that modifier to the laptop immediately; the next letter is sent in one report with the modifier bits and the key usage together
- Presentation clicker: Next / Previous (Page Down / Page Up), Start slideshow (F5), Start from current slide (Shift+F5), Black screen (B), End (Esc). While this tab is open, phone volume up / down also go to next / previous
- Media remote: icon buttons for Play/Pause, Next, Previous, Stop, Volume up, Volume down, and Mute (HID Consumer Control). Play/Pause is the tall center button between previous and next
- YouTube remote: keyboard shortcuts for play/pause (K), seek (J/L and arrows), volume, mute, fullscreen, theater, captions, next/previous video, speed, a 0–100% jump ruler, frame step, chapters, miniplayer, search, caption size, and the shortcut list. Search opens the phone keyboard so typed text goes into YouTube’s search box. The YouTube browser window must be focused. Phone volume keys change the phone volume
- Shortcuts: one-press Windows chords such as Win+L, Win+D, Alt+Tab, Ctrl+Alt+Del, and common edit and browser keys. Each chord is one HID keyboard report with the modifier bits and key usage together, then a release. Alt+Tab keeps Alt held so more taps cycle windows, and releases Alt after about a second with no taps
- Number pad: 0–9, `.`, Enter, Backspace, Tab using top-row digit keys so Num Lock does not matter
- Paste a 2FA code from the phone clipboard, optionally strip spaces and dashes, then Send it to the PC. Clipboard contents are not logged or saved
- Present, Media, YouTube, Shortcuts, and Keypad each have a collapsible title and explainer. An up caret rolls the explainer up; a down caret rolls it back out. The collapsed or expanded state is remembered per tab
- Adjustable pointer sensitivity and natural scrolling
- Dark theme, screen stays on while the app is open
- No ads, no network permission, no analytics

## Requirements

- Android 9 or newer phone that supports the Bluetooth HID **Device** role (most phones do)
- Windows 10 or 11 laptop with Bluetooth
- USB or wireless debugging is not required; sideload the APK

## Install

1. Copy `HID-Touchpad-1.4.1.apk` to the phone, or download it from the GitHub Release.
2. On the phone, allow installs from the file manager or browser you used.
3. Open the APK and install **HID Touchpad**.
4. Launch the app and grant Bluetooth permissions when asked:
   - **Nearby devices / Bluetooth connect, scan, and advertise** on Android 12+
   - Older Android versions grant Bluetooth at install time

The published APK is signed with the Android debug key so it can be sideloaded. That is enough for personal install; it is not a Play Store signing key.

## Pair with Windows

1. On the phone, open HID Touchpad. If Bluetooth is off, turn it on.
2. Tap **Make phone discoverable** and accept the system prompt.
3. On the laptop: **Settings → Bluetooth & devices → Add device → Bluetooth**.
4. Select the phone. Accept pairing on both devices if Windows asks.
5. Return to the app, tap **Refresh paired list**, then tap the laptop.
6. The status dot should turn green. Move a finger on the pad to confirm the cursor moves.

If Windows paired the phone earlier as headphones or a generic device, remove that pairing and pair again after the app is open so Windows reads the HID descriptor.

**Windows caches the HID descriptor at pairing.** If the status is green but the pointer does not move, or Media buttons do nothing after an upgrade, remove the phone from Windows Bluetooth devices and pair again so Windows reloads the descriptor.

**Upgrading from 1.0.0:** version 1.1.0 adds a Consumer Control report for media keys. Windows caches the HID descriptor when the phone is paired. If the mouse and keyboard still work but Media buttons do nothing, remove the phone from Windows Bluetooth devices and pair again.

After the first successful connection the app remembers the laptop and reconnects automatically the next time you open it.

## Using the app

The status dot and laptop name stay visible on every tab. The green dot means this app is registered as the HID device **and** the laptop link is connected. When the dot is red or amber, tap the dot or the status text to open **Diagnostics**. That sheet shows the live Bluetooth and registration state, the last 20 state changes, `sendReport` results, and the saved laptop, plus plain-English recovery steps. Use **Test mouse** to move a small square and **Test keyboard** to type `hid ok`. Use **Copy diagnostics** to paste the report.

If registration fails, the status line shows the exact reason, such as `registerApp returned false`, a missing Bluetooth permission, or a HID proxy that is not connected. Android allows only one HID Device registration at a time. A leftover registration from this app, or another remote/touchpad/keyboard app, makes `registerApp` return false. The app retries with a growing delay and then stops instead of looping. If registration is rejected repeatedly, uninstall other Bluetooth remote/touchpad/keyboard apps, then restart the phone. A reboot clears a stale HID Device registration in the Bluetooth stack. After HID registration succeeds, the app reconnects to the saved laptop even if Windows already lists the phone as an input device.

### Touchpad

- Drag one finger to move the cursor.
- Tap with one finger to left-click; tap twice quickly to double-click.
- Tap with two fingers to right-click; tap with three fingers to middle-click.
- Long-press to lock drag, move to drag, then tap to release.
- Two-finger swipe scrolls; sideways swipe pans.
- **Left Click** / **Right Click** sit above the Keyboard bar. Drag the ridged strip between them to scroll; tap the strip for middle click.
- **Keyboard** opens the phone keyboard. Typed text is sent to the laptop. Use the extra row for Esc, Tab, arrows, and modifiers. The bar reads **Hide keyboard** only while the IME is actually visible, and **Hide keyboard** closes it. If Gboard’s caret or the back gesture closes the keyboard, the bar returns to **Keyboard** and the tab bar returns.

### Present

- The up caret next to the title rolls the explainer up. The down caret rolls it back out. That choice is remembered the next time the app opens.
- **Next** / **Previous** change slides.
- **Start slideshow** sends F5. **Start from current slide** sends Shift+F5.
- **Black screen** sends B. **End slideshow** sends Esc.
- Volume up = next slide, volume down = previous slide, only while this tab is open.

### Media

- The up caret next to the title rolls the explainer up. The down caret rolls it back out. That choice is remembered the next time the app opens.
- Previous track, Play/Pause, and next track sit in one row, with Play/Pause as the tall center button. Stop, volume down, mute, and volume up are icon buttons below.
- These use HID media keys, not the laptop’s on-screen volume overlay from the phone itself.

### YouTube

- Click the YouTube tab in the laptop browser first. Shortcuts only work while that window is focused.
- The up caret next to the title rolls the explainer up. The down caret rolls it back out. That choice is remembered the next time the app opens.
- **Play / Pause** is the tall center button (K), with 10-second seek above 5-second seek on each side.
- Volume, mute, fullscreen, theater, captions, previous/next video, and slower/faster use YouTube’s usual keys. Slower shows a turtle and Faster shows a rabbit.
- **Jump** is one ruler from 0 to 100. Tap or drag to the nearest 10% tick. **0** restarts the video, 10–90 send digits 1–9, and **100** sends End.
- Frame step with Play/Pause between Frame − and Frame +, previous/next chapter (Ctrl+arrows), miniplayer (I), exit fullscreen (Esc), caption size (`-` and Shift+=), captions, and Show shortcuts (Shift+/) stay visible in the same scrolling pane. Jump ruler **0** and **100** cover start and end.
- **Search** is the magnifying-glass button at the top of the tab. It sends `/` to focus YouTube’s search box, then opens the phone keyboard in the same text-to-HID mode as the Touchpad keyboard. Typed text goes into the search box; Enter submits.
- Captions is the CC icon between Caption − and Caption +.
- Phone volume keys change the phone volume on this tab.

### Shortcuts

- The up caret next to the title rolls the explainer up. The down caret rolls it back out. That choice is remembered the next time the app opens.
- **System** includes Lock (Win+L), Show desktop, Task view, Alt+Tab, Task Manager, Ctrl+Alt+Del, Run, Settings, File Explorer, Snip, Clipboard history, Emoji, Start, and Print Screen.
- **Window** includes Close, Maximize, Minimize, Snap left/right, and Move to the other monitor.
- **Edit** includes Copy, Cut, Paste, Undo, Redo, Select all, Find, and Save.
- **Browser** includes New tab, Close tab, Reopen tab, Next/Prev tab, Refresh, Address bar, and Esc.
- Alt+Tab holds Alt while you tap again to cycle windows. Alt is released after about a second with no taps, or when you leave the tab.
- The keyboard descriptor includes the Left GUI modifier (Windows key). Each shortcut button sends the modifier bits and the key in the same report.

### Keypad

- The up caret next to the title rolls the explainer up. The down caret rolls it back out. That choice is remembered the next time the app opens.
- Tap digits to type them on the PC. Digits use the top number row, so Num Lock does not change the result.
- Copy a 2FA code on the phone, keep HID Touchpad in the foreground, tap **Paste**, then **Send**.
- **Strip spaces and dashes** is on by default. **Press Enter after sending** is on by default.
- Clipboard text is used only to fill the on-screen field. It is not written to storage.

**Exit** unregisters the HID app and closes HID Touchpad. **Settings** changes sensitivity, scrolling, gesture help, the selected laptop, or opens **Diagnostics**. The Touchpad tab has no title/explainer header.

Keep the laptop awake and in range. Windows may disconnect HID devices when the PC sleeps. If the status stays red or amber, tap it to open Diagnostics, then tap Retry.

## Permissions

| Permission | Why it is needed |
| --- | --- |
| `BLUETOOTH_CONNECT` (Android 12+) | Talk to the paired laptop and register the HID device |
| `BLUETOOTH_SCAN` (Android 12+) | Requested with the other Nearby devices permissions; the app lists already bonded devices and does not scan for location |
| `BLUETOOTH_ADVERTISE` (Android 12+) | Make the phone discoverable so Windows can pair |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` (Android 11 and below) | Same Bluetooth HID and pairing functions on older releases |

The app does **not** request Internet, location, storage, microphone, or notification access. Clipboard read happens only while the app is on screen, which is allowed on Android 10+.

## Build from source

You need JDK 17+ and an Android SDK with platform 35 and build-tools 35.

```bash
# Point Gradle at your SDK if ANDROID_HOME is not already set
echo "sdk.dir=$HOME/Android/Sdk" > local.properties

./gradlew testDebugUnitTest assembleRelease
```

The sideloadable APK is written to:

```text
app/build/outputs/apk/release/app-release.apk
```

`local.properties`, keystores, and APKs are gitignored. Release builds in this repo are debug-signed so anyone can produce an installable APK without a private keystore.

## Project layout

- `app/src/main/java/app/hidtouchpad/hid` — HID descriptor, reports, reconnecting Bluetooth controller
- `app/src/main/java/app/hidtouchpad/gesture` — gesture engine and pointer math
- `app/src/main/java/app/hidtouchpad/input` — text diff, US HID keymap, YouTube shortcuts, Windows shortcuts, Alt+Tab cycling, media usages, and 2FA code cleanup
- `app/src/main/java/app/hidtouchpad/ui` — pairing, tabs, touchpad, presentation, media, YouTube, shortcuts, and keypad screens
- `app/src/test` — JVM tests for gestures, text diff, keymap, YouTube shortcuts, YouTube jump ruler, Windows shortcut report bytes, Alt+Tab hold/release, media reports, HID descriptor layout, registration retry policy, status hold, keyboard IME session state, tab header collapse/expand, scroll-strip acceleration, code sanitizing, pointer math, and reconnect backoff

## License

MIT. See [LICENSE](LICENSE).
