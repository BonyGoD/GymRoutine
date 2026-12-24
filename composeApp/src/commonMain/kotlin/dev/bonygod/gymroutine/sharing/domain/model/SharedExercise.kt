package dev.bonygod.gymroutine.sharing.domain.model

data class SharedExercise(
    val name: String,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int,
)
