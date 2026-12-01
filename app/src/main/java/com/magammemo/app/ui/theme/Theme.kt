package com.magammemo.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.magammemo.app.domain.Urgency

/**
 * 브랜드 색. 웹 MVP(05_마감메모_최종_MVP.html)의 OKLCH 디자인 토큰을 sRGB로 옮긴 값이다.
 * 브랜드 워크시트: 흰 바탕, 연한 민트, 진한 녹색 버튼. 오늘 마감은 머스터드, 지난 마감은 빨강.
 */
object Brand {
    val green20 = Color(0xFF012216)
    val green30 = Color(0xFF03442B)
    val greenStrong = Color(0xFF05764C)
    val greenWeak = Color(0xFFCDEEE2)
    val greenBg = Color(0xFFECF8F4)
    val mustardBg = Color(0xFFFAF3E8)
    val mustardWeak = Color(0xFFF4E7D1)
    val mustardHeavy = Color(0xFF50360A)
    val redWeak = Color(0xFFFCEBED)
    val redStrong = Color(0xFFB22E3B)
    val textStrong = Color(0xFF191B1F)
    val textNormal = Color(0xFF272A30)
    val textNeutral = Color(0xFF606874)
    val textAlternative = Color(0xFF9FA5B0)
    val white = Color(0xFFFFFFFF)
    val bgGray = Color(0xFFF6F7F9)
    val layer2 = Color(0xFFF8F9FB)
    val layer3 = Color(0xFFF2F3F6)
    val grayWeak = Color(0xFFEBEEF2)
    val lineNormal = Color(0xFFF0F2F5)
    val lineStrong = Color(0xFFE5E8ED)
    val gray80 = Color(0xFFD2D6DD)
    val gray10 = Color(0xFF0D0E0F)
}

/** 화면 전체에서 쓰는 간격. 웹 MVP의 좌우 여백 20px에 맞춘다. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val page = 20.dp
    val xl = 24.dp
}

private val BrandColors = lightColorScheme(
    primary = Brand.greenStrong,
    onPrimary = Brand.white,
    primaryContainer = Brand.greenWeak,
    onPrimaryContainer = Brand.green30,
    secondary = Brand.textNeutral,
    onSecondary = Brand.white,
    secondaryContainer = Brand.greenBg,
    onSecondaryContainer = Brand.green30,
    tertiary = Brand.mustardHeavy,
    onTertiary = Brand.white,
    tertiaryContainer = Brand.mustardWeak,
    onTertiaryContainer = Brand.mustardHeavy,
    error = Brand.redStrong,
    onError = Brand.white,
    errorContainer = Brand.redWeak,
    onErrorContainer = Brand.redStrong,
    background = Brand.white,
    onBackground = Brand.textStrong,
    surface = Brand.white,
    onSurface = Brand.textStrong,
    surfaceVariant = Brand.grayWeak,
    onSurfaceVariant = Brand.textNeutral,
    outline = Brand.gray80,
    outlineVariant = Brand.lineStrong,
    surfaceContainerLowest = Brand.white,
    surfaceContainerLow = Brand.layer2,
    surfaceContainer = Brand.layer3,
    surfaceContainerHigh = Brand.grayWeak,
    surfaceContainerHighest = Brand.lineStrong,
    inverseSurface = Brand.textStrong,
    inverseOnSurface = Brand.white,
    inversePrimary = Brand.greenWeak,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** 마감 급한 정도에 따른 배지 색 (배경, 글자). 웹 MVP의 .badge 규칙과 같다. */
fun urgencyColors(urgency: Urgency): Pair<Color, Color> = when (urgency) {
    Urgency.OVERDUE -> Brand.redWeak to Brand.redStrong
    Urgency.TODAY -> Brand.mustardWeak to Brand.mustardHeavy
    Urgency.SOON -> Brand.greenWeak to Brand.green30
    Urgency.LATER -> Brand.grayWeak to Brand.textNormal
    Urgency.UNDATED -> Brand.grayWeak to Brand.textNeutral
    Urgency.DONE -> Brand.layer3 to Brand.textNeutral
}

/** 브랜드가 라이트 테마만 쓰므로 시스템 다크 모드와 관계없이 같은 색을 쓴다. */
@Composable
fun MagamMemoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BrandColors, shapes = AppShapes, content = content)
}
