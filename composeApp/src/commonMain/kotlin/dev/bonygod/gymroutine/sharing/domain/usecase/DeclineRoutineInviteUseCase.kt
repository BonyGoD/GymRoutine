package dev.bonygod.gymroutine.sharing.domain.usecase

import dev.bonygod.gymroutine.sharing.domain.repository.RoutineShareRepository

class DeclineRoutineInviteUseCase(private val repository: RoutineShareRepository) {

    suspend operator fun invoke(inviteId: String): Result<Unit> = repository.declineInvite(inviteId)
}
