package dev.bonygod.gymroutine.routines.ui.interactions

sealed class RoutinesEffect {
    data class ShowError(val message: String) : RoutinesEffect()

    data object ShowShareSent : RoutinesEffect()

    data object ShowRoutineAdded : RoutinesEffect()

    data class ShowInviteError(val error: Throwable) : RoutinesEffect()
}
