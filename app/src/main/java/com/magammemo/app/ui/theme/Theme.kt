package com.magammemo.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.magammemo.app.domain.Urgency

/** 화면 전체에서 쓰는 간격. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
}

/** 목록 끝이 떠 있는 과제 추가 버튼에 가리지 않도록 남기는 높이. */
val FabClearance = 96.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F5BEA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE3FF),
    onPrimaryContainer = Color(0xFF00195E),
    secondary = Color(0xFF5A5F78),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFE1F9),
    onSecondaryContainer = Color(0xFF171B31),
    tertiary = Color(0xFFA55400),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC4),
    onTertiaryContainer = Color(0xFF341100),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF1A1B21),
    surface = Color(0xFFF7F8FC),
    onSurface = Color(0xFF1A1B21),
    surfaceVariant = Color(0xFFE2E2EC),
    onSurfaceVariant = Color(0xFF5B5D6B),
    outline = Color(0xFF8A8C9A),
    outlineVariant = Color(0xFFD2D3DE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEEF0F7),
    surfaceContainerHigh = Color(0xFFE8EAF2),
    surfaceContainerHighest = Color(0xFFE2E4EC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7C5FF),
    onPrimary = Color(0xFF002B85),
    primaryContainer = Color(0xFF1F43C4),
    onPrimaryContainer = Color(0xFFDDE3FF),
    secondary = Color(0xFFC3C5DD),
    onSecondary = Color(0xFF2C3047),
    secondaryContainer = Color(0xFF353A52),
    onSecondaryContainer = Color(0xFFDFE1F9),
    tertiary = Color(0xFFFFB781),
    onTertiary = Color(0xFF552100),
    tertiaryContainer = Color(0xFF6E3600),
    onTertiaryContainer = Color(0xFFFFDCC4),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE3E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE3E2E9),
    surfaceVariant = Color(0xFF44464F),
    onSurfaceVariant = Color(0xFFC5C6D2),
    outline = Color(0xFF8F909C),
    outlineVariant = Color(0xFF3A3C46),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF1A1C22),
    surfaceContainer = Color(0xFF1E2026),
    surfaceContainerHigh = Color(0xFF282A31),
    surfaceContainerHighest = Color(0xFF33353C),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** 마감 급한 정도에 따른 배지 색 (배경, 글자). */
@Composable
fun urgencyColors(urgency: Urgency): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    return when (urgency) {
        Urgency.OVERDUE -> colors.error to colors.onError
        Urgency.TODAY -> colors.tertiaryContainer to colors.onTertiaryContainer
        Urgency.SOON -> colors.primaryContainer to colors.onPrimaryContainer
        Urgency.LATER, Urgency.UNDATED, Urgency.DONE -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
}

@Composable
fun MagamMemoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = AppShapes,
        content = content,
    )
}
