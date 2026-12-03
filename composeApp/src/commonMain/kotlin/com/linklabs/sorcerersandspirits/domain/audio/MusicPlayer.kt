package com.linklabs.sorcerersandspirits.domain.audio

interface MusicPlayer {
    fun prewarm()

    suspend fun prepare(track: MusicTrack)

    fun play(track: MusicTrack)

    fun stop()

    fun setMuted(isMuted: Boolean)

    fun release()
}
