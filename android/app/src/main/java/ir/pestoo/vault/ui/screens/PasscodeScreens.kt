package ir.pestoo.vault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.MonospaceCode
import ir.pestoo.vault.ui.NoticeBox
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton
import ir.pestoo.vault.ui.TextButtonRow

private val FieldShape = RoundedCornerShape(14.dp)

@Composable
private fun PestooField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    secret: Boolean = false,
    numeric: Boolean = false,
    mono: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = FieldShape,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.NumberPassword else KeyboardType.Text,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = {
            focus.clearFocus()
            onDone()
        }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun CreatePasscodeScreen(busy: Boolean, onCreate: (String) -> Unit) {
    val strings = LocalStrings.current
    var passcode by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        error = when {
            passcode.length < 6 -> strings.passcodeTooShort
            passcode != confirm -> strings.passcodeMismatch
            else -> null
        }
        if (error == null) onCreate(passcode)
    }

    PageContainer {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(strings.createTitle, style = MaterialTheme.typography.headlineLarge)
            Text(
                strings.createBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            PestooField(
                value = passcode,
                onValueChange = { passcode = it },
                label = strings.passcodeLabel,
                secret = true,
                numeric = true,
            )
            PestooField(
                value = confirm,
                onValueChange = { confirm = it },
                label = strings.confirmLabel,
                secret = true,
                numeric = true,
                imeAction = ImeAction.Done,
                onDone = ::submit,
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = if (busy) strings.encrypting else strings.createButton,
                onClick = ::submit,
                enabled = !busy,
            )
        }
    }
}

@Composable
fun RecoveryCodeScreen(code: String, onDone: () -> Unit) {
    val strings = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    PageContainer {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(strings.recoveryTitle, style = MaterialTheme.typography.headlineLarge)
            Text(
                strings.recoveryBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MonospaceCode(code)
            NoticeBox(strings.recoveryWarning, warning = true)
            SecondaryButton(
                text = if (copied) strings.copied else strings.copy,
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copied = true
                },
            )
            PrimaryButton(text = strings.recoverySaved, onClick = onDone)
        }
    }
}

@Composable
fun UnlockScreen(
    busy: Boolean,
    error: String?,
    onUnlock: (String) -> Unit,
    onUnlockWithRecovery: (String) -> Unit,
) {
    val strings = LocalStrings.current
    var recoveryMode by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf("") }

    PageContainer {
        Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("🔒", fontSize = 40.sp, modifier = Modifier.padding(bottom = 4.dp))
            Text(
                text = if (recoveryMode) strings.recoveryTitle else strings.unlockTitle,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            PestooField(
                value = value,
                onValueChange = { value = it },
                label = if (recoveryMode) strings.recoveryLabel else strings.passcodeLabel,
                secret = !recoveryMode,
                numeric = !recoveryMode,
                mono = recoveryMode,
                imeAction = ImeAction.Done,
                onDone = {
                    if (value.isNotBlank()) {
                        if (recoveryMode) onUnlockWithRecovery(value) else onUnlock(value)
                    }
                },
            )
            if (error != null) {
                Text(
                    text = if (error == "DECRYPT_FAILED" || error.startsWith("DECRYPT")) strings.wrongPasscode else strings.wrongPasscode,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(6.dp))
            PrimaryButton(
                text = when {
                    busy -> strings.encrypting
                    recoveryMode -> strings.unlockWithCode
                    else -> strings.unlockButton
                },
                enabled = !busy && value.isNotBlank(),
                onClick = { if (recoveryMode) onUnlockWithRecovery(value) else onUnlock(value) },
            )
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
        PestooField(
            value = passcode,
            onValueChange = { passcode = it },
            label = strings.passcodeLabel,
            secret = true,
            numeric = true,
        )
        PestooField(
            value = recovery,
            onValueChange = { recovery = it },
            label = strings.recoveryLabel,
            mono = true,
            imeAction = ImeAction.Done,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = strings.save,
                onClick = { onSubmit(passcode, recovery) },
                enabled = passcode.length >= 6 && recovery.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
