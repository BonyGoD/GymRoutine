package dev.bonygod.gymroutine.sharing.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SharedExerciseDto(
    val name: String = "",
    val sets: Int = 0,
    val reps: Int = 0,
    val restSeconds: Int = 0,
)
