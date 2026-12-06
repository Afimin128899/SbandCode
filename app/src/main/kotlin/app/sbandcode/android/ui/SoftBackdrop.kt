package app.sbandcode.android.ui

import android.app.ActivityManager
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Blur only the background of an open overlay, never the controls or a scrolling gallery. */
@Composable
fun Modifier.softBackdrop(active: Boolean): Modifier {
    val context = LocalContext.current
    val supported = remember(context) {
        Build.VERSION.SDK_INT >= 31 && !context.getSystemService(ActivityManager::class.java).isLowRamDevice &&
            Runtime.getRuntime().maxMemory() >= 192L * 1024 * 1024
    }
    val radius by animateFloatAsState(if (active && supported) 8f else 0f, tween(180), label = "overlay blur")
    return if (radius > 0f) blur(radius.dp) else this
}
