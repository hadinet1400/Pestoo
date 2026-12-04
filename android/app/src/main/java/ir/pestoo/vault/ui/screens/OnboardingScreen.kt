package ir.pestoo.vault.ui.screens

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.pestoo.vault.ui.LocalStrings
import ir.pestoo.vault.ui.PrimaryButton
import ir.pestoo.vault.ui.SecondaryButton

private data class Slide(val icon: String, val title: String, val body: String)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val strings = LocalStrings.current
    val slides = remember {
        listOf(
            Slide("🔒", strings.onboardingTitle1, strings.onboardingBody1),
            Slide("✈️", strings.onboardingTitle2, strings.onboardingBody2),
            Slide("🔑", strings.onboardingTitle3, strings.onboardingBody3),
        )
    }
    var index by remember { mutableIntStateOf(0) }
    val slide = slides[index.coerceIn(0, slides.lastIndex)]
    val isLast = index == slides.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(slide.icon, fontSize = 46.sp)
        Spacer(Modifier.height(24.dp))
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = slide.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )

        Spacer(Modifier.height(40.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            slides.indices.forEach { dot ->
                val active = dot == index
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(width = if (active) 20.dp else 7.dp, height = 7.dp),
                ) {}
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (index > 0) {
                SecondaryButton(
                    text = strings.back,
                    onClick = { index -= 1 },
                    modifier = Modifier.weight(1f),
                )
            }
            PrimaryButton(
                text = if (isLast) strings.onboardingStart else strings.onboardingNext,
                onClick = { if (isLast) onDone() else index += 1 },
                modifier = Modifier.weight(if (index > 0) 1f else 2f),
            )
        }
    }
}

@Composable
fun PageContainer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            content = { content() },
        )
    }
}
