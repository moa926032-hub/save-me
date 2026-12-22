package com.mo.saveme.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Items fade, lift and settle into place as the list scrolls in, staggered by
 * position so a screen reads top-to-bottom instead of popping all at once.
 */
fun Modifier.staggeredEntrance(index: Int, itemKey: Any? = null): Modifier = composed {
    val progress = remember(itemKey) { Animatable(0f) }
    LaunchedEffect(itemKey) {
        delay((index.coerceIn(0, 10) * 45).toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
        )
    }
    val p = progress.value
    this.graphicsLayer {
        alpha = p
        translationY = (1f - p) * 34.dp.toPx()
        scaleX = 0.97f + 0.03f * p
        scaleY = 0.97f + 0.03f * p
    }
}

/** Header that shrinks and drifts as the page scrolls under it. */
fun headerScaleFor(scrollOffset: Int): Float =
    (1f - (scrollOffset / 1000f)).coerceIn(0.86f, 1f)
