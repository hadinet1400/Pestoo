package ir.pestoo.vault.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.pestoo.vault.data.FileKind
import ir.pestoo.vault.data.Scope
import ir.pestoo.vault.data.SortKey
import ir.pestoo.vault.data.VaultFile
import ir.pestoo.vault.data.VaultFolder
import ir.pestoo.vault.data.VaultRepository
import ir.pestoo.vault.i18n.AppLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface Stage {
    data object Loading : Stage
    data object Onboarding : Stage
    data object CreatePasscode : Stage
    data object ShowRecovery : Stage
    data object Locked : Stage
    data object Vault : Stage
    data object Settings : Stage
}

/**
 * Single source of truth for the UI.
 *
 * All disk and crypto work runs on Dispatchers.IO; state is assigned back on
 * the main thread so Compose never observes a half-updated vault.
 */
class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VaultRepository(application)

    var stage by mutableStateOf<Stage>(Stage.Loading)
        private set

    var locale by mutableStateOf(AppLocale.FA)
        private set

    var files by mutableStateOf<List<VaultFile>>(emptyList())
        private set

    var folders by mutableStateOf<List<VaultFolder>>(emptyList())
        private set

    var currentFolderId by mutableStateOf<String?>(null)
        private set

    var search by mutableStateOf("")
        private set

    var kinds by mutableStateOf<Set<FileKind>>(emptySet())
        private set

    var scope by mutableStateOf(Scope.ACTIVE)
        private set

    var sort by mutableStateOf(SortKey.DATE)
        private set

    var favoritesOnly by mutableStateOf(false)
        private set

    var busy by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var recoveryCode by mutableStateOf("")
        private set

    var unlockError by mutableStateOf<String?>(null)
        private set

    private var backgroundedAt: Long? = null

    init {
        viewModelScope.launch {
            val initialized = withContext(Dispatchers.IO) { repository.isInitialized() }
            stage = if (initialized) Stage.Locked else Stage.Onboarding
        }
    }

    // ------------------------------------------------------------ lifecycle

    fun finishOnboarding() {
        stage = Stage.CreatePasscode
    }

    fun createVault(passcode: String) {
        viewModelScope.launch {
            busy = true
            try {
                val code = withContext(Dispatchers.IO) { repository.create(passcode) }
                recoveryCode = code
                stage = Stage.ShowRecovery
            } catch (error: Exception) {
                message = error.message
            } finally {
                busy = false
            }
        }
    }

    fun finishRecovery() {
        recoveryCode = ""
        refresh()
        stage = Stage.Vault
    }

    fun unlock(passcode: String) {
        viewModelScope.launch {
            busy = true
            unlockError = null
            try {
                withContext(Dispatchers.IO) { repository.unlock(passcode) }
                refresh()
                stage = Stage.Vault
            } catch (error: Exception) {
                unlockError = error.message
            } finally {
                busy = false
            }
        }
    }

    fun unlockWithRecovery(code: String) {
        viewModelScope.launch {
            busy = true
            unlockError = null
            try {
                withContext(Dispatchers.IO) { repository.unlockWithRecovery(code) }
                refresh()
                stage = Stage.Vault
            } catch (error: Exception) {
                unlockError = error.message
            } finally {
                busy = false
            }
        }
    }

    fun lock() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.lock() }
            files = emptyList()
            folders = emptyList()
            search = ""
            kinds = emptySet()
            scope = Scope.ACTIVE
            currentFolderId = null
            stage = Stage.Locked
        }
    }

    fun onEnterBackground() {
        backgroundedAt = System.currentTimeMillis()
    }

    fun onReturnForeground() {
        val hiddenAt = backgroundedAt ?: return
        backgroundedAt = null
        if (System.currentTimeMillis() - hiddenAt > AUTO_LOCK_MS && stage == Stage.Vault) {
            lock()
        }
    }

    // ----------------------------------------------------------------- data

    fun refresh() {
        viewModelScope.launch {
            val meta = withContext(Dispatchers.IO) {
                runCatching { repository.purgeExpiredTrash(); repository.readMeta() }.getOrNull()
            } ?: return@launch
            files = meta.files
            folders = meta.folders
        }
    }

    /**
     * Imports the picked documents.
     *
     * onImported receives the URIs that were copied successfully, so the caller
     * can offer to delete exactly those originals — never the ones that failed.
     */
    fun addFiles(uris: List<Uri>, onImported: (List<Uri>) -> Unit = {}) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            busy = true
            val imported = mutableListOf<Uri>()
            try {
                val folderId = currentFolderId
                withContext(Dispatchers.IO) {
                    for (uri in uris) {
                        try {
                            repository.addFile(uri, folderId, null, null)
                            imported += uri
                        } catch (_: Exception) {
                            // One unreadable file must not abort the whole batch.
                        }
                    }
                }
                message = if (imported.isNotEmpty()) imported.size.toString() else null
                refresh()
            } finally {
                busy = false
                onImported(imported)
            }
        }
    }

    fun addedCountForMessage(strings: ir.pestoo.vault.i18n.Strings): String? =
        message?.toIntOrNull()?.let(strings::addedCount)

    fun clearMessage() {
        message = null
    }

    fun showMessage(text: String) {
        message = text
    }

    fun openFolder(id: String?) {
        currentFolderId = id
        search = ""
    }

    fun updateSearch(value: String) {
        search = value
    }

    fun toggleKind(kind: FileKind) {
        kinds = if (kind in kinds) kinds - kind else kinds + kind
    }

    fun updateScope(next: Scope) {
        scope = next
        if (next == Scope.TRASH) currentFolderId = null
    }

    fun updateSort(key: SortKey) {
        sort = key
    }

    fun toggleFavorites() {
        favoritesOnly = !favoritesOnly
    }

    fun createFolder(name: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val created = withContext(Dispatchers.IO) {
                    repository.createFolder(name, currentFolderId)
                }
                refresh()
                currentFolderId = created.id
                onDone(true)
            } catch (_: Exception) {
                onDone(false)
            }
        }
    }

    fun renameFolder(folderId: String, name: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.renameFolder(folderId, name) }
            refresh()
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteFolder(folderId) }
            if (currentFolderId == folderId) currentFolderId = null
            refresh()
        }
    }

    fun trashFile(fileId: String) = mutateFile(fileId) { it.copy(deletedAt = System.currentTimeMillis()) }

    fun restoreFile(fileId: String) = mutateFile(fileId) { it.copy(deletedAt = null) }

    fun toggleFavorite(fileId: String) = mutateFile(fileId) { it.copy(favorite = !it.favorite) }

    fun moveFile(fileId: String, folderId: String?) = mutateFile(fileId) { it.copy(folderId = folderId) }

    private fun mutateFile(fileId: String, transform: (VaultFile) -> VaultFile) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.updateFile(fileId, transform) }
            refresh()
        }
    }

    fun purgeFile(fileId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.purgeFile(fileId) }
            refresh()
        }
    }

    fun changePasscode(newPasscode: String, recoveryCode: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.changePasscode(newPasscode, recoveryCode) }
                onDone(true)
            } catch (_: Exception) {
                onDone(false)
            }
        }
    }

    fun deleteEverything() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteEverything() }
            files = emptyList()
            folders = emptyList()
            currentFolderId = null
            stage = Stage.Onboarding
        }
    }

    fun updateLocale(next: AppLocale) {
        locale = next
    }

    fun openSettings() {
        stage = Stage.Settings
    }

    fun closeSettings() {
        stage = Stage.Vault
    }

    /** Decrypts a file into cache so an external viewer can open it. */
    fun prepareForOpen(file: VaultFile, onReady: (File?) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val cache = File(getApplication<Application>().cacheDir, "preview")
                    repository.decryptToCache(file, cache)
                }.getOrNull()
            }
            onReady(result)
        }
    }

    fun loadPreviewBytes(file: VaultFile, onReady: (ByteArray?) -> Unit) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { repository.decryptToBytes(file) }.getOrNull()
            }
            onReady(bytes)
        }
    }

    fun storageSummary(): Long = files.filter { it.deletedAt == null }.sumOf { it.size }

    /** True when the platform can ask the user to delete originals for us. */
    fun canRequestOriginalDelete(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R

    override fun onCleared() {
        super.onCleared()
        repository.lock()
    }

    private companion object {
        const val AUTO_LOCK_MS = 60_000L
    }
}
