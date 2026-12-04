package ir.pestoo.vault.ui.screens

import android.icu.util.PersianCalendar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.vault.data.DisguiseType
import ir.pestoo.vault.i18n.AppLocale
import ir.pestoo.vault.ui.LocalStrings
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Cover screens.
 *
 * Each one is a genuinely working app of its type; the way out is a small
 * gesture that only the owner knows about (three taps on the title, then the
 * secret code). Nothing on screen hints that a vault exists behind it.
 */
@Composable
fun DisguiseScreen(
    type: DisguiseType,
    secretCode: String,
    locale: AppLocale,
    onReveal: () -> Unit,
) {
    when (type) {
        DisguiseType.CALENDAR -> CalendarScreen(secretCode, locale, onReveal)
        DisguiseType.NOTES -> NotesScreen(secretCode, onReveal)
        else -> CalculatorScreen(secretCode = secretCode, onReveal = onReveal)
    }
}

/** Counts taps that arrive within a short window and fires on the third. */
private fun Modifier.secretTap(onTripleTap: () -> Unit): Modifier = pointerInput(Unit) {
    var taps = 0
    var firstTapAt = 0L
    detectTapGestures {
        val now = System.currentTimeMillis()
        if (now - firstTapAt > 900L) {
            taps = 0
            firstTapAt = now
        }
        taps += 1
        if (taps >= 3) {
            taps = 0
            onTripleTap()
        }
    }
}

@Composable
private fun SecretCodeDialog(
    secretCode: String,
    onDismiss: () -> Unit,
    onCorrect: () -> Unit,
) {
    val strings = LocalStrings.current
    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.secretCodePrompt) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (wrong) strings.secretCodeWrong else "•".repeat(entered.length),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                PinPad(
                    onDigit = { digit ->
                        if (entered.length < 8) {
                            entered += digit
                            wrong = false
                            if (entered.length == secretCode.length) {
                                if (entered == secretCode) onCorrect() else wrong = true
                            }
                        }
                    },
                    onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

// ---------------------------------------------------------------- calendar

private val PERSIAN_MONTHS = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)
private val GREGORIAN_MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)
private val WEEKDAYS_FA = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
private val WEEKDAYS_EN = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
fun CalendarScreen(
    secretCode: String,
    locale: AppLocale,
    onReveal: () -> Unit,
) {
    val persian = locale == AppLocale.FA
    var monthOffset by remember { mutableIntStateOf(0) }
    var showSecret by remember { mutableStateOf(false) }

    val base: Calendar = remember(persian) {
        if (persian) PersianCalendar() else GregorianCalendar()
    }

    val view = remember(base, monthOffset) {
        (base.clone() as Calendar).apply { add(Calendar.MONTH, monthOffset) }
    }
    val year = view.get(Calendar.YEAR)
    val month = view.get(Calendar.MONTH)
    val daysInMonth = view.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = remember(view) {
        (view.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK)
    }
    // Persian week starts on Saturday (DAY_OF_WEEK 7); Gregorian on Sunday (1).
    val leading = if (persian) (firstDayOfWeek + 1) % 7 else firstDayOfWeek - 1

    val today = remember(base) {
        Triple(
            base.get(Calendar.YEAR),
            base.get(Calendar.MONTH),
            base.get(Calendar.DAY_OF_MONTH),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "‹",
                fontSize = 26.sp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { monthOffset -= 1 }
                    .padding(top = 4.dp),
                textAlign = TextAlign.Center,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .secretTap { showSecret = true },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (persian) PERSIAN_MONTHS[month] else GREGORIAN_MONTHS[month],
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = if (persian) toFaDigits(year.toString()) else year.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "›",
                fontSize = 26.sp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { monthOffset += 1 }
                    .padding(top = 4.dp),
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
            (if (persian) WEEKDAYS_FA else WEEKDAYS_EN).forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            val cells = leading + daysInMonth
            val rows = (cells + 6) / 7
            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val index = row * 7 + col
                        val day = index - leading + 1
                        val inMonth = day in 1..daysInMonth
                        val isToday = inMonth &&
                            year == today.first && month == today.second && day == today.third
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (inMonth) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(
                                            if (isToday) MaterialTheme.colorScheme.primary
                                            else androidx.compose.ui.graphics.Color.Transparent,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (persian) toFaDigits(day.toString()) else day.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isToday) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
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

// ------------------------------------------------------------------- notes

@Composable
fun NotesScreen(
    secretCode: String,
    onReveal: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pestoo.notes", android.content.Context.MODE_PRIVATE) }
    var text by remember { mutableStateOf(prefs.getString("note", "") ?: "") }
    var showSecret by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Text(
            text = strings.notesTitle,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .fillMaxWidth()
                .secretTap { showSecret = true }
                .padding(vertical = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    prefs.edit().putString("note", it).apply()
                },
                modifier = Modifier.fillMaxSize(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                decorationBox = { inner ->
                    if (text.isEmpty()) {
                        Text(
                            text = strings.notesHint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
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

private fun toFaDigits(input: String): String = buildString(input.length) {
    for (character in input) {
        if (character in '0'..'9') append('۰' + (character - '0')) else append(character)
    }
}

/** Kept for callers that need a plain "the app is a calculator" entry point. */
@Composable
fun CalculatorDisguise(secretCode: String, onReveal: () -> Unit) {
    CalculatorScreen(secretCode = secretCode, onReveal = onReveal)
}
