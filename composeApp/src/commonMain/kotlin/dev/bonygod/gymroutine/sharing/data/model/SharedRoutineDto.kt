package dev.bonygod.gymroutine.sharing.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SharedRoutineDto(
    val name: String = "",
    val days: String = "",
    val exercises: List<SharedExerciseDto> = emptyList(),
)
