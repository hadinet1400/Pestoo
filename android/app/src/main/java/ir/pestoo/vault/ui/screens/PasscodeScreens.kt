package ir.pestoo.vault.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.vault.data.LockMethod
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.MonospaceCode
import ir.pestoo.vault.ui.NoticeBox
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton
import ir.pestoo.vault.ui.TextButtonRow

private const val MIN_SECRET = 6

@Composable
fun SetupScreen(
    method: LockMethod,
    busy: Boolean,
    onChooseMethod: (LockMethod) -> Unit,
    onCreate: (String) -> Unit,
) {
    val strings = LocalStrings.current
    var first by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }

    fun submit(secret: String) {
        error = null
        if (secret.length < MIN_SECRET) {
            error = if (method == LockMethod.PATTERN) strings.patternTooShort else strings.passcodeTooShort
            return
        }
        if (!confirming) {
            first = secret
            confirm = ""
            confirming = true
            return
        }
        if (secret != first) {
            error = strings.passcodeMismatch
            confirm = ""
            return
        }
        onCreate(secret)
    }

    PageContainer {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(strings.createTitle, style = MaterialTheme.typography.headlineLarge)
            Text(
                strings.createBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ir.pestoo.vault.ui.FilterChip(
                    text = strings.methodPin,
                    selected = method == LockMethod.PIN,
                    onClick = {
                        onChooseMethod(LockMethod.PIN)
                        first = ""
                        confirm = ""
                        confirming = false
                    },
                )
                ir.pestoo.vault.ui.FilterChip(
                    text = strings.methodPattern,
                    selected = method == LockMethod.PATTERN,
                    onClick = {
                        onChooseMethod(LockMethod.PATTERN)
                        first = ""
                        confirm = ""
                        confirming = false
                    },
                )
            }

            Text(
                text = if (confirming) {
                    if (method == LockMethod.PATTERN) strings.confirmPattern else strings.confirmLabel
                } else {
                    if (method == LockMethod.PATTERN) strings.patternHint else strings.createBody
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (method == LockMethod.PATTERN) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PatternLock(onComplete = ::submit)
                }
            } else {
                PinEntry(
                    value = confirm,
                    onDigit = { if (confirm.length < 12) confirm += it },
                    onBackspace = { if (confirm.isNotEmpty()) confirm = confirm.dropLast(1) },
                )
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (method == LockMethod.PIN) {
                PrimaryButton(
                    text = if (busy) strings.encrypting else strings.createButton,
                    enabled = !busy && confirm.length >= MIN_SECRET,
                    onClick = { submit(confirm) },
                )
            }
            if (confirming && method == LockMethod.PIN) {
                TextButtonRow(text = strings.back, onClick = {
                    confirming = false
                    confirm = ""
                })
            }
        }
    }
}

/** PIN display + keypad, shared by setup and unlock. */
@Composable
fun PinEntry(
    value: String,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        PinDots(length = value.length)
        PinPad(onDigit = onDigit, onBackspace = onBackspace)
    }
}

@Composable
fun RecoveryCodeScreen(code: String, onDone: () -> Unit) {
    val strings = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    PageContainer {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(strings.recoveryTitle, style = MaterialTheme.typography.headlineLarge)
            Text(
                strings.recoveryBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MonospaceCode(code)
            NoticeBox(strings.recoveryWarning, warning = true)
            NoticeBox(strings.recoveryWhereBody)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = if (copied) strings.copied else strings.copy,
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = strings.share,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, strings.recoveryTitle)
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${strings.recoveryTitle} — ${strings.appName}\n\n$code",
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, strings.share))
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            PrimaryButton(text = strings.recoverySaved, onClick = onDone)
        }
    }
}

@Composable
fun UnlockScreen(
    method: LockMethod,
    busy: Boolean,
    error: String?,
    biometricAvailable: Boolean,
    biometricEnrolled: Boolean,
    onUnlock: (String) -> Unit,
    onUnlockWithRecovery: (String) -> Unit,
    onBiometric: () -> Unit,
) {
    val strings = LocalStrings.current
    var value by remember { mutableStateOf("") }
    var recoveryMode by remember { mutableStateOf(false) }

    PageContainer {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("🔒", fontSize = 38.sp)
            Text(
                text = if (recoveryMode) strings.recoveryTitle else strings.unlockTitle,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )

            if (recoveryMode) {
                RecoveryInput(onSubmit = onUnlockWithRecovery)
            } else if (method == LockMethod.PATTERN) {
                PatternLock(onComplete = { pattern ->
                    if (pattern.length >= MIN_SECRET) onUnlock(pattern)
                })
            } else {
                PinEntry(
                    value = value,
                    onDigit = { if (value.length < 12) value += it },
                    onBackspace = { if (value.isNotEmpty()) value = value.dropLast(1) },
                )
                PrimaryButton(
                    text = if (busy) strings.encrypting else strings.unlockButton,
                    enabled = !busy && value.length >= MIN_SECRET,
                    onClick = { onUnlock(value) },
                )
            }

            if (error != null) {
                Text(
                    text = strings.wrongPasscode,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (!recoveryMode && biometricAvailable && biometricEnrolled) {
                SecondaryButton(
                    text = "☝  ${strings.methodFingerprint}",
                    onClick = onBiometric,
                )
            }

            TextButtonRow(
                text = if (recoveryMode) strings.back else strings.forgotPasscode,
                onClick = {
                    recoveryMode = !recoveryMode
                    value = ""
                },
            )
        }
    }
}

@Composable
private fun RecoveryInput(onSubmit: (String) -> Unit) {
    val strings = LocalStrings.current
    var code by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.material3.OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            singleLine = true,
            label = { Text(strings.recoveryLabel) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        PrimaryButton(
            text = strings.unlockWithCode,
            enabled = code.isNotBlank(),
            onClick = { onSubmit(code) },
        )
    }
}

@Composable
fun ChangePasscodeSheet(
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    val strings = LocalStrings.current
    var passcode by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }

    ir.pestoo.vault.ui.ModalSheet(onDismiss = onDismiss) {
        ir.pestoo.vault.ui.SheetHandle()
        Text(strings.changePasscode, style = MaterialTheme.typography.headlineSmall)
        androidx.compose.material3.OutlinedTextField(
            value = passcode,
            onValueChange = { passcode = it },
            singleLine = true,
            label = { Text(strings.passcodeLabel) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        androidx.compose.material3.OutlinedTextField(
            value = recovery,
            onValueChange = { recovery = it },
            singleLine = true,
            label = { Text(strings.recoveryLabel) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = strings.save,
                onClick = { onSubmit(passcode, recovery) },
                enabled = passcode.length >= MIN_SECRET && recovery.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun RecoveryCodeSheet(
    current: String?,
    onDismiss: () -> Unit,
    onRotate: (String) -> String?,
) {
    val strings = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    var passcode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ir.pestoo.vault.ui.ModalSheet(onDismiss = onDismiss) {
        ir.pestoo.vault.ui.SheetHandle()
        Text(strings.recoveryTitle, style = MaterialTheme.typography.headlineSmall)
        NoticeBox(strings.recoveryWhereBody)

        if (current != null) {
            MonospaceCode(current)
            SecondaryButton(
                text = strings.copy,
                onClick = { clipboard.setText(AnnotatedString(current)) },
            )
        } else {
            Text(strings.newRecoveryBody, style = MaterialTheme.typography.bodySmall)
            androidx.compose.material3.OutlinedTextField(
                value = passcode,
                onValueChange = { passcode = it },
                singleLine = true,
                label = { Text(strings.currentPasscodeLabel) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            PrimaryButton(
                text = strings.newRecoveryCode,
                enabled = passcode.length >= MIN_SECRET,
                onClick = {
                    val result = onRotate(passcode)
                    if (result == null) error = strings.wrongPasscodeShort
                    passcode = ""
                },
            )
        }
        TextButtonRow(text = strings.cancel, onClick = onDismiss)
    }
}
