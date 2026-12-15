package com.linklabs.sorcerersandspirits.data.arena.utilities

import com.linklabs.sorcerersandspirits.data.arena.model.ArenaMatchEntity
import com.linklabs.sorcerersandspirits.nullOnTransactionDecodeCrashSerializer
import dev.gitlive.firebase.database.DatabaseReference

internal class FinishMatch {
    suspend operator fun invoke(arenaReference: DatabaseReference) {
        val strategy =
            nullOnTransactionDecodeCrashSerializer(serializer = ArenaMatchEntity.serializer())

        arenaReference.runTransactionSafely(strategy = strategy) { match ->
            match?.finishIfTerminal()
        }
    }

    private fun ArenaMatchEntity.finishIfTerminal(): ArenaMatchEntity {
        if (this !is ArenaMatchEntity.Combat) return this
        if (!isMatchOver) return this

        // TODO: add messages?
        return ArenaMatchEntity.Finished(
            newMessages = emptyList(),
            playerEntitiesMap = playerEntitiesMap,
            matchNumberInGauntlet = matchNumberInGauntlet,
            participantEntitiesMap = participantEntitiesMap,
        )
    }
}
