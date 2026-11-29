package app.sbandcode.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Graphite = darkColorScheme(
    primary = Color(0xFF91BFFF), onPrimary = Color(0xFF08182D),
    primaryContainer = Color(0xFF253A59), onPrimaryContainer = Color(0xFFE2EDFF),
    secondary = Color(0xFFD5DBE5), onSecondary = Color(0xFF1E2530),
    secondaryContainer = Color(0xFF29313E), onSecondaryContainer = Color(0xFFE4EAF4),
    tertiary = Color(0xFFC4CEDC), onTertiary = Color(0xFF202A39),
    tertiaryContainer = Color(0xFF303845), onTertiaryContainer = Color(0xFFE8EDF5),
    background = Color(0xFF0B0C0F), onBackground = Color(0xFFF2F3F6),
    surface = Color(0xFF0B0C0F), onSurface = Color(0xFFF2F3F6),
    surfaceVariant = Color(0xFF292C32), onSurfaceVariant = Color(0xFFA9AFB9),
    surfaceContainerLowest = Color(0xFF08090B), surfaceContainerLow = Color(0xFF14161A),
    surfaceContainer = Color(0xFF1B1D22), surfaceContainerHigh = Color(0xFF24272E),
    surfaceContainerHighest = Color(0xFF30343C),
    outline = Color(0xFF858D99), outlineVariant = Color(0xFF343842),
    inverseSurface = Color(0xFFE5E8EE), inverseOnSurface = Color(0xFF171A20),
    inversePrimary = Color(0xFF405F88), surfaceTint = Color(0xFF91BFFF),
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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
)

@Composable
fun SbandTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Graphite, typography = SbandTypography, shapes = SbandShapes, content = content)
}

fun Modifier.graphitePanel(shape: RoundedCornerShape = RoundedCornerShape(18.dp)): Modifier = clip(shape)
    .background(Color(0xFF1B1D22)).border(1.dp, Color(0xFF343842), shape)
