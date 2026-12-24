package dev.bonygod.gymroutine.routines.ui.interactions

import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite

data class RoutinesState(
    val routines: List<Routine> = emptyList(),
    val isLoading: Boolean = false,
    // Distingue "todavía no se ha intentado cargar" de "cargado y la rutina no está".
    val hasLoaded: Boolean = false,
    val invites: List<RoutineInvite> = emptyList(),
    val processingInviteIds: Set<String> = emptySet(),
    val sharingRoutine: Routine? = null,
    val shareEmail: String = "",
    val isSendingShare: Boolean = false,
    val shareError: Throwable? = null,
) {
    fun showLoading(show: Boolean) = copy(isLoading = show)

    fun finishLoading() = copy(isLoading = false, hasLoaded = true)

    fun setRoutines(routines: List<Routine>) = copy(routines = routines)

    fun setInvites(invites: List<RoutineInvite>) = copy(invites = invites)

    fun startProcessingInvite(inviteId: String) = copy(processingInviteIds = processingInviteIds + inviteId)

    fun finishProcessingInvite(inviteId: String) = copy(processingInviteIds = processingInviteIds - inviteId)

    fun startSharing(routine: Routine) = copy(
        sharingRoutine = routine,
        shareEmail = "",
        isSendingShare = false,
        shareError = null,
    )

    fun stopSharing() = copy(
        sharingRoutine = null,
        shareEmail = "",
        isSendingShare = false,
        shareError = null,
    )

    fun setShareEmail(email: String) = copy(shareEmail = email, shareError = null)

    fun showSendingShare(sending: Boolean) = copy(isSendingShare = sending)

    fun setShareError(error: Throwable) = copy(shareError = error, isSendingShare = false)
}
