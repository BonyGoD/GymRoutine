package dev.bonygod.gymroutine.routines.ui.interactions

import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite

sealed class RoutinesEvent {
    data object OnLoadRoutines : RoutinesEvent()

    data class OnCreateRoutine(val routine: Routine) : RoutinesEvent()

    data class OnUpdateRoutine(val routine: Routine) : RoutinesEvent()

    data class OnDeleteRoutine(val routineId: String) : RoutinesEvent()

    data object OnNavigateToAddRoutine : RoutinesEvent()

    data class OnNavigateToEditRoutine(val routineId: String) : RoutinesEvent()

    data object OnBackClick : RoutinesEvent()

    data class OnShareRoutine(val routine: Routine) : RoutinesEvent()

    data class OnShareEmailChange(val email: String) : RoutinesEvent()

    data object OnSendShare : RoutinesEvent()

    data object OnDismissShare : RoutinesEvent()

    data class OnAcceptInvite(val invite: RoutineInvite) : RoutinesEvent()

    data class OnDeclineInvite(val inviteId: String) : RoutinesEvent()
}
