package app.skindiary.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private val Colors = lightColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = RoseSoft,
    onPrimaryContainer = Ink,
    secondaryContainer = SageSoft,
    onSecondaryContainer = Ink,
    background = Background,
    onBackground = Ink,
    surface = Background,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    surfaceContainer = Color.White,
    outlineVariant = Line,
)

private val Base = Typography()

// 標題用系統明體做日雜感
private val AppTypography = Base.copy(
    headlineSmall = Base.headlineSmall.copy(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = Base.titleMedium.copy(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
    ),
)

@Composable
fun SkinDiaryTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
}
