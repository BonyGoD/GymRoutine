package dev.bonygod.gymroutine.routines.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.bonygod.gymroutine.core.navigation.Navigator
import dev.bonygod.gymroutine.core.navigation.Routes
import dev.bonygod.gymroutine.core.utils.formatDaysLocalized
import dev.bonygod.gymroutine.routines.domain.model.Routine
import dev.bonygod.gymroutine.routines.ui.RoutinesViewModel
import dev.bonygod.gymroutine.routines.ui.interactions.RoutinesEffect
import dev.bonygod.gymroutine.routines.ui.interactions.RoutinesEvent
import dev.bonygod.gymroutine.sharing.domain.error.ShareError
import dev.bonygod.gymroutine.sharing.domain.model.RoutineInvite
import gymroutine.composeapp.generated.resources.Res
import gymroutine.composeapp.generated.resources.common_delete_description
import gymroutine.composeapp.generated.resources.common_edit_description
import gymroutine.composeapp.generated.resources.common_email_label
import gymroutine.composeapp.generated.resources.routines_screen_create_custom
import gymroutine.composeapp.generated.resources.routines_screen_empty_description
import gymroutine.composeapp.generated.resources.routines_screen_empty_title
import gymroutine.composeapp.generated.resources.routines_screen_exercise_count_other
import gymroutine.composeapp.generated.resources.routines_screen_invite_accept
import gymroutine.composeapp.generated.resources.routines_screen_invite_added
import gymroutine.composeapp.generated.resources.routines_screen_invite_decline
import gymroutine.composeapp.generated.resources.routines_screen_invite_title
import gymroutine.composeapp.generated.resources.routines_screen_invite_unknown_sender
import gymroutine.composeapp.generated.resources.routines_screen_share_cancel
import gymroutine.composeapp.generated.resources.routines_screen_share_description
import gymroutine.composeapp.generated.resources.routines_screen_share_error_generic
import gymroutine.composeapp.generated.resources.routines_screen_share_error_invalid_email
import gymroutine.composeapp.generated.resources.routines_screen_share_error_network
import gymroutine.composeapp.generated.resources.routines_screen_share_error_own_email
import gymroutine.composeapp.generated.resources.routines_screen_share_send
import gymroutine.composeapp.generated.resources.routines_screen_share_sent
import gymroutine.composeapp.generated.resources.routines_screen_share_title
import gymroutine.composeapp.generated.resources.routines_screen_start
import gymroutine.composeapp.generated.resources.routines_screen_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    vmKey: String = "",
    viewModel: RoutinesViewModel = koinViewModel(key = vmKey.ifBlank { null }),
) {
    val colorScheme = MaterialTheme.colorScheme
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val navigator: Navigator = koinInject()
    val shareSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is RoutinesEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
                is RoutinesEffect.ShowShareSent -> snackbarHostState.showSnackbar(getString(Res.string.routines_screen_share_sent))
                is RoutinesEffect.ShowRoutineAdded -> snackbarHostState.showSnackbar(getString(Res.string.routines_screen_invite_added))
                is RoutinesEffect.ShowInviteError -> snackbarHostState.showSnackbar(getString(shareErrorRes(effect.error)))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background),
        ) {
            // ── Header fijo ───────────────────────────────────────────────────
            Text(
                text = stringResource(Res.string.routines_screen_title),
                color = colorScheme.primary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.56).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    // El hueco de arriba lo marca la barra de estado, no una medida fija:
                    // en un iPhone con Dynamic Island son ~59 pt.
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 24.dp, end = 24.dp, bottom = 16.dp),
            )

            // ── Contenido ─────────────────────────────────────────────────────
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    state.invites.forEach { invite ->
                        InviteCard(
                            invite = invite,
                            isProcessing = invite.id in state.processingInviteIds,
                            onAccept = { viewModel.onEvent(RoutinesEvent.OnAcceptInvite(invite)) },
                            onDecline = { viewModel.onEvent(RoutinesEvent.OnDeclineInvite(invite.id)) },
                        )
                    }

                    if (state.routines.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(Res.string.routines_screen_empty_title),
                                color = colorScheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(Res.string.routines_screen_empty_description),
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        state.routines.forEach { routine ->
                            RoutineCard(
                                routine = routine,
                                onStart = {
                                    navigator.navigateTo(
                                        Routes.Workout(
                                            routineId = routine.id,
                                            routineName = routine.name,
                                        ),
                                    )
                                },
                                onShare = { viewModel.onEvent(RoutinesEvent.OnShareRoutine(routine)) },
                                onEdit = { viewModel.onEvent(RoutinesEvent.OnNavigateToEditRoutine(routine.id)) },
                                onDelete = { viewModel.onEvent(RoutinesEvent.OnDeleteRoutine(routine.id)) },
                            )
                        }
                    }
                }
            }
        }

        // ── Botón fijo: Crear Rutina ──────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = colorScheme.outline.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { viewModel.onEvent(RoutinesEvent.OnNavigateToAddRoutine) }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.routines_screen_create_custom),
                        color = colorScheme.primary,
                        fontSize = 16.sp,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = colorScheme.surfaceVariant,
                contentColor = colorScheme.onSurface,
            )
        }
    }

    if (state.sharingRoutine != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.onEvent(RoutinesEvent.OnDismissShare) },
            sheetState = shareSheetState,
            containerColor = colorScheme.surface,
        ) {
            ShareSheet(
                email = state.shareEmail,
                isSending = state.isSendingShare,
                error = state.shareError,
                onEmailChange = { viewModel.onEvent(RoutinesEvent.OnShareEmailChange(it)) },
                onSend = { viewModel.onEvent(RoutinesEvent.OnSendShare) },
                onCancel = { viewModel.onEvent(RoutinesEvent.OnDismissShare) },
            )
        }
    }
}

private fun shareErrorRes(error: Throwable): StringResource = when (error) {
    is ShareError.InvalidEmail -> Res.string.routines_screen_share_error_invalid_email
    is ShareError.OwnEmail -> Res.string.routines_screen_share_error_own_email
    is ShareError.NetworkError -> Res.string.routines_screen_share_error_network
    else -> Res.string.routines_screen_share_error_generic
}

@Composable
private fun ShareSheet(
    email: String,
    isSending: Boolean,
    error: Throwable?,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val canSend = email.isNotBlank() && !isSending

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
    ) {
        Text(
            text = stringResource(Res.string.routines_screen_share_title),
            color = colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.padding(bottom = 24.dp),
        )

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(Res.string.common_email_label)) },
            singleLine = true,
            enabled = !isSending,
            isError = error != null,
            supportingText = if (error != null) {
                { Text(stringResource(shareErrorRes(error))) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(CircleShape)
                .background(if (canSend) colorScheme.primary else colorScheme.surfaceVariant)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = canSend,
                    onClick = onSend,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.primary,
                )
            } else {
                Text(
                    text = stringResource(Res.string.routines_screen_share_send),
                    color = if (canSend) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !isSending,
                    onClick = onCancel,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.routines_screen_share_cancel),
                color = colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
            )
        }
    }
}

@Composable
private fun InviteCard(
    invite: RoutineInvite,
    isProcessing: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val sender = invite.fromName.ifBlank { stringResource(Res.string.routines_screen_invite_unknown_sender) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colorScheme.surface)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.routines_screen_invite_title, sender, invite.routine.name),
                color = colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp,
            )
            Text(
                text = stringResource(Res.string.routines_screen_exercise_count_other, invite.routine.exercises.size),
                color = colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isProcessing) colorScheme.surfaceVariant else colorScheme.primary)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !isProcessing,
                        onClick = onAccept,
                    )
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.primary,
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.routines_screen_invite_accept),
                        color = colorScheme.onPrimary,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceVariant)
                    .border(1.dp, colorScheme.outline.copy(alpha = 0.1f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !isProcessing,
                        onClick = onDecline,
                    )
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.routines_screen_invite_decline),
                    color = if (isProcessing) colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else colorScheme.onSurfaceVariant,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                )
            }
        }
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    onStart: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shareDescription = stringResource(Res.string.routines_screen_share_description)
    val editDescription = stringResource(Res.string.common_edit_description)
    val deleteDescription = stringResource(Res.string.common_delete_description)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colorScheme.surface)
            .border(1.dp, colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ── Title + meta ──────────────────────────────────────────────────────
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = routine.name,
                color = colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 28.sp,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = stringResource(Res.string.routines_screen_exercise_count_other, routine.exercises.size),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(colorScheme.outline.copy(alpha = 0.4f)),
                )
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = formatDaysLocalized(routine.days),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }

        // ── Action Row ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onStart() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(Res.string.routines_screen_start),
                        color = colorScheme.onPrimary,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceVariant)
                    .border(1.dp, colorScheme.outline.copy(alpha = 0.1f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onShare() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = shareDescription,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceVariant)
                    .border(1.dp, colorScheme.outline.copy(alpha = 0.1f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onEdit() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = editDescription,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceVariant)
                    .border(1.dp, colorScheme.outline.copy(alpha = 0.1f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDelete() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = deleteDescription,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
