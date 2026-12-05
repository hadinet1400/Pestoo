package ir.pestoo.vault.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.os.SystemClock
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.pestoo.vault.crypto.BiometricGate
import ir.pestoo.vault.ui.screens.DisguiseScreen
import ir.pestoo.vault.ui.screens.OnboardingScreen
import ir.pestoo.vault.ui.screens.RecoveryCodeScreen
import ir.pestoo.vault.ui.screens.SettingsScreen
import ir.pestoo.vault.ui.screens.SetupDoneScreen
import ir.pestoo.vault.ui.screens.SetupScreen
import ir.pestoo.vault.ui.screens.UnlockScreen
import ir.pestoo.vault.ui.screens.VaultScreen
import kotlinx.coroutines.delay

@Composable
fun AppRoot(vm: VaultViewModel) {
    val locale = vm.locale
    val direction = if (locale.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val context = LocalContext.current
    val gate = remember { BiometricGate(context) }

    // A single back press must never drop the user out of the vault: it goes up
    // one folder, closes settings, or asks for a second press. Two presses
    // within two seconds lock the vault and leave the app.
    var lastBackAt by remember { mutableLongStateOf(0L) }
    BackHandler {
        when {
            vm.stage == Stage.Settings -> vm.closeSettings()

            vm.stage == Stage.Vault && vm.goUpFolder() -> Unit

            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackAt <= 2000L) {
                    vm.lockForExit()
                    (context as? android.app.Activity)?.finishAndRemoveTask()
                } else {
                    lastBackAt = now
                    vm.showMessage(locale.strings.backAgainToExit)
                }
            }
        }
    }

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
            delay(2400)
            vm.clearMessage()
        }
    }

    // The direction is provided here, above every screen and Material component,
    // so Persian always lays out right-to-left and English left-to-right.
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

                    Stage.Setup -> SetupScreen(
                        method = vm.lockMethod,
                        busy = vm.busy,
                        onChooseMethod = vm::chooseLockMethod,
                        onCreate = vm::createVault,
                    )

                    Stage.ShowRecovery -> RecoveryCodeScreen(
                        code = vm.recoveryCode,
                        onDone = vm::finishRecovery,
                    )

                    Stage.SetupDone -> SetupDoneScreen(
                        biometricAvailable = vm.biometricAvailable(),
                        biometricEnabled = vm.biometricEnabled,
                        onEnableFingerprint = {
                            val activity = context as? FragmentActivity
                            if (activity == null) {
                                vm.showMessage(locale.strings.biometricFailed)
                            } else {
                                BiometricGate.enroll(
                                    activity = activity,
                                    gate = gate,
                                    title = locale.strings.biometricPrompt,
                                    negative = locale.strings.cancel,
                                    onCipher = { cipher ->
                                        vm.storeBiometricKey(cipher) { ok ->
                                            if (!ok) vm.showMessage(locale.strings.biometricFailed)
                                        }
                                    },
                                    onFailure = { vm.showMessage(locale.strings.biometricFailed) },
                                )
                            }
                        },
                        onEnter = vm::enterVault,
                    )

                    Stage.Disguise -> DisguiseScreen(
                        type = vm.disguiseType,
                        secretCode = vm.disguiseCode,
                        locale = locale,
                        showGuide = vm.shouldShowGuide(),
                        onGuideDismiss = vm::markGuideSeen,
                        onReveal = vm::openLockFromDisguise,
                    )

                    Stage.Locked -> UnlockScreen(
                        method = vm.lockMethod,
                        busy = vm.busy,
                        error = vm.unlockError,
                        biometricAvailable = vm.biometricAvailable(),
                        biometricEnrolled = vm.biometricEnrolled(),
                        onUnlock = vm::unlock,
                        onUnlockWithRecovery = vm::unlockWithRecovery,
                        onBiometric = {
                            val activity = context as? FragmentActivity
                            if (activity == null) {
                                vm.showMessage(locale.strings.biometricFailed)
                            } else {
                                BiometricGate.authenticate(
                                    activity = activity,
                                    gate = gate,
                                    title = locale.strings.biometricPrompt,
                                    negative = locale.strings.cancel,
                                    onKey = vm::adoptBiometricKey,
                                    onFailure = { vm.showMessage(locale.strings.biometricFailed) },
                                )
                            }
                        },
                    )

                    Stage.Settings -> SettingsScreen(vm = vm, onBack = vm::closeSettings)

                    Stage.Vault -> VaultScreen(
                        vm = vm,
                        onLock = vm::lock,
                        onSettings = vm::openSettings,
                    )
                }

                vm.message?.let { raw ->
                    val text = vm.addedCountForMessage(locale.strings) ?: raw
                    Surface(
                        shape = RoundedCornerShape(999.dp),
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
