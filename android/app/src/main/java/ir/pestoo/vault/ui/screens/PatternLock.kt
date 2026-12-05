package ir.pestoo.vault.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/**
 * 3×3 pattern grid.
 *
 * The drawn path becomes a digit string ("0124"), which is then treated as the
 * passcode by the same key-derivation path as a PIN. Nothing extra is stored.
 */
@Composable
fun PatternLock(
    modifier: Modifier = Modifier,
    onComplete: (String) -> Unit,
) {
    var selected by remember { mutableStateOf<List<Int>>(emptyList()) }
    var pointer by remember { mutableStateOf<Offset?>(null) }

    val activeColor = MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.outline
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    /**
     * Nearest dot within a generous radius.
     *
     * The old test only accepted a touch very close to the centre (0.42 of a
     * cell), so dragging quickly skipped dots and the same pattern produced a
     * different string each time — which read as "the pattern does not save".
     * Now the nearest dot wins anywhere inside its cell.
     */
    fun nodeAt(position: Offset, size: Float): Int? {
        val cell = size / 3f
        var best: Int? = null
        var bestDistance = Float.MAX_VALUE
        for (index in 0 until 9) {
            val centerX = (index % 3 + 0.5f) * cell
            val centerY = (index / 3 + 0.5f) * cell
            val distance = hypot(position.x - centerX, position.y - centerY)
            if (distance <= cell * 0.62f && distance < bestDistance) {
                bestDistance = distance
                best = index
            }
        }
        return best
    }

    Box(
        modifier = modifier
            .size(280.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        pointer = start
                        val hit = nodeAt(start, size.width.toFloat())
                        selected = if (hit != null) listOf(hit) else emptyList()
                    },
                    onDrag = { change, _ ->
                        pointer = change.position
                        val hit = nodeAt(change.position, size.width.toFloat())
                        if (hit != null && hit !in selected) selected = selected + hit
                    },
                    onDragEnd = {
                        pointer = null
                        if (selected.size >= 4) onComplete(selected.joinToString(""))
                        selected = emptyList()
                    },
                    onDragCancel = {
                        pointer = null
                        selected = emptyList()
                    },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = size.width / 3f
            fun centerOf(index: Int) = Offset(
                (index % 3 + 0.5f) * cell,
                (index / 3 + 0.5f) * cell,
            )

            for (index in 0 until 9) {
                val center = centerOf(index)
                val active = index in selected
                if (active) {
                    drawCircle(fillColor, radius = cell * 0.30f, center = center)
                }
                drawCircle(
                    color = if (active) activeColor else idleColor,
                    radius = cell * 0.10f,
                    center = center,
                )
            }

            for (index in 0 until selected.size - 1) {
                drawLine(
                    color = activeColor,
                    start = centerOf(selected[index]),
                    end = centerOf(selected[index + 1]),
                    strokeWidth = cell * 0.06f,
                    cap = StrokeCap.Round,
                )
            }

            val tail = pointer
            if (tail != null && selected.isNotEmpty()) {
                drawLine(
                    color = activeColor.copy(alpha = 0.5f),
                    start = centerOf(selected.last()),
                    end = tail,
                    strokeWidth = cell * 0.06f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** Numeric keypad used for PIN entry and confirmation. */
@Composable
fun PinPad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9")
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        keys.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { key ->
                    KeyButton(text = key, onClick = { onDigit(key.first()) }, modifier = Modifier.weight(1f))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.weight(1f))
            KeyButton(text = "0", onClick = { onDigit('0') }, modifier = Modifier.weight(1f))
            KeyButton(text = "⌫", onClick = onBackspace, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun KeyButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.headlineSmall)
    }
}

/** Row of filled dots showing how many characters have been entered. */
@Composable
fun PinDots(length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(length.coerceAtLeast(6)) { index ->
            val filled = index < length
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .border(
                        1.dp,
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        CircleShape,
                    ),
            )
        }
    }
}
