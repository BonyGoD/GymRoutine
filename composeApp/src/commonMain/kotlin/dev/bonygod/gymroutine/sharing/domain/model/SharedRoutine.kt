package dev.bonygod.gymroutine.sharing.domain.model

data class SharedRoutine(
    val name: String,
    val days: String,
    val exercises: List<SharedExercise>,
)
