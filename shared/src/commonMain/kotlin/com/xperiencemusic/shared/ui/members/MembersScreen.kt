package com.xperiencemusic.shared.ui.members

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.text.style.TextOverflow
import com.xperiencemusic.shared.resources.members_change_level
import androidx.compose.foundation.clickable
import com.xperiencemusic.shared.domain.model.Level
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.xperiencemusic.shared.resources.members_legend_content
import com.xperiencemusic.shared.resources.members_legend_line
import com.xperiencemusic.shared.resources.members_legend_member
import com.xperiencemusic.shared.resources.members_legend_super
import com.xperiencemusic.shared.ui.brand.GradientButton
import com.xperiencemusic.shared.ui.theme.BrandColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xperiencemusic.shared.domain.model.Instrument
import com.xperiencemusic.shared.domain.model.Role
import com.xperiencemusic.shared.domain.model.VoicePart
import com.xperiencemusic.shared.presentation.members.InvitationRowUi
import com.xperiencemusic.shared.presentation.common.MemberAvatarUi
import com.xperiencemusic.shared.presentation.members.MemberRowUi
import com.xperiencemusic.shared.ui.components.MemberAvatar
import com.xperiencemusic.shared.presentation.members.MembersEvent
import com.xperiencemusic.shared.presentation.members.MembersMessage
import com.xperiencemusic.shared.presentation.members.MembersUiState
import com.xperiencemusic.shared.presentation.members.MembersViewModel
import com.xperiencemusic.shared.resources.Res
import com.xperiencemusic.shared.resources.action_back
import com.xperiencemusic.shared.resources.error_forbidden
import com.xperiencemusic.shared.resources.error_generic
import com.xperiencemusic.shared.resources.members_cancel_invitation
import com.xperiencemusic.shared.resources.members_change_role
import com.xperiencemusic.shared.resources.members_invite_button
import com.xperiencemusic.shared.resources.members_invite_email
import com.xperiencemusic.shared.resources.members_invite_help
import com.xperiencemusic.shared.resources.members_invite_title
import com.xperiencemusic.shared.resources.members_list_title
import com.xperiencemusic.shared.resources.members_me
import com.xperiencemusic.shared.resources.members_msg_already
import com.xperiencemusic.shared.resources.members_msg_invalid
import com.xperiencemusic.shared.resources.members_msg_invited
import com.xperiencemusic.shared.resources.members_msg_self
import com.xperiencemusic.shared.resources.members_not_onboarded
import com.xperiencemusic.shared.resources.members_pending_help
import com.xperiencemusic.shared.resources.members_pending_title
import com.xperiencemusic.shared.resources.members_remove
import com.xperiencemusic.shared.resources.members_remove_ok
import com.xperiencemusic.shared.resources.members_remove_text
import com.xperiencemusic.shared.resources.members_remove_title
import com.xperiencemusic.shared.resources.members_title
import com.xperiencemusic.shared.resources.song_delete_confirm_cancel
import com.xperiencemusic.shared.ui.components.AppCard
import com.xperiencemusic.shared.ui.components.ChoiceChips
import com.xperiencemusic.shared.ui.components.SectionTitle
import com.xperiencemusic.shared.ui.components.label
import com.xperiencemusic.shared.ui.theme.AppTheme
import com.xperiencemusic.shared.ui.theme.Sizes
import com.xperiencemusic.shared.ui.theme.Spacing
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.xperiencemusic.shared.ui.components.LoadingIndicator
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.xperiencemusic.shared.ui.theme.Radius

private val INITIAL_SIZE = 44.dp
/** The space between the role ring and the tinted disc of the initial. */
private val INITIAL_RING_GAP = 3.dp
private val LEGEND_DOT_SIZE = 10.dp

@Composable
fun MembersScreen(onBack: () -> Unit, viewModel: MembersViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MembersScreenContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreenContent(state: MembersUiState, onEvent: (MembersEvent) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(
            getString(
                when (message) {
                    MembersMessage.INVITED -> Res.string.members_msg_invited
                    MembersMessage.ALREADY_INVITED -> Res.string.members_msg_already
                    MembersMessage.INVALID_EMAIL -> Res.string.members_msg_invalid
                    MembersMessage.CANNOT_CHANGE_SELF -> Res.string.members_msg_self
                    MembersMessage.FORBIDDEN -> Res.string.error_forbidden
                    MembersMessage.NETWORK -> Res.string.error_generic
                },
            ),
        )
        onEvent(MembersEvent.MessageShown)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.members_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                windowInsets = WindowInsets(0),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (state.isLoading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding).imePadding(),
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            item { InviteCard(state, onEvent) }
            item { SectionTitle(stringResource(Res.string.members_list_title, state.members.size), Modifier.padding(top = Spacing.m)) }
            items(state.members, key = { it.id }) { MemberRow(it, onEvent) }
            if (state.pendingInvitations.isNotEmpty()) {
                item {
                    SectionTitle(
                        stringResource(Res.string.members_pending_title, state.pendingInvitations.size),
                        Modifier.padding(top = Spacing.m),
                    )
                    Text(
                        stringResource(Res.string.members_pending_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(state.pendingInvitations, key = { it.email }) { InvitationRow(it, onEvent) }
            }
            item { RolesLegend(Modifier.padding(top = Spacing.l)) }
        }
    }

    state.pendingRemoval?.let { member ->
        AlertDialog(
            onDismissRequest = { onEvent(MembersEvent.RemoveDismissed) },
            title = { Text(stringResource(Res.string.members_remove_title, member.name)) },
            text = { Text(stringResource(Res.string.members_remove_text)) },
            confirmButton = {
                TextButton(onClick = { onEvent(MembersEvent.RemoveConfirmed) }) {
                    Text(stringResource(Res.string.members_remove_ok), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(MembersEvent.RemoveDismissed) }) {
                    Text(stringResource(Res.string.song_delete_confirm_cancel))
                }
            },
        )
    }
}

@Composable
private fun InviteCard(state: MembersUiState, onEvent: (MembersEvent) -> Unit) {
    AppCard {
        SectionTitle(stringResource(Res.string.members_invite_title))
        Text(
            stringResource(Res.string.members_invite_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = Spacing.s),
        )
        OutlinedTextField(
            value = state.inviteEmail,
            onValueChange = { onEvent(MembersEvent.InviteEmailChanged(it)) },
            label = { Text(stringResource(Res.string.members_invite_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        ChoiceChips(
            options = Role.entries,
            selected = state.inviteRole,
            label = { it.label() },
            onSelect = { onEvent(MembersEvent.InviteRoleSelected(it)) },
            modifier = Modifier.padding(top = Spacing.s),
        )
        GradientButton(
            onClick = { onEvent(MembersEvent.InviteClicked) },
            enabled = state.canInvite,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s),
        ) {
            Text(stringResource(Res.string.members_invite_button), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun MemberRow(member: MemberRowUi, onEvent: (MembersEvent) -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Initial(member)
            // The name gets the whole width; level and role share a second line, so neither is
            // ever broken in the middle of a word.
            Column(Modifier.weight(1f).padding(start = Spacing.m)) {
                Text(
                    if (member.isMe) "${member.name} (${stringResource(Res.string.members_me)})" else member.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
                Text(
                    when {
                        !member.hasOnboarded -> stringResource(Res.string.members_not_onboarded)
                        member.voicePart != null -> "${member.instrument?.label().orEmpty()} · ${member.voicePart.label()}"
                        else -> member.instrument?.label().orEmpty()
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
                    if (member.level != null) LevelMenu(member, member.level, onEvent)
                    RoleMenu(member, onEvent)
                }
            }
            if (!member.isMe) {
                IconButton(onClick = { onEvent(MembersEvent.RemoveClicked(member.id)) }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.members_remove, member.name))
                }
            }
        }
    }
}

/** The level the member is at; the super admin corrects it here. */
@Composable
private fun LevelMenu(member: MemberRowUi, level: Level, onEvent: (MembersEvent) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        MenuTrigger(level.label(), stringResource(Res.string.members_change_level, member.name)) { isOpen = true }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            Level.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label()) },
                    onClick = {
                        isOpen = false
                        if (option != level) onEvent(MembersEvent.LevelChanged(member.id, option))
                    },
                )
            }
        }
    }
}

@Composable
private fun RoleMenu(member: MemberRowUi, onEvent: (MembersEvent) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        MenuTrigger(
            member.role.label(),
            stringResource(Res.string.members_change_role, member.name),
            enabled = !member.isMe,
        ) { isOpen = true }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            Role.entries.forEach { role ->
                DropdownMenuItem(
                    text = { Text(role.label()) },
                    onClick = {
                        isOpen = false
                        if (role != member.role) onEvent(MembersEvent.RoleChanged(member.id, role))
                    },
                )
            }
        }
    }
}

/**
 * The level and role pickers share one look: same text, no inner indent, a full 48 dp target, so
 * they line up with the name whether they sit side by side or wrap onto two lines.
 */
@Composable
private fun MenuTrigger(label: String, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = Sizes.touchTarget)
            .clip(RoundedCornerShape(Radius.card))
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(end = Spacing.s),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, softWrap = false)
        if (enabled) Icon(Icons.Filled.ArrowDropDown, contentDescription = description, tint = color)
    }
}

@Composable
private fun InvitationRow(invitation: InvitationRowUi, onEvent: (MembersEvent) -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    invitation.email,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
                Text(invitation.role.label(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
            IconButton(onClick = { onEvent(MembersEvent.CancelInvitationClicked(invitation.email)) }) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.members_cancel_invitation, invitation.email))
            }
        }
    }
}

@Preview
@Composable
private fun MembersScreenPreview() {
    AppTheme {
        MembersScreenContent(
            MembersUiState(
                isLoading = false,
                members = listOf(
                    MemberRowUi("1", "Kevin", "k@x.fr", true, Role.SUPER_ADMIN, Instrument.SINGER, VoicePart.TENOR, isMe = true),
                    MemberRowUi("2", "Grâce", "g@x.fr", true, Role.MEMBER, Instrument.SINGER, VoicePart.ALTO, isMe = false),
                    MemberRowUi("3", "samuel@x.fr", "samuel@x.fr", false, Role.MEMBER, null, null, isMe = false),
                ),
                pendingInvitations = listOf(InvitationRowUi("ruth@x.fr", Role.MEMBER)),
            ),
            onEvent = {},
            onBack = {},
        )
    }
}

/** The member's avatar (or initials until they pick one), ringed in their role colour. */
@Composable
private fun Initial(member: MemberRowUi) {
    val ring = roleColor(member.role)
    Box(
        Modifier
            .size(INITIAL_SIZE)
            .border(Sizes.stroke, ring, CircleShape)
            .padding(INITIAL_RING_GAP),
        contentAlignment = Alignment.Center,
    ) {
        MemberAvatar(MemberAvatarUi(member.name, member.avatar), INITIAL_SIZE - INITIAL_RING_GAP * 2)
    }
}

@Composable
private fun roleColor(role: Role): Color = when (role) {
    Role.MEMBER -> BrandColors.Purple
    Role.CONTENT_ADMIN -> BrandColors.Blue
    // White, not a third violet: the three roles must be told apart at a glance (amber already
    // means "missing" in the planning).
    Role.SUPER_ADMIN -> MaterialTheme.colorScheme.onSurface
}

@Composable
private fun RolesLegend(modifier: Modifier = Modifier) {
    AppCard(modifier) {
        listOf(
            Role.MEMBER to Res.string.members_legend_member,
            Role.CONTENT_ADMIN to Res.string.members_legend_content,
            Role.SUPER_ADMIN to Res.string.members_legend_super,
        ).forEach { (role, text) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = Spacing.xs)) {
                Box(Modifier.size(LEGEND_DOT_SIZE).background(roleColor(role), CircleShape))
                Text(
                    stringResource(Res.string.members_legend_line, role.label(), stringResource(text)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.m),
                )
            }
        }
    }
}
