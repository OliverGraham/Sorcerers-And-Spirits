package com.linklabs.sorcerersandspirits.ui.main.splash

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.domain.audio.MusicTrack
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val CROSSFADE_DURATION_MILLIS = 1000
private const val LINK_LABS_MIN_DURATION_MILLIS = 1400L
private const val GAME_SPLASH_WARM_LEAD_MILLIS = 400L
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

    suspend fun reveal(musicPlayer: MusicPlayer, isContentRevealable: () -> Boolean): Unit = coroutineScope {
        val introTrack = MusicTrack.TavernTheme
        musicPlayer.prewarm()
        launch {
            withTimeoutOrNull(timeMillis = PREPARE_MUSIC_TIMEOUT_MILLIS) {
                musicPlayer.prepare(track = introTrack)
            }
        }

        delay(timeMillis = LINK_LABS_MIN_DURATION_MILLIS - GAME_SPLASH_WARM_LEAD_MILLIS)
        isGameSplashWarming = true

        delay(timeMillis = GAME_SPLASH_WARM_LEAD_MILLIS)
        phase = SplashPhase.Game
        isGameSplashWarming = false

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
