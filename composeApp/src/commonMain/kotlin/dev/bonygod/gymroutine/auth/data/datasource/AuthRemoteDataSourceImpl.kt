package dev.bonygod.gymroutine.auth.data.datasource

import dev.bonygod.gymroutine.auth.data.mapper.FIELD_AGE
import dev.bonygod.gymroutine.auth.data.mapper.FIELD_HEIGHT
import dev.bonygod.gymroutine.auth.data.mapper.FIELD_NAME
import dev.bonygod.gymroutine.auth.data.mapper.FIELD_TUTORIAL_SEEN
import dev.bonygod.gymroutine.auth.data.mapper.FIELD_WEIGHT
import dev.bonygod.gymroutine.auth.data.mapper.toMap
import dev.bonygod.gymroutine.auth.data.mapper.toUserDto
import dev.bonygod.gymroutine.auth.domain.error.AuthError
import dev.bonygod.gymroutine.auth.domain.mapper.toDomain
import dev.bonygod.gymroutine.auth.domain.mapper.toDto
import dev.bonygod.gymroutine.auth.domain.model.ExternalAuthCredential
import dev.bonygod.gymroutine.auth.domain.model.User
import dev.bonygod.gymroutine.getPlatform
import dev.bonygod.gymroutine.sharing.data.mapper.FIELD_FROM_UID
import dev.bonygod.gymroutine.sharing.data.mapper.FIELD_TO_EMAIL
import dev.bonygod.gymroutine.sharing.data.mapper.ROUTINE_INVITES_COLLECTION
import dev.bonygod.gymroutine.sharing.domain.mapper.normalizeEmail
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.firestore.FieldPath
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.Query
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

class AuthRemoteDataSourceImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : AuthRemoteDataSource {

    private val usersCollection get() = firestore.collection(USERS_COLLECTION)

    override suspend fun login(email: String, password: String): User {
        val result = auth.signInWithEmailAndPassword(email, password)
        val uid = result.user?.uid ?: throw AuthError.Unauthorized()
        return fetchUser(uid)
    }

    override suspend fun register(
        email: String,
        password: String,
        name: String,
        age: String,
        weight: String,
        height: String,
    ): User {
        val result = auth.createUserWithEmailAndPassword(email, password)
        val uid = result.user?.uid ?: throw AuthError.Unauthorized()
        val user = User(
            uid = uid,
            name = name,
            age = age,
            weight = weight,
            height = height,
            email = email,
            tutorialSeen = false,
        )
        saveUser(user)
        return user
    }

    override suspend fun loginWithExternalProvider(credential: ExternalAuthCredential): User {
        val existingUser = fetchUserOrNull(credential.uid)
        if (existingUser != null) return existingUser

        val newUser = User(
            uid = credential.uid,
            name = credential.displayName,
            age = "",
            weight = "",
            height = "",
            email = credential.email,
            tutorialSeen = false,
        )
        saveUser(newUser)
        return newUser
    }

    // set(..., merge = true) escribe solo estos tres campos sin sobrescribir el documento
    // entero: un .set(map) plano aquí borraría name/email/uid, que no forman parte del mapa.
    override suspend fun updateUserProfile(
        uid: String,
        age: String,
        weight: String,
        height: String,
    ): User {
        val updates = mapOf(
            FIELD_AGE to age,
            FIELD_WEIGHT to weight,
            FIELD_HEIGHT to height,
        )
        usersCollection.document(uid).set(updates, merge = true)
        return fetchUser(uid)
    }

    override suspend fun updateUserName(uid: String, name: String): User {
        usersCollection.document(uid).set(mapOf(FIELD_NAME to name), merge = true)
        return fetchUser(uid)
    }

    override suspend fun markTutorialSeen(uid: String) {
        usersCollection.document(uid).set(mapOf(FIELD_TUTORIAL_SEEN to true), merge = true)
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email)
    }

    override suspend fun logout() {
        auth.signOut()
    }

    override suspend fun getCurrentUser(): User? {
        val uid = auth.currentUser?.uid ?: return null
        return fetchUserOrNull(uid)
    }

    override suspend fun hasActiveSession(): Boolean {
        val restoredUser = withTimeoutOrNull(3.seconds) {
            auth.authStateChanged.first()
        }
        return (restoredUser ?: auth.currentUser) != null
    }

    override suspend fun hasRecentLogin(): Boolean {
        val lastSignInEpochMillis = auth.currentUser?.metaData?.lastSignInEpochMillis() ?: return false
        val elapsedMillis = Clock.System.now().toEpochMilliseconds() - lastSignInEpochMillis
        return elapsedMillis < RECENT_LOGIN_WINDOW_MILLIS
    }

    override suspend fun deleteAccount() {
        val user = auth.currentUser ?: throw AuthError.UserNotFound()
        val uid = user.uid
        val userDocument = usersCollection.document(uid)
        deleteAllDocuments(userDocument.collection(ROUTINES_COLLECTION))
        deleteAllDocuments(userDocument.collection(WORKOUT_LOGS_COLLECTION))
        deleteAllDocuments(userDocument.collection(WORKOUT_SESSIONS_COLLECTION))
        deleteAllDocuments(firestore.collection(ROUTINE_INVITES_COLLECTION).where { FIELD_FROM_UID equalTo uid })
        user.email?.normalizeEmail()?.takeIf { it.isNotEmpty() }?.let { email ->
            deleteAllDocuments(firestore.collection(ROUTINE_INVITES_COLLECTION).where { FIELD_TO_EMAIL equalTo email })
        }
        userDocument.delete()
        user.delete()
    }

    override suspend fun savePushToken(token: String) {
        val uid = auth.currentUser?.uid ?: return
        val platform = getPlatform()
        usersCollection.document(uid).updateFields {
            FieldPath(FIELD_FCM_TOKENS, token, "platform") to platform.os
            FieldPath(FIELD_FCM_TOKENS, token, "updatedAt") to FieldValue.serverTimestamp
            FIELD_LANGUAGE to platform.language
        }
    }

    override suspend fun removePushToken(token: String) {
        val uid = auth.currentUser?.uid ?: return
        usersCollection.document(uid).updateFields {
            FieldPath(FIELD_FCM_TOKENS, token) to FieldValue.delete
        }
    }

    private suspend fun deleteAllDocuments(collection: Query) {
        collection.get().documents.forEach { it.reference.delete() }
    }

    private suspend fun fetchUser(uid: String): User = fetchUserOrNull(uid) ?: throw AuthError.UserNotFound()

    private suspend fun fetchUserOrNull(uid: String): User? {
        val doc = usersCollection.document(uid).get()
        if (!doc.exists) return null
        return doc.toUserDto(fallbackUid = uid).toDomain()
    }

    private suspend fun saveUser(user: User) {
        usersCollection.document(user.uid).set(user.toDto().toMap())
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_FCM_TOKENS = "fcmTokens"
        const val FIELD_LANGUAGE = "language"
        const val ROUTINES_COLLECTION = "routines"
        const val WORKOUT_LOGS_COLLECTION = "workoutLogs"
        const val WORKOUT_SESSIONS_COLLECTION = "workoutSessions"
        const val RECENT_LOGIN_WINDOW_MILLIS = 4 * 60 * 1000L
    }
}
