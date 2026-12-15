package com.linklabs.sorcerersandspirits.data.arena.utilities.applycombatresult

import com.linklabs.sorcerersandspirits.data.arena.model.ArenaMatchEntity
import com.linklabs.sorcerersandspirits.data.arena.model.ArenaMessageEntity
import com.linklabs.sorcerersandspirits.data.arena.model.NextCombatActionEntity
import com.linklabs.sorcerersandspirits.data.arena.model.toEntity
import com.linklabs.sorcerersandspirits.data.arena.model.toParticipantEntitiesMap
import com.linklabs.sorcerersandspirits.data.arena.model.toSelectedEntity
import com.linklabs.sorcerersandspirits.data.arena.utilities.addNewKey
import com.linklabs.sorcerersandspirits.data.arena.utilities.runTransactionSafely
import com.linklabs.sorcerersandspirits.domain.arena.usecase.performcombataction.ActionOutcome
import com.linklabs.sorcerersandspirits.nullOnTransactionDecodeCrashSerializer
import dev.gitlive.firebase.database.DatabaseReference

internal class ApplyCombatResult(
    private val result: ActionOutcome,
    private val actionId: String,
) {
    suspend operator fun invoke(arenaReference: DatabaseReference) {
        val messagesReference =
            arenaReference.child(path = ArenaMatchEntity.newMessagesName)
        val strategy =
            nullOnTransactionDecodeCrashSerializer(serializer = ArenaMatchEntity.serializer())

        arenaReference.runTransactionSafely(strategy = strategy) { existingMatch ->
            existingMatch?.applyCombatResultTransaction(messagesReference = messagesReference)
        }
    }

    private fun ArenaMatchEntity.applyCombatResultTransaction(
        messagesReference: DatabaseReference,
    ): ArenaMatchEntity {
        if (this !is ArenaMatchEntity.Combat) return this

        val isActionAlreadyApplied = lastAppliedActionId == actionId
        if (isActionAlreadyApplied) return this

        // TODO: return updatedMessages from a function. FFS
        val newMessages =
            result.messages.map { outgoingArenaMessage ->
                outgoingArenaMessage.toEntity(id = messagesReference.addNewKey())
            }

        return toUpdatedCombat(updatedMessages = newMessages)
    }

    private fun ArenaMatchEntity.Combat.toUpdatedCombat(
        updatedMessages: List<ArenaMessageEntity>,
    ): ArenaMatchEntity.Combat = ArenaMatchEntity.Combat(
        newMessages = updatedMessages,
        playerEntitiesMap = result.updatedPlayerMap.mapValues { it.value.toSelectedEntity() },
        nextCombatActionEntity = mergedNextCombatActionEntity(),
        currentTargetUserId = result.currentTargetUserId,
        roundNumber = result.roundNumber,
        isNewRound = result.isNewRound,
        isMatchOver = result.isMatchFinished,
        matchNumberInGauntlet = matchNumberInGauntlet,
        diceRoll = result.diceRoll?.toEntity(),
        participantEntitiesMap = result.participantMap.toParticipantEntitiesMap(),
        lastAppliedActionId = actionId,
    )

    // TODO: Refactor. This should be named with Teleport in mind. And, is needed for anything else?
    private fun ArenaMatchEntity.Combat.mergedNextCombatActionEntity(): NextCombatActionEntity {
        val nextCombatAction = result.nextCombatAction
        val nextActionEntityWithUpdatedTeleport =
            getUpdatedTeleportCombatActionOrNull(nextCombatAction = nextCombatAction)

        return nextActionEntityWithUpdatedTeleport ?: nextCombatAction.toEntity()
    }
}
