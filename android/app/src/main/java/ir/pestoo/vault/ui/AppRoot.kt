package ir.pestoo.vault.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.pestoo.vault.ui.screens.CreatePasscodeScreen
import ir.pestoo.vault.ui.screens.OnboardingScreen
import ir.pestoo.vault.ui.screens.RecoveryCodeScreen
import ir.pestoo.vault.ui.screens.SettingsScreen
import ir.pestoo.vault.ui.screens.UnlockScreen
import ir.pestoo.vault.ui.screens.VaultScreen

@Composable
fun AppRoot(vm: VaultViewModel) {
    val locale = vm.locale
    val direction = if (locale.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Re-lock when the app has been in the background long enough.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> vm.onEnterBackground()
                Lifecycle.Event.ON_START -> vm.onReturnForeground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // A toast must not outlive the action that raised it.
    LaunchedEffect(vm.message) {
        if (vm.message != null) {
            delay(2200)
            vm.clearMessage()
        }
    }

    CompositionLocalProvider(
        LocalStrings provides locale.strings,
        LocalLayoutDirection provides direction,
    ) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                when (vm.stage) {
                    Stage.Loading -> Box(Modifier.fillMaxSize())

                    Stage.Onboarding -> OnboardingScreen(onDone = vm::finishOnboarding)

                    Stage.CreatePasscode -> CreatePasscodeScreen(
                        busy = vm.busy,
                        onCreate = vm::createVault,
                    )

                    Stage.ShowRecovery -> RecoveryCodeScreen(
                        code = vm.recoveryCode,
                        onDone = vm::finishRecovery,
                    )

                    Stage.Locked -> UnlockScreen(
                        busy = vm.busy,
                        error = vm.unlockError,
                        onUnlock = vm::unlock,
                        onUnlockWithRecovery = vm::unlockWithRecovery,
                    )

                    Stage.Settings -> SettingsScreen(
                        vm = vm,
                        onBack = vm::closeSettings,
                    )

                    Stage.Vault -> VaultScreen(
                        vm = vm,
                        onLock = vm::lock,
                        onSettings = vm::openSettings,
                    )
                }

                vm.message?.let { raw ->
                    val text = vm.addedCountForMessage(locale.strings) ?: raw
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 100.dp),
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}
