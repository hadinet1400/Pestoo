package ir.pestoo.vault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.pestoo.vault.ui.AppRoot
import ir.pestoo.vault.ui.VaultViewModel
import ir.pestoo.vault.ui.theme.PestooTheme

class MainActivity : ComponentActivity() {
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
