package com.linklabs.sorcerersandspirits.data.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.SoundPool
import com.linklabs.sorcerersandspirits.domain.audio.SoundEffect
import com.linklabs.sorcerersandspirits.domain.audio.SoundEffectPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

private const val MAX_SIMULTANEOUS_EFFECTS = 8
private const val LOAD_PRIORITY = 1
private const val NO_LOOP = 0
private const val INFINITE_LOOP = -1
private const val NORMAL_PLAYBACK_RATE = 1f
private const val LOAD_SUCCESS = 0
private const val FULL_VOLUME = 1f
private const val SILENT = 0f
private const val FADE_STEP_COUNT = 24
private const val WARM_UP_BLIP_MILLIS = 100L

class AndroidSoundEffectPlayer(private val context: Context) : SoundEffectPlayer {

    private val soundPool =
        SoundPool.Builder()
            .setMaxStreams(MAX_SIMULTANEOUS_EFFECTS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()

    private val fadeScope = CoroutineScope(context = SupervisorJob() + Dispatchers.Default)

    private val sampleIdsByEffect = mutableMapOf<SoundEffect, Int>()
    private val samplesPendingPlay = mutableSetOf<Int>()
    private val samplesPendingWarmUp = mutableSetOf<Int>()
    private val pendingLoopsBySample = mutableMapOf<Int, PendingLoop>()
    private val loopStreamIdsByEffect = mutableMapOf<SoundEffect, Int>()
    private var isMuted = false

    private class PendingLoop(val effect: SoundEffect, val fadeInDurationMillis: Int)

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            val isLoaded = status == LOAD_SUCCESS
            val wasPendingPlay = samplesPendingPlay.remove(element = sampleId)
            val wasPendingWarmUp = samplesPendingWarmUp.remove(element = sampleId)
            val pendingLoop = pendingLoopsBySample.remove(key = sampleId)
            if (isLoaded && wasPendingPlay) playSample(sampleId = sampleId)
            if (isLoaded && wasPendingWarmUp) warmOutputPath(sampleId = sampleId)
            if (isLoaded && pendingLoop != null) {
                loopStreamIdsByEffect[pendingLoop.effect] =
                    startLoopStream(sampleId = sampleId, fadeInDurationMillis = pendingLoop.fadeInDurationMillis)
            }
        }
    }

    override fun prewarm(effect: SoundEffect) {
        val loadedSampleId = sampleIdsByEffect[effect]
        if (loadedSampleId != null) {
            warmOutputPath(sampleId = loadedSampleId)
            return
        }

        val sampleId = loadSampleOrNull(effect = effect) ?: return
        samplesPendingWarmUp.add(element = sampleId)
    }

    private fun warmOutputPath(sampleId: Int) {
        val warmStreamId = soundPool.play(sampleId, SILENT, SILENT, LOAD_PRIORITY, NO_LOOP, NORMAL_PLAYBACK_RATE)
        fadeScope.launch {
            delay(timeMillis = WARM_UP_BLIP_MILLIS)
            soundPool.stop(warmStreamId)
        }
    }

    override fun play(effect: SoundEffect) {
        val loadedSampleId = sampleIdsByEffect[effect]
        if (loadedSampleId != null) {
            playSample(sampleId = loadedSampleId)
            return
        }

        val sampleId = loadSampleOrNull(effect = effect) ?: return
        samplesPendingPlay.add(element = sampleId)
    }

    override fun playLooping(effect: SoundEffect, fadeInDurationMillis: Int) {
        val loadedSampleId = sampleIdsByEffect[effect]
        if (loadedSampleId != null) {
            loopStreamIdsByEffect[effect] =
                startLoopStream(sampleId = loadedSampleId, fadeInDurationMillis = fadeInDurationMillis)
            return
        }

        val sampleId = loadSampleOrNull(effect = effect) ?: return
        pendingLoopsBySample[sampleId] = PendingLoop(effect = effect, fadeInDurationMillis = fadeInDurationMillis)
    }

    override fun fadeOutAndStopLoop(effect: SoundEffect, fadeDurationMillis: Int) {
        val streamId = loopStreamIdsByEffect.remove(key = effect)
        if (streamId == null) {
            val pendingSampleId = sampleIdsByEffect[effect]
            if (pendingSampleId != null) pendingLoopsBySample.remove(key = pendingSampleId)
            return
        }

        val startVolume = if (isMuted) SILENT else FULL_VOLUME
        fadeStream(
            streamId = streamId,
            startVolume = startVolume,
            endVolume = SILENT,
            durationMillis = fadeDurationMillis,
            shouldStopWhenDone = true,
        )
    }

    private fun fadeStream(
        streamId: Int,
        startVolume: Float,
        endVolume: Float,
        durationMillis: Int,
        shouldStopWhenDone: Boolean,
    ) {
        fadeScope.launch {
            val stepDelayMillis = (durationMillis / FADE_STEP_COUNT).toLong()
            (1..FADE_STEP_COUNT).forEach { step ->
                if (isActive) {
                    val fraction = step.toFloat() / FADE_STEP_COUNT
                    val volume = startVolume + (endVolume - startVolume) * fraction
                    soundPool.setVolume(streamId, volume, volume)
                    delay(timeMillis = stepDelayMillis)
                }
            }
            if (shouldStopWhenDone) soundPool.stop(streamId)
        }
    }

    private fun loadSampleOrNull(effect: SoundEffect): Int? {
        val descriptor = openAssetOrNull(effect = effect) ?: return null
        val sampleId = soundPool.load(descriptor, LOAD_PRIORITY)
        descriptor.close()
        sampleIdsByEffect[effect] = sampleId
        return sampleId
    }

    private fun openAssetOrNull(effect: SoundEffect): AssetFileDescriptor? = try {
        context.assets.openFd("$AUDIO_ASSET_DIRECTORY/${effect.assetFileName}")
    } catch (exception: IOException) {
        null
    }

    override fun setMuted(isMuted: Boolean) {
        this.isMuted = isMuted
        val volume = if (isMuted) SILENT else FULL_VOLUME
        loopStreamIdsByEffect.values.forEach { streamId ->
            soundPool.setVolume(streamId, volume, volume)
        }
    }

    override fun release() {
        fadeScope.cancel()
        soundPool.release()
        sampleIdsByEffect.clear()
        samplesPendingPlay.clear()
        samplesPendingWarmUp.clear()
        pendingLoopsBySample.clear()
        loopStreamIdsByEffect.clear()
    }

    private fun playSample(sampleId: Int) {
        val volume = if (isMuted) SILENT else FULL_VOLUME
        soundPool.play(sampleId, volume, volume, LOAD_PRIORITY, NO_LOOP, NORMAL_PLAYBACK_RATE)
    }

    private fun startLoopStream(sampleId: Int, fadeInDurationMillis: Int): Int {
        val targetVolume = if (isMuted) SILENT else FULL_VOLUME
        val shouldFadeIn = fadeInDurationMillis > 0
        val startVolume = if (shouldFadeIn) SILENT else targetVolume
        val streamId =
            soundPool.play(sampleId, startVolume, startVolume, LOAD_PRIORITY, INFINITE_LOOP, NORMAL_PLAYBACK_RATE)
        if (shouldFadeIn) {
            fadeStream(
                streamId = streamId,
                startVolume = SILENT,
                endVolume = targetVolume,
                durationMillis = fadeInDurationMillis,
                shouldStopWhenDone = false,
            )
        }
        return streamId
    }
}
