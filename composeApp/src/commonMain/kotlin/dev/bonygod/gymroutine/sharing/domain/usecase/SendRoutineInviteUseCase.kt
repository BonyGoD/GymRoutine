package dev.bonygod.gymroutine.sharing.domain.usecase

import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.domain.repository.RoutineShareRepository

class SendRoutineInviteUseCase(private val repository: RoutineShareRepository) {

    suspend operator fun invoke(routine: Routine, toEmail: String): Result<String> = repository.sendInvite(routine, toEmail)
}
