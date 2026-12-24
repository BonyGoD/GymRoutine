package dev.bonygod.gymroutine.sharing.data.mapper

import dev.bonygod.gymroutine.sharing.domain.model.SharedExercise
import dev.bonygod.gymroutine.sharing.domain.model.SharedRoutine
import dev.gitlive.firebase.firestore.FieldValue

internal const val ROUTINE_INVITES_COLLECTION = "routineInvites"
internal const val FIELD_FROM_UID = "fromUid"
internal const val FIELD_TO_EMAIL = "toEmail"

private fun SharedExercise.toMap(): Map<String, Any> = mapOf(
    "name" to name,
    "sets" to sets,
    "reps" to reps,
    "restSeconds" to restSeconds,
)

private fun SharedRoutine.toMap(): Map<String, Any> = mapOf(
    "name" to name,
    "days" to days,
    "exercises" to exercises.map { it.toMap() },
)

internal fun buildInviteMap(
    fromUid: String,
    fromName: String,
    toEmail: String,
    routine: SharedRoutine,
): Map<String, Any> = mapOf(
    FIELD_FROM_UID to fromUid,
    "fromName" to fromName,
    FIELD_TO_EMAIL to toEmail,
    "routine" to routine.toMap(),
    "createdAt" to FieldValue.serverTimestamp,
)
