package ir.pestoo.vault.ui.screens

import android.content.Intent
import android.net.Uri
import android.content.IntentSender
import android.graphics.BitmapFactory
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import ir.pestoo.vault.data.FileKind
import ir.pestoo.vault.data.Scope
import ir.pestoo.vault.data.SortKey
import ir.pestoo.vault.data.VaultFile
import ir.pestoo.vault.data.VaultFolder
import ir.pestoo.vault.data.VaultQuery
import ir.pestoo.vault.data.detectKind
import ir.pestoo.vault.data.folderChildren
import ir.pestoo.vault.data.folderPath
import ir.pestoo.vault.data.formatBytes
import ir.pestoo.vault.data.queryFiles
import ir.pestoo.vault.i18n.AppLocale
import ir.pestoo.vault.ui.FilterChip
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.ModalSheet
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton
import ir.pestoo.vault.ui.SheetHandle
import ir.pestoo.vault.ui.TextButtonRow
import ir.pestoo.vault.ui.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun iconFor(kind: FileKind): String = when (kind) {
    FileKind.IMAGE -> "🖼"
    FileKind.VIDEO -> "🎬"
    FileKind.AUDIO -> "🎵"
    FileKind.DOCUMENT -> "📄"
    FileKind.ARCHIVE -> "🗜"
    FileKind.OTHER -> "📎"
}

private fun formatDate(millis: Long, locale: AppLocale): String {
    val javaLocale = if (locale == AppLocale.FA) Locale("fa", "IR") else Locale.US
    return SimpleDateFormat("d MMM yyyy", javaLocale).format(Date(millis))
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

    var deleteOriginals by remember { mutableStateOf(false) }

    // Deleting the user's own photos must always go through the system dialog;
    // this contract never lets the app remove anything without a confirmation.
    val deleteRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { }

    fun requestOriginalDelete(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            vm.showMessage(strings.manualDeleteHint)
            return
        }
        runCatching {
            val pending: IntentSender =
                MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
            deleteRequest.launch(IntentSenderRequest.Builder(pending).build())
        }.onFailure {
            // Non-MediaStore documents (e.g. a file from Drive) cannot be deleted this way.
            vm.showMessage(strings.manualDeleteHint)
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        vm.addFiles(uris) { imported ->
            if (deleteOriginals) requestOriginalDelete(imported)
        }
    }

    val breadcrumb = remember(vm.folders, vm.currentFolderId) {
        folderPath(vm.folders, vm.currentFolderId)
    }
    val children = remember(vm.folders, vm.currentFolderId, vm.scope, vm.search) {
        if (vm.scope == Scope.ACTIVE && vm.search.isBlank()) {
            folderChildren(vm.folders, vm.currentFolderId)
        } else {
            emptyList()
        }
    }
    val visible = remember(vm.files, vm.search, vm.currentFolderId, vm.kinds, vm.scope, vm.sort, vm.favoritesOnly) {
        queryFiles(
            vm.files,
            VaultQuery(
                search = vm.search,
                folderId = vm.currentFolderId,
                restrictToFolder = vm.search.isBlank(),
                kinds = vm.kinds,
                favoritesOnly = vm.favoritesOnly,
                scope = vm.scope,
                sort = vm.sort,
            ),
        )
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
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
                Text(
                    text = when {
                        vm.scope == Scope.TRASH -> strings.trash
                        breadcrumb.isNotEmpty() -> breadcrumb.last().name
                        else -> strings.home
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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

            OutlinedTextField(
                value = vm.search,
                onValueChange = vm::updateSearch,
                singleLine = true,
                placeholder = { Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodyMedium) },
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
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp),
            ) {
                item {
                    FilterChip(
                        text = strings.allFiles,
                        selected = vm.scope == Scope.ACTIVE,
                        onClick = { vm.updateScope(Scope.ACTIVE) },
                    )
                }
                item {
                    FilterChip(
                        text = strings.trash,
                        selected = vm.scope == Scope.TRASH,
                        onClick = { vm.updateScope(Scope.TRASH) },
                    )
                }
                val filters = listOf(
                    FileKind.IMAGE to strings.filterImages,
                    FileKind.VIDEO to strings.filterVideos,
                    FileKind.AUDIO to strings.filterAudio,
                    FileKind.DOCUMENT to strings.filterDocs,
                    FileKind.ARCHIVE to strings.filterArchives,
                )
                items(filters.size) { index ->
                    val (kind, label) = filters[index]
                    FilterChip(
                        text = label,
                        selected = kind in vm.kinds,
                        onClick = { vm.toggleKind(kind) },
                    )
                }
                item {
                    FilterChip(
                        text = "+ ${strings.newFolder}",
                        selected = false,
                        onClick = { newFolderOpen = true },
                    )
                }
                item {
                    FilterChip(
                        text = if (deleteOriginals) strings.deleteOriginalsOn else strings.deleteOriginalsOff,
                        selected = deleteOriginals,
                        onClick = { deleteOriginals = !deleteOriginals },
                    )
                }
                item {
                    FilterChip(
                        text = "${strings.sortBy}: ${when (vm.sort) {
                            SortKey.NAME -> strings.sortName
                            SortKey.SIZE -> strings.sortSize
                            SortKey.DATE -> strings.sortDate
                        }}",
                        selected = vm.sort != SortKey.DATE,
                        onClick = { sortOpen = true },
                    )
                }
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

            Spacer(Modifier.height(12.dp))

            if (visible.isEmpty()) {
                EmptyState(
                    emoji = when {
                        vm.scope == Scope.TRASH -> "🗑"
                        vm.search.isNotBlank() -> "🔎"
                        else -> "📂"
                    },
                    title = when {
                        vm.scope == Scope.TRASH -> strings.emptyTrash
                        vm.search.isNotBlank() -> strings.emptySearch
                        else -> strings.emptyTitle
                    },
                    body = if (vm.scope == Scope.ACTIVE && vm.search.isBlank()) strings.emptyBody else null,
                    modifier = Modifier.weight(1f),
                )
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
                            onClick = { detail = file },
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
                    .clickable { picker.launch(arrayOf("*/*")) },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addFiles)
                }
            }
        }

        if (newFolderOpen) {
            NewFolderSheet(
                onDismiss = { newFolderOpen = false },
                onCreate = { name ->
                    vm.createFolder(name) { ok ->
                        if (ok) newFolderOpen = false
                    }
                },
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

        detail?.let { file ->
            FileDetailSheet(
                vm = vm,
                file = file,
                folders = vm.folders,
                onDismiss = { detail = null },
            )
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
            Text("📁", style = MaterialTheme.typography.bodyLarge)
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

@Composable
private fun FileRow(file: VaultFile, locale: AppLocale, onClick: () -> Unit) {
    val kind = detectKind(file.mime, file.name)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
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
                Text(iconFor(kind), style = MaterialTheme.typography.bodyLarge)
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
                    text = "${formatBytes(file.size, locale == AppLocale.FA)} · ${formatDate(file.modifiedAt, locale)}",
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
    emoji: String,
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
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
                            context.startActivity(Intent.createChooser(intent, null))
                        }
                    }
                },
            )

            SecondaryButton(
                text = if (file.favorite) strings.favoriteRemove else strings.favoriteAdd,
                onClick = { vm.toggleFavorite(file.id); onDismiss() },
            )

            SecondaryButton(
                text = strings.moveTo,
                onClick = { moveOpen = true },
            )

            if (file.deletedAt != null) {
                SecondaryButton(
                    text = strings.restore,
                    onClick = { vm.restoreFile(file.id); onDismiss() },
                )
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
