package ir.pestoo.myket.ui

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
import ir.pestoo.myket.crypto.BiometricGate
import ir.pestoo.myket.ui.screens.DisguiseScreen
import ir.pestoo.myket.ui.screens.OnboardingScreen
import ir.pestoo.myket.ui.screens.RecoveryCodeScreen
import ir.pestoo.myket.ui.screens.SettingsScreen
import ir.pestoo.myket.ui.screens.SetupDoneScreen
import ir.pestoo.myket.ui.screens.SetupScreen
import ir.pestoo.myket.ui.screens.UnlockScreen
import ir.pestoo.myket.ui.screens.VaultScreen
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
                // A share can also arrive while the app is already on screen;
                // onNewIntent does not re-run ON_START in that case.
                Lifecycle.Event.ON_RESUME -> vm.checkIncomingPackage()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Lock as soon as the screen turns off, not only when the app is stopped:
    // pressing the power button leaves the activity merely paused on some
    // devices, so the vault would still be open when the screen wakes.
    val screenReceiver = remember {
        object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: android.content.Intent?) {
                if (intent?.action == android.content.Intent.ACTION_SCREEN_OFF) vm.lockNow()
            }
        }
    }
    DisposableEffect(Unit) {
        val filter = android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF)
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            screenReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { runCatching { context.unregisterReceiver(screenReceiver) } }
    }

    // Hide the vault from the recents thumbnail while it is open. The cover
    // screens stay visible, so the disguise is not given away. The owner can
    // lift this briefly to capture store screenshots; the window is capped by
    // LockPrefs, so it can never be left open by accident.
    val activity = context as? android.app.Activity
    LaunchedEffect(vm.stage, vm.screenshotsAllowed) {
        val window = activity?.window ?: return@LaunchedEffect
        val hide = (vm.stage == Stage.Vault || vm.stage == Stage.Settings) &&
            !vm.screenshotsAllowed
        if (hide) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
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
                        setupError = vm.setupError,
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
                                    onFailure = { reason ->
                                        when (reason) {
                                            "CANCEL" -> Unit
                                            "BIOMETRIC_INVALID" -> {
                                                vm.disableBiometric()
                                                vm.showMessage(locale.strings.biometricExpired)
                                            }
                                            else -> vm.showMessage(locale.strings.biometricFailed)
                                        }
                                    },
                                )
                            }
                        },
                        onEnter = vm::enterVault,
                    )

                    Stage.Disguise -> DisguiseScreen(
                        type = vm.disguiseType,
                        secretCode = vm.disguiseCode,
                        locale = locale,
                        onReveal = vm::openLockFromDisguise,
                    )

                    Stage.Locked -> UnlockScreen(
                        method = vm.lockMethod,
                        busy = vm.busy,
                        error = vm.unlockError,
                        biometricAvailable = vm.biometricAvailable(),
                        biometricEnrolled = vm.biometricEnrolled(),
                        lockGeneration = vm.lockGeneration,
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
                                    onFailure = { reason ->
                                        when (reason) {
                                            "CANCEL" -> Unit
                                            "BIOMETRIC_INVALID" -> {
                                                vm.disableBiometric()
                                                vm.showMessage(locale.strings.biometricExpired)
                                            }
                                            else -> vm.showMessage(locale.strings.biometricFailed)
                                        }
                                    },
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
