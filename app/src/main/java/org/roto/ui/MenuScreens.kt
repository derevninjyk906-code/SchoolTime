package org.roto.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.nativeClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.launch
import org.roto.R
import org.roto.data.MenuSelection
import org.roto.data.MenuSelectionType
import org.roto.data.RecentRota
import org.roto.data.ThemeMode
import org.roto.data.ThemeOption
import org.roto.domain.DayDataSource
import org.roto.domain.DayResult
import org.roto.domain.SlotEntry

@Composable
fun MenuRoot(
    viewModel: MenuViewModel,
    themeOption: ThemeOption,
    themeMode: ThemeMode,
    onThemeChange: (ThemeOption) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    applySystemPadding: Boolean,
    onSystemPaddingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current.nativeClipboardManager

    val openDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // not fatal; we'll rely on transient access
            }
            viewModel.onExternalFileChosen(context, uri)
        }
    }

    MenuScreen(
        state = state,
        onReload = viewModel::reload,
        onFetchRemote = viewModel::fetchRemote,
        onChooseFile = { openDocumentLauncher.launch(arrayOf("application/json", "text/plain")) },
        onSubmitSharedLink = viewModel::submitSharedLink,
        onSubmitPastedJson = viewModel::submitPastedJson,
        onShareCurrentLocal = { viewModel.shareCurrentLocalRota(context) },
        onCopyInstructions = {
            clipboard.setPrimaryClip(ClipData.newPlainText("plain text", viewModel.getAiInstructions()))
        },
        onCopySample = viewModel::copySampleToDownloads,
        onApplySampleSelection = viewModel::applySampleSelection,
        onDismissSamplePrompt = viewModel::dismissSampleCopyPrompt,
        onClearMenu = viewModel::clearMenuSelection,
        onSelectWeek = viewModel::selectWeek,
        onClearWeek = viewModel::clearSelectedWeek,
        themeOption = themeOption,
        onThemeChange = onThemeChange,
        themeMode = themeMode,
    onThemeModeChange = onThemeModeChange,
    applySystemPadding = applySystemPadding,
    onSystemPaddingChange = onSystemPaddingChange,
    onEnsureCurrentInRecents = viewModel::ensureCurrentInRecents,
    recentRotas = state.recentRotas,
    recentLimit = state.recentLimit,
    onOpenRecent = viewModel::openRecent,
        onRecentLimitChange = viewModel::setRecentLimit,
        onClearRecent = viewModel::clearRecentRotas,
    onRenameCurrent = viewModel::renameCurrent,
        modifier = modifier
    )
}

@Composable
fun MenuScreen(
    state: MenuUiState,
    onReload: () -> Unit,
    onFetchRemote: () -> Unit,
    onChooseFile: () -> Unit,
    onSubmitSharedLink: (String) -> Unit,
    onSubmitPastedJson: (String) -> Unit,
    onShareCurrentLocal: () -> Unit,
    onCopyInstructions: () -> Unit,
    onCopySample: (String) -> Unit,
    onApplySampleSelection: (MenuSelection) -> Unit,
    onDismissSamplePrompt: () -> Unit,
    onClearMenu: () -> Unit,
    onEnsureCurrentInRecents: () -> Unit,
    onSelectWeek: (String) -> Unit,
    onClearWeek: () -> Unit,
    themeOption: ThemeOption,
    themeMode: ThemeMode,
    onThemeChange: (ThemeOption) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    applySystemPadding: Boolean,
    onSystemPaddingChange: (Boolean) -> Unit,
    recentRotas: List<RecentRota>,
    recentLimit: Int,
    onOpenRecent: (RecentRota) -> Unit,
    onRecentLimitChange: (Int) -> Unit,
    onClearRecent: () -> Unit,
    onRenameCurrent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSetupWhileLoaded by remember { mutableStateOf(false) }
    var showSharedLinkDialog by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showRenameCurrent by rememberSaveable { mutableStateOf(false) }
    var renameCurrentText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.selectedSourceLabel, state.hasMenuData) {
        if (state.hasMenuData) {
            showSetupWhileLoaded = false
        }
    }

    if (showSharedLinkDialog) {
        SharedLinkDialog(
            initialValue = state.remoteUrl.orEmpty(),
            onSubmit = {
                onSubmitSharedLink(it)
                showSharedLinkDialog = false
            },
            onDismiss = { showSharedLinkDialog = false }
        )
    }

    if (showPasteJsonDialog) {
        PasteJsonDialog(
            onSubmit = {
                onSubmitPastedJson(it)
                showPasteJsonDialog = false
            },
            onDismiss = { showPasteJsonDialog = false }
        )
    }

    if (showRenameCurrent) {
        AlertDialog(
            onDismissRequest = { showRenameCurrent = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameCurrent(renameCurrentText)
                        showRenameCurrent = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameCurrent = false }) { Text("Cancel") }
            },
            title = { Text("Rename schedule") },
            text = {
                OutlinedTextField(
                    value = renameCurrentText,
                    onValueChange = { renameCurrentText = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            }
        )
    }

    when {
        state.isLoading -> LoadingState(modifier)
        state.hasMenuData && !showSetupWhileLoaded -> MenuContent(
            state = state,
            onReload = onReload,
            onFetchRemote = onFetchRemote,
            onChooseFile = onChooseFile,
            onUseSharedLink = { showSharedLinkDialog = true },
            onCopyInstructions = onCopyInstructions,
            onShareCurrentLocal = onShareCurrentLocal,
            onBackToSetup = { showSetupWhileLoaded = true },
            onRenameCurrent = {
                renameCurrentText = state.selectedSourceLabel.orEmpty()
                showRenameCurrent = true
            },
            onSelectWeek = onSelectWeek,
            onClearWeek = onClearWeek,
            modifier = modifier
        )
        else -> SetupState(
            onChooseFile = onChooseFile,
            onUseSharedLink = { showSharedLinkDialog = true },
            onPasteJson = { showPasteJsonDialog = true },
            onCopyInstructions = onCopyInstructions,
        onCopySample = onCopySample,
        onApplySampleSelection = onApplySampleSelection,
            onDismissSamplePrompt = onDismissSamplePrompt,
            onClearMenu = onClearMenu,
            onViewCurrent = {
                onEnsureCurrentInRecents()
                showSetupWhileLoaded = false
            },
            onReload = onReload,
            onFetchRemote = onFetchRemote,
            onShareCurrentLocal = onShareCurrentLocal,
            onRenameCurrent = {
                renameCurrentText = state.selectedSourceLabel.orEmpty()
                showRenameCurrent = true
            },
            currentSelectionLabel = state.selectedSourceLabel.takeUnless { it == "No schedule selected" },
            sourceLabel = state.selectedSourceLabel,
            sourceType = state.selectedSourceType,
            remoteUrl = state.remoteUrl,
            remoteStatus = state.remoteStatus,
            message = state.setupMessage,
            sampleCopyPrompt = state.sampleCopyPrompt,
            onOpenSettings = { showSettings = true },
            recentRotas = recentRotas,
            recentLimit = recentLimit,
            onOpenRecent = onOpenRecent,
            modifier = modifier
        )
    }

    if (showSettings) {
        SettingsDialog(
            themeOption = themeOption,
            onThemeChange = onThemeChange,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            applySystemPadding = applySystemPadding,
            onSystemPaddingChange = onSystemPaddingChange,
            recentLimit = recentLimit,
            onRecentLimitChange = onRecentLimitChange,
            onClearRecent = onClearRecent,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun SettingsDialog(
    themeOption: ThemeOption,
    onThemeChange: (ThemeOption) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    applySystemPadding: Boolean,
    onSystemPaddingChange: (Boolean) -> Unit,
    recentLimit: Int,
    onRecentLimitChange: (Int) -> Unit,
    onClearRecent: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppearanceSelector(
                    selected = themeMode,
                    onSelect = onThemeModeChange
                )
                ThemeSelector(
                    selected = themeOption,
                    onSelect = {
                        onThemeChange(it)
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Safe area padding",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Pad around status/nav bars to avoid overlap",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = applySystemPadding,
                        onCheckedChange = onSystemPaddingChange
                    )
                }
                RecentListSettings(
                    currentLimit = recentLimit,
                    onLimitChange = onRecentLimitChange,
                    onClearRecent = onClearRecent
                )
            }
        }
    )
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(12.dp))
        Text("Loading schedule…")
    }
}

@Composable
private fun SetupState(
    onChooseFile: () -> Unit,
    onUseSharedLink: () -> Unit,
    onPasteJson: () -> Unit,
    onCopyInstructions: () -> Unit,
    onCopySample: (String) -> Unit,
    onApplySampleSelection: (MenuSelection) -> Unit,
    onDismissSamplePrompt: () -> Unit,
    onClearMenu: () -> Unit,
    onViewCurrent: () -> Unit,
    onReload: () -> Unit,
    onFetchRemote: () -> Unit,
    onShareCurrentLocal: () -> Unit,
    onRenameCurrent: () -> Unit,
    currentSelectionLabel: String?,
    sourceLabel: String,
    sourceType: MenuSelectionType?,
    remoteUrl: String?,
    remoteStatus: RemoteStatusUi?,
    message: SetupMessage?,
    sampleCopyPrompt: SampleCopyPrompt?,
    onOpenSettings: () -> Unit,
    recentRotas: List<RecentRota>,
    recentLimit: Int,
    onOpenRecent: (RecentRota) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sampleFiles = remember(context) {
        context.assets.list("sample_rotas")?.toList()?.filter { it.endsWith(".json") }?.sorted() ?: emptyList()
    }
    var showInstructions by remember { mutableStateOf(false) }

    sampleCopyPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = onDismissSamplePrompt,
            confirmButton = {
                TextButton(
                    onClick = {
                        val selection = prompt.pendingSelection
                        if (selection != null) {
                            onApplySampleSelection(selection)
                            onDismissSamplePrompt()
                        } else {
                            onDismissSamplePrompt()
                            onChooseFile()
                        }
                    }
                ) { Text("Открыть") }
            },
            dismissButton = {
                TextButton(onClick = onDismissSamplePrompt) { Text("Позже") }
            },
            title = { Text("Пример сохранён") },
            text = { Text("Открыть файл: ${prompt.locationHint}?") }
        )
    }

    if (showInstructions) {
        InstructionsDialog(
            sampleFiles = sampleFiles,
            onCopyHelperPrompt = onCopyInstructions,
            onCopySample = onCopySample,
            onDismiss = { showInstructions = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "SchoolTime",
                modifier = Modifier.size(64.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "SCHOOLTIME",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Твоё расписание",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Учёба — без путаницы.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "НАЧАТЬ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Добавь расписание",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Загрузи JSON-файл, вставь данные вручную или добавь ссылку. После импорта расписание будет доступно офлайн.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onChooseFile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Импортировать файл")
                }
                OutlinedActionButton(
                    label = "Вставить JSON",
                    onClick = onPasteJson
                )
                OutlinedActionButton(
                    label = "Добавить ссылку",
                    onClick = onUseSharedLink
                )
            }
        }

        currentSelectionLabel?.let { label ->
            val cardInteraction = remember { MutableInteractionSource() }
            val (statusText, statusColor) = buildRemoteStatusDisplay(remoteStatus, sourceType)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onViewCurrent
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "УЖЕ ДОБАВЛЕНО",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(statusText, style = MaterialTheme.typography.bodySmall, color = statusColor)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (sourceType == MenuSelectionType.REMOTE_LINK && !remoteUrl.isNullOrBlank()) {
                            ShareCopyButtons(url = remoteUrl)
                        }
                        if (sourceType == MenuSelectionType.LOCAL_FILE) {
                            IconButton(onClick = onShareCurrentLocal) {
                                Icon(Icons.Filled.Share, contentDescription = "Поделиться файлом")
                            }
                        }
                        IconButton(onClick = onRenameCurrent) {
                            Icon(Icons.Filled.Edit, contentDescription = "Переименовать")
                        }
                        IconButton(onClick = onReload) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
                        }
                        if (sourceType == MenuSelectionType.REMOTE_LINK) {
                            TextButton(onClick = onFetchRemote) { Text("Загрузить") }
                        }
                        TextButton(onClick = onClearMenu) { Text("Убрать") }
                    }
                    Text(
                        "Нажми, чтобы открыть расписание",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (recentRotas.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Недавно открытые", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                RecentRotasList(
                    recentRotas = recentRotas,
                    limit = recentLimit,
                    onOpenRecent = onOpenRecent
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Нужен пример или помощь?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Открой образец расписания или скопируй инструкцию для AI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedActionButton(
                    label = "Примеры и инструкция",
                    onClick = { showInstructions = true }
                )
            }
        }

        message?.let {
            val color = if (it.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Card(
                colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = it.text,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }

        TextButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Настройки")
        }
        TipJarLinks()
        LegalLinks()
    }
}

@Composable
private fun OutlinedActionButton(
    label: String,
    onClick: () -> Unit
) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label)
    }
}

@Composable
private fun RecentRotasList(
    recentRotas: List<RecentRota>,
    limit: Int,
    onOpenRecent: (RecentRota) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Recently opened (last $limit)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
            )
        }
        items(recentRotas) { recent ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenRecent(recent) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = recent.displayName?.takeIf { it.isNotBlank() }
                            ?: deriveRecentLabel(recent),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = deriveRecentSubtitle(recent),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (recent.type == MenuSelectionType.REMOTE_LINK) "Shared link" else "Local file",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (recent.type == MenuSelectionType.REMOTE_LINK && recent.remoteUrl != null) {
                            ShareCopyButtons(
                                url = recent.remoteUrl,
                                padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MenuContent(
    state: MenuUiState,
    onReload: () -> Unit,
    onFetchRemote: () -> Unit,
    onChooseFile: () -> Unit,
    onUseSharedLink: () -> Unit,
    onCopyInstructions: () -> Unit,
    onShareCurrentLocal: () -> Unit,
    onBackToSetup: () -> Unit,
    onRenameCurrent: () -> Unit,
    onSelectWeek: (String) -> Unit,
    onClearWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appTitle = state.selectedSourceLabel
        .takeUnless { it.isNullOrBlank() || it == "No schedule selected" }
        ?: state.rotaName.takeUnless { it.isBlank() }
        ?: "SchoolTime"
    val week = state.weekMenus.firstOrNull()
    val locale = LocalLocale.current.platformLocale
    val today = LocalDate.now()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("SCHOOLTIME", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
            Text("Твоё расписание.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text("Всё самое важное — на одной странице", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.95f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.82f))))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(today.dayOfWeek.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                Text(today.format(DateTimeFormatter.ofPattern("d MMMM", locale)), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.ExtraBold)
                Text(appTitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ТВОЁ РАСПИСАНИЕ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                SourceControls(
                    selectedSourceLabel = state.selectedSourceLabel,
                    selectedSourceType = state.selectedSourceType,
                    remoteStatus = state.remoteStatus,
                    onUseSharedLink = onUseSharedLink,
                    onChooseFile = onChooseFile,
                    onReload = onReload,
                    onFetchRemote = onFetchRemote,
                    onShareCurrentLocal = onShareCurrentLocal,
                    showClear = state.selectedSourceLabel != "No schedule selected",
                    onClearMenu = onBackToSetup,
                    onRenameCurrent = onRenameCurrent,
                    onOpenSettings = null
                )
            }
        }

        state.setupMessage?.let { message ->
            Card(
                colors = CardDefaults.cardColors(containerColor = if (message.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(message.text, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall, color = if (message.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        Text("Неделя", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        if (week == null || week.days.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Пока нет расписания", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Загрузи файл расписания, чтобы здесь появились уроки.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            week.days.forEach { day ->
                val isToday = day.date == today
                val dayName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase() }
                val menu = day.menu
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.075f) else MaterialTheme.colorScheme.surface),
                    border = BorderStroke(if (isToday) 1.5.dp else 1.dp, if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(dayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(day.date.format(DateTimeFormatter.ofPattern("d MMMM", locale)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isToday) {
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(50)) {
                                    Text("СЕГОДНЯ", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (menu == null || menu.slots.isEmpty()) {
                            Text("Уроков нет", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            menu.slots.forEach { slot -> SlotRow(slot) }
                        }
                        menu?.notes?.forEach { note -> Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary) }
                    }
                }
            }
        }

        if (state.globalNotes.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Заметки", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    state.globalNotes.forEach { note -> Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        TextButton(onClick = onCopyInstructions, modifier = Modifier.fillMaxWidth()) { Text("Инструкция для AI") }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SourceControls(
    selectedSourceLabel: String,
    selectedSourceType: MenuSelectionType?,
    remoteStatus: RemoteStatusUi?,
    onUseSharedLink: () -> Unit,
    onChooseFile: () -> Unit,
    onReload: () -> Unit,
    onFetchRemote: () -> Unit,
    onShareCurrentLocal: () -> Unit,
    showClear: Boolean,
    onClearMenu: () -> Unit,
    onRenameCurrent: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?
) {
    val isLoadedView = onOpenSettings == null
    val refreshPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    val compactButtonHeight = Modifier.heightIn(min = 32.dp)
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(
            text = "Schedule source: $selectedSourceLabel",
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoadedView) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedSourceType == MenuSelectionType.REMOTE_LINK) {
                        val (message, color) = buildRemoteStatusDisplay(remoteStatus, selectedSourceType)
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        onRenameCurrent?.let { rename ->
                            IconButton(
                                onClick = rename,
                                modifier = compactButtonHeight.then(Modifier.size(32.dp))
                            ) {
                                Icon(imageVector = Icons.Filled.Edit, contentDescription = "Rename")
                            }
                        }
                        IconButton(
                            onClick = onReload,
                            modifier = compactButtonHeight.then(Modifier.size(32.dp))
                        ) {
                            Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Reload local copy")
                        }
                        if (selectedSourceType == MenuSelectionType.REMOTE_LINK) {
                            TextButton(
                                onClick = onFetchRemote,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = compactButtonHeight
                            ) {
                                Text("Fetch", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (selectedSourceType == MenuSelectionType.LOCAL_FILE) {
                            IconButton(
                                onClick = onShareCurrentLocal,
                                modifier = compactButtonHeight.then(Modifier.size(32.dp))
                            ) {
                                Icon(imageVector = Icons.Filled.Share, contentDescription = "Share schedule file")
                            }
                        }
                        if (showClear) {
                            TextButton(
                                onClick = onClearMenu,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = compactButtonHeight
                            ) {
                                Text("Menu", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = onChooseFile,
                    contentPadding = refreshPadding,
                    modifier = Modifier.heightIn(min = 36.dp)
                ) { Text("Load schedule file") }
                Button(
                    onClick = onUseSharedLink,
                    contentPadding = refreshPadding,
                    modifier = Modifier.heightIn(min = 36.dp)
                ) { Text("Use shared link") }
                Spacer(modifier = Modifier.weight(1f))
                if (showClear) {
                    TextButton(
                        onClick = onClearMenu,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 28.dp)
                    ) {
                        Text("Menu")
                    }
                }
                TextButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 28.dp)
                ) {
                    Text("Settings", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (!isLoadedView && selectedSourceType == MenuSelectionType.REMOTE_LINK) {
            RemoteStatusInfo(
                status = remoteStatus,
                onReload = onReload,
                onFetchRemote = onFetchRemote,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RemoteStatusInfo(
    status: RemoteStatusUi?,
    onReload: () -> Unit,
    onFetchRemote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (message, color) = when {
        status == null -> "Shared link ready. Fetch to pull latest." to MaterialTheme.colorScheme.primary
        status.isUsingCache -> "Using cached link from ${formatLastSynced(status.lastSyncedEpochMillis)}." to MaterialTheme.colorScheme.tertiary
        else -> "Last synced ${formatLastSynced(status.lastSyncedEpochMillis)}." to MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // URL/extra info omitted to keep height minimal
        }
        TextButton(
            onClick = onReload,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 28.dp)
        ) {
            Text("Reload")
        }
        TextButton(
            onClick = onFetchRemote,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 28.dp)
        ) {
            Text("Fetch")
        }
    }
}

@Composable
private fun SharedLinkDialog(
    initialValue: String,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var url by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(url)
                }
            ) { Text("Save link") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text("Use shared link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Paste a GitHub Gist link (page or raw) or any HTTPS URL that returns JSON. We'll fetch it, mirror the file into Downloads/SchoolTime, and keep it available offline.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Shared schedule link") },
                    singleLine = true,
                    placeholder = { Text("https://gist.githubusercontent.com/.../raw/schedule.json") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

@Composable
private fun PasteJsonDialog(
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var rawJson by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(rawJson)
                }
            ) { Text("Save schedule") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text("Paste JSON") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Paste a complete SchoolTime schema JSON object. SchoolTime will validate it and save it as a local schedule.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Schedule JSON") },
                    placeholder = { Text("{ \"schema_version\": \"1.0\", ... }") },
                    minLines = 8,
                    maxLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp)
                )
            }
        }
    )
}

@Composable
private fun formatLastSynced(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", LocalLocale.current.platformLocale)
    return formatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
}

@Composable
private fun InfoCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(imageVector = Icons.Filled.Info, contentDescription = null)
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun buildRemoteStatusDisplay(
    remoteStatus: RemoteStatusUi?,
    sourceType: MenuSelectionType?
): Pair<String, Color> {
    return when {
        sourceType != MenuSelectionType.REMOTE_LINK -> "Local file loaded" to MaterialTheme.colorScheme.primary
        remoteStatus == null -> "Shared link ready. Fetch to pull latest." to MaterialTheme.colorScheme.primary
        remoteStatus.isUsingCache -> "Cached from ${formatLastSynced(remoteStatus.lastSyncedEpochMillis)}." to MaterialTheme.colorScheme.tertiary
        else -> "Last synced ${formatLastSynced(remoteStatus.lastSyncedEpochMillis)}." to MaterialTheme.colorScheme.primary
    }
}

@Composable
private fun ShareCopyButtons(
    url: String,
    padding: PaddingValues = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
) {
    val clipboard = LocalClipboard.current.nativeClipboardManager
    val context = LocalContext.current
    IconButton(
        onClick = { shareLink(context, url) },
        modifier = Modifier
            .size(32.dp)
            .padding(padding)
    ) {
        Icon(imageVector = Icons.Filled.Share, contentDescription = "Share link")
    }
    IconButton(
        onClick = { clipboard.setPrimaryClip(ClipData.newPlainText("plain text", url)) },
        modifier = Modifier
            .size(32.dp)
            .padding(padding)
    ) {
        Icon(imageVector = Icons.Filled.ContentCopy, contentDescription = "Copy link")
    }
}

private fun shareLink(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
    }
    context.startActivity(Intent.createChooser(intent, "Share schedule link"))
}

@Composable
private fun RecentListSettings(
    currentLimit: Int,
    onLimitChange: (Int) -> Unit,
    onClearRecent: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Recent schedules",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LimitChip(label = "Last 5", value = 5, current = currentLimit, onSelect = onLimitChange)
            LimitChip(label = "Last 10", value = 10, current = currentLimit, onSelect = onLimitChange)
        }
        TextButton(
            onClick = onClearRecent,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text("Clear recent list")
        }
    }
}

@Composable
private fun ThemeSelector(
    selected: ThemeOption,
    onSelect: (ThemeOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Theme",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            ThemeChip(label = "Forest", option = ThemeOption.FOREST, selected = selected, onSelect = onSelect)
            ThemeChip(label = "Sunset", option = ThemeOption.SUNSET, selected = selected, onSelect = onSelect)
            ThemeChip(label = "Ocean", option = ThemeOption.OCEAN, selected = selected, onSelect = onSelect)
            ThemeChip(label = "Blossom", option = ThemeOption.BLOSSOM, selected = selected, onSelect = onSelect)
            ThemeChip(label = "Midnight", option = ThemeOption.MIDNIGHT, selected = selected, onSelect = onSelect)
            ThemeChip(label = "Sand", option = ThemeOption.SAND, selected = selected, onSelect = onSelect)
        }
    }
}

@Composable
private fun AppearanceSelector(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip(label = "System", mode = ThemeMode.SYSTEM, selected = selected, onSelect = onSelect)
            ModeChip(label = "Light", mode = ThemeMode.LIGHT, selected = selected, onSelect = onSelect)
            ModeChip(label = "Dark", mode = ThemeMode.DARK, selected = selected, onSelect = onSelect)
        }
    }
}

@Composable
private fun ThemeChip(
    label: String,
    option: ThemeOption,
    selected: ThemeOption,
    onSelect: (ThemeOption) -> Unit
) {
    FilterChip(
        selected = selected == option,
        onClick = { onSelect(option) },
        label = { Text(label) },
        leadingIcon = if (selected == option) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
        } else null
    )
}

@Composable
private fun ModeChip(
    label: String,
    mode: ThemeMode,
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    FilterChip(
        selected = selected == mode,
        onClick = { onSelect(mode) },
        label = { Text(label) },
        leadingIcon = if (selected == mode) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
        } else null
    )
}

@Composable
private fun LimitChip(
    label: String,
    value: Int,
    current: Int,
    onSelect: (Int) -> Unit
) {
    FilterChip(
        selected = current == value,
        onClick = { onSelect(value) },
        label = { Text(label) },
        leadingIcon = if (current == value) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
        } else null
    )
}

@Composable
private fun NotesColumn(title: String, notes: List<String>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            notes.forEach { note ->
                Text("• $note", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun InstructionsDialog(
    sampleFiles: List<String>,
    onCopyHelperPrompt: () -> Unit,
    onCopySample: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showSchema by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val quickStartRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
        title = { Text("Get a schedule file") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Quick start instructions below",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            quickStartRequester.bringIntoView()
                        }
                    },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text("Jump to Quick Start")
                }
                Text("This app can help you build a schedule or weekly schedule.")
                Text("I originally wrote it to display a weekly school dinner menu, but realised it’s useful for many schedules such as:")
                val examples = listOf(
                    "Garbage collection days.",
                    "Work shifts.",
                    "Seasonal events.",
                    "One time team production schedule timelines."
                )
                examples.forEach { example ->
                    Text("- $example")
                }
                Text("The schedule schema (a JSON structure) can be created by hand, but it’s much faster and easier to ask an AI to build it for you. Copy the helper prompt below, paste it into your favorite AI (ChatGPT, Gemini etc), then follow its instructions—I’ve tested this with photos, text docs, and simple chats.")
                Text("At the end of the conversation the AI will provide text output (the schedule file contents). You can paste that JSON straight into SchoolTime, or save it as a file if you want an external copy.")
                Text("If you save a file, you can load it in the app, share it with others, or post it to a website and share the link (I recommend GitHub Gist).")
                Text("The \"Copy Prompt\" button remains available even after you’ve loaded a schedule. Use it any time you want AI to tweak an existing file: paste the current schedule file contents into the AI prompt, describe the changes you want, and repeat as needed.")
                Text("Please double-check any schedule details an AI generates—AI can get things wrong. If something looks off, ask the AI to fix it, save the updated file (keep the same name), and then tap Reload or Fetch in SchoolTime.")
                Text(
                    text = "NOTE: Alone, SchoolTime is private and offline, It is your choice to use an AI to help build a schedule file, it is also your choice how you share the file to others. This app collects no data.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text("RECOMMENDATION: Add the SchoolTime widget! so you can instantly see what is upcoming, no need to open the app.")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(quickStartRequester),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Quick Start Instructions.",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("1) Tap \"Copy helper prompt\" below.")
                    Button(onClick = onCopyHelperPrompt, modifier = Modifier.fillMaxWidth()) {
                        Text("Copy helper prompt")
                    }
                    Text("2) Open your favourite AI and paste the prompt into it.")
                    Text("3) Follow the AI’s instructions to build your schedule file.")
                    Text("4) Copy the JSON output.")
                    Text("5) Open SchoolTime again and tap \"Paste JSON\", or save it to Downloads and load it as a file.")
                    TextButton(onClick = { showSchema = !showSchema }) {
                        Text(if (showSchema) "Hide JSON schema" else "Show JSON schema")
                    }
                    if (showSchema) {
                        FormatInfoCard()
                    }
                }
                if (sampleFiles.isNotEmpty()) {
                    Text("Want to see the app in action or tweak a schedule by hand? Copy one of these sample files to your Downloads folder, then load it in SchoolTime.")
                    Text(
                        text = "Sample Files:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    sampleFiles.forEach { name ->
                        val display = when (name) {
                            "Simple_School_Menu_Infinite.json" -> "Simple School Menu"
                            "Nurse_Night_Shift_Infinite.json" -> "Nurse Night Shift"
                            else -> name.removeSuffix(".json").replace('_', ' ').replace('-', ' ')
                        }
                        Button(
                            onClick = { onCopySample(name) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Copy $display")
                        }
                    }
                    Text(
                        text = "Samples are copied into Downloads/SchoolTime. You can load them immediately or tap \"Load schedule file\" later to select them manually.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    )
}

@Composable
private fun FormatInfoCard() {
    val exampleJson = """
        {
          "schema_version": "1.0",
          "school_name": "My School",
          "notes": ["Bring sports kit on Wednesday"],
          "days": {
            "monday": {
              "slots": [
                { "label": "1", "subject": "Mathematics", "start_time": "08:30", "end_time": "09:15", "room": "204" },
                { "label": "2", "subject": "Russian", "start_time": "09:25", "end_time": "10:10" },
                { "label": "3", "subject": "History", "start_time": "10:25", "end_time": "11:10" }
              ]
            },
            "tuesday": {
              "slots": [
                { "label": "1", "subject": "English", "start_time": "08:30", "end_time": "09:15" },
                { "label": "2", "subject": "Physics", "start_time": "09:25", "end_time": "10:10" }
              ]
            },
            "wednesday": { "slots": [] },
            "thursday": { "slots": [] },
            "friday": { "slots": [] }
          }
        }
    """.trimIndent()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("What the schedule file looks like", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            SelectionContainer {
                Text(
                    text = exampleJson,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = "Save the file exactly as shown (tech folks call it JSON) and load it with the button above.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun MenuCard(
    title: String,
    menu: DayResult,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = null,
    showWeekMetadata: Boolean = true
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PaddingValues(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            DayDetails(menu = menu, showWeekMetadata = showWeekMetadata)
        }
    }
}

@Composable
private fun DayDetails(
    menu: DayResult,
    showWeekMetadata: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
    menu.specialEvents.forEach { SpecialEventBanner(text = it) }

        if (menu.isClosed) {
            Text(
                text = "Closed",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
            menu.closedReason?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            menu.closedReason?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            if (menu.slots.isNotEmpty()) {
                menu.slots.forEach { slot -> SlotRow(slot) }
            } else {
                Text("No schedule slots recorded.", style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (menu.notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Notes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                menu.notes.forEach { note ->
                    Text("• $note", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (showWeekMetadata) {
            val metadata = buildList {
                add(formatSource(menu.source))
            }
            if (metadata.isNotEmpty()) {
                Text(
                    text = metadata.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SpecialEventBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.primary
    val fillColor = borderColor.copy(alpha = 0.08f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val strokeWidth = 2.dp.toPx()
                val cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                drawRoundRect(
                    color = fillColor,
                    cornerRadius = cornerRadius
                )
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = cornerRadius,
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                )
            }
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SlotRow(slot: SlotEntry, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.width(66.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(slot.startTime, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(slot.endTime, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${slot.label}. ${slot.text}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                val details = buildList {
                    slot.room?.takeIf { it.isNotBlank() }?.let { add("Кабинет $it") }
                    slot.teacher?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
                if (details.isNotEmpty()) {
                    Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (slot.tags.isNotEmpty()) {
                    Text(slot.tags.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

private fun formatSource(source: DayDataSource): String =
    when (source) {
        DayDataSource.WEEKLY -> "Weekly timetable"
    }

private fun deriveRecentLabel(recent: RecentRota): String =
    when (recent.type) {
        MenuSelectionType.REMOTE_LINK -> {
            recent.displayName?.takeIf { it.isNotBlank() }
                ?: recent.remoteUrl?.takeIf { it.isNotBlank() }
                ?: hostOrLast(recent.reference)
        }
        MenuSelectionType.LOCAL_FILE -> {
            recent.displayName?.takeIf { it.isNotBlank() }
                ?: runCatching { Uri.parse(recent.reference).lastPathSegment }.getOrNull()
                ?: "Local file"
        }
    }

private fun deriveRecentSubtitle(recent: RecentRota): String =
    when (recent.type) {
        MenuSelectionType.REMOTE_LINK -> recent.remoteUrl?.takeIf { it.isNotBlank() } ?: recent.reference
        MenuSelectionType.LOCAL_FILE -> runCatching { Uri.parse(recent.reference).path?.substringAfterLast('/') }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: recent.reference
    }

private fun hostOrLast(value: String): String {
    val parsed = runCatching { Uri.parse(value) }.getOrNull()
    val host = parsed?.host?.takeIf { it.isNotBlank() }
    val last = parsed?.lastPathSegment?.takeIf { it.isNotBlank() }
    return when {
        host != null && last != null && host != last -> "$host/$last"
        host != null -> host
        else -> value
    }
}

@Composable
private fun TipJarLinks(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val onOpenLink: (String) -> Unit = remember(uriHandler) {
        { url ->
            runCatching { uriHandler.openUri(url) }
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "One-person spare-time project; a tip tells me it helped.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        TipJarTextButton(label = "Tip via Ko-fi", onClick = { onOpenLink("https://ko-fi.com/U7U21NKZ0Z") })
    }
}

@Composable
private fun TipJarTextButton(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseWeeksSection(
    weekMenus: List<WeekMenu>,
    selectedWeekMenu: WeekMenu?,
    onSelectWeek: (String) -> Unit,
    onClearWeek: () -> Unit,
    bringIntoViewRequester: BringIntoViewRequester? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Weekly timetable",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        weekMenus.forEach { week ->
            Button(onClick = { onSelectWeek(week.id) }) {
                Text(week.title)
            }
        }
        selectedWeekMenu?.let { week ->
            val cardModifier = bringIntoViewRequester?.let { Modifier.bringIntoViewRequester(it) } ?: Modifier
            WeekMenuCard(week, modifier = cardModifier)
            TextButton(onClick = onClearWeek) { Text("Clear selection") }
        }
    }
}

@Composable
private fun LegalLinks(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val onOpenLink: (String) -> Unit = remember(uriHandler) {
        { url ->
            runCatching { uriHandler.openUri(url) }
        }
    }
    val appSiteUrl = "https://anicetuscer.github.io/roto/"
    TextButton(
        onClick = { onOpenLink(appSiteUrl) },
        modifier = modifier
    ) {
        Text(
            text = "Privacy & legal information",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun WeekMenuCard(weekMenu: WeekMenu, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = weekMenu.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            val today = LocalDate.now()
            val tomorrow = today.plusDays(1)
            val locale = LocalLocale.current.platformLocale
            weekMenu.days.forEachIndexed { index, day ->
                val headerText = day.menu?.formattedDate ?: run {
                    val dayName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                    "$dayName · ${day.date}"
                }
                val (containerColor, contentColor, borderColor) = when (day.date) {
                    today -> Triple(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer,
                        MaterialTheme.colorScheme.tertiary
                    )
                    tomorrow -> Triple(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                        MaterialTheme.colorScheme.secondary
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.colorScheme.outline
                    )
                }
                day.menu?.let {
                    MenuCard(
                        title = headerText,
                        menu = it,
                        containerColor = containerColor,
                        contentColor = contentColor,
                        borderColor = borderColor,
                        showWeekMetadata = false
                    )
                } ?: Card(
                    colors = CardDefaults.cardColors(
                        containerColor = containerColor,
                        contentColor = contentColor
                    ),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("No lessons on this day.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (index != weekMenu.days.lastIndex) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

private fun friendlyDate(result: DayResult): String = result.formattedDate
