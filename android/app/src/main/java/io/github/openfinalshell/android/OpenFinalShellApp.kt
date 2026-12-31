package io.github.openfinalshell.android

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import io.github.openfinalshell.android.storage.AndroidSettings
import io.github.openfinalshell.android.core.model.ConnectionProfile
import io.github.openfinalshell.android.core.model.LOCAL_SHELL_PROTOCOL
import io.github.openfinalshell.android.core.model.LocalShellTier
import io.github.openfinalshell.android.core.model.SessionState
import io.github.openfinalshell.android.local.LocalTier
import io.github.openfinalshell.android.local.LocalTierBlocker
import io.github.openfinalshell.android.local.LocalTierResolution
import io.github.openfinalshell.android.core.ssh.SftpEntry
import io.github.openfinalshell.android.core.terminal.TerminalCursorStyle
import io.github.openfinalshell.android.update.UpdateState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.openfinalshell.android.ui.OpenFinalShellTheme
import io.github.openfinalshell.android.ui.OpenFinalShellMotion
import io.github.openfinalshell.android.ui.OpenFinalShellSpacing
import io.github.openfinalshell.android.ui.OpenFinalShellShapes
import io.github.openfinalshell.android.ui.OpenFinalShellTerminalTokens
import io.github.openfinalshell.android.terminal.SshTerminalView
import kotlinx.coroutines.launch

private enum class AppDestination(
    val key: String,
    val titleRes: Int,
    val primaryIndex: Int? = null
) {
    CONNECTIONS("connections", R.string.tab_connections, 0),
    TERMINAL("terminal", R.string.tab_terminal, 1),
    SFTP("sftp", R.string.tab_sftp, 2),
    MONITOR("monitor", R.string.tab_monitor, 3),
    FORWARDS("forwards", R.string.tab_forwards),
    SYNC("sync", R.string.tab_sync),
    SETTINGS("settings", R.string.tab_settings);

    companion object {
        fun fromKey(key: String): AppDestination = entries.firstOrNull { it.key == key } ?: CONNECTIONS
        fun fromPrimaryIndex(index: Int): AppDestination = entries.firstOrNull { it.primaryIndex == index } ?: CONNECTIONS
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenFinalShellApp(
    viewModel: MainViewModel,
    settingsViewModel: SettingsViewModel,
    lanSyncViewModel: LanSyncViewModel
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(settingsState.settings) { viewModel.applyTransferSettings(settingsState.settings) }
    val lanSyncState by lanSyncViewModel.state.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val statusText = uiStatusText(state.status)
    var destinationKey by rememberSaveable { mutableStateOf(AppDestination.CONNECTIONS.key) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var deferredUpdateTag by rememberSaveable { mutableStateOf<String?>(null) }
    var installAfterPermission by rememberSaveable { mutableStateOf(false) }
    // Retains per-destination saveable state (scroll offsets, form drafts, expanded
    // sections) when a page leaves the composition during navigation.
    val destinationStateHolder = rememberSaveableStateHolder()
    val updatePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (installAfterPermission && settingsViewModel.canInstallPackages()) {
            settingsViewModel.installUpdate()
        }
        installAfterPermission = false
    }
    val requestUpdateInstall = {
        if (settingsViewModel.canInstallPackages()) {
            settingsViewModel.installUpdate()
        } else {
            installAfterPermission = true
            updatePermissionLauncher.launch(settingsViewModel.installPermissionIntent())
        }
    }

    LaunchedEffect(settingsState.update) {
        if (settingsState.update !is UpdateState.Ready) deferredUpdateTag = null
    }
    LaunchedEffect(state.status) {
        if (state.status.key != StatusKey.READY) snackbarHost.showSnackbar(statusText)
    }

    state.hostKeyPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = viewModel::rejectHostKey,
            title = { Text(androidx.compose.ui.res.stringResource(R.string.host_key_title)) },
            text = {
                Text(
                    androidx.compose.ui.res.stringResource(
                        R.string.host_key_message,
                        prompt.host,
                        prompt.port,
                        prompt.keyType,
                        prompt.fingerprint
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::acceptHostKey) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_trust))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::rejectHostKey) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_reject))
                }
            }
        )
    }

    val darkTheme = when (settingsState.settings.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val primary = runCatching { Color(android.graphics.Color.parseColor(settingsState.settings.accentColor)) }
        .getOrDefault(Color(0xFF1677FF))
    OpenFinalShellTheme(
        darkTheme = darkTheme,
        // Material You supplies device-aware surfaces on API 31+, while the
        // theme keeps a deterministic fallback on API 26-30.
        dynamicColor = true,
        accentColor = primary
    ) {
        io.github.openfinalshell.android.transfer.PortTransferDialogs(viewModel)
        LocalRootConfirmDialog(state, viewModel)
        val readyUpdate = settingsState.update as? UpdateState.Ready
        if (readyUpdate != null && deferredUpdateTag != readyUpdate.release.tagName) {
            UpdateReadyDialog(
                versionName = readyUpdate.release.versionName,
                onDefer = { deferredUpdateTag = readyUpdate.release.tagName },
                onInstall = {
                    deferredUpdateTag = readyUpdate.release.tagName
                    requestUpdateInstall()
                }
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wideLayout = maxWidth >= 600.dp
            val destination = AppDestination.fromKey(destinationKey)
            val primaryTab = destination.primaryIndex ?: -1
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                // Consume status/navigation insets at the shell boundary. Child
                // lists can then add IME padding without drawing underneath the
                // bottom navigation or gesture area.
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(androidx.compose.ui.res.stringResource(destination.titleRes))
                                if (destination in setOf(AppDestination.TERMINAL, AppDestination.SFTP, AppDestination.MONITOR)) {
                                    val selected = state.selectedSessionId?.let { state.sessions[it] }
                                    selected?.profile?.let { profile ->
                                        Text(
                                            // A local session has no user@host — "shell@localhost" would
                                            // name a server the user never entered, so it shows the name
                                            // they gave it instead.
                                            text = if (profile.protocol == LOCAL_SHELL_PROTOCOL) {
                                                profile.name
                                            } else {
                                                "${profile.username}@${profile.host}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!wideLayout) {
                        MainNavigationBar(
                            selected = primaryTab,
                            moreSelected = destination.primaryIndex == null,
                            onSelect = { index -> destinationKey = AppDestination.fromPrimaryIndex(index).key },
                            onMore = { showMore = true }
                        )
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHost) }
            ) { padding ->
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .consumeWindowInsets(padding)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    if (wideLayout) {
                        MainNavigationRail(
                            selected = primaryTab,
                            moreSelected = destination.primaryIndex == null,
                            onSelect = { index -> destinationKey = AppDestination.fromPrimaryIndex(index).key },
                            onMore = { showMore = true }
                        )
                    }
                    Column(Modifier.fillMaxSize().weight(1f)) {
                        if (destination == AppDestination.TERMINAL) {
                            TerminalScreen(
                                state,
                                viewModel,
                                settingsState.settings.terminalFontSize,
                                settingsState.settings.terminalCursorStyle
                            )
                        } else {
                            // The terminal owns an AndroidView-backed emulator surface, so it stays
                            // out of the crossfade to avoid detaching and re-attaching that surface.
                            // Every other destination fades through the shared motion tokens.
                            AnimatedContent(
                                targetState = destination,
                                transitionSpec = {
                                    fadeIn(
                                        animationSpec = tween(
                                            durationMillis = OpenFinalShellMotion.NormalMs,
                                            easing = OpenFinalShellMotion.Easing
                                        )
                                    ) togetherWith fadeOut(
                                        animationSpec = tween(
                                            durationMillis = OpenFinalShellMotion.FastMs,
                                            easing = OpenFinalShellMotion.Easing
                                        )
                                    )
                                },
                                label = "destination"
                            ) { target ->
                                destinationStateHolder.SaveableStateProvider(target.key) {
                                    when (target) {
                                        AppDestination.CONNECTIONS -> ConnectionsScreen(state, viewModel)
                                        AppDestination.SFTP -> SftpScreen(state, viewModel, settingsViewModel)
                                        AppDestination.MONITOR -> MonitorScreen(state, viewModel)
                                        AppDestination.FORWARDS -> ForwardScreen(state, viewModel)
                                        AppDestination.SYNC -> LanSyncScreen(lanSyncState, lanSyncViewModel)
                                        AppDestination.SETTINGS -> SettingsScreen(
                                            settingsViewModel,
                                            settingsState,
                                            viewModel,
                                            state,
                                            requestUpdateInstall
                                        )
                                        AppDestination.TERMINAL -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showMore) {
            ModalBottomSheet(onDismissRequest = { showMore = false }) {
                MoreNavigationItem(R.string.tab_forwards, Icons.AutoMirrored.Filled.ArrowForward) {
                    destinationKey = AppDestination.FORWARDS.key
                    showMore = false
                }
                MoreNavigationItem(R.string.tab_sync, Icons.Filled.Refresh) {
                    destinationKey = AppDestination.SYNC.key
                    showMore = false
                }
                MoreNavigationItem(R.string.tab_settings, Icons.Filled.Settings) {
                    destinationKey = AppDestination.SETTINGS.key
                    showMore = false
                }
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun MainNavigationBar(
    selected: Int,
    moreSelected: Boolean,
    onSelect: (Int) -> Unit,
    onMore: () -> Unit
) {
    val connectionsLabel = androidx.compose.ui.res.stringResource(R.string.tab_connections)
    val terminalLabel = androidx.compose.ui.res.stringResource(R.string.tab_terminal)
    val sftpLabel = androidx.compose.ui.res.stringResource(R.string.tab_sftp)
    val monitorLabel = androidx.compose.ui.res.stringResource(R.string.tab_monitor)
    val moreLabel = androidx.compose.ui.res.stringResource(R.string.nav_more)
    NavigationBar {
        NavigationBarItem(
            selected = selected == 0,
            onClick = { onSelect(0) },
            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
            label = { Text(connectionsLabel, maxLines = 1) },
            modifier = Modifier.semantics {
                contentDescription = connectionsLabel
            }
        )
        NavigationBarItem(
            selected = selected == 1,
            onClick = { onSelect(1) },
            icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            label = { Text(terminalLabel, maxLines = 1) },
            modifier = Modifier.semantics {
                contentDescription = terminalLabel
            }
        )
        NavigationBarItem(
            selected = selected == 2,
            onClick = { onSelect(2) },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text(sftpLabel, maxLines = 1) },
            modifier = Modifier.semantics {
                contentDescription = sftpLabel
            }
        )
        NavigationBarItem(
            selected = selected == 3,
            onClick = { onSelect(3) },
            icon = { Icon(Icons.Filled.Info, contentDescription = null) },
            label = { Text(monitorLabel, maxLines = 1) },
            modifier = Modifier.semantics {
                contentDescription = monitorLabel
            }
        )
        NavigationBarItem(
            selected = moreSelected,
            onClick = onMore,
            icon = { Icon(Icons.Filled.MoreVert, contentDescription = null) },
            label = { Text(moreLabel) },
            modifier = Modifier.semantics {
                contentDescription = moreLabel
            }
        )
    }
}

@Composable
private fun MainNavigationRail(
    selected: Int,
    moreSelected: Boolean,
    onSelect: (Int) -> Unit,
    onMore: () -> Unit
) {
    val moreLabel = androidx.compose.ui.res.stringResource(R.string.nav_more)
    NavigationRail {
        MainNavigationRailItem(0, selected, R.string.tab_connections, Icons.Filled.Home, onSelect)
        MainNavigationRailItem(1, selected, R.string.tab_terminal, Icons.Filled.Edit, onSelect)
        MainNavigationRailItem(2, selected, R.string.tab_sftp, Icons.AutoMirrored.Filled.List, onSelect)
        MainNavigationRailItem(3, selected, R.string.tab_monitor, Icons.Filled.Info, onSelect)
        NavigationRailItem(
            selected = moreSelected,
            onClick = onMore,
            icon = { Icon(Icons.Filled.MoreVert, contentDescription = null) },
            label = { Text(moreLabel) },
            modifier = Modifier.semantics {
                contentDescription = moreLabel
            }
        )
    }
}

@Composable
private fun ColumnScope.MainNavigationRailItem(
    index: Int,
    selected: Int,
    labelRes: Int,
    icon: ImageVector,
    onSelect: (Int) -> Unit
) {
    val label = androidx.compose.ui.res.stringResource(labelRes)
    NavigationRailItem(
        selected = selected == index,
        onClick = { onSelect(index) },
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label, maxLines = 1) },
        modifier = Modifier.semantics {
            contentDescription = label
        }
    )
}

@Composable
private fun MoreNavigationItem(label: Int, icon: ImageVector, onClick: () -> Unit) {
    val labelText = androidx.compose.ui.res.stringResource(label)
    ListItem(
        headlineContent = { Text(labelText) },
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = labelText
                role = Role.Button
            }
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ConnectionsScreen(state: AndroidUiState, viewModel: MainViewModel) {
    // Draft fields survive a navigation round-trip. Passwords deliberately stay plain
    // `remember` state so they never enter the saved-instance Bundle.
    var name by rememberSaveable { mutableStateOf("") }
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("22") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var privateKeyId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddConnectionForm by rememberSaveable { mutableStateOf(state.profiles.isEmpty()) }
    var editingProfileId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddLocalForm by rememberSaveable { mutableStateOf(false) }
    var editingLocalProfileId by rememberSaveable { mutableStateOf<String?>(null) }
    var localName by rememberSaveable { mutableStateOf("") }
    var localStartDirectory by rememberSaveable { mutableStateOf("") }
    var localTier by rememberSaveable { mutableStateOf(LocalShellTier.AUTO) }
    var privateKeyMenuExpanded by remember { mutableStateOf(false) }
    // One pass over the live sessions instead of scanning every session for every row.
    val sessionByProfile = remember(state.sessions) {
        state.sessions.values
            .filter { it.state != SessionState.CLOSED }
            .associateBy { it.profile.id }
    }
    val formValid = name.isNotBlank() && host.isNotBlank() && username.isNotBlank() &&
        (port.toIntOrNull()?.let { it in 1..65535 } == true)
    // Both forms render at the bottom of this list, which on a phone is below the fold: tapping
    // "add" inserted a form the user could not see, so the tap read as doing nothing at all.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scrollScope = androidx.compose.runtime.rememberCoroutineScope()
    val editingRemoteProfile = state.profiles.firstOrNull { it.id == editingProfileId }
    val editingRemote = editingProfileId != null
    val editingLocal = editingLocalProfileId != null

    fun clearRemoteDraft() {
        name = ""
        host = ""
        port = "22"
        username = ""
        password = ""
        privateKeyId = null
        privateKeyMenuExpanded = false
        editingProfileId = null
    }

    fun clearLocalDraft() {
        localName = ""
        localStartDirectory = ""
        localTier = LocalShellTier.AUTO
        editingLocalProfileId = null
    }

    fun startEditing(profile: ConnectionProfile) {
        if (profile.protocol == LOCAL_SHELL_PROTOCOL) {
            clearRemoteDraft()
            showAddConnectionForm = false
            editingLocalProfileId = profile.id
            localName = profile.name
            localStartDirectory = profile.local?.startDirectory.orEmpty()
            localTier = profile.local?.tier ?: LocalShellTier.AUTO
            showAddLocalForm = true
        } else {
            clearLocalDraft()
            showAddLocalForm = false
            editingProfileId = profile.id
            name = profile.name
            host = profile.host
            port = profile.port.toString()
            username = profile.username
            password = ""
            privateKeyId = profile.auth.privateKeyId
            showAddConnectionForm = true
        }
        scrollScope.launch { listState.revealOpenedForm() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().imePadding().testTag("connections-list"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(androidx.compose.ui.res.stringResource(R.string.saved_connections), style = MaterialTheme.typography.titleMedium)
        }
        if (state.profiles.isEmpty()) {
            item {
                EmptyState(
                    title = androidx.compose.ui.res.stringResource(R.string.connections_empty_title),
                    body = androidx.compose.ui.res.stringResource(R.string.connections_empty_body)
                )
            }
        } else {
            items(state.profiles, key = { it.id }) { profile ->
                ConnectionCard(
                    profile = profile,
                    selected = profile.id == state.selectedProfileId,
                    session = sessionByProfile[profile.id],
                    resolution = state.localTiers[profile.id],
                    viewModel = viewModel,
                    onSelect = { viewModel.selectProfile(profile) },
                    onConnect = { viewModel.connect(profile, password) },
                    onEdit = { startEditing(profile) }
                )
            }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = OpenFinalShellSpacing.Small))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        if (editingRemote) R.string.edit_connection_title else R.string.add_connection_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    val switchToAdd = editingProfileId != null
                    if (switchToAdd) clearRemoteDraft()
                    editingProfileId = null
                    showAddConnectionForm = if (switchToAdd) true else !showAddConnectionForm
                    if (showAddConnectionForm) scrollScope.launch { listState.revealOpenedForm() }
                }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_add_connection))
                }
            }
        }
        if (showAddConnectionForm) {
        item {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth().testTag("connection-name"), label = { Text(androidx.compose.ui.res.stringResource(R.string.label_name)) }, singleLine = true)
        }
        item {
            OutlinedTextField(host, { host = it }, Modifier.fillMaxWidth().testTag("connection-host"), label = { Text(androidx.compose.ui.res.stringResource(R.string.label_host)) }, singleLine = true)
        }
        item {
            OutlinedTextField(
                port, { port = it.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth().testTag("connection-port"),
                label = { Text(androidx.compose.ui.res.stringResource(R.string.label_port)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
            )
        }
        item {
            OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth().testTag("connection-username"), label = { Text(androidx.compose.ui.res.stringResource(R.string.label_username)) }, singleLine = true)
        }
        item {
            OutlinedTextField(
                password, { password = it }, Modifier.fillMaxWidth().testTag("connection-password"),
                label = {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            if (editingRemoteProfile?.auth?.passwordRef != null) R.string.label_password_keep
                            else R.string.label_password
                        )
                    )
                },
                visualTransformation = PasswordVisualTransformation(), singleLine = true
            )
        }
        if (state.privateKeys.isNotEmpty()) {
            item {
                val selectedKeyName = state.privateKeys.firstOrNull { it.id == privateKeyId }?.name
                    ?: androidx.compose.ui.res.stringResource(R.string.private_key_none)
                ExposedDropdownMenuBox(
                    expanded = privateKeyMenuExpanded,
                    onExpandedChange = { privateKeyMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedKeyName,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth().menuAnchor(
                            MenuAnchorType.PrimaryNotEditable,
                            enabled = true
                        ),
                        label = { Text(androidx.compose.ui.res.stringResource(R.string.label_private_key)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = privateKeyMenuExpanded) }
                    )
                    ExposedDropdownMenu(
                        expanded = privateKeyMenuExpanded,
                        onDismissRequest = { privateKeyMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(androidx.compose.ui.res.stringResource(R.string.private_key_none)) },
                            onClick = {
                                privateKeyId = null
                                privateKeyMenuExpanded = false
                            }
                        )
                        state.privateKeys.forEach { key ->
                            DropdownMenuItem(
                                text = { Text(key.name) },
                                onClick = {
                                    privateKeyId = key.id
                                    privateKeyMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    val profileId = editingProfileId
                    if (profileId != null) {
                        viewModel.updateProfile(profileId, name, host, port.toInt(), username, password, privateKeyId)
                    } else {
                        viewModel.saveProfile(name, host, port.toInt(), username, password, privateKeyId = privateKeyId)
                    }
                    clearRemoteDraft()
                    showAddConnectionForm = false
                },
                enabled = formValid,
                modifier = Modifier.fillMaxWidth().testTag("connection-save")
            ) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        if (editingRemote) R.string.action_save_changes else R.string.action_add_connection
                    )
                )
            }
        }
        if (editingRemote) {
            item {
                TextButton(
                    onClick = {
                        clearRemoteDraft()
                        showAddConnectionForm = false
                    },
                    modifier = Modifier.fillMaxWidth().testTag("connection-edit-cancel")
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_cancel)) }
            }
        }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = OpenFinalShellSpacing.Small))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        if (editingLocal) R.string.edit_local_session_title else R.string.local_section_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    val switchToAdd = editingLocalProfileId != null
                    if (switchToAdd) clearLocalDraft()
                    editingLocalProfileId = null
                    showAddLocalForm = if (switchToAdd) true else !showAddLocalForm
                    if (showAddLocalForm) scrollScope.launch { listState.revealOpenedForm() }
                }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_add_local_session))
                }
            }
        }
        item {
            Text(
                androidx.compose.ui.res.stringResource(R.string.local_shell_note),
                style = MaterialTheme.typography.bodySmall
            )
        }
        item {
            // An app-uid shell cannot see /sdcard without this grant, and the grant lives in a
            // system screen, so the affordance is offered right next to the explanation.
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && !rememberAllFilesAccess()) {
                val context = androidx.compose.ui.platform.LocalContext.current
                TextButton(onClick = {
                    // Reporting the failure beats a tap that visibly does nothing, which is what a
                    // swallowed ActivityNotFoundException looked like on an OEM ROM.
                    if (!io.github.openfinalshell.android.local.openAllFilesAccessSettings(context)) {
                        viewModel.setStatus(UiStatus(StatusKey.LOCAL_ALL_FILES_UNAVAILABLE))
                    }
                }) { Text(androidx.compose.ui.res.stringResource(R.string.action_grant_all_files)) }
            }
        }
        if (showAddLocalForm) {
            item {
                OutlinedTextField(
                    localName, { localName = it }, Modifier.fillMaxWidth().testTag("local-name"),
                    label = { Text(androidx.compose.ui.res.stringResource(R.string.label_name)) }, singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    localStartDirectory, { localStartDirectory = it }, Modifier.fillMaxWidth().testTag("local-start-directory"),
                    label = { Text(androidx.compose.ui.res.stringResource(R.string.local_start_directory)) }, singleLine = true
                )
            }
            item {
                // Which tier is actually reachable is decided at connect time, so this is the
                // request. A request that cannot be honoured connects at the best available tier
                // and says so rather than refusing.
                ChoiceRow(
                    label = androidx.compose.ui.res.stringResource(R.string.local_tier_label),
                    selected = localTier,
                    options = listOf(
                        LocalShellTier.AUTO to R.string.local_tier_auto,
                        LocalShellTier.APP to R.string.local_tier_app,
                        LocalShellTier.ADB to R.string.local_tier_adb,
                        LocalShellTier.ROOT to R.string.local_tier_root
                    ),
                    onSelected = { localTier = it }
                )
            }
            item {
                Button(
                    onClick = {
                        val profileId = editingLocalProfileId
                        if (profileId != null) {
                            viewModel.updateLocalProfile(profileId, localName, localTier, localStartDirectory)
                        } else {
                            viewModel.saveLocalProfile(localName, tier = localTier, startDirectory = localStartDirectory)
                        }
                        clearLocalDraft()
                        showAddLocalForm = false
                    },
                    enabled = localName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("local-save")
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            if (editingLocal) R.string.action_save_changes else R.string.action_add_local_session
                        )
                    )
                }
            }
            if (editingLocal) {
                item {
                    TextButton(
                        onClick = {
                            clearLocalDraft()
                            showAddLocalForm = false
                        },
                        modifier = Modifier.fillMaxWidth().testTag("local-edit-cancel")
                    ) { Text(androidx.compose.ui.res.stringResource(R.string.action_cancel)) }
                }
            }
        }
    }
}

/** The tier a local session actually resolved to, once it has connected at least once. */
@Composable
private fun LocalTierChip(resolution: LocalTierResolution?) {
    val tier = resolution?.tier ?: return
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
        Text(
            localTierLabel(tier.profileValue),
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** The display name for a tier value, or the raw value when it is not one the UI knows. */
@Composable
private fun localTierLabel(profileValue: String): String {
    val id = when (profileValue) {
        LocalShellTier.AUTO -> R.string.local_tier_auto
        LocalShellTier.APP -> R.string.local_tier_app
        LocalShellTier.ADB -> R.string.local_tier_adb
        LocalShellTier.ROOT -> R.string.local_tier_root
        else -> null
    }
    return id?.let { androidx.compose.ui.res.stringResource(it) } ?: profileValue
}

/**
 * What happened to the requested tier, and why.
 *
 * Both halves matter: the first line says the session is running somewhere other than asked, the
 * second says what to do about it. The Shizuku states need different actions from the user — and on
 * Android 8-10 starting Shizuku requires a computer, which no amount of "unavailable" conveys.
 *
 * The permission case gets a button rather than a sentence, because that one the app can fix itself:
 * checking for Shizuku's grant is not enough to obtain it, since the grant arrives only through
 * Shizuku's own dialog.
 */
@Composable
private fun LocalBlockerNote(resolution: LocalTierResolution?, viewModel: MainViewModel) {
    val blocker = resolution?.blocker ?: return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (resolution.downgraded) {
            Text(
                androidx.compose.ui.res.stringResource(
                    R.string.local_tier_downgraded,
                    localTierLabel(resolution.requested),
                    localTierLabel(resolution.tier.profileValue)
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (blocker == LocalTierBlocker.SHIZUKU_NO_PERMISSION) {
            TextButton(onClick = viewModel::requestShizukuPermission) {
                Text(androidx.compose.ui.res.stringResource(R.string.local_blocker_shizuku_no_permission))
            }
        } else {
            Text(
                androidx.compose.ui.res.stringResource(
                    when (blocker) {
                        LocalTierBlocker.SHIZUKU_NOT_INSTALLED -> R.string.local_blocker_shizuku_not_installed
                        LocalTierBlocker.SHIZUKU_NOT_RUNNING -> R.string.local_blocker_shizuku_not_running
                        LocalTierBlocker.SHIZUKU_TOO_OLD -> R.string.local_blocker_shizuku_too_old
                        LocalTierBlocker.NO_ROOT_BINARY -> R.string.local_blocker_no_root_binary
                        LocalTierBlocker.ROOT_DISABLED_BY_SETTINGS -> R.string.local_blocker_root_disabled
                        LocalTierBlocker.HELPER_MISSING -> R.string.local_blocker_helper_missing
                        // Handled by the branch above; listed so a new blocker cannot be forgotten.
                        LocalTierBlocker.SHIZUKU_NO_PERMISSION -> R.string.local_blocker_shizuku_no_permission
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * The root-tier confirmation.
 *
 * Shown before any host process exists, so declining costs nothing. It states the consequence in
 * plain terms rather than as a generic "are you sure": at uid 0 the shell can read this app's own
 * database and attach to this process, so every saved connection and the AI token have to be treated
 * as readable by anything else running as root on the device.
 */
@Composable
private fun LocalRootConfirmDialog(state: AndroidUiState, viewModel: MainViewModel) {
    val pending = state.rootConfirmation ?: return
    AlertDialog(
        onDismissRequest = viewModel::cancelRootTier,
        title = { Text(androidx.compose.ui.res.stringResource(R.string.local_root_confirm_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)) {
                Text(androidx.compose.ui.res.stringResource(R.string.local_root_confirm_body))
                Text(pending.profileName, style = MaterialTheme.typography.labelLarge)
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::confirmRootTier) {
                Text(androidx.compose.ui.res.stringResource(R.string.local_root_confirm_action))
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::cancelRootTier) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Re-reads the all-files grant whenever the screen resumes.
 *
 * The grant is given in a system settings screen, so the value read before leaving is stale the
 * moment the user comes back. Without the resume hook the button would linger after being used,
 * which reads as the grant having failed.
 */
@Composable
private fun rememberAllFilesAccess(): Boolean {
    var granted by remember { mutableStateOf(io.github.openfinalshell.android.local.hasAllFilesAccess()) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                granted = io.github.openfinalshell.android.local.hasAllFilesAccess()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return granted
}

/**
 * Scrolls to where a newly opened form renders.
 *
 * An out-of-range index clamps to the end of the list, which is where both forms are — so no one has
 * to track how many items the list currently holds.
 */
private suspend fun androidx.compose.foundation.lazy.LazyListState.revealOpenedForm() {
    // One frame first: the form's items must exist in the layout before there is anything to scroll to.
    androidx.compose.runtime.withFrameNanos { }
    animateScrollToItem(REVEAL_END_INDEX)
}

/** Well past any real item count, so the scroll always lands at the end. */
private const val REVEAL_END_INDEX = 10_000

@Composable
private fun ConnectionCard(
    profile: ConnectionProfile,
    selected: Boolean,
    session: io.github.openfinalshell.android.core.ssh.SessionSnapshot?,
    /** The tier this profile last resolved to, or null before it has ever connected. */
    resolution: LocalTierResolution?,
    viewModel: MainViewModel,
    onSelect: () -> Unit,
    onConnect: () -> Unit,
    onEdit: () -> Unit
) {
    val editDescription = androidx.compose.ui.res.stringResource(R.string.action_edit) + " " + profile.name
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OpenFinalShellSpacing.MinimumTouchTarget)
            .clickable(role = Role.Button, onClick = onSelect),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(profile.name, style = MaterialTheme.typography.titleSmall)
                    if (profile.protocol == LOCAL_SHELL_PROTOCOL) {
                        // "shell@localhost:22" would describe a server the user never entered, so a
                        // local session shows what it actually is instead.
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
                                Text(
                                    androidx.compose.ui.res.stringResource(R.string.local_badge),
                                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            LocalTierChip(resolution)
                        }
                        LocalBlockerNote(resolution, viewModel)
                    } else {
                        Text("${profile.username}@${profile.host}:${profile.port}", style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.semantics { contentDescription = editDescription }
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null)
                }
                Button(onClick = onConnect) { Text(androidx.compose.ui.res.stringResource(R.string.action_connect)) }
            }
            session?.let {
                Surface(
                    color = if (it.state == SessionState.READY) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(sessionStateText(it.state), Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SftpScreen(state: AndroidUiState, viewModel: MainViewModel, settingsViewModel: SettingsViewModel) {
    val path = state.sftpPath
    val parent = path.trimEnd('/').substringBeforeLast('/', "").ifBlank { "/" }
    var uploadLocalPath by remember { mutableStateOf("") }
    var downloadRemotePath by remember(path) { mutableStateOf("") }
    var downloadLocalPath by remember { mutableStateOf("") }
    var directoryName by remember { mutableStateOf("") }
    var renamePath by remember { mutableStateOf("") }
    var renameName by remember { mutableStateOf("") }
    var pendingDeletePath by remember { mutableStateOf<String?>(null) }
    var transferAction by rememberSaveable { mutableStateOf("upload") }
    var showDirectoryForm by rememberSaveable { mutableStateOf(false) }
    var showRenameForm by rememberSaveable { mutableStateOf(false) }

    pendingDeletePath?.let { targetPath ->
        AlertDialog(
            onDismissRequest = { pendingDeletePath = null },
            title = { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) },
            text = { Text(targetPath, fontFamily = FontFamily.Monospace) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSftp(targetPath)
                        pendingDeletePath = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePath = null }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.stringResource(R.string.tab_sftp), style = MaterialTheme.typography.titleMedium)
                Text(path, fontFamily = FontFamily.Monospace, maxLines = 2)
            }
            Button(onClick = { viewModel.browseSftp() }, enabled = state.selectedSessionId != null) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_refresh))
            }
        }
        if (state.selectedSessionId == null) {
            EmptyState(
                title = androidx.compose.ui.res.stringResource(R.string.sftp_connect_title),
                body = androidx.compose.ui.res.stringResource(R.string.sftp_connect_body)
            )
            return@Column
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)
        ) {
            TextButton(onClick = { viewModel.browseSftp(parent) }, enabled = path != "/") {
                Text(androidx.compose.ui.res.stringResource(R.string.action_parent))
            }
            TextButton(onClick = { showDirectoryForm = !showDirectoryForm }) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_create))
            }
            TextButton(onClick = { showRenameForm = !showRenameForm }) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_rename))
            }
        }
        io.github.openfinalshell.android.transfer.SftpTransferActions(
            viewModel,
            packedTransferAvailable = viewModel.packedTransferAvailable()
        ) { settingsViewModel.setDownloadDirectoryUri(it.toString()) }
        if (showDirectoryForm) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)) {
                OutlinedTextField(
                    value = directoryName,
                    onValueChange = { directoryName = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(androidx.compose.ui.res.stringResource(R.string.label_directory_name)) },
                    singleLine = true
                )
                Button(
                    onClick = { viewModel.createSftpDirectory(directoryName); directoryName = ""; showDirectoryForm = false },
                    enabled = directoryName.isNotBlank()
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_create)) }
            }
        }
        if (showRenameForm) {
            OutlinedTextField(
                value = renamePath,
                onValueChange = { renamePath = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(androidx.compose.ui.res.stringResource(R.string.label_rename_path)) },
                singleLine = true
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)) {
                OutlinedTextField(
                    value = renameName,
                    onValueChange = { renameName = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(androidx.compose.ui.res.stringResource(R.string.label_new_name)) },
                    singleLine = true
                )
                Button(
                    onClick = { viewModel.renameSftp(renamePath, renameName); renamePath = ""; renameName = ""; showRenameForm = false },
                    enabled = renamePath.isNotBlank() && renameName.isNotBlank()
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_rename)) }
            }
        }
        if (state.sftpEntries.isEmpty()) {
            EmptyState(
                title = androidx.compose.ui.res.stringResource(R.string.sftp_empty_title),
                body = androidx.compose.ui.res.stringResource(R.string.sftp_empty_body)
            )
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = OpenFinalShellSpacing.Small)) {
                items(state.sftpEntries, key = { it.path }) { entry ->
                    SftpEntryRow(entry, onDelete = { pendingDeletePath = it }, viewModel = viewModel,
                        onDownloadDirectory = { settingsViewModel.setDownloadDirectoryUri(it.toString()) })
                }
            }
        }
        if (state.transfers.isNotEmpty()) {
            // A long queue would otherwise compose every row eagerly inside a Column.
            // Cap the visible rows and surface the remainder as a count.
            val visibleTransfers = state.transfers.take(6)
            MetricCard("${androidx.compose.ui.res.stringResource(R.string.transfer_queue)} (${state.transfers.size})") {
                visibleTransfers.forEach { transfer ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(transfer.remotePath, maxLines = 1)
                            Text(
                                "${transferStateText(transfer.state)} ${transfer.bytesTransferred}/${transfer.bytesTotal.coerceAtLeast(0)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            transfer.error?.let { ErrorState(androidx.compose.ui.res.stringResource(R.string.port_operation_failed)) }
                        }
                        when (transfer.state) {
                            io.github.openfinalshell.android.core.sftp.TransferState.RUNNING,
                            io.github.openfinalshell.android.core.sftp.TransferState.QUEUED -> TextButton(onClick = { viewModel.pauseTransfer(transfer.id) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_pause)) }
                            io.github.openfinalshell.android.core.sftp.TransferState.PAUSED -> TextButton(onClick = { viewModel.resumeTransfer(transfer.id) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_resume)) }
                            io.github.openfinalshell.android.core.sftp.TransferState.FAILED,
                            io.github.openfinalshell.android.core.sftp.TransferState.CANCELED -> TextButton(onClick = { viewModel.retryTransfer(transfer.id) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_retry)) }
                            io.github.openfinalshell.android.core.sftp.TransferState.COMPLETED -> Unit
                        }
                        if (transfer.state != io.github.openfinalshell.android.core.sftp.TransferState.COMPLETED &&
                            transfer.state != io.github.openfinalshell.android.core.sftp.TransferState.FAILED &&
                            transfer.state != io.github.openfinalshell.android.core.sftp.TransferState.CANCELED
                        ) {
                            TextButton(onClick = { viewModel.cancelTransfer(transfer.id) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_cancel)) }
                        }
                    }
                }
                if (state.transfers.size > visibleTransfers.size) {
                    Text(
                        "+${state.transfers.size - visibleTransfers.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SftpEntryRow(
    entry: SftpEntry,
    viewModel: MainViewModel,
    onDelete: (String) -> Unit,
    onDownloadDirectory: (Uri) -> Unit
) {
    val directory = entry.type == SftpEntry.Type.DIRECTORY
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = OpenFinalShellSpacing.Medium, top = OpenFinalShellSpacing.Small, bottom = OpenFinalShellSpacing.Small, end = OpenFinalShellSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (directory) "[DIR] ${entry.name}" else entry.name, fontFamily = if (directory) FontFamily.Default else FontFamily.Monospace, maxLines = 2)
                Text(entry.path, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            io.github.openfinalshell.android.transfer.SftpDownloadButton(entry.path, viewModel, onDownloadDirectory)
            if (entry.type == SftpEntry.Type.FILE) {
                TextButton(onClick = { viewModel.openRemoteEditor(entry.path) }) { Text(androidx.compose.ui.res.stringResource(R.string.port_edit)) }
            }
            if (directory) {
                TextButton(onClick = { viewModel.browseSftp(entry.path) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_open)) }
                if (viewModel.packedTransferAvailable()) {
                    TextButton(onClick = { viewModel.downloadPackedDirectory(entry.path) }) { Text(androidx.compose.ui.res.stringResource(R.string.port_pack_download)) }
                }
            } else {
                TextButton(
                    onClick = { onDelete(entry.path) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) }
            }
        }
    }
}

@Composable
private fun TerminalScreen(
    state: AndroidUiState,
    viewModel: MainViewModel,
    terminalFontSize: Int,
    terminalCursorStyle: String
) {
    val sessionId = state.selectedSessionId
    val session = sessionId?.let { state.sessions[it] }
    val actionsScroll = rememberScrollState()
    val controller = sessionId
        ?.takeIf { it in state.terminalSessionIds }
        ?.let(viewModel::terminalController)
    val terminalDescription = androidx.compose.ui.res.stringResource(R.string.tab_terminal)
    var selectedText by remember(sessionId) { mutableStateOf("") }
    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    // Observing the emulator snapshot invalidates the Android view without putting terminal bytes
    // into a Compose Text node or the global UI state.
    val terminalSnapshot = controller?.snapshot?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(sessionId, session?.state) {
        if (sessionId != null && session?.state == SessionState.READY) {
            // The Android view immediately replaces this initial size with its measured rows/columns.
            viewModel.openShell(sessionId, 80, 24)
        }
    }
    if (confirmDisconnect && sessionId != null) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(androidx.compose.ui.res.stringResource(R.string.action_disconnect)) },
            text = { Text(androidx.compose.ui.res.stringResource(R.string.terminal_disconnect_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDisconnect = false
                        viewModel.disconnect(sessionId)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_disconnect)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_cancel))
                }
            }
        )
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        io.github.openfinalshell.android.tools.AssistantTools(
            sessionId = sessionId?.takeIf { session?.state == SessionState.READY },
            selectedText = selectedText,
            onInsert = viewModel::insertAssistantCommand,
            onExecute = viewModel::executeAssistantCommand
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(session?.profile?.name ?: androidx.compose.ui.res.stringResource(R.string.tab_terminal), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                session?.state?.let { sessionStateText(it) }
                    ?: androidx.compose.ui.res.stringResource(R.string.terminal_no_session),
                style = MaterialTheme.typography.labelMedium
            )
        }
        if (sessionId == null) {
            EmptyState(
                title = androidx.compose.ui.res.stringResource(R.string.terminal_select_connection),
                body = androidx.compose.ui.res.stringResource(R.string.terminal_select_body)
            )
            return@Column
        }
        if (controller == null) {
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 180.dp),
                color = OpenFinalShellTerminalTokens.Background,
                shape = OpenFinalShellShapes.large
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            R.string.terminal_connecting,
                            session?.profile?.host ?: androidx.compose.ui.res.stringResource(R.string.terminal_unknown_host)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 180.dp),
                color = OpenFinalShellTerminalTokens.Background,
                shape = OpenFinalShellShapes.large
            ) {
                AndroidView(
                    factory = { context -> SshTerminalView(context) },
                    modifier = Modifier.fillMaxSize(),
                    update = { terminalView ->
                        terminalView.onTextSelected = { selectedText = it }
                        terminalView.contentDescription = terminalDescription
                        terminalView.bind(
                            nextController = controller,
                            fontSizeSp = terminalFontSize,
                            cursorStyle = when (terminalCursorStyle) {
                                "line" -> TerminalCursorStyle.BAR
                                "underline" -> TerminalCursorStyle.UNDERLINE
                                else -> TerminalCursorStyle.BLOCK
                            },
                            input = { bytes -> viewModel.sendTerminalInput(sessionId, bytes) },
                            resize = { cols, rows -> viewModel.resizeTerminal(sessionId, cols, rows) }
                        )
                        terminalSnapshot // Keep this update lambda subscribed to emulator screen changes.
                        terminalView.refresh()
                    }
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(actionsScroll),
            horizontalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)
        ) {
            TextButton(
                onClick = { viewModel.sendTerminalInput(sessionId, "\n") },
                modifier = Modifier.heightIn(min = OpenFinalShellSpacing.MinimumTouchTarget)
            ) { Text(androidx.compose.ui.res.stringResource(R.string.action_enter)) }
            TextButton(
                onClick = { viewModel.clearTerminal(sessionId) },
                modifier = Modifier.heightIn(min = OpenFinalShellSpacing.MinimumTouchTarget)
            ) { Text(androidx.compose.ui.res.stringResource(R.string.action_clear)) }
            TextButton(
                onClick = { confirmDisconnect = true },
                modifier = Modifier.heightIn(min = OpenFinalShellSpacing.MinimumTouchTarget),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(androidx.compose.ui.res.stringResource(R.string.action_disconnect)) }
        }
    }
}

@Composable
private fun sessionStateText(state: SessionState): String = uiStatusText(
    UiStatus(
        when (state) {
            SessionState.CONNECTING -> StatusKey.CONNECTING
            SessionState.AUTHENTICATING -> StatusKey.AUTHENTICATING
            SessionState.READY -> StatusKey.CONNECTED
            SessionState.RECONNECTING -> StatusKey.RECONNECTING
            SessionState.CLOSED -> StatusKey.DISCONNECTED
        }
    )
)

@Composable
private fun transferStateText(state: io.github.openfinalshell.android.core.sftp.TransferState): String =
    androidx.compose.ui.res.stringResource(
        when (state) {
            io.github.openfinalshell.android.core.sftp.TransferState.QUEUED -> R.string.transfer_state_queued
            io.github.openfinalshell.android.core.sftp.TransferState.RUNNING -> R.string.transfer_state_running
            io.github.openfinalshell.android.core.sftp.TransferState.PAUSED -> R.string.transfer_state_paused
            io.github.openfinalshell.android.core.sftp.TransferState.COMPLETED -> R.string.transfer_state_completed
            io.github.openfinalshell.android.core.sftp.TransferState.FAILED -> R.string.transfer_state_failed
            io.github.openfinalshell.android.core.sftp.TransferState.CANCELED -> R.string.transfer_state_canceled
        }
    )

@Composable
private fun forwardTypeText(type: String): String = androidx.compose.ui.res.stringResource(
    when (type) {
        "remote" -> R.string.forward_type_remote
        "dynamic" -> R.string.forward_type_dynamic
        else -> R.string.forward_type_local
    }
)

@Composable
private fun forwardRuntimeStateText(state: String?): String = androidx.compose.ui.res.stringResource(
    if (state == "active") R.string.forward_state_active else R.string.forward_state_stopped
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForwardScreen(state: AndroidUiState, viewModel: MainViewModel) {
    var type by remember { mutableStateOf("local") }
    var label by remember { mutableStateOf("") }
    var bindAddr by remember { mutableStateOf("127.0.0.1") }
    var bindPort by remember { mutableStateOf("0") }
    var dstHost by remember { mutableStateOf("127.0.0.1") }
    var dstPort by remember { mutableStateOf("22") }
    var profileId by remember(state.profiles, state.selectedProfileId) {
        mutableStateOf(state.selectedProfileId ?: state.profiles.firstOrNull()?.id.orEmpty())
    }
    var autoStart by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val selectedProfile = state.profiles.firstOrNull { it.id == profileId }
    val port = bindPort.toIntOrNull()
    val destinationPort = dstPort.toIntOrNull()
    val valid = selectedProfile != null && bindAddr.isNotBlank() && port?.let { it in 1..65535 } == true &&
        (type == "dynamic" || (dstHost.isNotBlank() && destinationPort?.let { it in 1..65535 } == true))

    pendingDeleteId?.let { targetId ->
        val target = state.forwards.firstOrNull { it.id == targetId }
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) },
            text = { Text(target?.label ?: targetId) },
            confirmButton = {
                TextButton(
                    onClick = {
                        target?.let(viewModel::deleteForward)
                        pendingDeleteId = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_cancel))
                }
            }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(androidx.compose.ui.res.stringResource(R.string.forward_title), style = MaterialTheme.typography.titleMedium)
            Text(androidx.compose.ui.res.stringResource(R.string.forward_description), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if (state.forwards.isEmpty()) {
            item { EmptyState(androidx.compose.ui.res.stringResource(R.string.forward_empty_title), androidx.compose.ui.res.stringResource(R.string.forward_empty_body)) }
        } else {
            items(state.forwards, key = { it.id }) { rule ->
                val runtime = state.forwardStates[rule.id]
                val profileName = state.profiles.firstOrNull { it.id == rule.profileId }?.name ?: rule.profileId
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rule.label, style = MaterialTheme.typography.titleSmall)
                                Text("${forwardTypeText(rule.type)} ${rule.bindAddr}:${rule.bindPort} -> ${rule.dstHost ?: "SOCKS5"}:${rule.dstPort ?: "-"}", style = MaterialTheme.typography.bodySmall)
                                Text(profileName + " | " + forwardRuntimeStateText(runtime?.state), style = MaterialTheme.typography.labelSmall)
                            }
                            if (runtime?.state == "active") {
                                TextButton(onClick = { viewModel.stopForward(rule.id) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_stop)) }
                            } else {
                                TextButton(onClick = { viewModel.startForward(rule) }) { Text(androidx.compose.ui.res.stringResource(R.string.action_start)) }
                            }
                        }
                        runtime?.error?.let { ErrorState(it) }
                        TextButton(
                            onClick = { pendingDeleteId = rule.id },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) }
                    }
                }
            }
        }
        item { HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp)) }
        item { Text(androidx.compose.ui.res.stringResource(R.string.forward_add_title), style = MaterialTheme.typography.titleMedium) }
        item {
            Text(androidx.compose.ui.res.stringResource(R.string.forward_profile), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.profiles.forEach { profile ->
                    FilterChip(selected = profile.id == profileId, onClick = { profileId = profile.id }, label = { Text(profile.name) })
                }
            }
        }
        item {
            ChoiceRow(
                androidx.compose.ui.res.stringResource(R.string.forward_type), type,
                listOf("local" to null, "remote" to null, "dynamic" to null)
            ) { type = it }
        }
        item { OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text(androidx.compose.ui.res.stringResource(R.string.forward_label)) }, singleLine = true) }
        item { OutlinedTextField(bindAddr, { bindAddr = it }, Modifier.fillMaxWidth(), label = { Text(androidx.compose.ui.res.stringResource(R.string.forward_bind_address)) }, singleLine = true) }
        item { OutlinedTextField(bindPort, { bindPort = it.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth(), label = { Text(androidx.compose.ui.res.stringResource(R.string.forward_bind_port)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
        if (type != "dynamic") {
            item { OutlinedTextField(dstHost, { dstHost = it }, Modifier.fillMaxWidth(), label = { Text(androidx.compose.ui.res.stringResource(R.string.forward_destination_host)) }, singleLine = true) }
            item { OutlinedTextField(dstPort, { dstPort = it.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth(), label = { Text(androidx.compose.ui.res.stringResource(R.string.forward_destination_port)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
        }
        item { SettingsSwitchRow(androidx.compose.ui.res.stringResource(R.string.forward_auto_start), autoStart) { autoStart = it } }
        item {
            Button(
                onClick = {
                    viewModel.saveForward(profileId, type, label, bindAddr, port ?: 0, dstHost, destinationPort, autoStart)
                    label = ""
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth()
            ) { Text(androidx.compose.ui.res.stringResource(R.string.forward_save)) }
        }
    }
}

@Composable
private fun LanSyncScreen(state: LanSyncUiState, viewModel: LanSyncViewModel) {
    var pairingCode by remember { mutableStateOf("") }
    val localizedMessage = state.message?.let { uiStatusText(it) }
    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(androidx.compose.ui.res.stringResource(R.string.sync_title), style = MaterialTheme.typography.titleMedium)
            Text(androidx.compose.ui.res.stringResource(R.string.sync_description), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)) {
                Button(onClick = viewModel::scan, enabled = state.phase != "scanning") {
                    Text(androidx.compose.ui.res.stringResource(R.string.sync_scan))
                }
                if (state.receiver == null) {
                    Button(onClick = viewModel::startReceiver, enabled = state.phase != "starting") {
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_start_receiver))
                    }
                } else {
                    Button(onClick = viewModel::stopReceiver) {
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_stop_receiver))
                    }
                }
            }
        }
        state.receiver?.let { receiver ->
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_receiver_ready), style = MaterialTheme.typography.titleSmall)
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_receiver_port, receiver.tcpPort))
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_pairing_code, receiver.pairingCode), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
        if (state.phase == "incoming") {
            item {
                Card(Modifier.fillMaxWidth(), border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_confirmation_required), style = MaterialTheme.typography.titleSmall)
                        Text(androidx.compose.ui.res.stringResource(R.string.sync_confirmation_body))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = viewModel::acceptIncoming) { Text(androidx.compose.ui.res.stringResource(R.string.sync_accept)) }
                            TextButton(onClick = viewModel::rejectIncoming) { Text(androidx.compose.ui.res.stringResource(R.string.sync_reject)) }
                        }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = pairingCode,
                onValueChange = { pairingCode = it.filter(Char::isDigit).take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(androidx.compose.ui.res.stringResource(R.string.sync_pairing_code_input)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }
        if (state.peers.isEmpty()) {
            item { EmptyState(androidx.compose.ui.res.stringResource(R.string.sync_no_devices), androidx.compose.ui.res.stringResource(R.string.sync_scan_hint)) }
        } else {
            item { Text(androidx.compose.ui.res.stringResource(R.string.sync_devices), style = MaterialTheme.typography.titleSmall) }
            items(state.peers, key = { "${it.deviceId}@${it.address}:${it.tcpPort}" }) { peer ->
                val selected = state.selectedPeer?.deviceId == peer.deviceId && state.selectedPeer?.address == peer.address
                Card(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = OpenFinalShellSpacing.MinimumTouchTarget)
                        .clickable(role = Role.Button) { viewModel.selectPeer(peer) },
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(peer.deviceName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                androidx.compose.ui.res.stringResource(
                                    R.string.sync_peer_metadata,
                                    peer.address,
                                    peer.tcpPort,
                                    peer.appVersion
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(onClick = { viewModel.send(peer, pairingCode) }, enabled = pairingCode.length == 6 && state.phase != "sending") {
                            Text(androidx.compose.ui.res.stringResource(R.string.sync_send))
                        }
                    }
                }
            }
        }
        localizedMessage?.let { message ->
            item {
                if (state.phase == "error") ErrorState(message)
                else Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        state.lastResult?.let { result ->
            item {
                Text(androidx.compose.ui.res.stringResource(R.string.sync_last_result, result.profiles, result.forwards, result.secrets, result.skipped))
            }
        }
    }
}

@Composable
private fun MonitorScreen(state: AndroidUiState, viewModel: MainViewModel) {
    val monitor = state.monitor
    val snapshot = monitor.snapshot
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(androidx.compose.ui.res.stringResource(R.string.tab_monitor), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Button(onClick = { if (monitor.running) viewModel.stopMonitoring() else viewModel.startMonitoring() }) {
                    Text(androidx.compose.ui.res.stringResource(if (monitor.running) R.string.action_stop else R.string.action_start))
                }
            }
        }
        item {
            Button(onClick = viewModel::refreshPortTraffic, enabled = state.selectedSessionId != null) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_ports))
            }
        }
        item { LatencyCard(monitor) }
        monitor.staticInfo?.let { info ->
            item {
                MetricCard(androidx.compose.ui.res.stringResource(R.string.monitor_server_info)) {
                    Text("${info.hostname} | ${info.distro}")
                    Text("${info.kernel} ${info.arch} | ${info.cpuCores} ${androidx.compose.ui.res.stringResource(R.string.monitor_cores)}")
                    if (info.ips.isNotEmpty()) Text(info.ips.joinToString())
                }
            }
        }
        snapshot?.let { current ->
            item {
                MetricCard(androidx.compose.ui.res.stringResource(R.string.monitor_resources)) {
                    Text(androidx.compose.ui.res.stringResource(R.string.monitor_cpu, current.cpu.usagePct, current.cpu.loadAvg.joinToString(" / ") { value -> "%.2f".format(value) }))
                    Text(androidx.compose.ui.res.stringResource(R.string.monitor_memory, formatBytes(current.mem.usedKb * 1024), formatBytes(current.mem.totalKb * 1024)))
                    current.net.firstOrNull()?.let { net -> Text(androidx.compose.ui.res.stringResource(R.string.monitor_network, net.iface, formatBytes(net.rxBps), formatBytes(net.txBps))) }
                }
            }
            current.diskFs?.takeIf { it.isNotEmpty() }?.let { disks ->
                item {
                    MetricCard(androidx.compose.ui.res.stringResource(R.string.monitor_disk)) {
                        disks.take(4).forEach { disk -> Text("${disk.mount}: ${"%.1f".format(disk.usePct)}%") }
                    }
                }
            }
        } ?: item {
            EmptyState(
                title = androidx.compose.ui.res.stringResource(R.string.monitor_waiting_title),
                body = androidx.compose.ui.res.stringResource(R.string.monitor_latency_pending)
            )
        }
        monitor.ports?.let { ports ->
            item {
                MetricCard(androidx.compose.ui.res.stringResource(R.string.monitor_port_traffic)) {
                    if (ports.ports.isEmpty()) {
                        Text(androidx.compose.ui.res.stringResource(R.string.monitor_ports_empty))
                    } else {
                        ports.ports.take(20).forEach { port ->
                            Text(
                                if (port.ratesAvailable) androidx.compose.ui.res.stringResource(R.string.monitor_port_rate, port.port, port.connections, formatBytes(port.rxBps), formatBytes(port.txBps))
                                else androidx.compose.ui.res.stringResource(R.string.monitor_port_no_rate, port.port, port.connections)
                            )
                        }
                    }
                }
            }
        }
        monitor.error?.let { item { ErrorState(androidx.compose.ui.res.stringResource(R.string.status_monitor_failed)) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    viewModel: SettingsViewModel,
    state: SettingsUiState,
    mainViewModel: MainViewModel,
    mainState: AndroidUiState,
    onRequestUpdateInstall: () -> Unit
) {
    val settings = state.settings
    val context = LocalContext.current
    val defaultPrivateKeyName = androidx.compose.ui.res.stringResource(R.string.private_key_default_name)
    var transferPassphrase by remember { mutableStateOf("") }
    var pendingDeleteKeyId by remember { mutableStateOf<String?>(null) }
    val privateKeyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            val displayName = it.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
                ?.ifBlank { defaultPrivateKeyName }
                ?: defaultPrivateKeyName
            mainViewModel.importPrivateKey(it, displayName)
        }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        uri?.let { mainViewModel.exportPortable(it, transferPassphrase, includeSecrets = true, encryptAll = true) }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { mainViewModel.importPortable(it, transferPassphrase) }
    }
    val directoryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.setDownloadDirectoryUri(uri.toString())
        }
    }
    pendingDeleteKeyId?.let { keyId ->
        val key = mainState.privateKeys.firstOrNull { it.id == keyId }
        AlertDialog(
            onDismissRequest = { pendingDeleteKeyId = null },
            title = { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) },
            text = { Text(key?.name.orEmpty()) },
            confirmButton = {
                TextButton(
                    onClick = {
                        key?.let(mainViewModel::deletePrivateKey)
                        pendingDeleteKeyId = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteKeyId = null }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_cancel))
                }
            }
        )
    }
    LazyColumn(
        Modifier
            .fillMaxSize()
            // The settings form contains text fields. Keep the focused row
            // above the IME and leave room for gesture navigation when the
            // bottom navigation is visible.
            .imePadding()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = OpenFinalShellSpacing.PageHorizontal,
            top = OpenFinalShellSpacing.PageVertical,
            end = OpenFinalShellSpacing.PageHorizontal,
            bottom = OpenFinalShellSpacing.XXLarge
        ),
        verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)
    ) {
        item { io.github.openfinalshell.android.tools.AiSettingsSection() }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_general)) {
                ChoiceRow(
                    androidx.compose.ui.res.stringResource(R.string.settings_language),
                    settings.language,
                    AndroidLocales.options.map { it.tag to it.labelRes }
                ) { viewModel.setLanguage(it) }
                ChoiceRow(
                    androidx.compose.ui.res.stringResource(R.string.settings_theme),
                    settings.theme,
                    listOf("system" to R.string.settings_theme_system, "light" to R.string.settings_theme_light, "dark" to R.string.settings_theme_dark)
                ) { viewModel.setTheme(it) }
                SettingsSwitchRow(androidx.compose.ui.res.stringResource(R.string.settings_mask_hosts), settings.maskHosts, viewModel::setMaskHosts)
                SettingsSwitchRow(androidx.compose.ui.res.stringResource(R.string.settings_auto_updates), settings.autoCheckUpdates, viewModel::setAutoCheckUpdates)
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_terminal)) {
                NumberSetting(
                    label = androidx.compose.ui.res.stringResource(R.string.settings_terminal_font_size),
                    value = settings.terminalFontSize,
                    range = 10..32,
                    onChange = viewModel::setTerminalFontSize
                )
                ChoiceRow(
                    androidx.compose.ui.res.stringResource(R.string.settings_cursor),
                    settings.terminalCursorStyle,
                    listOf("block" to R.string.settings_cursor_block, "line" to R.string.settings_cursor_line, "underline" to R.string.settings_cursor_underline)
                ) { viewModel.setTerminalCursorStyle(it) }
                NumberSetting(
                    label = androidx.compose.ui.res.stringResource(R.string.settings_scrollback),
                    value = settings.terminalScrollbackLines,
                    range = 200..20_000,
                    onChange = viewModel::setTerminalScrollbackLines
                )
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_local_shell)) {
                // A second gate on the root tier, independent of the build flag. Off by default and
                // never inferred: even on a rooted device the tier stays unavailable until the user
                // asks for it here, because the app cannot defend itself against uid 0.
                SettingsSwitchRow(
                    androidx.compose.ui.res.stringResource(R.string.settings_local_allow_root),
                    settings.localAllowRoot,
                    viewModel::setLocalAllowRoot
                )
                Text(
                    androidx.compose.ui.res.stringResource(R.string.settings_local_allow_root_body),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_sftp)) {
                ChoiceRow(
                    androidx.compose.ui.res.stringResource(R.string.settings_sftp_concurrency),
                    settings.sftpConcurrency.toString(),
                    (1..8).map { it.toString() to null }
                ) { viewModel.setSftpConcurrency(it.toInt()) }
                ChoiceRow(
                    androidx.compose.ui.res.stringResource(R.string.settings_sftp_conflict),
                    settings.sftpConflictPolicy,
                    listOf("ask" to R.string.settings_conflict_ask, "overwrite" to R.string.settings_conflict_overwrite, "skip" to R.string.settings_conflict_skip)
                ) { viewModel.setSftpConflictPolicy(it) }
                SettingsSwitchRow(androidx.compose.ui.res.stringResource(R.string.settings_sftp_hidden), settings.sftpShowHiddenFiles, viewModel::setSftpShowHiddenFiles)
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_monitor)) {
                NumberSetting(
                    label = androidx.compose.ui.res.stringResource(R.string.settings_monitor_interval),
                    value = settings.monitorIntervalSeconds,
                    range = 2..60,
                    onChange = viewModel::setMonitorIntervalSeconds
                )
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_storage)) {
                Text(androidx.compose.ui.res.stringResource(R.string.settings_download_directory), style = MaterialTheme.typography.labelLarge)
                Text(
                    settings.downloadDirectoryUri ?: androidx.compose.ui.res.stringResource(R.string.settings_download_directory_default),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { directoryPicker.launch(settings.downloadDirectoryUri?.let(Uri::parse)) },
                        shape = OpenFinalShellShapes.medium
                    ) {
                        Text(androidx.compose.ui.res.stringResource(R.string.action_choose_directory))
                    }
                    if (settings.downloadDirectoryUri != null) {
                        TextButton(onClick = { viewModel.setDownloadDirectoryUri(null) }) {
                            Text(androidx.compose.ui.res.stringResource(R.string.action_clear))
                        }
                    }
                }
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_security)) {
                Text(androidx.compose.ui.res.stringResource(R.string.settings_private_keys), style = MaterialTheme.typography.labelLarge)
                if (mainState.privateKeys.isEmpty()) {
                    Text(androidx.compose.ui.res.stringResource(R.string.settings_private_keys_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    mainState.privateKeys.forEach { key ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(key.name)
                                Text(key.originalPath.orEmpty(), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                            TextButton(
                                onClick = { pendingDeleteKeyId = key.id },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(androidx.compose.ui.res.stringResource(R.string.action_delete))
                            }
                        }
                    }
                }
                Button(
                    onClick = { privateKeyPicker.launch(arrayOf("*/*")) },
                    shape = OpenFinalShellShapes.medium
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_import_private_key))
                }
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_backup)) {
                OutlinedTextField(
                    value = transferPassphrase,
                    onValueChange = { transferPassphrase = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(androidx.compose.ui.res.stringResource(R.string.settings_backup_passphrase)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportPicker.launch("openfinalshell-export.json") },
                        enabled = transferPassphrase.length >= 8,
                        shape = OpenFinalShellShapes.medium
                    ) { Text(androidx.compose.ui.res.stringResource(R.string.action_export)) }
                    Button(
                        onClick = { importPicker.launch(arrayOf("application/json", "text/plain")) },
                        enabled = transferPassphrase.length >= 8,
                        shape = OpenFinalShellShapes.medium
                    ) { Text(androidx.compose.ui.res.stringResource(R.string.action_import)) }
                }
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_updates)) {
                UpdatePanel(state, viewModel, onRequestUpdateInstall)
            }
        }
        item {
            SettingsSection(androidx.compose.ui.res.stringResource(R.string.settings_about)) {
                Text(androidx.compose.ui.res.stringResource(R.string.settings_version, BuildConfig.VERSION_NAME))
                Text(androidx.compose.ui.res.stringResource(R.string.settings_about_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(OpenFinalShellSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = OpenFinalShellSpacing.MinimumTouchTarget),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceRow(label: String, selected: String, options: List<Pair<String, Int?>>, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }
        ?.second
        ?.let { androidx.compose.ui.res.stringResource(it) }
        ?: selected
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(
                MenuAnchorType.PrimaryNotEditable,
                enabled = true
            ),
            singleLine = true
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (value, resource) ->
                DropdownMenuItem(
                    text = { Text(resource?.let { androidx.compose.ui.res.stringResource(it) } ?: value) },
                    onClick = {
                        onSelected(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun NumberSetting(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { next ->
            val filtered = next.filter(Char::isDigit).take(5)
            text = filtered
            filtered.toIntOrNull()?.takeIf { it in range }?.let(onChange)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = { Text(range.first.toString() + " - " + range.last.toString()) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
}

@Composable
private fun UpdatePanel(state: SettingsUiState, viewModel: SettingsViewModel, onRequestUpdateInstall: () -> Unit) {
    when (val update = state.update) {
        UpdateState.Idle -> Text(androidx.compose.ui.res.stringResource(R.string.update_not_checked))
        UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.width(20.dp).heightIn(min = 20.dp), strokeWidth = 2.dp)
            Text(androidx.compose.ui.res.stringResource(R.string.update_checking))
        }
        is UpdateState.UpToDate -> {
            Text(androidx.compose.ui.res.stringResource(R.string.update_up_to_date, update.currentVersion))
            Button(
                onClick = viewModel::checkForUpdates,
                shape = OpenFinalShellShapes.medium
            ) { Text(androidx.compose.ui.res.stringResource(R.string.action_check_updates)) }
        }
        is UpdateState.Available -> {
            Text(androidx.compose.ui.res.stringResource(R.string.update_available, update.release.versionName, update.apk.asset.name))
            Button(
                onClick = viewModel::downloadUpdate,
                shape = OpenFinalShellShapes.medium
            ) { Text(androidx.compose.ui.res.stringResource(R.string.action_download_update)) }
        }
        is UpdateState.Downloading -> {
            val ratio = if (update.totalBytes > 0) update.downloadedBytes.toFloat() / update.totalBytes else 0f
            Text(androidx.compose.ui.res.stringResource(R.string.update_downloading, formatBytes(update.downloadedBytes), formatBytes(update.totalBytes)))
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = viewModel::cancelDownload) { Text(androidx.compose.ui.res.stringResource(R.string.action_cancel)) }
        }
        is UpdateState.Ready -> {
            Text(androidx.compose.ui.res.stringResource(R.string.update_ready, update.release.versionName))
            if (viewModel.canInstallPackages()) {
                Button(
                    onClick = onRequestUpdateInstall,
                    shape = OpenFinalShellShapes.medium
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_install_update)) }
            } else {
                Button(
                    onClick = onRequestUpdateInstall,
                    shape = OpenFinalShellShapes.medium
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.action_allow_install))
                }
            }
        }
        UpdateState.Canceled -> {
            Text(androidx.compose.ui.res.stringResource(R.string.update_canceled))
            Button(
                onClick = viewModel::checkForUpdates,
                shape = OpenFinalShellShapes.medium
            ) { Text(androidx.compose.ui.res.stringResource(R.string.action_check_updates)) }
        }
        is UpdateState.Installing -> Text(androidx.compose.ui.res.stringResource(R.string.update_installing, update.versionName))
        is UpdateState.Installed -> Text(androidx.compose.ui.res.stringResource(R.string.update_installed, update.versionName))
        is UpdateState.Failed -> {
            Text(androidx.compose.ui.res.stringResource(R.string.update_failed), color = MaterialTheme.colorScheme.error)
            if (update.retryable) {
                Button(
                    onClick = viewModel::checkForUpdates,
                    shape = OpenFinalShellShapes.medium
                ) { Text(androidx.compose.ui.res.stringResource(R.string.action_retry)) }
            }
        }
    }
    if (state.saving) Text(androidx.compose.ui.res.stringResource(R.string.settings_saving), style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun UpdateReadyDialog(versionName: String, onDefer: () -> Unit, onInstall: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDefer,
        title = { Text(androidx.compose.ui.res.stringResource(R.string.update_ready_dialog_title)) },
        text = { Text(androidx.compose.ui.res.stringResource(R.string.update_ready_dialog_message, versionName)) },
        confirmButton = {
            TextButton(onClick = onInstall) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_install_and_restart))
            }
        },
        dismissButton = {
            TextButton(onClick = onDefer) {
                Text(androidx.compose.ui.res.stringResource(R.string.action_later))
            }
        }
    )
}

@Composable
private fun LatencyCard(monitor: io.github.openfinalshell.android.core.monitor.MonitorState) {
    MetricCard(androidx.compose.ui.res.stringResource(R.string.monitor_latency)) {
        Text(androidx.compose.ui.res.stringResource(R.string.monitor_direct_latency, monitor.directLatencyMs?.let { "$it ms" } ?: "--"))
        Text(androidx.compose.ui.res.stringResource(R.string.monitor_connection_latency, monitor.connectionLatencyMs?.let { "$it ms" } ?: "--"))
    }
}

@Composable
private fun MetricCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            Modifier.padding(OpenFinalShellSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.XSmall)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = OpenFinalShellSpacing.XLarge, horizontal = OpenFinalShellSpacing.Large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(OpenFinalShellSpacing.Small)
        ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ErrorState(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(OpenFinalShellSpacing.Medium),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun formatBytes(value: Long): String {
    if (value < 1024) return "$value B"
    val units = arrayOf("KiB", "MiB", "GiB", "TiB")
    var amount = value.toDouble()
    var index = -1
    while (amount >= 1024 && index < units.lastIndex) {
        amount /= 1024
        index++
    }
    return "%.1f ${units[index]}".format(amount)
}
