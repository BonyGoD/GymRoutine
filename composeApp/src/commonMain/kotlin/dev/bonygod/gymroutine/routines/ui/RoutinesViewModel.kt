package dev.bonygod.gymroutine.routines.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bonygod.gymroutine.auth.domain.usecase.GetCurrentUserUseCase
import dev.bonygod.gymroutine.core.navigation.Navigator
import dev.bonygod.gymroutine.core.navigation.Routes
import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.routines.domain.usecase.CreateRoutineUseCase
import dev.bonygod.gymroutine.routines.domain.usecase.DeleteRoutineUseCase
import dev.bonygod.gymroutine.routines.domain.usecase.ObserveRoutinesUseCase
import dev.bonygod.gymroutine.routines.domain.usecase.UpdateRoutineUseCase
import dev.bonygod.gymroutine.routines.ui.interactions.RoutinesEffect
import dev.bonygod.gymroutine.routines.ui.interactions.RoutinesEvent
import dev.bonygod.gymroutine.routines.ui.interactions.RoutinesState
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import dev.bonygod.gymroutine.sharing.domain.usecase.AcceptRoutineInviteUseCase
import dev.bonygod.gymroutine.sharing.domain.usecase.DeclineRoutineInviteUseCase
import dev.bonygod.gymroutine.sharing.domain.usecase.ObserveIncomingInvitesUseCase
import dev.bonygod.gymroutine.sharing.domain.usecase.SendRoutineInviteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class RoutinesViewModel(
    private val navigator: Navigator,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val observeRoutines: ObserveRoutinesUseCase,
    private val createRoutine: CreateRoutineUseCase,
    private val updateRoutine: UpdateRoutineUseCase,
    private val deleteRoutine: DeleteRoutineUseCase,
    private val observeIncomingInvites: ObserveIncomingInvitesUseCase,
    private val sendRoutineInvite: SendRoutineInviteUseCase,
    private val acceptRoutineInvite: AcceptRoutineInviteUseCase,
    private val declineRoutineInvite: DeclineRoutineInviteUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RoutinesState())
    val state: StateFlow<RoutinesState> = _state

    private val _effect = MutableSharedFlow<RoutinesEffect>(replay = 1)
    val effect: SharedFlow<RoutinesEffect> = _effect.asSharedFlow()

    private var currentUserId: String = ""

    init {
        loadRoutines()
        observeInvites()
    }

    fun onEvent(event: RoutinesEvent) {
        when (event) {
            is RoutinesEvent.OnLoadRoutines -> loadRoutines()
            is RoutinesEvent.OnCreateRoutine -> createRoutine(event.routine)
            is RoutinesEvent.OnUpdateRoutine -> updateRoutine(event.routine)
            is RoutinesEvent.OnDeleteRoutine -> deleteRoutine(event.routineId)
            is RoutinesEvent.OnNavigateToAddRoutine -> navigator.navigateTo(Routes.AddRoutine)
            is RoutinesEvent.OnNavigateToEditRoutine -> navigator.navigateTo(Routes.EditRoutine(event.routineId))
            is RoutinesEvent.OnBackClick -> navigator.goBack()
            is RoutinesEvent.OnShareRoutine -> setState { startSharing(event.routine) }
            is RoutinesEvent.OnShareEmailChange -> setState { setShareEmail(event.email) }
            is RoutinesEvent.OnSendShare -> sendShare()
            is RoutinesEvent.OnDismissShare -> if (!_state.value.isSendingShare) setState { stopSharing() }
            is RoutinesEvent.OnAcceptInvite -> acceptInvite(event.invite)
            is RoutinesEvent.OnDeclineInvite -> declineInvite(event.inviteId)
        }
    }

    private var routinesJob: Job? = null

    private fun loadRoutines() {
        routinesJob?.cancel()
        routinesJob = viewModelScope.launch {
            if (!_state.value.hasLoaded) setState { showLoading(true) }
            getCurrentUser()
                .onSuccess { user ->
                    currentUserId = user?.uid.orEmpty()
                    observeRoutines(currentUserId)
                        .catch { e ->
                            setState { finishLoading() }
                            setEffect(RoutinesEffect.ShowError(e.message.orEmpty()))
                        }
                        .collect { routines -> setState { finishLoading().setRoutines(routines) } }
                }
                .onFailure { e ->
                    setState { finishLoading() }
                    setEffect(RoutinesEffect.ShowError(e.message.orEmpty()))
                }
        }
    }

    private fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            deleteRoutine(currentUserId, routineId)
                .onFailure { e -> setEffect(RoutinesEffect.ShowError(e.message.orEmpty())) }
        }
    }

    private fun createRoutine(routine: Routine) {
        viewModelScope.launch {
            createRoutine(currentUserId, routine)
                .onSuccess { navigator.goBack() }
                .onFailure { e -> setEffect(RoutinesEffect.ShowError(e.message.orEmpty())) }
        }
    }

    private fun updateRoutine(routine: Routine) {
        viewModelScope.launch {
            updateRoutine(currentUserId, routine)
                .onSuccess { navigator.goBack() }
                .onFailure { e -> setEffect(RoutinesEffect.ShowError(e.message.orEmpty())) }
        }
    }

    private fun observeInvites() {
        viewModelScope.launch {
            observeIncomingInvites().collect { invites -> setState { setInvites(invites) } }
        }
    }

    private fun sendShare() {
        val current = _state.value
        val routine = current.sharingRoutine ?: return
        if (current.isSendingShare) return
        viewModelScope.launch {
            setState { showSendingShare(true) }
            sendRoutineInvite(routine, current.shareEmail)
                .onSuccess {
                    setState { stopSharing() }
                    setEffect(RoutinesEffect.ShowShareSent)
                }
                .onFailure { e -> setState { setShareError(e) } }
        }
    }

    private fun acceptInvite(invite: RoutineInvite) {
        if (invite.id in _state.value.processingInviteIds) return
        viewModelScope.launch {
            setState { startProcessingInvite(invite.id) }
            acceptRoutineInvite(invite)
                .onSuccess {
                    setState { finishProcessingInvite(invite.id) }
                    setEffect(RoutinesEffect.ShowRoutineAdded)
                }
                .onFailure { e ->
                    setState { finishProcessingInvite(invite.id) }
                    setEffect(RoutinesEffect.ShowInviteError(e))
                }
        }
    }

    private fun declineInvite(inviteId: String) {
        if (inviteId in _state.value.processingInviteIds) return
        viewModelScope.launch {
            setState { startProcessingInvite(inviteId) }
            declineRoutineInvite(inviteId)
                .onSuccess { setState { finishProcessingInvite(inviteId) } }
                .onFailure { e ->
                    setState { finishProcessingInvite(inviteId) }
                    setEffect(RoutinesEffect.ShowInviteError(e))
                }
        }
    }

    private fun setState(reducer: RoutinesState.() -> RoutinesState) {
        _state.value = _state.value.reducer()
    }

    private suspend fun setEffect(effect: RoutinesEffect) {
        _effect.emit(effect)
    }
}
