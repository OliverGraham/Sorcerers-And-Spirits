package com.linklabs.sorcerersandspirits.data.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.domain.audio.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AndroidMusicPlayer(private val context: Context) : MusicPlayer {

    private val scope = CoroutineScope(context = Dispatchers.Main + SupervisorJob())

    private var currentTrack: MusicTrack? = null
    private var currentPlayer: ExoPlayer? = null
    private var fadeJob: Job? = null
    private var isMuted = false

    override fun play(track: MusicTrack) {
        val isAlreadyPlaying = track == currentTrack
        if (isAlreadyPlaying) return

        val outgoing = currentPlayer
        val incoming = createPlayer(track = track)
        currentTrack = track
        currentPlayer = incoming
        switchTrack(outgoing = outgoing, incoming = incoming)
    }

    override fun stop() {
        val outgoing = currentPlayer
        currentTrack = null
        currentPlayer = null
        fadeOutAndRelease(outgoing = outgoing)
    }

    override fun setMuted(isMuted: Boolean) {
        this.isMuted = isMuted
        currentPlayer?.volume = activeVolume()
    }

    override fun release() {
        scope.cancel()
        currentPlayer?.release()
        currentPlayer = null
        currentTrack = null
    }

    private fun createPlayer(track: MusicTrack): ExoPlayer = ExoPlayer.Builder(context).build().apply {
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
                incoming.playWhenReady = true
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
        private const val FADE_OUT_MILLIS = 800L
        private const val FADE_STEPS = 20
        private const val FULL_VOLUME = 1f
        private const val SILENT = 0f
        private const val FADE_TIME_MILLIS = FADE_OUT_MILLIS / FADE_STEPS
    }
}
