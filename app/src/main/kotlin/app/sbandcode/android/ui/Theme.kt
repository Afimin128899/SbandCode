package app.sbandcode.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Graphite = darkColorScheme(
    primary = Color(0xFFC09BFF), onPrimary = Color(0xFF271044),
    primaryContainer = Color(0xFF3D236C), onPrimaryContainer = Color(0xFFF0E4FF),
    secondary = Color(0xFFD6D1DE), onSecondary = Color(0xFF252129),
    secondaryContainer = Color(0xFF332E3A), onSecondaryContainer = Color(0xFFEDE7F1),
    tertiary = Color(0xFFC4D2E8), onTertiary = Color(0xFF1E2735),
    tertiaryContainer = Color(0xFF2D394A), onTertiaryContainer = Color(0xFFE4ECFC),
    background = Color(0xFF08090B), onBackground = Color(0xFFF5F2F7),
    surface = Color(0xFF08090B), onSurface = Color(0xFFF5F2F7),
    surfaceVariant = Color(0xFF27282D), onSurfaceVariant = Color(0xFFB7B3BC),
    surfaceContainerLowest = Color(0xFF050607), surfaceContainerLow = Color(0xFF111214),
    surfaceContainer = Color(0xFF17181B), surfaceContainerHigh = Color(0xFF212226),
    surfaceContainerHighest = Color(0xFF2A2B30),
    outline = Color(0xFF9A969F), outlineVariant = Color(0xFF393A40),
    inverseSurface = Color(0xFFE9E7EB), inverseOnSurface = Color(0xFF1A191C),
    inversePrimary = Color(0xFF7651A9), surfaceTint = Color(0xFFC09BFF),
    error = Color(0xFFFFB4AE), onError = Color(0xFF3D0B08),
    errorContainer = Color(0xFF432723), onErrorContainer = Color(0xFFFFDBD7),
)

private val SbandTypography = Typography().let {
    it.copy(
        headlineSmall = it.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
        titleLarge = it.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.45).sp),
        titleMedium = it.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        bodyLarge = it.bodyLarge.copy(lineHeight = 24.sp),
        bodyMedium = it.bodyMedium.copy(lineHeight = 21.sp),
        labelLarge = it.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    )
}

private val SbandShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun SbandTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Graphite, typography = SbandTypography, shapes = SbandShapes, content = content)
}

fun Modifier.graphitePanel(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier = clip(shape)
    .background(Color(0xFF17181B))

/** Filled surfaces used across screens. Keeping this in one place prevents visual drift. */
fun Modifier.sbandCard(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier =
    clip(shape).background(Color(0xFF17181B))

fun Modifier.sbandInteractive(shape: RoundedCornerShape = RoundedCornerShape(18.dp)): Modifier =
    clip(shape).background(Color(0xFF212226))
