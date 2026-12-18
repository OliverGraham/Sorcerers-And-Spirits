package com.linklabs.sorcerersandspirits.ui.main

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleStartEffect
import com.linklabs.sorcerersandspirits.domain.audio.MusicPlayer
import com.linklabs.sorcerersandspirits.domain.audio.SoundEffectPlayer
import com.linklabs.sorcerersandspirits.ui.main.navigation.SorcerersAndSpiritsNavigationHost
import com.linklabs.sorcerersandspirits.ui.theme.SorcerersAndSpiritsTheme
import org.koin.compose.koinInject

@Composable
fun App() {
    SorcerersAndSpiritsTheme {
        AudioLifecycleBridge()
        SorcerersAndSpiritsNavigationHost()
    }
}

@Composable
private fun AudioLifecycleBridge(
    musicPlayer: MusicPlayer = koinInject(),
    soundEffectPlayer: SoundEffectPlayer = koinInject(),
) {
    LifecycleStartEffect(key1 = Unit) {
        musicPlayer.resume()
        soundEffectPlayer.setMuted(isMuted = false)
        onStopOrDispose {
            musicPlayer.pause()
            soundEffectPlayer.setMuted(isMuted = true)
        }
    }
}
