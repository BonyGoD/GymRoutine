package dev.bonygod.gymroutine.sharing.data.datasource

import dev.bonygod.gymroutine.auth.data.mapper.FIELD_NAME
import dev.bonygod.gymroutine.routines.data.mapper.toMap
import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.data.mapper.FIELD_TO_EMAIL
import dev.bonygod.gymroutine.sharing.data.mapper.ROUTINE_INVITES_COLLECTION
import dev.bonygod.gymroutine.sharing.data.mapper.buildInviteMap
import dev.bonygod.gymroutine.sharing.data.model.RoutineInviteDto
import dev.bonygod.gymroutine.sharing.domain.error.ShareError
import dev.bonygod.gymroutine.sharing.domain.mapper.normalizeEmail
import dev.bonygod.gymroutine.sharing.domain.mapper.toDomain
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.model.SharedRoutine
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val USERS_COLLECTION = "users"
private const val ROUTINES_COLLECTION = "routines"
private const val MAX_FROM_NAME_LENGTH = 100

class RoutineShareRemoteDataSourceImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : RoutineShareRemoteDataSource {

    private val invitesRef get() = firestore.collection(ROUTINE_INVITES_COLLECTION)

    override fun currentUserId(): String? = auth.currentUser?.uid

    override fun currentUserEmail(): String? = auth.currentUser?.email
        ?.normalizeEmail()
        ?.takeIf { it.isNotEmpty() }

    override suspend fun createInvite(routine: SharedRoutine, toEmail: String): String {
        val uid = currentUserId() ?: throw ShareError.Unauthorized()
        val ref = invitesRef.document
        ref.set(
            buildInviteMap(
                fromUid = uid,
                fromName = fetchUserName(uid).take(MAX_FROM_NAME_LENGTH),
                toEmail = toEmail,
                routine = routine,
            ),
        )
        return ref.id
    }

    override fun observeInvitesForEmail(email: String): Flow<List<RoutineInvite>> = invitesRef
        .where { FIELD_TO_EMAIL equalTo email }
        .snapshots
        .map { snapshot ->
            snapshot.documents
                .mapNotNull { doc ->
                    runCatching {
                        doc.data<RoutineInviteDto>(ServerTimestampBehavior.ESTIMATE)
                            .copy(id = doc.reference.id)
                            .toDomain()
                    }.getOrNull()
                }
                .sortedByDescending { it.createdAt }
        }

    override suspend fun acceptInvite(userId: String, inviteId: String, routine: Routine): Routine {
        val routineRef = firestore.collection(USERS_COLLECTION)
            .document(userId)
            .collection(ROUTINES_COLLECTION)
            .document
        val batch = firestore.batch()
        batch.set(routineRef, routine.toMap())
        batch.delete(invitesRef.document(inviteId))
        batch.commit()
        return routine.copy(id = routineRef.id)
    }

    override suspend fun deleteInvite(inviteId: String) {
        invitesRef.document(inviteId).delete()
    }

    private suspend fun fetchUserName(uid: String): String {
        val doc = firestore.collection(USERS_COLLECTION).document(uid).get()
        val stored = if (doc.exists) doc.get<String?>(FIELD_NAME) else null
        return stored?.takeIf { it.isNotBlank() } ?: auth.currentUser?.displayName.orEmpty()
    }
}
