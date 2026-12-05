package ir.pestoo.vault.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import ir.pestoo.vault.data.DisguiseType
import ir.pestoo.vault.ui.LocalStrings

/** Small always-available hint used inside the settings sheet. */
@Composable
fun GuideStepsText(type: DisguiseType) {
    val strings = LocalStrings.current
    val steps = when (type) {
        DisguiseType.CALCULATOR -> strings.guideCalcSteps
        DisguiseType.CALENDAR -> strings.guideCalendarSteps
        DisguiseType.NOTES -> strings.guideNotesSteps
        DisguiseType.FLASHLIGHT -> strings.guideFlashlightSteps
        DisguiseType.TIMER -> strings.guideTimerSteps
        DisguiseType.GAME -> strings.guideGameSteps
        DisguiseType.CLOCK -> strings.guideClockSteps
        DisguiseType.CONVERTER -> strings.guideConverterSteps
        DisguiseType.BATTERY -> strings.guideBatterySteps
        DisguiseType.HIDDEN -> strings.guideHiddenSteps
    }
    Text(
        text = steps,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
