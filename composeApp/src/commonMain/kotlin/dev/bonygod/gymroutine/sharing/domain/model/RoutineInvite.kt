package dev.bonygod.gymroutine.sharing.domain.model

data class RoutineInvite(
    val id: String,
    val fromUid: String,
    val fromName: String,
    val toEmail: String,
    val routine: SharedRoutine,
    val createdAt: Long,
)
