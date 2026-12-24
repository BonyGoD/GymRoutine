package dev.bonygod.gymroutine.sharing.domain.mapper

import dev.bonygod.gymroutine.routines.domain.model.Exercise
import dev.bonygod.gymroutine.routines.domain.model.ExerciseProgress
import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.data.model.RoutineInviteDto
import dev.bonygod.gymroutine.sharing.data.model.SharedExerciseDto
import dev.bonygod.gymroutine.sharing.data.model.SharedRoutineDto
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.model.SharedExercise
import dev.bonygod.gymroutine.sharing.domain.model.SharedRoutine
import dev.gitlive.firebase.firestore.toMilliseconds
import kotlin.time.Clock

private const val MAX_ROUTINE_NAME_LENGTH = 100
private const val MAX_EXERCISE_NAME_LENGTH = 100
private const val MAX_DAYS_LENGTH = 40
private const val MAX_EXERCISES = 50
private const val MAX_SETS = 100
private const val MAX_REPS = 1000
private const val MAX_REST_SECONDS = 3600

private fun SharedExerciseDto.toDomain() = SharedExercise(
    name = name,
    sets = sets,
    reps = reps,
    restSeconds = restSeconds,
)

private fun SharedRoutineDto.toDomain() = SharedRoutine(
    name = name,
    days = days,
    exercises = exercises.map { it.toDomain() },
)

fun RoutineInviteDto.toDomain() = RoutineInvite(
    id = id,
    fromUid = fromUid,
    fromName = fromName,
    toEmail = toEmail,
    routine = routine.toDomain(),
    createdAt = createdAt?.toMilliseconds()?.toLong() ?: 0L,
)

fun Routine.toSharedRoutine() = SharedRoutine(
    name = name.take(MAX_ROUTINE_NAME_LENGTH),
    days = days,
    exercises = exercises.map { SharedExercise(name = it.name, sets = it.sets, reps = it.reps, restSeconds = it.restSeconds) },
)

fun SharedRoutine.toRoutine(timestamp: Long = Clock.System.now().toEpochMilliseconds()) = Routine(
    id = "",
    name = name.take(MAX_ROUTINE_NAME_LENGTH),
    days = days.take(MAX_DAYS_LENGTH),
    exercises = exercises.take(MAX_EXERCISES).map { shared ->
        val reps = shared.reps.coerceIn(0, MAX_REPS)
        Exercise(
            name = shared.name.take(MAX_EXERCISE_NAME_LENGTH),
            sets = shared.sets.coerceIn(0, MAX_SETS),
            restSeconds = shared.restSeconds.coerceIn(0, MAX_REST_SECONDS),
            history = if (reps > 0) listOf(ExerciseProgress(weight = 0f, reps = reps, timestamp = timestamp)) else emptyList(),
        )
    },
)
