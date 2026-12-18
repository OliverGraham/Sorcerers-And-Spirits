package com.linklabs.sorcerersandspirits.data.audio

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.SilenceMediaSource
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.domain.audio.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

private val MUSIC_AUDIO_ATTRIBUTES =
    AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

@UnstableApi
class AndroidMusicPlayer(private val context: Context) : MusicPlayer {

    private val audioThread = HandlerThread(AUDIO_THREAD_NAME).apply { start() }
    private val audioHandler = Handler(audioThread.looper)
    private val audioDispatcher = audioHandler.asCoroutineDispatcher()
    private val scope = CoroutineScope(context = audioDispatcher + SupervisorJob())

    private var currentTrack: MusicTrack? = null
    private var currentPlayer: ExoPlayer? = null
    private var warmUpPlayer: ExoPlayer? = null
    private var fadeJob: Job? = null
    private var isMuted = false
    private var isPaused = false

    override fun prewarm() {
        scope.launch {
            val isAlreadyWarming = warmUpPlayer != null
            if (isAlreadyWarming) return@launch
            warmUpPlayer =
                ExoPlayer.Builder(context)
                    .setAudioAttributes(MUSIC_AUDIO_ATTRIBUTES, false)
                    .setLooper(audioThread.looper)
                    .build()
                    .apply {
                        setMediaSource(SilenceMediaSource(WARM_UP_SILENCE_DURATION_MICROS))
                        volume = SILENT
                        playWhenReady = true
                        prepare()
                    }
        }
    }

    private fun stopWarmUp() {
        warmUpPlayer?.release()
        warmUpPlayer = null
    }

    override suspend fun prepare(track: MusicTrack): Unit = withContext(audioDispatcher) {
        val isAlreadyLoaded = currentTrack != null
        if (isAlreadyLoaded) return@withContext

        val incoming = createPlayer(track = track)
        currentTrack = track
        currentPlayer = incoming
        awaitReady(player = incoming)
    }

    override fun play(track: MusicTrack) {
        scope.launch {
            val isAlreadyCurrent = track == currentTrack
            if (isAlreadyCurrent) {
                currentPlayer?.playWhenReady = !isPaused
                stopWarmUp()
                return@launch
            }

            val outgoing = currentPlayer
            val incoming = createPlayer(track = track)
            currentTrack = track
            currentPlayer = incoming
            switchTrack(outgoing = outgoing, incoming = incoming)
        }
    }

    override fun pause() {
        scope.launch {
            isPaused = true
            currentPlayer?.playWhenReady = false
        }
    }

    override fun resume() {
        scope.launch {
            isPaused = false
            currentPlayer?.playWhenReady = true
        }
    }

    private suspend fun awaitReady(player: ExoPlayer) {
        val isReady = player.playbackState == Player.STATE_READY
        if (isReady) return
        suspendCancellableCoroutine { continuation ->
            val listener =
                object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val isReady = playbackState == Player.STATE_READY
                        val hasEnded = playbackState == Player.STATE_ENDED
                        val hasSettled = isReady || hasEnded
                        if (hasSettled && continuation.isActive) {
                            player.removeListener(this)
                            continuation.resumeWith(Result.success(Unit))
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        if (continuation.isActive) {
                            player.removeListener(this)
                            continuation.resumeWith(Result.success(Unit))
                        }
                    }
                }
            player.addListener(listener)
            continuation.invokeOnCancellation {
                audioHandler.post { player.removeListener(listener) }
            }
        }
    }

    override fun stop() {
        scope.launch {
            val outgoing = currentPlayer
            currentTrack = null
            currentPlayer = null
            fadeOutAndRelease(outgoing = outgoing)
        }
    }

    override fun setMuted(isMuted: Boolean) {
        scope.launch {
            this@AndroidMusicPlayer.isMuted = isMuted
            currentPlayer?.volume = activeVolume()
        }
    }

    override fun release() {
        scope.launch {
            fadeJob?.cancel()
            currentPlayer?.release()
            currentPlayer = null
            currentTrack = null
            stopWarmUp()
        }.invokeOnCompletion {
            scope.cancel()
            audioThread.quitSafely()
        }
    }

    private fun createPlayer(track: MusicTrack): ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(MUSIC_AUDIO_ATTRIBUTES, true)
        .setLooper(audioThread.looper)
        .build().apply {
            setMediaItem(
                MediaItem.fromUri("asset:///$AUDIO_ASSET_DIRECTORY/${track.assetFileName}"),
            )
            repeatMode = Player.REPEAT_MODE_ONE
            volume = activeVolume()
            playWhenReady = false
            prepare()
        }

    private fun switchTrack(outgoing: ExoPlayer?, incoming: ExoPlayer) {
        fadeJob?.cancel()
        fadeJob =
            scope.launch {
                fadeOut(player = outgoing)
                outgoing?.release()
                incoming.playWhenReady = !isPaused
                stopWarmUp()
            }
    }

    private fun fadeOutAndRelease(outgoing: ExoPlayer?) {
        if (outgoing == null) return
        fadeJob?.cancel()
        fadeJob =
            scope.launch {
                fadeOut(player = outgoing)
                outgoing.release()
            }
    }

    private suspend fun fadeOut(player: ExoPlayer?) {
        if (player == null) return
        repeat(times = FADE_STEPS) { step ->
            player.volume = getFadeOutVolume(step = step)
            delay(timeMillis = FADE_TIME_MILLIS)
        }
        player.volume = SILENT
    }

    private fun getFadeOutVolume(step: Int): Float {
        if (isMuted) return SILENT
        return FULL_VOLUME - step.toFadeFraction()
    }

    private fun Int.toFadeFraction() = (this + 1).toFloat() / FADE_STEPS

    private fun activeVolume(): Float = if (isMuted) SILENT else FULL_VOLUME

    companion object {
        private const val AUDIO_THREAD_NAME = "MusicPlayerAudioThread"
        private const val FADE_OUT_MILLIS = 800L
        private const val FADE_STEPS = 20
        private const val FULL_VOLUME = 1f
        private const val SILENT = 0f
        private const val FADE_TIME_MILLIS = FADE_OUT_MILLIS / FADE_STEPS
        private const val WARM_UP_SILENCE_DURATION_MICROS = 30_000_000L
    }
}
