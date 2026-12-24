package dev.bonygod.gymroutine.sharing.data.model

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class RoutineInviteDto(
    @Transient val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toEmail: String = "",
    val routine: SharedRoutineDto = SharedRoutineDto(),
    val createdAt: Timestamp? = null,
)
