package app.hidtouchpad.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NightBlack = Color(0xFF000000)
val Panel = Color(0xFF1C1C1E)
val TouchSurface = Color(0xFF2C2C2E)
val Chip = Color(0xFF3A3A3C)
val SoftWhite = Color(0xFFF2F2F7)
val Muted = Color(0xFFAEAEB2)
val ConnectedGreen = Color(0xFF30D158)
val ConnectingAmber = Color(0xFFFFD60A)
val DisconnectedRed = Color(0xFFFF453A)

private val DarkColors = darkColorScheme(
    primary = SoftWhite,
    onPrimary = NightBlack,
    background = NightBlack,
    onBackground = SoftWhite,
    surface = Panel,
    onSurface = SoftWhite,
    secondary = Chip,
    onSecondary = SoftWhite,
)

@Composable
fun HidTouchpadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content,
    )
}
