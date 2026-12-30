package app.hidtouchpad.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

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

private val TransparentText = TextStyle(background = Color.Transparent)

private val AppTypography = Typography(
    displayLarge = Typography().displayLarge.merge(TransparentText),
    displayMedium = Typography().displayMedium.merge(TransparentText),
    displaySmall = Typography().displaySmall.merge(TransparentText),
    headlineLarge = Typography().headlineLarge.merge(TransparentText),
    headlineMedium = Typography().headlineMedium.merge(TransparentText),
    headlineSmall = Typography().headlineSmall.merge(TransparentText),
    titleLarge = Typography().titleLarge.merge(TransparentText),
    titleMedium = Typography().titleMedium.merge(TransparentText),
    titleSmall = Typography().titleSmall.merge(TransparentText),
    bodyLarge = Typography().bodyLarge.merge(TransparentText),
    bodyMedium = Typography().bodyMedium.merge(TransparentText),
    bodySmall = Typography().bodySmall.merge(TransparentText),
    labelLarge = Typography().labelLarge.merge(TransparentText),
    labelMedium = Typography().labelMedium.merge(TransparentText),
    labelSmall = Typography().labelSmall.merge(TransparentText),
)

@Composable
fun HidTouchpadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content,
    )
}
