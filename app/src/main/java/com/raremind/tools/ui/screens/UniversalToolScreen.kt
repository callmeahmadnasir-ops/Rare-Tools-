package com.raremind.tools.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raremind.tools.R
import com.raremind.tools.domain.tools.ToolCatalog
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import com.raremind.tools.ui.components.BreathingGuideWidget
import com.raremind.tools.ui.components.IntervalTimerWidget
import com.raremind.tools.ui.components.PomodoroWidget
import com.raremind.tools.ui.components.StopwatchWidget
import com.raremind.tools.ui.components.TypingWpmWidget
import com.raremind.tools.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UniversalToolScreen(
    toolId: String,
    onNavigateBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tool = remember(toolId) { ToolCatalog.findById(toolId) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = tool?.title ?: "Tool",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("universal_tool_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (tool == null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Tool not found", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = onNavigateBack) {
                            Text("Go Back")
                        }
                    }
                }
                return@Box
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "tool_meta") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = ToolCatalog.categoryIcon(tool.category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tool.category.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = tool.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (tool.kind) {
                    ToolKind.TIMER_POMODORO -> item(key = "pomodoro") { PomodoroWidget() }
                    ToolKind.TIMER_STOPWATCH -> item(key = "stopwatch") { StopwatchWidget() }
                    ToolKind.TIMER_INTERVAL -> item(key = "interval") { IntervalTimerWidget() }
                    ToolKind.TIMER_BREATHING -> item(key = "breathing") { BreathingGuideWidget() }
                    ToolKind.TYPING_WPM -> item(key = "typing") { TypingWpmWidget() }
                    else -> item(key = "standard_engine") {
                        StandardToolBody(
                            tool = tool,
                            onShowMessage = onShowMessage
                        )
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StandardToolBody(
    tool: UtilityToolDef,
    onShowMessage: (String) -> Unit
) {
    val fieldValues = remember(tool.id) {
        mutableStateMapOf<String, String>().apply {
            tool.fields.forEach { field ->
                put(field.key, defaultFieldValue(field))
            }
        }
    }
    var runNonce by remember(tool.id) { mutableIntStateOf(0) }
    var lastResult by remember(tool.id) {
        mutableStateOf(
            runCatching { tool.execute(fieldValues.toMap()) }
                .getOrElse { ToolResultOutput("Ready") }
        )
    }

    val runTool: () -> Unit = {
        runNonce += 1
        lastResult = runCatching { tool.execute(fieldValues.toMap()) }
            .getOrElse { e -> ToolResultOutput(headline = e.message ?: "Error", isError = true) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (tool.fields.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    tool.fields.forEach { field ->
                        when (field) {
                            is ToolField.NumberField -> {
                                OutlinedTextField(
                                    value = fieldValues[field.key].orEmpty(),
                                    onValueChange = { updated ->
                                        fieldValues[field.key] = updated
                                        runTool()
                                    },
                                    label = { Text(field.label) },
                                    placeholder = if (field.hint.isNotEmpty()) {
                                        { Text(field.hint) }
                                    } else null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (field.allowDecimal) {
                                            KeyboardType.Decimal
                                        } else {
                                            KeyboardType.Number
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tool_field_${field.key}")
                                )
                            }

                            is ToolField.TextField -> {
                                OutlinedTextField(
                                    value = fieldValues[field.key].orEmpty(),
                                    onValueChange = { updated ->
                                        fieldValues[field.key] = updated
                                        runTool()
                                    },
                                    label = { Text(field.label) },
                                    placeholder = if (field.hint.isNotEmpty()) {
                                        { Text(field.hint) }
                                    } else null,
                                    singleLine = field.singleLine,
                                    minLines = if (field.singleLine) 1 else field.minLines,
                                    maxLines = if (field.singleLine) 1 else 10,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tool_field_${field.key}")
                                )
                            }

                            is ToolField.ChoiceField -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = field.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val selectedOption = fieldValues[field.key]
                                        ?: field.options.getOrElse(field.defaultIndex) { "" }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        field.options.forEach { opt ->
                                            FilterChip(
                                                selected = selectedOption == opt,
                                                onClick = {
                                                    fieldValues[field.key] = opt
                                                    runTool()
                                                },
                                                label = { Text(opt) },
                                                leadingIcon = if (selectedOption == opt) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val compact = maxWidth < 290.dp
                        if (compact) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = runTool,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("tool_execute_button")
                                ) {
                                    Text(tool.actionLabel)
                                }
                                OutlinedButton(
                                    onClick = {
                                        tool.fields.forEach { f ->
                                            fieldValues[f.key] = defaultFieldValue(f)
                                        }
                                        runTool()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("tool_reset_button")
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
                                    onClick = runTool,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("tool_execute_button")
                                ) {
                                    Text(tool.actionLabel)
                                }
                                OutlinedButton(
                                    onClick = {
                                        tool.fields.forEach { f ->
                                            fieldValues[f.key] = defaultFieldValue(f)
                                        }
                                        runTool()
                                    },
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("tool_reset_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }
        }

        ResultCard(
            toolTitle = tool.title,
            result = lastResult,
            nonce = runNonce,
            onShowMessage = onShowMessage
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultCard(
    toolTitle: String,
    result: ToolResultOutput,
    nonce: Int,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val cardColor = if (result.isError) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    }
    val borderColor = if (result.isError) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_result_card_$nonce"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (result.isError) "Check Input" else "Result",
                style = MaterialTheme.typography.labelLarge,
                color = if (result.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )

            SelectionContainer {
                Text(
                    text = result.headline,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (result.metrics.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    result.metrics.forEach { metric ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = metric.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = metric.value,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (result.detailText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Text(
                            text = result.detailText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (!result.isError) {
                val copyPayload = result.copyText.ifBlank { result.headline }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val compact = maxWidth < 280.dp
                    if (compact) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(copyPayload))
                                    onShowMessage("Copied result to clipboard")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("tool_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Copy Result")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, toolTitle)
                                        putExtra(Intent.EXTRA_TEXT, copyPayload)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share $toolTitle"))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("tool_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.action_share))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(copyPayload))
                                    onShowMessage("Copied result to clipboard")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("tool_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Copy")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, toolTitle)
                                        putExtra(Intent.EXTRA_TEXT, copyPayload)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share $toolTitle"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("tool_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.action_share))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun defaultFieldValue(field: ToolField): String = when (field) {
    is ToolField.NumberField -> field.defaultValue
    is ToolField.TextField -> field.defaultValue
    is ToolField.ChoiceField -> field.options.getOrElse(field.defaultIndex) { "" }
}
