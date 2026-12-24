package dev.bonygod.gymroutine.sharing.data.repository

import dev.bonygod.gymroutine.core.crashlytics.reportFailure
import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.data.datasource.RoutineShareRemoteDataSource
import dev.bonygod.gymroutine.sharing.data.mapper.mapError
import dev.bonygod.gymroutine.sharing.data.remote.ShareApi
import dev.bonygod.gymroutine.sharing.domain.error.ShareError
import dev.bonygod.gymroutine.sharing.domain.mapper.isValidEmailAddress
import dev.bonygod.gymroutine.sharing.domain.mapper.normalizeEmail
import dev.bonygod.gymroutine.sharing.domain.mapper.toRoutine
import dev.bonygod.gymroutine.sharing.domain.mapper.toSharedRoutine
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.repository.RoutineShareRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

class RoutineShareRepositoryImpl(
    private val dataSource: RoutineShareRemoteDataSource,
    private val shareApi: ShareApi,
    private val appScope: CoroutineScope,
) : RoutineShareRepository {

    override suspend fun sendInvite(routine: Routine, toEmail: String): Result<String> {
        val email = toEmail.normalizeEmail()
        if (!email.isValidEmailAddress()) return Result.failure(ShareError.InvalidEmail())
        if (email == dataSource.currentUserEmail()) return Result.failure(ShareError.OwnEmail())
        return runCatching { dataSource.createInvite(routine.toSharedRoutine(), email) }
            .reportFailure("RoutineShareRepository.sendInvite")
            .mapError()
            .onSuccess { inviteId ->
                appScope.launch { runCatching { shareApi.notifyInvite(inviteId) } }
            }
    }

    override fun observeIncomingInvites(): Flow<List<RoutineInvite>> = flow {
        val email = dataSource.currentUserEmail()
        if (email == null) {
            emit(emptyList())
        } else {
            emitAll(dataSource.observeInvitesForEmail(email))
        }
    }.catch { emit(emptyList()) }

    override suspend fun acceptInvite(invite: RoutineInvite): Result<Routine> = runCatching {
        val uid = dataSource.currentUserId() ?: throw ShareError.Unauthorized()
        dataSource.acceptInvite(uid, invite.id, invite.routine.toRoutine())
    }
        .reportFailure("RoutineShareRepository.acceptInvite", mapOf("inviteId" to invite.id))
        .mapError()

    override suspend fun declineInvite(inviteId: String): Result<Unit> =
        runCatching { dataSource.deleteInvite(inviteId) }
            .reportFailure("RoutineShareRepository.declineInvite", mapOf("inviteId" to inviteId))
            .mapError()
}
