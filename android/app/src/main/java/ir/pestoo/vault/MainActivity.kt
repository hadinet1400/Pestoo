package ir.pestoo.vault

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
        setContent {
            PestooTheme {
                val vm: VaultViewModel = viewModel()
                AppRoot(vm)
            }
        }
    }
}
