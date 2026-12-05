package ir.pestoo.vault.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.pestoo.vault.data.LockMethod
import ir.pestoo.vault.ui.FilterChip
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.MonospaceCode
import ir.pestoo.vault.ui.NoticeBox
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton
import ir.pestoo.vault.ui.TextButtonRow

private const val MIN_PIN = 6
private const val MIN_PATTERN = 4

@Composable
fun SetupScreen(
    method: LockMethod,
    busy: Boolean,
    setupError: String? = null,
    onChooseMethod: (LockMethod) -> Unit,
    onCreate: (String) -> Unit,
) {
    val strings = LocalStrings.current
    var first by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }

    fun reset() {
        first = ""
        confirm = ""
        confirming = false
        error = null
    }

    fun submit(secret: String) {
        error = null
        if (secret.length < MIN_PIN) {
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
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(strings.createTitle, style = MaterialTheme.typography.headlineLarge)
            Text(
                strings.createBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    text = strings.methodPin,
                    selected = method == LockMethod.PIN,
                    onClick = {
                        onChooseMethod(LockMethod.PIN)
                        reset()
                    },
                )
                FilterChip(
                    text = strings.methodPattern,
                    selected = method == LockMethod.PATTERN,
                    onClick = {
                        onChooseMethod(LockMethod.PATTERN)
                        reset()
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

            val message = error ?: setupError?.let { strings.setupFailed }
            message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (method == LockMethod.PIN) {
                PrimaryButton(
                    text = if (busy) strings.encrypting else strings.createButton,
                    enabled = !busy && confirm.length >= MIN_PIN,
                    onClick = { submit(confirm) },
                )
                if (confirming) {
                    TextButtonRow(
                        text = strings.back,
                        onClick = {
                            confirming = false
                            confirm = ""
                        },
                    )
                }
            }
        }
    }
}

/**
 * Shown once the vault has just been created. It explains in plain language
 * what happened and then goes straight into the vault — no restart needed.
 */
@Composable
fun SetupDoneScreen(
    biometricAvailable: Boolean,
    biometricEnabled: Boolean,
    onEnableFingerprint: () -> Unit,
    onEnter: () -> Unit,
) {
    val strings = LocalStrings.current

    PageContainer {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp),
                )
            }

            Text(
                text = strings.setupDoneTitle,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.setupDoneBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (biometricAvailable) {
                if (biometricEnabled) {
                    NoticeBox(strings.fingerprintReady)
                } else {
                    SecondaryButton(
                        text = "☝  ${strings.enableFingerprintNow}",
                        onClick = onEnableFingerprint,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            PrimaryButton(text = strings.enterVault, onClick = onEnter)
            if (biometricAvailable && !biometricEnabled) {
                TextButtonRow(text = strings.skipForNow, onClick = onEnter)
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
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = if (recoveryMode) strings.recoveryTitle else strings.unlockTitle,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )

            if (recoveryMode) {
                RecoveryInput(onSubmit = onUnlockWithRecovery)
            } else if (method == LockMethod.PATTERN) {
                PatternLock(onComplete = { pattern ->
                    if (pattern.length >= MIN_PIN) onUnlock(pattern)
                })
            } else {
                PinEntry(
                    value = value,
                    onDigit = { if (value.length < 12) value += it },
                    onBackspace = { if (value.isNotEmpty()) value = value.dropLast(1) },
                )
                PrimaryButton(
                    text = if (busy) strings.encrypting else strings.unlockButton,
                    enabled = !busy && value.length >= MIN_PIN,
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
                    text = strings.methodFingerprint,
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
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.uppercase() },
            singleLine = true,
            label = { Text(strings.recoveryLabel) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
            ),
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

/**
 * Changing the lock secret.
 *
 * Three explicit steps — current, new, repeat — instead of one field and a
 * recovery code. The old version asked for the recovery code, which most users
 * never wrote down, so changing the passcode looked broken.
 */
/**
 * Changing the lock secret.
 *
 * Three explicit steps: current → new → repeat. The current secret is verified
 * with the real key before the user is asked for a new one, so a wrong entry
 * fails immediately instead of after typing everything twice.
 *
 * Both lock methods get a visible confirm button. A pattern used to advance only
 * on the gesture ending, which made it unclear whether anything was accepted.
 */
@Composable
fun ChangePasscodeSheet(
    method: LockMethod,
    onDismiss: () -> Unit,
    onVerifyCurrent: (String, (Boolean) -> Unit) -> Unit,
    onSubmit: (current: String, next: String) -> Unit,
    errorText: String? = null,
) {
    val strings = LocalStrings.current
    var step by remember { mutableStateOf(0) }
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    val isPattern = method == LockMethod.PATTERN
    val minLength = if (isPattern) MIN_PATTERN else MIN_PIN
    val shown = when (step) {
        0 -> current
        1 -> next
        else -> repeat
    }

    fun setShown(value: String) {
        when (step) {
            0 -> current = value
            1 -> next = value
            else -> repeat = value
        }
    }

    fun advance() {
        localError = null
        when (step) {
            0 -> {
                if (shown.length < minLength) {
                    localError = if (isPattern) strings.patternTooShort else strings.passcodeTooShort
                    return
                }
                checking = true
                onVerifyCurrent(shown) { ok ->
                    checking = false
                    if (ok) {
                        step = 1
                    } else {
                        localError = strings.passcodeWrongCurrent
                        current = ""
                    }
                }
            }
            1 -> {
                if (shown.length < minLength) {
                    localError = if (isPattern) strings.patternTooShort else strings.passcodeTooShort
                    return
                }
                step = 2
            }
            else -> {
                if (shown != next) {
                    localError = strings.passcodeMismatch
                    step = 1
                    next = ""
                    repeat = ""
                    return
                }
                onSubmit(current, next)
            }
        }
    }

    ir.pestoo.vault.ui.ModalSheet(onDismiss = onDismiss) {
        ir.pestoo.vault.ui.SheetHandle()
        Text(strings.changePasscode, style = MaterialTheme.typography.headlineSmall)

        Text(
            text = when (step) {
                0 -> strings.currentPasscodeLabel
                1 -> strings.newPasscodeLabel
                else -> strings.confirmLabel
            },
            style = MaterialTheme.typography.titleMedium,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(width = if (index == step) 22.dp else 8.dp, height = 6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(
                            if (index <= step) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                )
            }
        }

        if (isPattern) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PatternLock(onComplete = { drawn -> setShown(drawn) })
                Text(
                    text = if (shown.isEmpty()) strings.patternHint else "•".repeat(shown.length),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (shown.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            PinEntry(
                value = shown,
                onDigit = { digit -> if (shown.length < 12) setShown(shown + digit) },
                onBackspace = { if (shown.isNotEmpty()) setShown(shown.dropLast(1)) },
            )
        }

        val message = localError ?: errorText
        message?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        PrimaryButton(
            text = when {
                checking -> strings.checking
                step == 2 -> strings.save
                else -> strings.next
            },
            enabled = !checking && shown.length >= minLength,
            onClick = { advance() },
        )

        if (step > 0) {
            TextButtonRow(
                text = strings.back,
                onClick = {
                    localError = null
                    step -= 1
                    if (step < 1) next = ""
                    repeat = ""
                },
            )
        }
        TextButtonRow(text = strings.cancel, onClick = onDismiss)
    }
}

@Composable
fun RecoveryCodeSheet(
    method: LockMethod,
    current: String?,
    onDismiss: () -> Unit,
    onRotate: (String) -> String?,
) {
    val strings = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    var secret by remember { mutableStateOf("") }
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
            Text(
                strings.recoveryVerifyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // The current passcode is checked with whatever method the user
            // actually chose — a pattern user must not be asked for digits.
            if (method == LockMethod.PATTERN) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PatternLock(onComplete = { secret = it })
                    if (secret.isNotEmpty()) {
                        Text(
                            text = "•".repeat(secret.length),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else {
                PinEntry(
                    value = secret,
                    onDigit = { if (secret.length < 12) secret += it },
                    onBackspace = { if (secret.isNotEmpty()) secret = secret.dropLast(1) },
                )
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            PrimaryButton(
                text = strings.newRecoveryCode,
                enabled = secret.length >= MIN_PIN,
                onClick = {
                    val result = onRotate(secret)
                    if (result == null) {
                        error = strings.wrongPasscodeShort
                        secret = ""
                    }
                },
            )
        }
        TextButtonRow(text = strings.cancel, onClick = onDismiss)
    }
}

/**
 * Asks for the current secret before a sensitive switch is flipped.
 *
 * Used by the screenshot allowance, which has to be unlocked by the owner and
 * never by whoever happens to be holding the phone.
 */
@Composable
fun ConfirmPasscodeSheet(
    method: LockMethod,
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onVerify: (String, (Boolean) -> Unit) -> Unit,
    onConfirmed: () -> Unit,
) {
    val strings = LocalStrings.current
    val isPattern = method == LockMethod.PATTERN
    val minLength = if (isPattern) MIN_PATTERN else MIN_PIN

    var secret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    ir.pestoo.vault.ui.ModalSheet(onDismiss = onDismiss) {
        ir.pestoo.vault.ui.SheetHandle()
        Text(title, style = MaterialTheme.typography.headlineSmall)
        NoticeBox(message)

        Text(
            text = strings.currentPasscodeLabel,
            style = MaterialTheme.typography.titleMedium,
        )

        if (isPattern) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PatternLock(onComplete = { drawn -> secret = drawn })
                Text(
                    text = if (secret.isEmpty()) strings.patternHint else "•".repeat(secret.length),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (secret.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            PinEntry(
                value = secret,
                onDigit = { if (secret.length < 12) secret = secret + it },
                onBackspace = { if (secret.isNotEmpty()) secret = secret.dropLast(1) },
            )
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        PrimaryButton(
            text = if (checking) strings.checking else strings.next,
            enabled = !checking && secret.length >= minLength,
            onClick = {
                checking = true
                error = null
                onVerify(secret) { ok ->
                    checking = false
                    if (ok) onConfirmed() else {
                        error = strings.passcodeWrongCurrent
                        secret = ""
                    }
                }
            },
        )
        TextButtonRow(text = strings.cancel, onClick = onDismiss)
    }
}
