package com.linklabs.sorcerersandspirits.ui.main.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import com.linklabs.sorcerersandspirits.domain.audio.MusicTrack
import com.linklabs.sorcerersandspirits.ui.screens.arena.viewmodel.ArenaScreenViewModelArguments
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface Route : NavKey {
    @Serializable data object TavernScreen : Route

    @Serializable
    data class ArenaScreen(val arguments: ArenaScreenViewModelArgumentsSerializable) : Route

    @Serializable data object ProfileScreen : Route

    @Serializable data class PlayerProfileScreen(val userId: String) : Route

    @Serializable data object LeaderboardScreen : Route

    @Serializable data object AchievementsScreen : Route

    @Serializable data object GameRulesScreen : Route

    @Serializable data object CreditsScreen : Route
}

/** Necessary for KMP and to work with iOS */
internal val navigationRoutesConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(
                subclass = Route.TavernScreen::class,
                serializer = Route.TavernScreen.serializer(),
            )
            subclass(
                subclass = Route.ArenaScreen::class,
                serializer = Route.ArenaScreen.serializer(),
            )
            subclass(
                subclass = Route.ProfileScreen::class,
                serializer = Route.ProfileScreen.serializer(),
            )
            subclass(
                subclass = Route.PlayerProfileScreen::class,
                serializer = Route.PlayerProfileScreen.serializer(),
            )
            subclass(
                subclass = Route.LeaderboardScreen::class,
                serializer = Route.LeaderboardScreen.serializer(),
            )
            subclass(
                subclass = Route.AchievementsScreen::class,
                serializer = Route.AchievementsScreen.serializer(),
            )
            subclass(
                subclass = Route.GameRulesScreen::class,
                serializer = Route.GameRulesScreen.serializer(),
            )
            subclass(
                subclass = Route.CreditsScreen::class,
                serializer = Route.CreditsScreen.serializer(),
            )
        }
    }
}

internal fun Route.musicTrack(): MusicTrack = when (this) {
    is Route.ProfileScreen,
    is Route.PlayerProfileScreen,
    is Route.LeaderboardScreen,
    is Route.AchievementsScreen,
    is Route.GameRulesScreen,
    is Route.CreditsScreen,
    -> MusicTrack.TimeToPonder

    is Route.TavernScreen,
    is Route.ArenaScreen,
    -> MusicTrack.TavernTheme
}

internal fun NavKey.isHomeScreen(): Boolean = this is Route.TavernScreen || this is Route.ArenaScreen

internal fun NavBackStack<NavKey>.popToNearestHomeScreen() {
    while (size > 1 && !last().isHomeScreen()) {
        removeLastOrNull()
    }
}

internal fun NavBackStack<NavKey>.popToTavern() {
    while (size > 1 && last() !is Route.TavernScreen) {
        removeLastOrNull()
    }
}

@Serializable
data class ArenaScreenViewModelArgumentsSerializable(
    val arenaId: String,
    val expectedNumberOfPlayers: Int,
    val computerOpponentUserId: String? = null,
)

internal fun ArenaScreenViewModelArgumentsSerializable.toDomain() = ArenaScreenViewModelArguments(
    arenaId = arenaId,
    expectedNumberOfPlayers = expectedNumberOfPlayers,
    computerOpponentUserId = computerOpponentUserId,
)

fun ArenaScreenViewModelArguments.toSerializable() = ArenaScreenViewModelArgumentsSerializable(
    arenaId = arenaId,
    expectedNumberOfPlayers = expectedNumberOfPlayers,
    computerOpponentUserId = computerOpponentUserId,
)
