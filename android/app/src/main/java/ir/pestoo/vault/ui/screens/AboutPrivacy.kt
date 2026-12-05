package ir.pestoo.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.pestoo.vault.BuildConfig
import ir.pestoo.vault.R
import ir.pestoo.vault.ui.InfoRow
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.SectionCard
import ir.pestoo.vault.ui.TopBar
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton
import androidx.compose.ui.platform.LocalContext

/**
 * About and Privacy.
 *
 * Both are written to be usable as store listing material: short sections,
 * no marketing superlatives, and every claim matches what the code does.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        TopBar(title = strings.aboutTitle, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            RoundedCornerShape(22.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(strings.appName, style = MaterialTheme.typography.headlineLarge)
                Text(
                    strings.appTagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                strings.aboutBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            SectionCard {
                InfoRow(strings.version, BuildConfig.VERSION_NAME)
                InfoRow(strings.buildLabel, BuildConfig.VERSION_CODE.toString())
                if (BuildConfig.STORE == "myket") {
                    InfoRow(strings.aboutContact, "Myket")
                }
            }

            Text(
                strings.aboutFeatures,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    strings.aboutFeature1,
                    strings.aboutFeature2,
                    strings.aboutFeature3,
                    strings.aboutFeature4,
                    strings.aboutFeature5,
                    strings.aboutFeature6,
                ).forEach { feature ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Text(feature, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(strings.aboutDev, style = MaterialTheme.typography.bodySmall)
                    Text(
                        strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        strings.aboutCopyright,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                strings.supportTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                strings.supportBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                strings.supportEmailBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(
                text = strings.supportEmail,
                onClick = { openEmail(context, strings.appName) },
            )
            SecondaryButton(
                text = strings.supportChannel,
                onClick = { openEitaa(context) },
            )

            Text(
                strings.aboutCopyright,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        TopBar(title = strings.privacyTitle, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                strings.privacyIntro,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PrivacySection(strings.privacySectionData, strings.privacyDataBody)
            PrivacySection(strings.privacySectionEncryption, strings.privacyEncryptionBody)
            PrivacySection(strings.privacySectionPerms, strings.privacyPermsBody)
            PrivacySection(strings.privacySectionBackup, strings.privacyBackupBody)
            PrivacySection(strings.privacySectionDelete, strings.privacyDeleteBody)
            PrivacySection(strings.privacySectionChildren, strings.privacyChildrenBody)
            PrivacySection(strings.privacySectionChanges, strings.privacyChangesBody)
            PrivacySection(strings.privacySectionContact, strings.privacyContactBody)
            PrimaryButton(
                text = strings.supportEmail,
                onClick = { openEmail(context, strings.appName) },
            )
            SecondaryButton(
                text = strings.supportChannel,
                onClick = { openEitaa(context) },
            )

            Text(
                strings.privacyUpdated,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

/** Opens the user's mail app addressed to the support inbox. */
private fun openEmail(context: android.content.Context, appName: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
        data = android.net.Uri.parse("mailto:$SUPPORT_EMAIL")
        putExtra(android.content.Intent.EXTRA_SUBJECT, "$appName — پشتیبانی")
    }
    runCatching { context.startActivity(intent) }
        .onFailure {
            // No mail app installed: copy the address instead of failing silently.
            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
            clipboard?.setPrimaryClip(
                android.content.ClipData.newPlainText("email", SUPPORT_EMAIL),
            )
            android.widget.Toast.makeText(
                context,
                SUPPORT_EMAIL,
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
}

/** Opens the support channel in Eitaa, falling back to the browser. */
private fun openEitaa(context: android.content.Context) {
    val url = EITAA_URL
    val inApp = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse(url),
    ).apply {
        setPackage("ir.eitaa.messenger")
    }
    val fallback = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse(url),
    )
    runCatching { context.startActivity(inApp) }
        .recoverCatching { context.startActivity(fallback) }
}

@Composable
private fun PrivacySection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val SUPPORT_EMAIL = "mihanp20@gmail.com"
private const val EITAA_URL = "https://eitaa.com/majaziwc"
