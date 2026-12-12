package ir.pestoo.myket

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.pestoo.myket.ui.AppRoot
import ir.pestoo.myket.ui.VaultViewModel
import ir.pestoo.myket.ui.theme.PestooTheme

/**
 * FragmentActivity rather than ComponentActivity because BiometricPrompt
 * requires a fragment host.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIncoming(intent)
        setContent {
            PestooTheme {
                val vm: VaultViewModel = viewModel()
                AppRoot(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIncoming(intent)
    }

    /**
     * Anything another app hands over: a share from any gallery, messenger,
     * browser or file manager (single or multiple files, or just text), a
     * `.pestoo` package opened from a chat, or a "open with" request.
     */
    private fun captureIncoming(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE, Intent.ACTION_VIEW -> Unit
            else -> return
        }

        val uris = LinkedHashSet<Uri>()
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            ?.let(uris::add)
        IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            ?.let { uris.addAll(it.filterNotNull()) }
        intent.data?.let(uris::add)

        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()
        if (uris.isEmpty() && text.isNullOrBlank()) return

        // A transfer package is not a plain file: it needs the transfer code.
        val packageUri = uris.firstOrNull { isTransferPackage(intent, it) }
        if (packageUri != null) {
            IncomingPackage.packageUri = packageUri
            return
        }

        IncomingPackage.payload = IncomingPackage.Payload(uris.toList(), text)
    }

    private fun isTransferPackage(intent: Intent, uri: Uri): Boolean {
        val type = intent.type ?: contentResolver.getType(uri)
        if (type == "application/x-pestoo") return true
        val name = uri.lastPathSegment?.lowercase().orEmpty()
        return name.endsWith(".pestoo")
    }
}
