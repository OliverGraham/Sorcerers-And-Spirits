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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.ui.main.splash.game.GameSplash
import com.linklabs.sorcerersandspirits.ui.main.splash.linklabs.LinkLabsBeaker
import org.koin.compose.koinInject

private const val PHASE_CROSSFADE_LABEL = "splashGatePhaseCrossfade"

@Composable
internal fun SplashGate(
    canRevealContent: Boolean,
    modifier: Modifier = Modifier,
    musicPlayer: MusicPlayer = koinInject(),
    content: @Composable (isContentRevealed: Boolean, reportFirstFrame: () -> Unit) -> Unit,
) {
    val splashState = remember { SplashGateStateHolder() }
    val latestCanRevealContent = rememberUpdatedState(newValue = canRevealContent)

    LaunchedEffect(key1 = Unit) {
        splashState.reveal(
            musicPlayer = musicPlayer,
            isContentRevealable = { latestCanRevealContent.value },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (splashState.hasContentStartedLoading) {
            content(splashState.isContentRevealed, splashState::reportFirstFrame)
        }
        AnimatedVisibility(
            visible = splashState.isSplashVisible,
            enter = EnterTransition.None,
            exit = fadeOut(
                animationSpec = tween(
                    durationMillis = CROSSFADE_DURATION_MILLIS,
                    easing = FastOutSlowInEasing,
                ),
            ),
        ) {
            Crossfade(
                targetState = splashState.phase,
                modifier = Modifier.fillMaxSize().background(color = Color.Black),
                animationSpec = tween(
                    durationMillis = CROSSFADE_DURATION_MILLIS,
                    easing = FastOutSlowInEasing,
                ),
                label = PHASE_CROSSFADE_LABEL,
            ) { currentPhase ->
                SplashScreen(
                    phase = currentPhase,
                    shouldStartLogoRise = splashState.hasAudioStarted,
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
