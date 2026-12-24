package dev.bonygod.gymroutine.sharing.domain.usecase

import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.repository.RoutineShareRepository
import kotlinx.coroutines.flow.Flow

class ObserveIncomingInvitesUseCase(private val repository: RoutineShareRepository) {

    operator fun invoke(): Flow<List<RoutineInvite>> = repository.observeIncomingInvites()
}
