package com.raremind.tools.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PomodoroWidget(modifier: Modifier = Modifier) {
    var focusMinutes by remember { mutableIntStateOf(25) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var isFocusPhase by remember { mutableStateOf(true) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var completedSessions by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning, isFocusPhase) {
        while (isRunning) {
            delay(1000L)
            if (remainingSeconds > 1) {
                remainingSeconds -= 1
            } else {
                if (isFocusPhase) completedSessions += 1
                isFocusPhase = !isFocusPhase
                remainingSeconds = (if (isFocusPhase) focusMinutes else breakMinutes) * 60
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = focusMinutes == 25,
                    onClick = {
                        isRunning = false
                        focusMinutes = 25
                        breakMinutes = 5
                        isFocusPhase = true
                        remainingSeconds = 25 * 60
                    },
                    label = { Text("25m / 5m") }
                )
                FilterChip(
                    selected = focusMinutes == 50,
                    onClick = {
                        isRunning = false
                        focusMinutes = 50
                        breakMinutes = 10
                        isFocusPhase = true
                        remainingSeconds = 50 * 60
                    },
                    label = { Text("50m / 10m") }
                )
                FilterChip(
                    selected = focusMinutes == 15,
                    onClick = {
                        isRunning = false
                        focusMinutes = 15
                        breakMinutes = 3
                        isFocusPhase = true
                        remainingSeconds = 15 * 60
                    },
                    label = { Text("15m / 3m") }
                )
            }

            Surface(
                shape = CircleShape,
                color = if (isFocusPhase) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = if (isFocusPhase) "Focus Session" else "Break Time",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isFocusPhase) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = ToolExec.formatDurationSeconds(remainingSeconds.toLong()),
                style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Completed focus blocks: $completedSessions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TimerControlsRow(
                isRunning = isRunning,
                onToggleRun = { isRunning = !isRunning },
                onReset = {
                    isRunning = false
                    isFocusPhase = true
                    remainingSeconds = focusMinutes * 60
                }
            )
        }
    }
}

@Composable
fun StopwatchWidget(modifier: Modifier = Modifier) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    val laps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(isRunning) {
        var lastTick = System.currentTimeMillis()
        while (isRunning) {
            delay(50L)
            val now = System.currentTimeMillis()
            elapsedMs += (now - lastTick).coerceAtLeast(0L)
            lastTick = now
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = formatMillis(elapsedMs),
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.primary
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compact = maxWidth < 310.dp
                if (compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("stopwatch_toggle_button")
                        ) {
                            Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.size(6.dp))
                            Text(if (isRunning) "Pause" else "Start")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { if (elapsedMs > 0L) laps.add(0, elapsedMs) },
                                enabled = elapsedMs > 0L,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text("Lap")
                            }
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    elapsedMs = 0L
                                    laps.clear()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            modifier = Modifier
                                .weight(1.2f)
                                .minimumInteractiveComponentSize()
                                .testTag("stopwatch_toggle_button")
                        ) {
                            Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.size(4.dp))
                            Text(if (isRunning) "Pause" else "Start")
                        }
                        FilledTonalButton(
                            onClick = { if (elapsedMs > 0L) laps.add(0, elapsedMs) },
                            enabled = elapsedMs > 0L,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Lap")
                        }
                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                elapsedMs = 0L
                                laps.clear()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            if (laps.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Laps (${laps.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        laps.take(10).forEachIndexed { idx, lapTime ->
                            val lapNumber = laps.size - idx
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Lap $lapNumber", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = formatMillis(lapTime),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntervalTimerWidget(modifier: Modifier = Modifier) {
    var workSec by remember { mutableIntStateOf(30) }
    var restSec by remember { mutableIntStateOf(15) }
    var totalRounds by remember { mutableIntStateOf(6) }
    var currentRound by remember { mutableIntStateOf(1) }
    var isWork by remember { mutableStateOf(true) }
    var remaining by remember { mutableIntStateOf(30) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, currentRound, isWork) {
        while (isRunning) {
            delay(1000L)
            if (remaining > 1) {
                remaining -= 1
            } else if (isWork) {
                isWork = false
                remaining = restSec
            } else if (currentRound < totalRounds) {
                currentRound += 1
                isWork = true
                remaining = workSec
            } else {
                isRunning = false
                isWork = true
                currentRound = 1
                remaining = workSec
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("30s / 15s · 6r", 30, 15) to 6,
                    Triple("40s / 20s · 8r", 40, 20) to 8,
                    Triple("45s / 15s · 10r", 45, 15) to 10
                ).forEach { (cfg, rounds) ->
                    FilterChip(
                        selected = workSec == cfg.second && restSec == cfg.third && totalRounds == rounds,
                        onClick = {
                            isRunning = false
                            workSec = cfg.second
                            restSec = cfg.third
                            totalRounds = rounds
                            currentRound = 1
                            isWork = true
                            remaining = cfg.second
                        },
                        label = { Text(cfg.first) }
                    )
                }
            }

            Text(
                text = "${if (isWork) "WORK" else "REST"} · Round $currentRound / $totalRounds",
                style = MaterialTheme.typography.titleMedium,
                color = if (isWork) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )

            Text(
                text = ToolExec.formatDurationSeconds(remaining.toLong()),
                style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            TimerControlsRow(
                isRunning = isRunning,
                onToggleRun = { isRunning = !isRunning },
                onReset = {
                    isRunning = false
                    currentRound = 1
                    isWork = true
                    remaining = workSec
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathingGuideWidget(modifier: Modifier = Modifier) {
    var modeBox by remember { mutableStateOf(true) } // true = 4-4-4-4 Box, false = 4-7-8 Calm
    var isRunning by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(4) }

    val phases = remember(modeBox) {
        if (modeBox) {
            listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4, "Hold" to 4)
        } else {
            listOf("Inhale" to 4, "Hold" to 7, "Exhale" to 8)
        }
    }

    LaunchedEffect(isRunning, modeBox) {
        while (isRunning) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft -= 1
            } else {
                phaseIndex = (phaseIndex + 1) % phases.size
                secondsLeft = phases[phaseIndex].second
            }
        }
    }

    val currentPhase = phases[phaseIndex]
    val targetScale = when (currentPhase.first) {
        "Inhale" -> 1.2f
        "Hold" -> if (phaseIndex == 1) 1.2f else 0.85f
        else -> 0.85f
    }
    val circleScale by animateFloatAsState(
        targetValue = if (isRunning) targetScale else 1.0f,
        animationSpec = tween(durationMillis = 850),
        label = "breath_scale"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = modeBox,
                    onClick = {
                        isRunning = false
                        modeBox = true
                        phaseIndex = 0
                        secondsLeft = 4
                    },
                    label = { Text("Box (4-4-4-4)") }
                )
                FilterChip(
                    selected = !modeBox,
                    onClick = {
                        isRunning = false
                        modeBox = false
                        phaseIndex = 0
                        secondsLeft = 4
                    },
                    label = { Text("Relax (4-7-8)") }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .scale(circleScale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = currentPhase.first,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${secondsLeft}s",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            TimerControlsRow(
                isRunning = isRunning,
                onToggleRun = { isRunning = !isRunning },
                onReset = {
                    isRunning = false
                    phaseIndex = 0
                    secondsLeft = phases.first().second
                }
            )
        }
    }
}

@Composable
fun TypingWpmWidget(modifier: Modifier = Modifier) {
    val prompts = remember {
        listOf(
            "Fast tools save hours every week when every tap responds immediately.",
            "Clean code and steady focus turn small ideas into reliable mobile apps.",
            "Practice typing smoothly without rushing and accuracy will lift your speed."
        )
    }
    var promptIndex by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var startTimeMs by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    val target = prompts[promptIndex]
    val isComplete = typed.length >= target.length

    LaunchedEffect(startTimeMs, isComplete) {
        while (startTimeMs > 0L && !isComplete) {
            delay(200L)
            elapsedMs = System.currentTimeMillis() - startTimeMs
        }
    }

    val correctChars = typed.indices.count { i -> i < target.length && typed[i] == target[i] }
    val accuracy = if (typed.isEmpty()) 100 else ((correctChars.toDouble() / typed.length) * 100.0).roundToInt()
    val minutes = (elapsedMs / 60000.0).coerceAtLeast(1.0 / 60.0)
    val wpm = if (startTimeMs == 0L || typed.isEmpty()) 0 else ((correctChars / 5.0) / minutes).roundToInt()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = target,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }

            OutlinedTextField(
                value = typed,
                onValueChange = { next ->
                    if (startTimeMs == 0L && next.isNotEmpty()) {
                        startTimeMs = System.currentTimeMillis()
                    }
                    typed = next
                    if (next.length >= target.length && startTimeMs > 0L) {
                        elapsedMs = System.currentTimeMillis() - startTimeMs
                    }
                },
                label = { Text("Start typing the sentence above") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("typing_wpm_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Speed", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "$wpm WPM",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Accuracy", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "$accuracy%",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        typed = ""
                        startTimeMs = 0L
                        elapsedMs = 0L
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Restart")
                }
                FilledTonalButton(
                    onClick = {
                        promptIndex = (promptIndex + 1) % prompts.size
                        typed = ""
                        startTimeMs = 0L
                        elapsedMs = 0L
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Next Prompt")
                }
            }
        }
    }
}

@Composable
private fun TimerControlsRow(
    isRunning: Boolean,
    onToggleRun: () -> Unit,
    onReset: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compact = maxWidth < 280.dp
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleRun,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("timer_toggle_button")
                ) {
                    Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.size(6.dp))
                    Text(if (isRunning) "Pause" else "Start")
                }
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Reset")
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleRun,
                    modifier = Modifier
                        .weight(1.3f)
                        .minimumInteractiveComponentSize()
                        .testTag("timer_toggle_button")
                ) {
                    Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.size(6.dp))
                    Text(if (isRunning) "Pause" else "Start")
                }
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Reset")
                }
            }
        }
    }
}

private fun formatMillis(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val centis = (ms % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
}
