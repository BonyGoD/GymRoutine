package dev.bonygod.gymroutine.sharing.data.datasource

import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.model.SharedRoutine
import kotlinx.coroutines.flow.Flow

interface RoutineShareRemoteDataSource {
    fun currentUserId(): String?
    fun currentUserEmail(): String?
    suspend fun createInvite(routine: SharedRoutine, toEmail: String): String
    fun observeInvitesForEmail(email: String): Flow<List<RoutineInvite>>
    suspend fun acceptInvite(userId: String, inviteId: String, routine: Routine): Routine
    suspend fun deleteInvite(inviteId: String)
}
