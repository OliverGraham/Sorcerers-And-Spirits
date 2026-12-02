package com.linklabs.sorcerersandspirits.domain.audio

sealed interface MusicTrack {
    val assetFileName: String

    data object TavernTheme : MusicTrack {
        override val assetFileName: String = "tavern_music.flac"
    }

    data object ArenaBattle : MusicTrack {
        override val assetFileName: String = "arena_battle.m4a"
    }

    data object TimeToPonder : MusicTrack {
        override val assetFileName: String = "time_to_ponder.flac"
    }
}
