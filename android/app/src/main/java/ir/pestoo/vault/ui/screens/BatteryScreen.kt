package ir.pestoo.vault.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.vault.i18n.AppLocale
import ir.pestoo.vault.ui.LocalStrings

/** Real battery readings, read straight from the system. */
private data class BatteryState(
    val level: Int = 0,
    val charging: Boolean = false,
    val statusText: Int = 0,
    val temperature: String = "",
    val voltage: String = "",
    val health: Int = 0,
    val technology: String = "",
)

@Composable
fun BatteryScreen(
    secretCode: String,
    locale: AppLocale,
    onReveal: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val persian = locale == AppLocale.FA
    var state by remember { mutableStateOf(readBattery(context)) }
    var showSecret by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            state = readBattery(context)
            kotlinx.coroutines.delay(5_000)
        }
    }

    fun digits(input: String) = if (persian) toPersianDigits(input) else input

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = strings.batteryTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .secretTap { showSecret = true }
                .padding(vertical = 8.dp),
        )

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(170.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = digits("${state.level}%"),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (state.charging) strings.batteryCharging else strings.batteryDischarging,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            InfoLine(strings.batteryStatus, statusLabel(state, strings))
            InfoLine(strings.batteryTemperature, digits(state.temperature))
            InfoLine(strings.batteryVoltage, digits(state.voltage))
            InfoLine(strings.batteryHealth, healthLabel(state.health, strings))
            if (state.technology.isNotBlank()) {
                InfoLine(strings.batteryTechnology, state.technology)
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

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun readBattery(context: Context): BatteryState {
    val intent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull() ?: return BatteryState()

    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)

    return BatteryState(
        level = percent,
        charging = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL,
        statusText = status,
        temperature = if (tempTenths != Int.MIN_VALUE) {
            formatNumber(tempTenths / 10.0, false) + "°C"
        } else {
            "—"
        },
        voltage = if (voltageMv > 0) formatNumber(voltageMv / 1000.0, false) + " V" else "—",
        health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN),
        technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty(),
    )
}

private fun statusLabel(state: BatteryState, strings: ir.pestoo.vault.i18n.Strings): String {
    return when (state.statusText) {
        BatteryManager.BATTERY_STATUS_FULL -> strings.batteryFull
        BatteryManager.BATTERY_STATUS_CHARGING -> strings.batteryCharging
        BatteryManager.BATTERY_STATUS_DISCHARGING -> strings.batteryDischarging
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> strings.batteryNotCharging
        else -> strings.batteryUnknown
    }
}

private fun healthLabel(health: Int, strings: ir.pestoo.vault.i18n.Strings): String = when (health) {
    BatteryManager.BATTERY_HEALTH_GOOD -> strings.batteryHealthGood
    BatteryManager.BATTERY_HEALTH_OVERHEAT -> strings.batteryHealthOverheat
    BatteryManager.BATTERY_HEALTH_COLD -> strings.batteryHealthCold
    BatteryManager.BATTERY_HEALTH_DEAD -> strings.batteryHealthDead
    else -> strings.batteryUnknown
}
