# HID Touchpad for Android

Turn an Android phone into a Bluetooth mouse and keyboard for a Windows laptop. The phone advertises itself as a standard Bluetooth HID combo device, so Windows uses its built-in drivers. No companion software is installed on the laptop.

This project is meant to replace a typical third-party “phone as touchpad” app: same large dark touch surface and bottom click buttons, without ads, upgrade prompts, or analytics.

## Features

- Combined HID mouse + keyboard using Android `BluetoothHidDevice` (Android 9 / API 28 and newer)
- Auto-reconnect to the last laptop when the app opens or returns to the foreground, with exponential backoff if the link drops
- Status dot: green connected, amber connecting, red disconnected; tap the dot to retry
- First-run pairing screen: pick a bonded computer or make the phone discoverable
- Gestures:
  - 1-finger move: cursor, with pointer acceleration
  - 1-finger tap: left click
  - 2-finger tap: right click
  - double tap: double click
  - 3-finger tap: middle click
  - long press: drag lock
  - 2-finger vertical scroll: HID wheel
  - 2-finger horizontal pan: HID AC Pan
- Left Click and Right Click buttons, plus a keyboard button between them
- Soft keyboard sends HID key reports, including Backspace and Enter
- IME / autocorrect handled with a code-point diff (Backspaces + replacement text)
- Extra keys: Esc, Tab, arrows, sticky Ctrl / Alt / Win
- Adjustable pointer sensitivity and natural scrolling
- Dark theme, screen stays on while the app is open
- No ads, no network permission, no analytics

## Requirements

- Android 9 or newer phone that supports the Bluetooth HID **Device** role (most phones do)
- Windows 10 or 11 laptop with Bluetooth
- USB or wireless debugging is not required; sideload the APK

## Install

1. Copy `HID-Touchpad-1.0.0.apk` to the phone, or download it from the GitHub Release.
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

After the first successful connection the app remembers the laptop and reconnects automatically the next time you open it.

## Using the touchpad

- Drag one finger to move the cursor.
- Tap with one finger to left-click; tap twice quickly to double-click.
- Tap with two fingers to right-click; tap with three fingers to middle-click.
- Long-press to lock drag, move to drag, then tap to release.
- Two-finger swipe scrolls; sideways swipe pans.
- **Left Click** / **Right Click** sit on the bottom bar.
- The keyboard button between them opens the phone keyboard. Typed text is sent to the laptop. Use the extra row for Esc, Tab, arrows, and modifiers.
- Tap the status dot if the laptop slept or the link dropped.
- **Exit** closes the app. **Settings** changes sensitivity, scrolling, gesture help, or the selected laptop.

Keep the laptop awake and in range. Windows may disconnect HID devices when the PC sleeps; reopen the app or tap the status dot after the laptop wakes.

## Permissions

| Permission | Why it is needed |
| --- | --- |
| `BLUETOOTH_CONNECT` (Android 12+) | Talk to the paired laptop and register the HID device |
| `BLUETOOTH_SCAN` (Android 12+) | Requested with the other Nearby devices permissions; the app lists already bonded devices and does not scan for location |
| `BLUETOOTH_ADVERTISE` (Android 12+) | Make the phone discoverable so Windows can pair |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` (Android 11 and below) | Same Bluetooth HID and pairing functions on older releases |

The app does **not** request Internet, location, storage, microphone, or notification access.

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
- `app/src/main/java/app/hidtouchpad/input` — text diff and US HID keymap
- `app/src/main/java/app/hidtouchpad/ui` — pairing, touchpad, and keyboard screens
- `app/src/test` — JVM tests for gestures, text diff, keymap, pointer math, and reconnect backoff

## License

MIT. See [LICENSE](LICENSE).
