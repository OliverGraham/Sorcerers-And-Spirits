package com.linklabs.sorcerersandspirits.domain.audio

interface SoundEffectPlayer {
    fun prewarm(effect: SoundEffect)

    fun play(effect: SoundEffect)

    fun playLooping(effect: SoundEffect, fadeInDurationMillis: Int)

    fun fadeOutAndStopLoop(effect: SoundEffect, fadeDurationMillis: Int)

    fun setMuted(isMuted: Boolean)

    fun release()
}
