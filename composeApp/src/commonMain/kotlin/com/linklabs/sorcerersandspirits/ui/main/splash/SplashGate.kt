package com.linklabs.sorcerersandspirits.ui.main.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.domain.audio.MusicTrack
import com.linklabs.sorcerersandspirits.ui.main.splash.game.GameSplash
import com.linklabs.sorcerersandspirits.ui.main.splash.linklabs.LinkLabsBeaker
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject

private const val PHASE_CROSSFADE_LABEL = "splashGatePhaseCrossfade"
private const val CROSSFADE_DURATION_MILLIS = 1000
private const val LINK_LABS_MIN_DURATION_MILLIS = 1400L
private const val GAME_MIN_DURATION_MILLIS = 5000L
private const val AUDIO_SETTLE_BEFORE_RISE_MILLIS = 1200L
private const val PREPARE_MUSIC_TIMEOUT_MILLIS = 4000L
private const val CONTENT_WARM_TIMEOUT_MILLIS = 6000L

@Composable
internal fun SplashGate(
    canRevealContent: Boolean,
    modifier: Modifier = Modifier,
    musicPlayer: MusicPlayer = koinInject(),
    content: @Composable (isContentRevealed: Boolean, reportFirstFrame: () -> Unit) -> Unit,
) {
    var isSplashVisible by remember { mutableStateOf(value = true) }
    var isContentRevealed by remember { mutableStateOf(value = false) }
    var hasContentStartedLoading by remember { mutableStateOf(value = false) }
    var isContentWarm by remember { mutableStateOf(value = false) }
    var hasAudioStarted by remember { mutableStateOf(value = false) }
    var phase by remember { mutableStateOf(value = SplashPhase.LinkLabs) }
    val latestCanRevealContent = rememberUpdatedState(newValue = canRevealContent)
    val reportFirstFrame = remember { { isContentWarm = true } }

    LaunchedEffect(key1 = Unit) {
        val introTrack = MusicTrack.TavernTheme
        musicPlayer.prewarm()
        launch {
            withTimeoutOrNull(timeMillis = PREPARE_MUSIC_TIMEOUT_MILLIS) {
                musicPlayer.prepare(track = introTrack)
            }
        }
        delay(timeMillis = LINK_LABS_MIN_DURATION_MILLIS)
        phase = SplashPhase.Game
        delay(timeMillis = CROSSFADE_DURATION_MILLIS.toLong())
        hasContentStartedLoading = true
        musicPlayer.play(track = introTrack)
        delay(timeMillis = AUDIO_SETTLE_BEFORE_RISE_MILLIS)
        withTimeoutOrNull(timeMillis = CONTENT_WARM_TIMEOUT_MILLIS) {
            snapshotFlow { isContentWarm }.first { isWarm -> isWarm }
        }
        hasAudioStarted = true
        coroutineScope {
            launch { delay(timeMillis = GAME_MIN_DURATION_MILLIS) }
            launch { snapshotFlow { latestCanRevealContent.value }.first { canReveal -> canReveal } }
        }
        isSplashVisible = false
        delay(timeMillis = CROSSFADE_DURATION_MILLIS.toLong())
        isContentRevealed = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasContentStartedLoading) {
            content(isContentRevealed, reportFirstFrame)
        }
        AnimatedVisibility(
            visible = isSplashVisible,
            enter = EnterTransition.None,
            exit = fadeOut(
                animationSpec = tween(
                    durationMillis = CROSSFADE_DURATION_MILLIS,
                    easing = FastOutSlowInEasing,
                ),
            ),
        ) {
            Crossfade(
                targetState = phase,
                modifier = Modifier.fillMaxSize().background(color = Color.Black),
                animationSpec = tween(
                    durationMillis = CROSSFADE_DURATION_MILLIS,
                    easing = FastOutSlowInEasing,
                ),
                label = PHASE_CROSSFADE_LABEL,
            ) { currentPhase ->
                SplashScreen(
                    phase = currentPhase,
                    shouldStartLogoRise = hasAudioStarted,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun SplashScreen(phase: SplashPhase, shouldStartLogoRise: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(color = Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        when (phase) {
            SplashPhase.LinkLabs -> LinkLabsBeaker()
            SplashPhase.Game -> GameSplash(shouldRise = shouldStartLogoRise)
        }
    }
}
