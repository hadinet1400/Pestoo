package ir.pestoo.vault.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.pestoo.vault.data.formatBytes
import ir.pestoo.vault.i18n.AppLocale
import ir.pestoo.vault.ui.FilterChip
import ir.pestoo.vault.ui.InfoRow
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.ModalSheet
import ir.pestoo.vault.ui.NoticeBox
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton
import ir.pestoo.vault.ui.SectionCard
import ir.pestoo.vault.ui.SheetHandle
import ir.pestoo.vault.ui.TextButtonRow
import ir.pestoo.vault.ui.TopBar
import ir.pestoo.vault.ui.VaultViewModel

private enum class Panel { MAIN, PRIVACY, ABOUT }

@Composable
fun SettingsScreen(vm: VaultViewModel, onBack: () -> Unit) {
    val strings = LocalStrings.current
    var panel by remember { mutableStateOf(Panel.MAIN) }
    var confirmDelete by remember { mutableStateOf(false) }
    var passcodeSheet by remember { mutableStateOf(false) }

    if (panel == Panel.PRIVACY) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            TopBar(title = strings.privacyTitle, onBack = { panel = Panel.MAIN })
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    strings.privacyIntro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NoticeBox(strings.privacyNoNetwork)
                NoticeBox(strings.privacyNoKey)
                NoticeBox(strings.privacyNoAds)
                NoticeBox(strings.privacyMinimalAccess)
                NoticeBox(strings.privacyDeleteAnytime)
                Spacer(Modifier.height(24.dp))
            }
        }
        return
    }

    if (panel == Panel.ABOUT) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            TopBar(title = strings.aboutTitle, onBack = { panel = Panel.MAIN })
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🔒", style = MaterialTheme.typography.headlineLarge)
                Text(strings.appName, style = MaterialTheme.typography.headlineLarge)
                Text(
                    strings.appTagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(strings.aboutBody, style = MaterialTheme.typography.bodyMedium)
                SectionCard {
                    InfoRow(strings.version, "0.1.0")
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        TopBar(title = strings.settings, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionCard {
                InfoRow(
                    label = strings.storageUsed,
                    value = "${strings.fileCount(vm.files.count { it.deletedAt == null })} · ${
                        formatBytes(vm.storageSummary(), vm.locale == AppLocale.FA)
                    }",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.language,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            text = strings.languageFa,
                            selected = vm.locale == AppLocale.FA,
                            onClick = { vm.updateLocale(AppLocale.FA) },
                        )
                        FilterChip(
                            text = strings.languageEn,
                            selected = vm.locale == AppLocale.EN,
                            onClick = { vm.updateLocale(AppLocale.EN) },
                        )
                    }
                }
            }

            SectionCard {
                SettingsLink(strings.changePasscode) { passcodeSheet = true }
                SettingsLink(strings.privacy) { panel = Panel.PRIVACY }
                SettingsLink(strings.about) { panel = Panel.ABOUT }
            }

            SecondaryButton(text = strings.lockNow, onClick = { vm.lock() })
            PrimaryButton(text = strings.deleteAll, danger = true, onClick = { confirmDelete = true })
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        ModalSheet(onDismiss = { confirmDelete = false }) {
            SheetHandle()
            Text(strings.deleteAll, style = MaterialTheme.typography.headlineSmall)
            NoticeBox(strings.deleteAllConfirm, warning = true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = strings.cancel,
                    onClick = { confirmDelete = false },
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = strings.yesDelete,
                    danger = true,
                    onClick = {
                        confirmDelete = false
                        vm.deleteEverything()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (passcodeSheet) {
        ChangePasscodeSheet(
            onDismiss = { passcodeSheet = false },
            onSubmit = { passcode, recovery ->
                vm.changePasscode(passcode, recovery) { ok -> if (ok) passcodeSheet = false }
            },
        )
    }
}

@Composable
private fun SettingsLink(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
