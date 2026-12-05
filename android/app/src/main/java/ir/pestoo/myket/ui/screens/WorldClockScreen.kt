package ir.pestoo.myket.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.myket.i18n.AppLocale
import ir.pestoo.myket.ui.LocalStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * World clock cover screen.
 *
 * The times are computed from the device clock and real time zones, so the
 * screen is always correct offline — nothing is faked.
 */
private data class City(val fa: String, val en: String, val zone: String)

private val CITIES = listOf(
    City("تهران", "Tehran", "Asia/Tehran"),
    City("دبی", "Dubai", "Asia/Dubai"),
    City("لندن", "London", "Europe/London"),
    City("نیویورک", "New York", "America/New_York"),
    City("توکیو", "Tokyo", "Asia/Tokyo"),
)

@Composable
fun WorldClockScreen(
    secretCode: String,
    locale: AppLocale,
    onReveal: () -> Unit,
) {
    val strings = LocalStrings.current
    val persian = locale == AppLocale.FA
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var showSecret by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = strings.clockTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .secretTap { showSecret = true }
                .padding(vertical = 8.dp),
        )

        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CITIES.forEach { city ->
                val zone = TimeZone.getTimeZone(city.zone)
                val timeFormat = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = zone }
                val dayFormat = SimpleDateFormat("EEE", if (persian) Locale("fa", "IR") else Locale.US)
                    .apply { timeZone = zone }
                val time = timeFormat.format(Date(now))
                val day = dayFormat.format(Date(now))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (if (persian) city.fa else city.en).take(1),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (persian) city.fa else city.en,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = day,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = if (persian) toFaClock(time) else time,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Light,
                        textAlign = TextAlign.End,
                        style = androidx.compose.ui.text.TextStyle(
                            textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                        ),
                    )
                }
            }
        }
    }

    if (showSecret) {
        SecretCodeDialog(
            secretCode = secretCode,
            onDismiss = { showSecret = false },
            onCorrect = {
                showSecret = false
                onReveal()
            },
        )
    }
}

private fun toFaClock(input: String): String = buildString(input.length) {
    for (character in input) {
        when {
            character in '0'..'9' -> append('۰' + (character - '0'))
            character == ':' -> append('٫')
            else -> append(character)
        }
    }
}
