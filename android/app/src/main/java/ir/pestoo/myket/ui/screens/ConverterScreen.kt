package ir.pestoo.myket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.myket.i18n.AppLocale
import ir.pestoo.myket.ui.FilterChip
import ir.pestoo.myket.ui.LocalStrings
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Unit converter cover screen.
 *
 * Every conversion is real arithmetic on real units, done offline — nothing is
 * faked, so a stranger who uses it sees an ordinary converter app.
 */
private class Measure(
    val fa: String,
    val en: String,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double,
)

private fun linear(fa: String, en: String, factor: Double) =
    Measure(fa, en, { it * factor }, { it / factor })

private class Category(val fa: String, val en: String, val units: List<Measure>)

private val CATEGORIES: List<Category> = listOf(
    Category(
        "طول", "Length",
        listOf(
            linear("متر", "Metre", 1.0),
            linear("کیلومتر", "Kilometre", 1000.0),
            linear("سانتی‌متر", "Centimetre", 0.01),
            linear("میلی‌متر", "Millimetre", 0.001),
            linear("اینچ", "Inch", 0.0254),
            linear("فوت", "Foot", 0.3048),
            linear("مایل", "Mile", 1609.344),
        ),
    ),
    Category(
        "وزن", "Weight",
        listOf(
            linear("کیلوگرم", "Kilogram", 1.0),
            linear("گرم", "Gram", 0.001),
            linear("تن", "Tonne", 1000.0),
            linear("پوند", "Pound", 0.45359237),
            linear("اونس", "Ounce", 0.028349523125),
        ),
    ),
    Category(
        "دما", "Temperature",
        listOf(
            Measure("سلسیوس", "Celsius", { it }, { it }),
            Measure("فارنهایت", "Fahrenheit", { (it - 32.0) * 5.0 / 9.0 }, { it * 9.0 / 5.0 + 32.0 }),
            Measure("کلوین", "Kelvin", { it - 273.15 }, { it + 273.15 }),
        ),
    ),
    Category(
        "حجم", "Volume",
        listOf(
            linear("لیتر", "Litre", 1.0),
            linear("میلی‌لیتر", "Millilitre", 0.001),
            linear("گالن", "Gallon", 3.785411784),
        ),
    ),
    Category(
        "مساحت", "Area",
        listOf(
            linear("متر مربع", "Square metre", 1.0),
            linear("کیلومتر مربع", "Square kilometre", 1_000_000.0),
            linear("هکتار", "Hectare", 10_000.0),
            linear("فوت مربع", "Square foot", 0.09290304),
        ),
    ),
)

@Composable
fun ConverterScreen(
    secretCode: String,
    locale: AppLocale,
    onReveal: () -> Unit,
) {
    val strings = LocalStrings.current
    val persian = locale == AppLocale.FA

    var categoryIndex by remember { mutableStateOf(0) }
    var fromIndex by remember { mutableStateOf(0) }
    var toIndex by remember { mutableStateOf(1) }
    var input by remember { mutableStateOf("1") }
    var showSecret by remember { mutableStateOf(false) }
    var fromMenu by remember { mutableStateOf(false) }
    var toMenu by remember { mutableStateOf(false) }

    val category = CATEGORIES[categoryIndex]
    val units = category.units
    val fromUnit = units.getOrElse(fromIndex) { units.first() }
    val toUnit = units.getOrElse(toIndex) { units.last() }

    fun unitName(unit: Measure) = if (persian) unit.fa else unit.en

    val value = input.replace(',', '.').replace('٫', '.').toDoubleOrNull()
    val result: String? = value?.let {
        val base = fromUnit.toBase(it)
        formatNumber(toUnit.fromBase(base), persian)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = strings.converterTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .secretTap { showSecret = true }
                .padding(vertical = 8.dp),
        )

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CATEGORIES.forEachIndexed { index, item ->
                    FilterChip(
                        text = if (persian) item.fa else item.en,
                        selected = index == categoryIndex,
                        onClick = {
                            categoryIndex = index
                            fromIndex = 0
                            toIndex = 1
                        },
                    )
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = { text -> input = text.take(18) },
                label = { Text(strings.converterValue) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    MeasureButton(
                        label = unitName(fromUnit),
                        caption = strings.converterFrom,
                        onClick = { fromMenu = true },
                    )
                    DropdownMenu(expanded = fromMenu, onDismissRequest = { fromMenu = false }) {
                        units.forEachIndexed { index, unit ->
                            DropdownMenuItem(
                                text = { Text(unitName(unit)) },
                                onClick = {
                                    fromIndex = index
                                    fromMenu = false
                                },
                            )
                        }
                    }
                }
                Text(
                    text = "←",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable {
                        val swap = fromIndex
                        fromIndex = toIndex
                        toIndex = swap
                    },
                )
                Box(modifier = Modifier.weight(1f)) {
                    MeasureButton(
                        label = unitName(toUnit),
                        caption = strings.converterTo,
                        onClick = { toMenu = true },
                    )
                    DropdownMenu(expanded = toMenu, onDismissRequest = { toMenu = false }) {
                        units.forEachIndexed { index, unit ->
                            DropdownMenuItem(
                                text = { Text(unitName(unit)) },
                                onClick = {
                                    toIndex = index
                                    toMenu = false
                                },
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = strings.converterResult,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = result ?: "—",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = unitName(toUnit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
private fun MeasureButton(label: String, caption: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Rounds to at most six decimals and drops trailing zeros. */
internal fun formatNumber(value: Double, persian: Boolean): String {
    if (!value.isFinite()) return "—"
    val rounded = BigDecimal(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros()
    val text = if (rounded.scale() <= 0) {
        rounded.toBigInteger().toString()
    } else {
        rounded.toPlainString()
    }
    return if (persian) toPersianDigits(text) else text
}

internal fun toPersianDigits(input: String): String = buildString(input.length) {
    for (character in input) {
        when {
            character in '0'..'9' -> append('۰' + (character - '0'))
            character == '.' -> append('٫')
            else -> append(character)
        }
    }
}
