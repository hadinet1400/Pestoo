package ir.pestoo.myket.ui.screens

import android.content.Intent
import android.content.IntentSender
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import ir.pestoo.myket.R
import ir.pestoo.myket.data.FileKind
import ir.pestoo.myket.data.Jalali
import ir.pestoo.myket.data.Scope
import ir.pestoo.myket.data.SortKey
import ir.pestoo.myket.data.VaultFile
import ir.pestoo.myket.data.VaultFolder
import ir.pestoo.myket.data.VaultQuery
import ir.pestoo.myket.data.detectKind
import ir.pestoo.myket.data.folderChildren
import ir.pestoo.myket.data.folderPath
import ir.pestoo.myket.data.formatBytes
import ir.pestoo.myket.data.queryFiles
import ir.pestoo.myket.i18n.AppLocale
import ir.pestoo.myket.ui.FilterChip
import ir.pestoo.myket.ui.LocalStrings
import ir.pestoo.myket.ui.ModalSheet
import ir.pestoo.myket.ui.NoticeBox
import ir.pestoo.myket.ui.PrimaryButton
import ir.pestoo.myket.ui.SecondaryButton
import ir.pestoo.myket.ui.SheetHandle
import ir.pestoo.myket.ui.TextButtonRow
import ir.pestoo.myket.ui.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Switch
import androidx.compose.foundation.combinedClickable

private fun iconFor(kind: FileKind): Int = when (kind) {
    FileKind.IMAGE -> R.drawable.ic_image
    FileKind.VIDEO -> R.drawable.ic_video
    FileKind.AUDIO -> R.drawable.ic_audio
    FileKind.DOCUMENT -> R.drawable.ic_document
    FileKind.ARCHIVE -> R.drawable.ic_archive
    FileKind.OTHER -> R.drawable.ic_file
}

private val FA_MONTHS = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)

/** Persian users see a Solar Hijri date; everyone else gets a Gregorian one. */
private fun formatDate(millis: Long, locale: AppLocale): String {
    if (locale != AppLocale.FA) {
        return SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(millis))
    }
    val calendar = Calendar.getInstance().apply { timeInMillis = millis }
    val jalali = Jalali.fromGregorian(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH),
    )
    return "${toFa(jalali.day)} ${FA_MONTHS[jalali.month - 1]} ${toFa(jalali.year)}"
}

private fun toFa(value: Int): String = buildString {
    for (character in value.toString()) {
        append(if (character in '0'..'9') '۰' + (character - '0') else character)
    }
}

@Composable
fun VaultScreen(
    vm: VaultViewModel,
    onLock: () -> Unit,
    onSettings: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var detail by remember { mutableStateOf<VaultFile?>(null) }
    var newFolderOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(true) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var transferFor by remember { mutableStateOf<VaultFile?>(null) }
    var importOpen by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var moreOpen by remember { mutableStateOf(false) }
    var actionFor by remember { mutableStateOf<VaultFile?>(null) }
    var importOutcome by remember { mutableStateOf<ImportOutcome?>(null) }

    // Deleting the user's own photos must go through the OS dialog. The picked
    // URIs are DocumentsProvider URIs, so they must be mapped back to MediaStore
    // ids first — passing them straight to createDeleteRequest is what made the
    // confirmation dialog silently never appear.
    var pendingDeleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val deleteRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        vm.endExternalIntent()
        val deleted = result.resultCode == android.app.Activity.RESULT_OK
        pendingDeleteCallback?.invoke(deleted)
        pendingDeleteCallback = null
    }

    /** Maps a picked or shared URI to the MediaStore entry that can be deleted. */
    fun mediaUriOf(uri: Uri): Uri? {
        // getMediaUri only exists from Android 10; older versions are handled
        // with the manual instruction instead of a crash.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            if (uri.authority?.startsWith("media") == true) uri
            else MediaStore.getMediaUri(context, uri)
        }.getOrNull()
    }

    fun requestOriginalDelete(uris: List<Uri>, onResult: (Boolean) -> Unit) {
        if (uris.isEmpty()) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // Before Android 11 there is no system delete request to show.
            onResult(false)
            return
        }
        val mediaUris = uris.mapNotNull(::mediaUriOf)
        if (mediaUris.isEmpty()) {
            onResult(false)
            return
        }
        runCatching {
            val pending: IntentSender =
                MediaStore.createDeleteRequest(context.contentResolver, mediaUris).intentSender
            pendingDeleteCallback = onResult
            vm.beginExternalIntent()
            deleteRequest.launch(IntentSenderRequest.Builder(pending).build())
        }.onFailure {
            pendingDeleteCallback = null
            onResult(false)
        }
    }

    /**
     * Tells the user exactly what happened to their originals after an import.
     *
     * This used to be invisible: the setting was off by default and lived in a
     * sheet, so most people never learned that Pestoo can remove the gallery
     * copy — which is the whole point of a private vault.
     */
    fun afterImport(imported: List<Uri>, originals: List<Uri>) {
        if (imported.isEmpty()) {
            // The sheet only makes sense when something arrived.
            vm.showMessage(strings.importFailed)
            return
        }
        val automatic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val deletable = if (automatic) originals.filter { mediaUriOf(it) != null } else originals
        when {
            deletable.isEmpty() ->
                importOutcome = ImportOutcome(imported.size, emptyList(), false, null)

            // No system delete request on this Android version: say so plainly
            // instead of offering a button that cannot work.
            !automatic ->
                importOutcome = ImportOutcome(imported.size, deletable, true, false, manual = true)

            vm.deleteOriginals -> {
                importOutcome = ImportOutcome(imported.size, deletable, true, null)
                requestOriginalDelete(deletable) { deleted ->
                    importOutcome = importOutcome?.copy(deleted = deleted)
                    if (deleted) vm.showMessage(strings.deleteOriginalDone)
                }
            }

            else -> importOutcome = ImportOutcome(imported.size, deletable, false, null)
        }
    }

    /** Deletes the originals of the last import and reports the OS result. */
    fun deleteOriginalsNow(uris: List<Uri>) {
        importOutcome = importOutcome?.copy(deleteRequested = true, deleted = null)
        requestOriginalDelete(uris) { deleted ->
            importOutcome = importOutcome?.copy(deleted = deleted)
            if (deleted) vm.showMessage(strings.deleteOriginalDone)
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        vm.endExternalIntent()
        vm.addFiles(uris) { imported -> afterImport(imported, imported) }
    }

    // .pestoo packages are picked through the same system picker; no storage
    // permission is involved.
    val packagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        vm.endExternalIntent()
        if (uri != null) {
            pendingImportUri = uri
            importOpen = true
        }
    }

    // A package shared from a messenger opens the import sheet by itself.
    LaunchedEffect(vm.pendingImport) {
        val incoming = vm.pendingImport
        if (incoming != null) {
            pendingImportUri = incoming
            importOpen = true
            vm.consumePendingImport()
        }
    }

    // Files shared from any other app were cached while the vault was still
    // locked; now that it is open they can be encrypted into the vault.
    LaunchedEffect(vm.pendingShare) {
        val waiting = vm.pendingShare
        if (waiting.isNotEmpty()) {
            val originals = vm.consumeShareOriginals()
            vm.addFiles(vm.consumePendingShare()) { imported -> afterImport(imported, originals) }
        }
    }

    val breadcrumb = remember(vm.folders, vm.currentFolderId) {
        folderPath(vm.folders, vm.currentFolderId)
    }
    val children = remember(vm.folders, vm.currentFolderId, vm.scope, vm.search) {
        if (vm.scope == Scope.ACTIVE && vm.search.isBlank() && !vm.favoritesOnly) {
            folderChildren(vm.folders, vm.currentFolderId)
        } else {
            emptyList()
        }
    }
    val visible = remember(
        vm.files, vm.search, vm.currentFolderId, vm.kinds, vm.scope, vm.sort, vm.favoritesOnly,
    ) {
        queryFiles(
            vm.files,
            VaultQuery(
                search = vm.search,
                folderId = vm.currentFolderId,
                restrictToFolder = vm.search.isBlank() && !vm.favoritesOnly,
                kinds = vm.kinds,
                favoritesOnly = vm.favoritesOnly,
                scope = vm.scope,
                sort = vm.sort,
            ),
        )
    }

    val mediaFiles = remember(visible) {
        visible.filter {
            val kind = detectKind(it.mime, it.name)
            kind == FileKind.IMAGE || kind == FileKind.VIDEO || kind == FileKind.AUDIO
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp),
        ) {
            // ---- header ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (vm.currentFolderId != null && vm.scope == Scope.ACTIVE) {
                    IconButton(onClick = {
                        vm.openFolder(breadcrumb.getOrNull(breadcrumb.size - 2)?.id)
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            vm.scope == Scope.TRASH -> strings.trash
                            vm.favoritesOnly -> strings.favorites
                            breadcrumb.isNotEmpty() -> breadcrumb.last().name
                            else -> strings.appName
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${strings.itemsCount(visible.size)}  ·  " +
                            formatBytes(visible.sumOf { it.size }, vm.locale == AppLocale.FA),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = { gridMode = !gridMode }) {
                    Icon(
                        painter = painterResource(
                            if (gridMode) R.drawable.ic_view_list else R.drawable.ic_view_grid,
                        ),
                        contentDescription = if (gridMode) strings.viewList else strings.viewGrid,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSettings) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = strings.settings,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onLock) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = strings.lockNow,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // ---- search + two compact actions ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = vm.search,
                    onValueChange = vm::updateSearch,
                    singleLine = true,
                    placeholder = { Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (vm.search.isNotEmpty()) {
                            IconButton(onClick = { vm.updateSearch("") }) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier.weight(1f),
                )
                IconSquare(
                    icon = Icons.Filled.List,
                    onClick = { filterOpen = true },
                    active = vm.kinds.isNotEmpty(),
                )
                IconSquare(
                    icon = Icons.Filled.KeyboardArrowDown,
                    onClick = { sortOpen = true },
                    active = vm.sort != SortKey.DATE,
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---- three scopes only; every other action lives in the ⋮ menu ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    text = strings.allFiles,
                    selected = vm.scope == Scope.ACTIVE && !vm.favoritesOnly,
                    onClick = {
                        vm.updateScope(Scope.ACTIVE)
                        if (vm.favoritesOnly) vm.toggleFavorites()
                    },
                )
                FilterChip(
                    text = strings.favorites,
                    selected = vm.favoritesOnly,
                    onClick = {
                        vm.updateScope(Scope.ACTIVE)
                        vm.toggleFavorites()
                    },
                )
                FilterChip(
                    text = strings.trash,
                    selected = vm.scope == Scope.TRASH,
                    onClick = { vm.updateScope(Scope.TRASH) },
                )
                Spacer(Modifier.weight(1f))
                IconSquare(
                    icon = Icons.Filled.MoreVert,
                    onClick = { moreOpen = true },
                    active = vm.deleteOriginals || vm.kinds.isNotEmpty(),
                )
            }

            if (children.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    items(children, key = { it.id }) { folder ->
                        FolderCard(folder = folder, onClick = { vm.openFolder(folder.id) })
                    }
                }
            }

            // A quiet reminder that the gallery copies are still there. Shown
            // only when the setting is off, so the normal case stays calm.
            if (!vm.deleteOriginals) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.10f))
                        .clickable { vm.updateDeleteOriginals(true) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.deleteOriginalsBanner,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = strings.deleteOriginalsEnable,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (visible.isEmpty()) {
                EmptyState(
                    iconRes = when {
                        vm.scope == Scope.TRASH -> R.drawable.ic_archive
                        vm.search.isNotBlank() -> R.drawable.ic_file
                        else -> R.drawable.ic_folder
                    },
                    title = when {
                        vm.scope == Scope.TRASH -> strings.emptyTrash
                        vm.search.isNotBlank() -> strings.emptySearch
                        else -> strings.emptyTitle
                    },
                    body = if (vm.scope == Scope.ACTIVE && vm.search.isBlank()) strings.emptyBody else null,
                    modifier = Modifier.weight(1f),
                )
            } else if (gridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 108.dp),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 96.dp, top = 2.dp),
                ) {
                    items(visible, key = { it.id }) { file ->
                        FileTile(
                            vm = vm,
                            file = file,
                            locale = vm.locale,
                            onLongClick = { actionFor = file },
                            onClick = {
                                val index = mediaFiles.indexOfFirst { it.id == file.id }
                                if (index >= 0) viewerIndex = index else detail = file
                            },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 96.dp, top = 2.dp),
                ) {
                    items(visible, key = { it.id }) { file ->
                        FileRow(
                            file = file,
                            locale = vm.locale,
                            onLongClick = { actionFor = file },
                            onClick = {
                                val index = mediaFiles.indexOfFirst { it.id == file.id }
                                if (index >= 0) viewerIndex = index else detail = file
                            },
                        )
                    }
                }
            }
        }

        if (vm.scope == Scope.ACTIVE) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .size(58.dp)
                    .clip(CircleShape)
                    .clickable {
                        vm.beginExternalIntent()
                        picker.launch(arrayOf("*/*"))
                    },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addFiles)
                }
            }
        }

        if (newFolderOpen) {
            NewFolderSheet(
                onDismiss = { newFolderOpen = false },
                onCreate = { name -> vm.createFolder(name) { ok -> if (ok) newFolderOpen = false } },
            )
        }

        if (sortOpen) {
            ModalSheet(onDismiss = { sortOpen = false }) {
                SheetHandle()
                Text(strings.sortBy, style = MaterialTheme.typography.headlineSmall)
                SortKey.entries.forEach { key ->
                    val label = when (key) {
                        SortKey.NAME -> strings.sortName
                        SortKey.SIZE -> strings.sortSize
                        SortKey.DATE -> strings.sortDate
                    }
                    SecondaryButton(
                        text = if (vm.sort == key) "✓  $label" else label,
                        onClick = {
                            vm.updateSort(key)
                            sortOpen = false
                        },
                    )
                }
            }
        }

        if (filterOpen) {
            FilterSheet(
                vm = vm,
                deleteOriginals = vm.deleteOriginals,
                onToggleMove = { vm.updateDeleteOriginals(!vm.deleteOriginals) },
                onDismiss = { filterOpen = false },
            )
        }

        viewerIndex?.let { index ->
            MediaViewer(
                vm = vm,
                files = mediaFiles,
                startIndex = index,
                onClose = { viewerIndex = null },
                onShowDetails = { file -> detail = file },
            )
        }

        detail?.let { file ->
            FileDetailSheet(
                vm = vm,
                file = file,
                folders = vm.folders,
                onTransfer = { transferFor = file },
                onDismiss = { detail = null },
            )
        }

        actionFor?.let { file ->
            FileActionSheet(
                vm = vm,
                file = file,
                mediaFiles = mediaFiles,
                onOpen = { index -> viewerIndex = index },
                onDetails = { detail = file },
                onTransfer = { transferFor = file },
                onDismiss = { actionFor = null },
            )
        }

        if (moreOpen) {
            MoreActionsSheet(
                vm = vm,
                deleteOriginals = vm.deleteOriginals,
                onToggleMove = { vm.updateDeleteOriginals(!vm.deleteOriginals) },
                onNewFolder = {
                    moreOpen = false
                    newFolderOpen = true
                },
                onReceive = {
                    moreOpen = false
                    vm.beginExternalIntent()
                    packagePicker.launch(arrayOf("*/*"))
                },
                onFilter = {
                    moreOpen = false
                    filterOpen = true
                },
                onSort = {
                    moreOpen = false
                    sortOpen = true
                },
                onDismiss = { moreOpen = false },
            )
        }

        transferFor?.let { file ->
            TransferSheet(
                vm = vm,
                file = file,
                onDismiss = { transferFor = null },
            )
        }

        if (importOpen) {
            ImportSheet(
                vm = vm,
                uri = pendingImportUri,
                onDismiss = {
                    importOpen = false
                    pendingImportUri = null
                },
            )
        }

        importOutcome?.let { outcome ->
            ImportOutcomeSheet(
                outcome = outcome,
                onDeleteOriginals = { deleteOriginalsNow(outcome.originals) },
                onEnableSetting = {
                    vm.updateDeleteOriginals(true)
                    deleteOriginalsNow(outcome.originals)
                },
                onDismiss = { importOutcome = null },
            )
        }

        // Explained once, the first time the vault opens. A setting nobody
        // notices protects nobody, so it gets a plain-language prompt with the
        // safe default already selected.
        if (!vm.deleteOriginalsHintSeen) {
            DeleteOriginalsIntro(
                onChoose = { enabled ->
                    vm.updateDeleteOriginals(enabled)
                    vm.markDeleteOriginalsHintSeen()
                },
            )
        }
    }
}

/**
 * First-run explanation of the "remove originals" setting.
 *
 * Not dismissible by tapping outside: the whole point is that the user makes a
 * choice, and both choices are spelled out instead of a silent default.
 */
@Composable
private fun DeleteOriginalsIntro(onChoose: (Boolean) -> Unit) {
    val strings = LocalStrings.current

    androidx.compose.material3.AlertDialog(
        onDismissRequest = { /* the user must pick one of the two buttons */ },
        title = { Text(strings.deleteOriginalsIntroTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.deleteOriginalsIntroBody)
                Text(
                    text = strings.moveModeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onChoose(true) }) {
                Text(strings.deleteOriginalsEnable)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { onChoose(false) }) {
                Text(strings.deleteOriginalsKeep)
            }
        },
    )
}

/** What happened to the files that were just added, and to their originals. */
private data class ImportOutcome(
    val imported: Int,
    val originals: List<Uri>,
    val deleteRequested: Boolean,
    val deleted: Boolean?,
    /** True when this Android version has no automatic delete prompt. */
    val manual: Boolean = false,
)

/**
 * Says plainly what happened to the gallery copies.
 *
 * The previous build only showed a one-line toast with a count, so a user who
 * imported photos had no idea their originals were still visible in the
 * gallery. This sheet always ends with an explicit statement and, when the
 * copies are still there, a one-tap way to remove them.
 */
@Composable
private fun ImportOutcomeSheet(
    outcome: ImportOutcome,
    onDeleteOriginals: () -> Unit,
    onEnableSetting: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current

    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.importDoneTitle, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = strings.addedCount(outcome.imported),
            style = MaterialTheme.typography.bodyLarge,
        )

        when {
            outcome.originals.isEmpty() -> NoticeBox(strings.importNoOriginals)

            outcome.manual -> NoticeBox(strings.deleteOriginalManual, warning = true)

            outcome.deleteRequested && outcome.deleted == null ->
                NoticeBox(strings.importDeletePending)

            outcome.deleted == true -> NoticeBox(strings.deleteOriginalDone)

            outcome.deleteRequested && outcome.deleted == false -> {
                NoticeBox(strings.importDeleteFailed, warning = true)
                PrimaryButton(text = strings.deleteOriginals, onClick = onDeleteOriginals)
            }

            else -> {
                NoticeBox(strings.importOriginalsKept, warning = true)
                PrimaryButton(text = strings.deleteOriginals, onClick = onEnableSetting)
            }
        }

        SecondaryButton(text = strings.done, onClick = onDismiss)
    }
}

@Composable
private fun IconSquare(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    active: Boolean,
) {
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color)
    }
}

@Composable
private fun FilterSheet(
    vm: VaultViewModel,
    deleteOriginals: Boolean,
    onToggleMove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val options = listOf(
        FileKind.IMAGE to strings.filterImages,
        FileKind.VIDEO to strings.filterVideos,
        FileKind.AUDIO to strings.filterAudio,
        FileKind.DOCUMENT to strings.filterDocs,
        FileKind.ARCHIVE to strings.filterArchives,
    )
    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.filters, style = MaterialTheme.typography.headlineSmall)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (kind, label) ->
                        Box(Modifier.weight(1f)) {
                            FilterChip(
                                text = label,
                                selected = kind in vm.kinds,
                                onClick = { vm.toggleKind(kind) },
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleMove)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(strings.moveMode, style = MaterialTheme.typography.titleMedium)
                Text(
                    strings.moveModeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                if (deleteOriginals) "✓" else "—",
                color = if (deleteOriginals) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(
                text = strings.clearFilters,
                onClick = {
                    vm.clearKinds()
                    if (vm.favoritesOnly) vm.toggleFavorites()
                },
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(text = strings.save, onClick = onDismiss, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun FolderCard(folder: VaultFolder, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(112.dp)
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    file: VaultFile,
    locale: AppLocale,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val kind = detectKind(file.mime, file.name)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconFor(kind)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    // Isolated so a Persian date and a size never reorder.
                    text = "\u2066${formatBytes(file.size, locale == AppLocale.FA)}\u2069  ·  " +
                        "\u2066${formatDate(file.modifiedAt, locale)}\u2069",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (file.favorite) {
                Text("★", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun EmptyState(
    @androidx.annotation.DrawableRes iconRes: Int,
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (body != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NewFolderSheet(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf("") }
    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.newFolder, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            label = { Text(strings.folderName) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = strings.create,
                enabled = name.isNotBlank(),
                onClick = { onCreate(name) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FileDetailSheet(
    vm: VaultViewModel,
    file: VaultFile,
    folders: List<VaultFolder>,
    onTransfer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val kind = detectKind(file.mime, file.name)
    var preview by remember(file.id) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var moveOpen by remember { mutableStateOf(false) }

    LaunchedEffect(file.id) {
        if (kind == FileKind.IMAGE) {
            vm.loadPreviewBytes(file) { bytes ->
                if (bytes != null) {
                    preview = runCatching {
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }.getOrNull()
                }
            }
        }
    }

    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.detailTitle, style = MaterialTheme.typography.headlineSmall)

        preview?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
        }

        Text(
            text = file.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            DetailLine(strings.fieldType, file.mime)
            DetailLine(strings.fieldSize, formatBytes(file.size, vm.locale == AppLocale.FA))
            DetailLine(strings.fieldCreated, formatDate(file.createdAt, vm.locale))
            DetailLine(strings.fieldModified, formatDate(file.modifiedAt, vm.locale))
            DetailLine(
                strings.fieldFolder,
                folders.firstOrNull { it.id == file.folderId }?.name ?: strings.rootFolder,
            )
            DetailLine(strings.fieldStorage, strings.storageEncrypted)
        }

        if (!moveOpen) {
            SecondaryButton(
                text = strings.openWith,
                onClick = {
                    vm.prepareForOpen(file) { cached ->
                        if (cached == null) return@prepareForOpen
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                cached,
                            )
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, file.mime)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            vm.beginExternalIntent()
                            context.startActivity(Intent.createChooser(intent, null))
                        }
                    }
                },
            )
            SecondaryButton(
                text = if (file.favorite) strings.favoriteRemove else strings.favoriteAdd,
                onClick = { vm.toggleFavorite(file.id); onDismiss() },
            )
            SecondaryButton(text = strings.transfer, onClick = onTransfer)
            SecondaryButton(text = strings.moveTo, onClick = { moveOpen = true })

            if (file.deletedAt != null) {
                SecondaryButton(text = strings.restore, onClick = { vm.restoreFile(file.id); onDismiss() })
                PrimaryButton(
                    text = strings.delete,
                    danger = true,
                    onClick = { vm.purgeFile(file.id); onDismiss() },
                )
            } else {
                PrimaryButton(
                    text = strings.delete,
                    danger = true,
                    onClick = { vm.trashFile(file.id); onDismiss() },
                )
            }
            TextButtonRow(text = strings.cancel, onClick = onDismiss)
        } else {
            Text(strings.moveTo, style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = strings.rootFolder,
                    onClick = { vm.moveFile(file.id, null); onDismiss() },
                )
                folders.forEach { folder ->
                    SecondaryButton(
                        text = folder.name,
                        onClick = { vm.moveFile(file.id, folder.id); onDismiss() },
                    )
                }
            }
            TextButtonRow(text = strings.back, onClick = { moveOpen = false })
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.4f),
        )
    }
}

/** Grid cell with a real decrypted thumbnail for images and videos. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun FileTile(
    vm: VaultViewModel,
    file: VaultFile,
    locale: AppLocale,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val kind = detectKind(file.mime, file.name)
    var thumb by remember(file.id) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(file.id) {
        if (kind == FileKind.IMAGE || kind == FileKind.VIDEO) {
            vm.loadThumbnail(file) { thumb = it }
        }
    }

    Column {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val image = thumb
                if (image != null) {
                    androidx.compose.foundation.Image(
                        bitmap = image.asImageBitmap(),
                        contentDescription = file.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painter = painterResource(iconFor(kind)),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                if (kind == FileKind.VIDEO) {
                    Text(
                        text = "▶",
                        color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
                if (file.favorite) {
                    Text(
                        text = "★",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = file.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = formatBytes(file.size, locale == AppLocale.FA),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Creates a passphrase-protected .pestoo package and hands it to a share sheet. */
@Composable
private fun TransferSheet(
    vm: VaultViewModel,
    file: VaultFile,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var passphrase by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }

    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.transferTitle, style = MaterialTheme.typography.headlineSmall)
        NoticeBox(strings.transferBody)

        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            singleLine = true,
            label = { Text(strings.transferPassphrase) },
            placeholder = { Text(strings.transferPassphraseHint) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = if (working) strings.encrypting else strings.exportPackage,
                enabled = !working && passphrase.length >= 6,
                onClick = {
                    working = true
                    error = null
                    vm.exportPackage(file, passphrase) { packaged ->
                        working = false
                        if (packaged == null) {
                            error = strings.transferFailed
                            return@exportPackage
                        }
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                packaged,
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            vm.beginExternalIntent()
                            context.startActivity(Intent.createChooser(intent, strings.transferSharedNote))
                            onDismiss()
                        }.onFailure { error = strings.transferFailed }
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Imports a .pestoo package that the user picked. */
@Composable
private fun ImportSheet(
    vm: VaultViewModel,
    uri: Uri?,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var passphrase by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }

    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.importPackage, style = MaterialTheme.typography.headlineSmall)
        Text(
            strings.importPicked,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            singleLine = true,
            label = { Text(strings.transferPassphrase) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = if (working) strings.encrypting else strings.receiveFile,
                enabled = !working && passphrase.length >= 6 && uri != null,
                onClick = {
                    val picked = uri ?: return@PrimaryButton
                    working = true
                    error = null
                    vm.importPackage(picked, passphrase) { ok ->
                        working = false
                        if (ok) onDismiss() else error = strings.transferWrongPass
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Everything that is not a scope lives here, so the header stays calm. */
@Composable
private fun MoreActionsSheet(
    vm: VaultViewModel,
    deleteOriginals: Boolean,
    onToggleMove: () -> Unit,
    onNewFolder: () -> Unit,
    onReceive: () -> Unit,
    onFilter: () -> Unit,
    onSort: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current

    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(strings.moreActions, style = MaterialTheme.typography.headlineSmall)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(text = strings.newFolder, onClick = onNewFolder)
            SecondaryButton(text = strings.receiveFile, onClick = onReceive)
            SecondaryButton(
                text = "${strings.filters}  (${vm.kinds.size})",
                onClick = onFilter,
            )
            SecondaryButton(
                text = "${strings.sortBy}  ·  ${when (vm.sort) {
                    SortKey.NAME -> strings.sortName
                    SortKey.SIZE -> strings.sortSize
                    SortKey.DATE -> strings.sortDate
                }}",
                onClick = onSort,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleMove)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(strings.moveMode, style = MaterialTheme.typography.titleMedium)
                    Text(
                        strings.moveModeHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = deleteOriginals,
                    onCheckedChange = { onToggleMove() },
                )
            }
        }

        TextButtonRow(text = strings.cancel, onClick = onDismiss)
    }
}

/**
 * Long-press actions for a single file.
 *
 * The sheet keeps every destructive action one tap away but never hidden: the
 * delete button is last and coloured, so a long press cannot accidentally
 * destroy something.
 */
@Composable
private fun FileActionSheet(
    vm: VaultViewModel,
    file: VaultFile,
    mediaFiles: List<VaultFile>,
    onOpen: (Int) -> Unit,
    onDetails: () -> Unit,
    onTransfer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val kind = detectKind(file.mime, file.name)
    val mediaIndex = mediaFiles.indexOfFirst { it.id == file.id }

    ModalSheet(onDismiss = onDismiss) {
        SheetHandle()
        Text(
            text = file.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${formatBytes(file.size, vm.locale == AppLocale.FA)}  ·  ${formatDate(file.modifiedAt, vm.locale)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mediaIndex >= 0) {
                SecondaryButton(
                    text = strings.openFile,
                    onClick = {
                        onOpen(mediaIndex)
                        onDismiss()
                    },
                )
            }
            SecondaryButton(
                text = strings.detailTitle,
                onClick = {
                    onDetails()
                    onDismiss()
                },
            )
            SecondaryButton(
                text = if (file.favorite) strings.favoriteRemove else strings.favoriteAdd,
                onClick = {
                    vm.toggleFavorite(file.id)
                    onDismiss()
                },
            )
            SecondaryButton(
                text = strings.transfer,
                onClick = {
                    onTransfer()
                    onDismiss()
                },
            )
            if (file.deletedAt != null) {
                SecondaryButton(
                    text = strings.restore,
                    onClick = {
                        vm.restoreFile(file.id)
                        onDismiss()
                    },
                )
                PrimaryButton(
                    text = strings.delete,
                    danger = true,
                    onClick = {
                        vm.purgeFile(file.id)
                        onDismiss()
                    },
                )
            } else {
                PrimaryButton(
                    text = strings.delete,
                    danger = true,
                    onClick = {
                        vm.trashFile(file.id)
                        onDismiss()
                    },
                )
            }
        }

        TextButtonRow(text = strings.cancel, onClick = onDismiss)
    }
}
