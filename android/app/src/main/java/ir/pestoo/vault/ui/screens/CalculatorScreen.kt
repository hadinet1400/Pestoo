package ir.pestoo.vault.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong

/**
 * Calculator disguise.
 *
 * This is a working calculator, not a picture of one: the arithmetic is real
 * so the app behaves like the thing it claims to be. Typing the secret code
 * and pressing "=" is the only way through to the lock screen.
 */
@Composable
fun CalculatorScreen(
    secretCode: String,
    onReveal: () -> Unit,
) {
    var display by remember { mutableStateOf("0") }
    var accumulator by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<Char?>(null) }
    var freshEntry by remember { mutableStateOf(true) }

    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val rounded = value.roundToLong()
        return if (value == rounded.toDouble()) rounded.toString()
        else String.format(java.util.Locale.US, "%.8f", value).trimEnd('0').trimEnd('.')
    }

    fun apply(left: Double, op: Char, right: Double): Double = when (op) {
        '+' -> left + right
        '-' -> left - right
        '×' -> left * right
        '÷' -> if (right == 0.0) Double.NaN else left / right
        else -> right
    }

    /**
     * After an operator or "=" the display holds the previous result, so the
     * next digit must replace it instead of appending. Without this, 5 × 3
     * produced "53" and multiplication appeared to be broken.
     */
    fun digit(char: Char) {
        if (freshEntry) {
            display = char.toString()
            freshEntry = false
            return
        }
        display = when {
            display == "0" -> char.toString()
            display == "Error" -> char.toString()
            display.length >= 12 -> display
            else -> display + char
        }
    }

    fun operator(op: Char) {
        val current = display.toDoubleOrNull() ?: 0.0
        accumulator = if (accumulator != null && pendingOp != null && !freshEntry) {
            apply(accumulator as Double, pendingOp as Char, current)
        } else {
            current
        }
        accumulator?.let { display = format(it) }
        pendingOp = op
        freshEntry = true
    }

    fun equals() {
        val left = accumulator
        val op = pendingOp
        if (left != null && op != null) {
            display = format(apply(left, op, display.toDoubleOrNull() ?: 0.0))
            accumulator = null
            pendingOp = null
            freshEntry = true
        }
    }

    fun onKey(label: String) {
        when (label) {
            "AC" -> {
                display = "0"
                accumulator = null
                pendingOp = null
                freshEntry = true
            }
            "⌫" -> {
                display = if (display.length <= 1) "0" else display.dropLast(1)
                freshEntry = display == "0"
            }
            "=" -> {
                // Secret path: the displayed value is exactly the disguise code.
                if (secretCode.isNotEmpty() && display == secretCode) {
                    onReveal()
                    return
                }
                equals()
            }
            "±" -> display = if (display.startsWith("-")) display.drop(1) else "-$display"
            "%" -> display = format((display.toDoubleOrNull() ?: 0.0) / 100.0)
            "+", "-", "×", "÷" -> operator(label.first())
            "." -> {
                if (freshEntry) {
                    display = "0."
                    freshEntry = false
                } else if (!display.contains('.') && display != "Error") {
                    display += "."
                }
            }
            else -> if (label.length == 1 && label[0].isDigit()) digit(label[0])
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 400.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text = display,
                fontSize = 54.sp,
                fontWeight = FontWeight.Light,
                // Numbers are read left-to-right even inside a Persian UI;
                // without this the digits reorder in RTL layout.
                textAlign = TextAlign.End,
                style = androidx.compose.ui.text.TextStyle(
                    textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp, end = 6.dp),
            )

            val rows = listOf(
                listOf("AC", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
            )

            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { label ->
                        CalcKey(
                            label = label,
                            modifier = Modifier.weight(1f),
                            onClick = { onKey(label) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CalcKey(label = "0", wide = true, modifier = Modifier.weight(2f)) { onKey("0") }
                CalcKey(label = ".", modifier = Modifier.weight(1f)) { onKey(".") }
                CalcKey(label = "=", modifier = Modifier.weight(1f)) { onKey("=") }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    onClick: () -> Unit,
) {
    val isOperator = label in setOf("÷", "×", "-", "+", "=")
    val isFunction = label in setOf("AC", "⌫", "%", "±")

    val container = when {
        label == "=" -> MaterialTheme.colorScheme.primary
        isOperator -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        isFunction -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        label == "=" -> MaterialTheme.colorScheme.onPrimary
        isOperator -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(64.dp)
            .clip(if (wide) RoundedCornerShape(32.dp) else CircleShape)
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 1) 20.sp else 25.sp,
            fontWeight = FontWeight.Medium,
            color = content,
        )
    }
}
