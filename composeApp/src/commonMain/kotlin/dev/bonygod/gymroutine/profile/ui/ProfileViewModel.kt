package dev.bonygod.gymroutine.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bonygod.gymroutine.auth.domain.error.AuthError
import dev.bonygod.gymroutine.auth.domain.usecase.DeleteAccountUseCase
import dev.bonygod.gymroutine.auth.domain.usecase.GetCurrentUserUseCase
import dev.bonygod.gymroutine.auth.domain.usecase.LogoutUseCase
import dev.bonygod.gymroutine.auth.domain.usecase.SavePushTokenUseCase
import dev.bonygod.gymroutine.auth.domain.usecase.UpdateUserNameUseCase
import dev.bonygod.gymroutine.auth.domain.usecase.UpdateUserProfileUseCase
import dev.bonygod.gymroutine.core.navigation.Navigator
import dev.bonygod.gymroutine.core.navigation.Routes
import dev.bonygod.gymroutine.notifications.RestAlerts
import dev.bonygod.gymroutine.profile.ui.interactions.ProfileEffect
import dev.bonygod.gymroutine.profile.ui.interactions.ProfileEvent
import dev.bonygod.gymroutine.profile.ui.interactions.ProfileState
import dev.bonygod.gymroutine.routines.domain.usecase.ObserveRoutinesUseCase
import dev.bonygod.gymroutine.workout.domain.model.WorkoutLog
import dev.bonygod.gymroutine.workout.domain.usecase.ObserveWorkoutLogsUseCase
import gymroutine.composeapp.generated.resources.Res
import gymroutine.composeapp.generated.resources.profile_screen_rest_alerts_denied
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

class ProfileViewModel(
    private val navigator: Navigator,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val logout: LogoutUseCase,
    private val observeWorkoutLogs: ObserveWorkoutLogsUseCase,
    private val observeRoutines: ObserveRoutinesUseCase,
    private val updateUserProfile: UpdateUserProfileUseCase,
    private val updateUserName: UpdateUserNameUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val savePushToken: SavePushTokenUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state

    private val _effect = MutableSharedFlow<ProfileEffect>(replay = 1)
    val effect: SharedFlow<ProfileEffect> = _effect.asSharedFlow()

    private var userId: String = ""

    init {
        load()
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.OnLogout -> performLogout()
            is ProfileEvent.OnEditProfileData -> setState { startEditingProfileData() }
            is ProfileEvent.OnDismissEditProfileData -> setState { dismissEditingProfileData() }
            is ProfileEvent.OnAgeChange -> setState { setEditingAge(event.value) }
            is ProfileEvent.OnHeightChange -> setState { setEditingHeight(event.value) }
            is ProfileEvent.OnWeightChange -> setState { setEditingWeight(event.value) }
            is ProfileEvent.OnSaveProfileData -> saveProfileData()
            is ProfileEvent.OnEditName -> setState { startEditingName() }
            is ProfileEvent.OnDismissEditName -> setState { dismissEditingName() }
            is ProfileEvent.OnNameChange -> setState { setEditingName(event.value) }
            is ProfileEvent.OnSaveName -> saveName()
            is ProfileEvent.OnDeleteAccountClick -> setState { showDeleteAccountConfirm() }
            is ProfileEvent.OnDismissDeleteAccount -> setState { dismissDeleteAccountConfirm() }
            is ProfileEvent.OnConfirmDeleteAccount -> deleteAccount()
            is ProfileEvent.OnDismissRelogin -> setState { dismissReloginRequired() }
            is ProfileEvent.OnReloginClick -> {
                setState { dismissReloginRequired() }
                performLogout()
            }
            is ProfileEvent.OnRestAlertsRefresh -> refreshRestAlerts()
            is ProfileEvent.OnRestAlertsPermissionResult -> onRestAlertsPermissionResult(event.granted)
        }
    }

    private fun refreshRestAlerts() {
        viewModelScope.launch {
            val enabled = RestAlerts.isEnabled()
            setState { setRestAlertsEnabled(enabled) }
        }
    }

    private fun onRestAlertsPermissionResult(granted: Boolean) {
        setState { setRestAlertsEnabled(granted) }
        if (granted) {
            viewModelScope.launch { savePushToken() }
            return
        }
        viewModelScope.launch {
            _effect.emit(ProfileEffect.ShowError(getString(Res.string.profile_screen_rest_alerts_denied)))
        }
    }

    private fun load() {
        viewModelScope.launch {
            getCurrentUser()
                .onSuccess { user ->
                    setState {
                        setUser(user?.name.orEmpty(), user?.email.orEmpty())
                            .setProfileData(user?.age.orEmpty(), user?.weight.orEmpty(), user?.height.orEmpty())
                    }
                    userId = user?.uid.orEmpty()
                    if (userId.isEmpty()) return@onSuccess

                    combine(
                        observeWorkoutLogs(userId).catch { emit(emptyList()) },
                        observeRoutines(userId).catch { emit(emptyList()) },
                    ) { logs, routines ->
                        val total = logs.count { it.completado }
                        val streak = calculateStreak(logs)
                        val records = routines
                            .flatMap { it.exercises }
                            .count { it.weight > it.initialWeight || it.reps > it.initialReps }
                        Triple(total, records, streak)
                    }.collect { (total, records, streak) ->
                        setState { setStats(total, records, streak) }
                    }
                }
                .onFailure { e ->
                    _effect.emit(ProfileEffect.ShowError(e.message.orEmpty()))
                }
        }
    }

    private fun performLogout() {
        viewModelScope.launch {
            logout()
                .onSuccess { navigator.clearAndNavigateTo(Routes.Login) }
                .onFailure { e -> _effect.emit(ProfileEffect.ShowError(e.message.orEmpty())) }
        }
    }

    private fun deleteAccount() {
        if (state.value.isDeletingAccount) return
        viewModelScope.launch {
            setState { setDeletingAccount(true) }
            deleteAccountUseCase()
                .onSuccess { navigator.clearAndNavigateTo(Routes.Login) }
                .onFailure { e ->
                    if (e is AuthError.RecentLoginRequired) {
                        setState { showReloginRequired() }
                    } else {
                        setState { dismissDeleteAccountConfirm() }
                        _effect.emit(ProfileEffect.ShowError(e.message.orEmpty()))
                    }
                }
        }
    }

    private fun saveProfileData() {
        if (userId.isEmpty()) return
        viewModelScope.launch {
            val editing = state.value
            setState { setSavingProfileData(true) }
            updateUserProfile(
                uid = userId,
                age = editing.editingAge.toString(),
                weight = editing.editingWeight.toString(),
                height = editing.editingHeight.toString(),
            ).onSuccess { user ->
                setState {
                    setProfileData(user.age, user.weight, user.height).dismissEditingProfileData()
                }
            }.onFailure { error ->
                setState { setSavingProfileData(false) }
                _effect.emit(ProfileEffect.ShowError(error.message.orEmpty()))
            }
        }
    }

    private fun saveName() {
        val name = state.value.editingName.trim()
        if (userId.isEmpty() || name.isEmpty()) return
        if (name == state.value.userName) {
            setState { dismissEditingName() }
            return
        }
        viewModelScope.launch {
            setState { setSavingName(true) }
            updateUserName(uid = userId, name = name)
                .onSuccess { user ->
                    setState { setUser(user.name, user.email).dismissEditingName() }
                }.onFailure { error ->
                    setState { setSavingName(false) }
                    _effect.emit(ProfileEffect.ShowError(error.message.orEmpty()))
                }
        }
    }

    /**
     * Días consecutivos con al menos un entreno completado, contando desde hoy hacia atrás.
     * Cuenta siempre por la fecha real del entreno: saltarse un día rompe la racha aunque ese
     * entreno se recupere después, así que [WorkoutLog.recoveredFrom] no interviene aquí.
     */
    private fun calculateStreak(logs: List<WorkoutLog>): Int {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val completedDates = logs.filter { it.completado }.map { it.date }.toSet()
        var streak = 0
        var checkDate = today
        while (completedDates.contains(checkDate.toString())) {
            streak++
            checkDate = checkDate.minus(1, DateTimeUnit.DAY)
        }
        return streak
    }

    private fun setState(reducer: ProfileState.() -> ProfileState) {
        _state.value = _state.value.reducer()
    }
}
