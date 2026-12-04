package com.example.expensetracker.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** One easing for the whole app: quick start, long soft landing. */
val Ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** True when the phone has animations switched off (Settings > Accessibility > Remove animations). */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
fun motionMs(ms: Int): Int = if (rememberReducedMotion()) 0 else ms

private object Reveal { var played = false }

/**
 * The single page-load moment: the first few panels rise 10dp and fade in, one after another.
 * Runs once per process. Uses only transform and opacity.
 */
@Composable
fun Modifier.reveal(index: Int): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (Reveal.played || reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(index * 55L)
            progress.animateTo(1f, tween(240, easing = Ease))
        }
        if (index >= 2) Reveal.played = true
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 10.dp.toPx()
    }
}
