package ir.pestoo.vault

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.pestoo.vault.ui.AppRoot
import ir.pestoo.vault.ui.VaultViewModel
import ir.pestoo.vault.ui.theme.PestooTheme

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
     * A `.pestoo` file shared from a messenger arrives as ACTION_SEND with an
     * EXTRA_STREAM, or as ACTION_VIEW with a data Uri.
     */
    private fun captureIncoming(intent: Intent?) {
        if (intent == null) return
        val fromExtra: Uri? = if (android.os.Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        val uri = fromExtra ?: intent.data
        if (uri != null) IncomingPackage.uri = uri
    }
}
