package br.com.eucomunico.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Paleta clara e serena, mantendo contraste alto para a interface de CAA. */
object AppColors {
    val Ink = Color(0xFF1D1D1F)
    val SecondaryInk = Color(0xFF5F6368)
    val Background = Color(0xFFF5F5F7)
    val Panel = Color.White
    val Divider = Color(0xFFD8D8DC)
    val Blue = Color(0xFF0066CC)
    val Green = Color(0xFF248A3D)
    val Red = Color(0xFFD70015)
    /** Sugestões são amarelas; o texto e o contorno escuros garantem o contraste. */
    val Suggestion = Color(0xFF7A5900)
    val SuggestionBackground = Color(0xFFFFEC8A)
    val SuggestionArea = Color(0xFFFFF8D6)
    /** Palavra sendo falada: verde, para não se confundir com as sugestões. */
    val Highlight = Color(0xFFC4EDD0)
    val ErrorBackground = Color(0xFFFFF0F0)

    /** Fundo e contorno por posição da categoria. A categoria sempre mostra ícone e nome. */
    val categoryColors = listOf(
        Color(0xFFFFF3EB) to Color(0xFF9A4A12),
        Color(0xFFFFEFF5) to Color(0xFF98204F),
        Color(0xFFEDF6FF) to Color(0xFF1D5EA8),
        Color(0xFFEDF8F0) to Color(0xFF197044),
        Color(0xFFFFF8DD) to Color(0xFF806000),
        Color(0xFFF5F0FF) to Color(0xFF6840A0),
    )
}

private val colors = lightColorScheme(
    primary = AppColors.Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = AppColors.Ink,
    secondary = AppColors.Green,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9F6EC),
    onSecondaryContainer = AppColors.Ink,
    tertiary = AppColors.Suggestion,
    onTertiary = Color.White,
    error = AppColors.Red,
    onError = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.Ink,
    surface = Color.White,
    onSurface = AppColors.Ink,
    surfaceVariant = Color(0xFFEBEBF0),
    onSurfaceVariant = AppColors.SecondaryInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF5F5F7),
    surfaceContainerHighest = Color(0xFFEBEBF0),
    outline = AppColors.Divider,
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val typography = Typography(
    displayLarge = style(58, 66, FontWeight.Bold),
    displayMedium = style(44, 52, FontWeight.Bold),
    headlineLarge = style(34, 42, FontWeight.Bold),
    headlineMedium = style(28, 36, FontWeight.Bold),
    headlineSmall = style(26, 32, FontWeight.SemiBold),
    titleLarge = style(24, 30, FontWeight.SemiBold),
    titleMedium = style(20, 26, FontWeight.SemiBold),
    titleSmall = style(18, 24, FontWeight.SemiBold),
    bodyLarge = style(19, 27),
    bodyMedium = style(17, 24),
    bodySmall = style(15, 21),
    labelLarge = style(18, 22, FontWeight.SemiBold),
    labelMedium = style(15, 20, FontWeight.SemiBold),
    labelSmall = style(14, 18, FontWeight.SemiBold),
)

private val shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun EuComunicoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
