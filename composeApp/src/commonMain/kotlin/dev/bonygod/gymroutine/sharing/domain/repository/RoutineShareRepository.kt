package dev.bonygod.gymroutine.sharing.domain.repository

import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import kotlinx.coroutines.flow.Flow

interface RoutineShareRepository {
    suspend fun sendInvite(routine: Routine, toEmail: String): Result<String>
    fun observeIncomingInvites(): Flow<List<RoutineInvite>>
    suspend fun acceptInvite(invite: RoutineInvite): Result<Routine>
    suspend fun declineInvite(inviteId: String): Result<Unit>
}
