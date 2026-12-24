package dev.bonygod.gymroutine.sharing.domain.usecase

import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.repository.RoutineShareRepository

class AcceptRoutineInviteUseCase(private val repository: RoutineShareRepository) {

    suspend operator fun invoke(invite: RoutineInvite): Result<Routine> = repository.acceptInvite(invite)
}
