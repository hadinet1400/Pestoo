package ir.pestoo.myket.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ir.pestoo.myket.data.DisguiseType
import ir.pestoo.myket.data.Jalali
import ir.pestoo.myket.data.TorchController
import ir.pestoo.myket.i18n.AppLocale
import ir.pestoo.myket.ui.LocalStrings
import ir.pestoo.myket.ui.PrimaryButton
import ir.pestoo.myket.ui.SecondaryButton
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Cover screens.
 *
 * Each one is a genuinely working app of its type; the way out is a small
 * gesture that only the owner knows about (three taps on the title, then the
 * secret code). Nothing on screen hints that a vault exists behind it.
 */
/**
 * The cover screen.
 *
 * No guide is ever drawn here: this is exactly what a stranger sees when they
 * open the app, so any hint on it would give the disguise away. The instructions
 * live inside Settings, which can only be reached after unlocking.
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
        DisguiseType.FLASHLIGHT -> FlashlightScreen(secretCode, onReveal)
        DisguiseType.TIMER -> TimerScreen(secretCode, onReveal)
        DisguiseType.GAME -> Game2048Screen(secretCode, locale, onReveal)
        DisguiseType.CLOCK -> WorldClockScreen(secretCode, locale, onReveal)
        DisguiseType.CONVERTER -> ConverterScreen(secretCode, locale, onReveal)
        DisguiseType.BATTERY -> BatteryScreen(secretCode, locale, onReveal)
        else -> CalculatorScreen(secretCode = secretCode, onReveal = onReveal)
    }
}

/** Counts taps that arrive within a short window and fires on the third. */
internal fun Modifier.secretTap(onTripleTap: () -> Unit): Modifier = pointerInput(Unit) {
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
internal fun SecretCodeDialog(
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

    val today = remember { Jalali.today() }
    val todayGregorian = remember { java.time.LocalDate.now() }

    // Resolve the displayed month for both calendars.
    val view = remember(persian, monthOffset, today) {
        if (persian) {
            val (year, month) = Jalali.shiftMonth(today.year, today.month, monthOffset)
            MonthView(
                year = year,
                month = month,
                daysInMonth = Jalali.daysInMonth(year, month),
                leading = Jalali.monthStartWeekday(year, month),
                isCurrentMonth = year == today.year && month == today.month,
                todayDay = if (year == today.year && month == today.month) today.day else -1,
            )
        } else {
            val calendar = GregorianCalendar().apply { add(Calendar.MONTH, monthOffset) }
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH) + 1
            val first = (calendar.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
            MonthView(
                year = year,
                month = month,
                daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH),
                leading = first.get(Calendar.DAY_OF_WEEK) - 1,
                isCurrentMonth = todayGregorian.year == year && todayGregorian.monthValue == month,
                todayDay = if (todayGregorian.year == year && todayGregorian.monthValue == month) {
                    todayGregorian.dayOfMonth
                } else {
                    -1
                },
            )
        }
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
                    text = if (persian) PERSIAN_MONTHS[view.month - 1] else GREGORIAN_MONTHS[view.month - 1],
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = if (persian) toFaDigits(view.year.toString()) else view.year.toString(),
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
            val cells = view.leading + view.daysInMonth
            val rows = (cells + 6) / 7
            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val index = row * 7 + col
                        val day = index - view.leading + 1
                        val inMonth = day in 1..view.daysInMonth
                        val isToday = inMonth && day == view.todayDay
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

private data class MonthView(
    val year: Int,
    val month: Int,
    val daysInMonth: Int,
    val leading: Int,
    val isCurrentMonth: Boolean,
    val todayDay: Int,
)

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


// --------------------------------------------------------------- flashlight

@Composable
fun FlashlightScreen(
    secretCode: String,
    onReveal: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? android.app.Activity

    var torchOn by remember { mutableStateOf(false) }
    var screenLightOn by remember { mutableStateOf(false) }
    var askPermission by remember { mutableStateOf(false) }
    var showSecret by remember { mutableStateOf(false) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        askPermission = false
        if (granted) {
            // Retry the exact action the user asked for.
            torchOn = TorchController.set(context, true) == TorchController.Result.Ok
        } else {
            // Denied: a screen light is a real flashlight and needs no permission.
            screenLightOn = true
        }
    }

    fun toggleTorch() {
        if (torchOn) {
            TorchController.forceOff(context)
            torchOn = false
            return
        }
        when (TorchController.set(context, true)) {
            TorchController.Result.Ok -> {
                torchOn = true
                screenLightOn = false
            }
            TorchController.Result.NeedsPermission -> askPermission = true
            TorchController.Result.Unavailable -> screenLightOn = !screenLightOn
        }
    }

    // A cover screen must not leave the LED burning in the user's pocket:
    // switching to another app or locking the phone turns it off.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        TorchController.forceOff(context)
        torchOn = false
    }

    // Turn the LED off and restore brightness when leaving the screen.
    DisposableEffect(Unit) {
        val previousBrightness = activity?.window?.attributes?.screenBrightness
        onDispose {
            TorchController.forceOff(context)
            if (activity != null && previousBrightness != null) {
                val attrs = activity.window.attributes
                attrs.screenBrightness = previousBrightness
                activity.window.attributes = attrs
            }
        }
    }

    // Screen-light mode really lights the room: full brightness, white surface.
    LaunchedEffect(screenLightOn) {
        val window = activity?.window ?: return@LaunchedEffect
        val attrs = window.attributes
        attrs.screenBrightness = if (screenLightOn) 1f else -1f
        window.attributes = attrs
    }

    val lit = torchOn || screenLightOn

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (screenLightOn) Color.White else MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(
                        if (lit) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable { toggleTorch() }
                    .secretTap { showSecret = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(ir.pestoo.myket.R.drawable.ic_fg_flashlight),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(96.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = when {
                    torchOn -> strings.torchOn
                    screenLightOn -> strings.torchScreenLightOn
                    else -> strings.torchOff
                },
                style = MaterialTheme.typography.headlineSmall,
                color = if (screenLightOn) Color.Black else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.secretTap { showSecret = true },
            )
        }
    }

    if (askPermission) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { askPermission = false },
            title = { Text(strings.torchPermissionNeeded) },
            text = { Text(strings.torchPermissionBody) },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        permissionLauncher.launch(android.Manifest.permission.CAMERA)
                    },
                ) { Text(strings.torchGrant) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        askPermission = false
                        screenLightOn = true
                    },
                ) { Text(strings.torchScreenLight) }
            },
        )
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

// -------------------------------------------------------------------- timer

@Composable
fun TimerScreen(
    secretCode: String,
    onReveal: () -> Unit,
) {
    val strings = LocalStrings.current
    var elapsed by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var showSecret by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val startedAt = System.currentTimeMillis() - elapsed
        while (running) {
            elapsed = System.currentTimeMillis() - startedAt
            kotlinx.coroutines.delay(50)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = formatStopwatch(elapsed),
            fontSize = 56.sp,
            fontWeight = FontWeight.Light,
            style = androidx.compose.ui.text.TextStyle(
                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
            ),
            modifier = Modifier
                .secretTap { showSecret = true }
                .padding(vertical = 12.dp),
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = if (running) strings.timerStop else strings.timerStart,
                onClick = { running = !running },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = strings.timerReset,
                onClick = {
                    running = false
                    elapsed = 0L
                },
                modifier = Modifier.weight(1f),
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

private fun formatStopwatch(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hundredths = (millis % 1000) / 10
    return "%02d:%02d.%02d".format(minutes, seconds, hundredths)
}
