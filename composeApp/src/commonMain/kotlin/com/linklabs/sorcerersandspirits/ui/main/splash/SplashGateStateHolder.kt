package com.linklabs.sorcerersandspirits.ui.main.splash

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.domain.audio.MusicTrack
import com.linklabs.sorcerersandspirits.domain.audio.SoundEffect
import com.linklabs.sorcerersandspirits.domain.audio.SoundEffectPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val CROSSFADE_DURATION_MILLIS = 1000
private const val LINK_LABS_MIN_VISIBLE_AFTER_FADE_MILLIS = 3000L
private const val LINK_LABS_MIN_DURATION_MILLIS =
    CROSSFADE_DURATION_MILLIS + LINK_LABS_MIN_VISIBLE_AFTER_FADE_MILLIS
private const val GAME_SPLASH_WARM_LEAD_MILLIS = 400L
private const val BUBBLING_WARM_UP_LEAD_MILLIS = 250L
private const val GAME_MIN_DURATION_MILLIS = 5000L
private const val AUDIO_SETTLE_BEFORE_RISE_MILLIS = 1200L
private const val PREPARE_MUSIC_TIMEOUT_MILLIS = 4000L
private const val CONTENT_WARM_TIMEOUT_MILLIS = 6000L

@Stable
internal class SplashGateStateHolder {
    var phase by mutableStateOf(value = SplashPhase.LinkLabs)
        private set

    var hasContentStartedLoading by mutableStateOf(value = false)
        private set

    var isGameSplashWarming by mutableStateOf(value = false)
        private set

    var hasAudioStarted by mutableStateOf(value = false)
        private set

    var isSplashVisible by mutableStateOf(value = true)
        private set

    var isContentRevealed by mutableStateOf(value = false)
        private set

    private var isContentWarm by mutableStateOf(value = false)

    fun reportFirstFrame() {
        isContentWarm = true
    }

    suspend fun reveal(
        musicPlayer: MusicPlayer,
        soundEffectPlayer: SoundEffectPlayer,
        isContentRevealable: () -> Boolean,
    ): Unit = coroutineScope {
        val introTrack = MusicTrack.TavernTheme
        soundEffectPlayer.prewarm(effect = SoundEffect.SplashBubbling)
        musicPlayer.prewarm()
        val prepareMusicJob = launch {
            withTimeoutOrNull(timeMillis = PREPARE_MUSIC_TIMEOUT_MILLIS) {
                musicPlayer.prepare(track = introTrack)
            }
        }

        delay(timeMillis = BUBBLING_WARM_UP_LEAD_MILLIS)
        soundEffectPlayer.playLooping(
            effect = SoundEffect.SplashBubbling,
            fadeInDurationMillis = CROSSFADE_DURATION_MILLIS,
        )

        awaitLinkLabsHold(prepareMusicJob = prepareMusicJob)
        isGameSplashWarming = true

        delay(timeMillis = GAME_SPLASH_WARM_LEAD_MILLIS)
        phase = SplashPhase.Game
        isGameSplashWarming = false
        soundEffectPlayer.fadeOutAndStopLoop(
            effect = SoundEffect.SplashBubbling,
            fadeDurationMillis = CROSSFADE_DURATION_MILLIS,
        )

        delay(timeMillis = CROSSFADE_DURATION_MILLIS.toLong())
        hasContentStartedLoading = true
        musicPlayer.play(track = introTrack)

        delay(timeMillis = AUDIO_SETTLE_BEFORE_RISE_MILLIS)
        awaitContentWarm()
        hasAudioStarted = true

        awaitRevealReady(isContentRevealable = isContentRevealable)
        isSplashVisible = false

        delay(timeMillis = CROSSFADE_DURATION_MILLIS.toLong())
        isContentRevealed = true
    }

    private suspend fun awaitLinkLabsHold(prepareMusicJob: Job): Unit = coroutineScope {
        val remainingHoldMillis =
            LINK_LABS_MIN_DURATION_MILLIS - GAME_SPLASH_WARM_LEAD_MILLIS - BUBBLING_WARM_UP_LEAD_MILLIS
        launch { delay(timeMillis = remainingHoldMillis) }
        launch { prepareMusicJob.join() }
    }

    private suspend fun awaitContentWarm() {
        withTimeoutOrNull(timeMillis = CONTENT_WARM_TIMEOUT_MILLIS) {
            snapshotFlow { isContentWarm }.first { isWarm -> isWarm }
        }
    }

    private suspend fun awaitRevealReady(isContentRevealable: () -> Boolean): Unit = coroutineScope {
        launch { delay(timeMillis = GAME_MIN_DURATION_MILLIS) }
        launch { snapshotFlow { isContentRevealable() }.first { canReveal -> canReveal } }
    }
}
