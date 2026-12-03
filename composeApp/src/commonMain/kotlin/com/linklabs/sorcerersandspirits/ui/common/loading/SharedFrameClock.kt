package com.linklabs.sorcerersandspirits.ui.common.loading

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf

private val sharedFrameMillisState = mutableLongStateOf(value = 0L)

@Composable
internal fun rememberSharedFrameClock(): LongState {
    LaunchedEffect(key1 = Unit) {
        while (true) {
            withInfiniteAnimationFrameMillis { frameTimeMillis -> sharedFrameMillisState.longValue = frameTimeMillis }
        }
    }
    return sharedFrameMillisState
}
