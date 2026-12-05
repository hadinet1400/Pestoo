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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.pestoo.vault.R
import ir.pestoo.vault.data.DisguiseType
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.PrimaryButton

/**
 * One-time coach mark for the cover screen.
 *
 * It has to explain how to reach the lock without becoming a permanent label
 * that gives the disguise away, so it is shown on the first open of each
 * disguise type only, and can be dismissed with a single tap.
 */
@Composable
fun DisguiseGuide(type: DisguiseType, onDismiss: () -> Unit) {
    val strings = LocalStrings.current

    val (steps, iconRes) = when (type) {
        DisguiseType.CALCULATOR -> strings.guideCalcSteps to R.drawable.ic_fg_calculator
        DisguiseType.CALENDAR -> strings.guideCalendarSteps to R.drawable.ic_fg_calendar
        DisguiseType.NOTES -> strings.guideNotesSteps to R.drawable.ic_fg_notes
        DisguiseType.FLASHLIGHT -> strings.guideFlashlightSteps to R.drawable.ic_fg_flashlight
        DisguiseType.TIMER -> strings.guideTimerSteps to R.drawable.ic_fg_timer
        DisguiseType.HIDDEN -> strings.guideHiddenSteps to R.drawable.ic_fg_invisible
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = strings.guideTitle,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }

                Text(
                    text = steps,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = strings.guideNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(2.dp))
                PrimaryButton(text = strings.guideDismiss, onClick = onDismiss)
            }
        }
    }
}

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
        DisguiseType.HIDDEN -> strings.guideHiddenSteps
    }
    Text(
        text = steps,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
