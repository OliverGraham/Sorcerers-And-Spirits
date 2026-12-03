package com.linklabs.sorcerersandspirits.data.audio

import com.linklabs.sorcerersandspirits.domain.audio.SoundEffect
import com.linklabs.sorcerersandspirits.domain.audio.SoundEffectPlayer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile

private const val FULL_VOLUME = 1f
private const val SILENT = 0f
private const val INFINITE_LOOPS = -1L
private const val MILLIS_PER_SECOND = 1000.0

@OptIn(ExperimentalForeignApi::class)
class IosSoundEffectPlayer : SoundEffectPlayer {

    private val dataByEffect = mutableMapOf<SoundEffect, NSData>()
    private val activePlayers = mutableListOf<AVAudioPlayer>()
    private val loopPlayersByEffect = mutableMapOf<SoundEffect, AVAudioPlayer>()
    private val prewarmedLoopPlayersByEffect = mutableMapOf<SoundEffect, AVAudioPlayer>()
    private val cancelledLoops = mutableSetOf<SoundEffect>()
    private val loopScope = CoroutineScope(context = SupervisorJob() + Dispatchers.Main)
    private var isMuted = false

    override fun prewarm(effect: SoundEffect) {
        loopScope.launch {
            val isAlreadyPrewarmed = prewarmedLoopPlayersByEffect.containsKey(key = effect)
            if (isAlreadyPrewarmed) return@launch
            val player = withContext(context = Dispatchers.Default) {
                createPreparedLoopPlayerOrNull(effect = effect)
            } ?: return@launch
            prewarmedLoopPlayersByEffect[effect] = player
        }
    }

    override fun play(effect: SoundEffect) {
        val data = dataByEffect.getOrPut(key = effect) { loadData(effect = effect) ?: return }

        activePlayers.retainAll { it.playing }
        val player = AVAudioPlayer(data = data, error = null)
        player.volume = if (isMuted) SILENT else FULL_VOLUME
        player.prepareToPlay()
        player.play()
        activePlayers.add(element = player)
    }

    override fun playLooping(effect: SoundEffect, fadeInDurationMillis: Int) {
        cancelledLoops.remove(element = effect)

        val prewarmedPlayer = prewarmedLoopPlayersByEffect.remove(key = effect)
        if (prewarmedPlayer != null) {
            startLoopPlayer(effect = effect, player = prewarmedPlayer, fadeInDurationMillis = fadeInDurationMillis)
            return
        }

        loopScope.launch {
            val player = withContext(context = Dispatchers.Default) {
                createPreparedLoopPlayerOrNull(effect = effect)
            } ?: return@launch

            val wasCancelledWhileLoading = cancelledLoops.remove(element = effect)
            if (wasCancelledWhileLoading) {
                player.stop()
                return@launch
            }

            startLoopPlayer(effect = effect, player = player, fadeInDurationMillis = fadeInDurationMillis)
        }
    }

    private fun startLoopPlayer(effect: SoundEffect, player: AVAudioPlayer, fadeInDurationMillis: Int) {
        val targetVolume = if (isMuted) SILENT else FULL_VOLUME
        val shouldFadeIn = fadeInDurationMillis > 0
        player.volume = if (shouldFadeIn) SILENT else targetVolume
        player.play()
        if (shouldFadeIn) {
            player.setVolume(volume = targetVolume, fadeDuration = fadeInDurationMillis / MILLIS_PER_SECOND)
        }
        loopPlayersByEffect[effect] = player
    }

    override fun fadeOutAndStopLoop(effect: SoundEffect, fadeDurationMillis: Int) {
        val player = loopPlayersByEffect.remove(key = effect)
        if (player == null) {
            cancelledLoops.add(element = effect)
            return
        }

        player.setVolume(volume = SILENT, fadeDuration = fadeDurationMillis / MILLIS_PER_SECOND)
        loopScope.launch {
            delay(timeMillis = fadeDurationMillis.toLong())
            player.stop()
        }
    }

    override fun setMuted(isMuted: Boolean) {
        this.isMuted = isMuted
        val volume = if (isMuted) SILENT else FULL_VOLUME
        loopPlayersByEffect.values.forEach { it.volume = volume }
    }

    override fun release() {
        loopScope.cancel()
        activePlayers.forEach { it.stop() }
        activePlayers.clear()
        loopPlayersByEffect.values.forEach { it.stop() }
        loopPlayersByEffect.clear()
        prewarmedLoopPlayersByEffect.values.forEach { it.stop() }
        prewarmedLoopPlayersByEffect.clear()
        dataByEffect.clear()
    }

    private fun createPreparedLoopPlayerOrNull(effect: SoundEffect): AVAudioPlayer? {
        val path = bundlePathForAudioAsset(assetFileName = effect.assetFileName) ?: return null
        val player = AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path = path), error = null)
        player.numberOfLoops = INFINITE_LOOPS
        player.prepareToPlay()
        return player
    }

    private fun loadData(effect: SoundEffect): NSData? {
        val path = bundlePathForAudioAsset(assetFileName = effect.assetFileName) ?: return null
        return NSData.dataWithContentsOfFile(path = path)
    }
}
