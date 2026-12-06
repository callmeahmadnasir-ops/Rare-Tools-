package com.raremind.tools.ui.screens

import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raremind.tools.R
import com.raremind.tools.di.AppContainer
import com.raremind.tools.domain.tools.ToolCatalog
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.UtilityToolDef
import com.raremind.tools.ui.theme.JetBrainsMonoFamily
import com.raremind.tools.ui.theme.ToolVisuals
import kotlinx.coroutines.launch
import java.io.File

private data class StudioUiResult(
    val outputFile: File? = null,
    val mimeType: String = "application/octet-stream",
    val summary: String = "",
    val detailText: String = "",
    val copyText: String = "",
    val isError: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeStudioScreen(
    toolId: String,
    appContainer: AppContainer,
    onNavigateBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tool = remember(toolId) { ToolCatalog.findById(toolId) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedUris by remember(toolId) { mutableStateOf<List<Uri>>(emptyList()) }
    var isProcessing by remember(toolId) { mutableStateOf(false) }
    var result by remember(toolId) { mutableStateOf<StudioUiResult?>(null) }

    val fieldValues = remember(toolId) {
        mutableStateMapOf<String, String>().apply {
            tool?.fields?.forEach { f ->
                val def = when (f) {
                    is ToolField.NumberField -> f.defaultValue
                    is ToolField.TextField -> f.defaultValue
                    is ToolField.ChoiceField -> f.options.getOrElse(f.defaultIndex) { "" }
                }
                put(f.key, def)
            }
        }
    }

    val isDirectTextPdf = tool?.kind == ToolKind.NATIVE_PDF_OP && tool.nativeOp == "text_to_pdf"
    val usesPhotoPickerSingle = tool?.kind == ToolKind.NATIVE_IMAGE_OP
    val usesPhotoPickerMulti = tool?.kind == ToolKind.NATIVE_PDF_OP && tool.nativeOp == "images_to_pdf"
    val usesVideoPicker = tool?.kind == ToolKind.NATIVE_MEDIA_OP && tool.nativeOp == "video_frame"
    val usesMultiDocs = (tool?.kind == ToolKind.NATIVE_PDF_OP && tool.nativeOp == "merge_pdfs") ||
        (tool?.kind == ToolKind.NATIVE_FILE_OP && tool.nativeOp in setOf("zip_create", "compare_files"))

    val singlePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUris = listOf(uri)
            result = null
        }
    }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            result = null
        }
    }

    val singleDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUris = listOf(uri)
            result = null
        }
    }

    val multiDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            result = null
        }
    }

    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        val outFile = result?.outputFile
        if (targetUri != null && outFile != null && outFile.exists()) {
            scope.launch {
                val ok = appContainer.cacheManager.copyFileToUri(outFile, targetUri)
                onShowMessage(if (ok) "File saved successfully" else "Could not save file")
            }
        }
    }

    val launchPicker: () -> Unit = {
        when {
            usesPhotoPickerSingle -> singlePhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            usesPhotoPickerMulti -> multiPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            usesVideoPicker -> singlePhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
            usesMultiDocs -> {
                val mimes = if (tool?.kind == ToolKind.NATIVE_PDF_OP) arrayOf("application/pdf") else arrayOf("*/*")
                multiDocLauncher.launch(mimes)
            }
            tool?.kind == ToolKind.NATIVE_PDF_OP -> singleDocLauncher.launch(arrayOf("application/pdf"))
            tool?.kind == ToolKind.NATIVE_MEDIA_OP -> singleDocLauncher.launch(arrayOf("video/*", "audio/*"))
            else -> singleDocLauncher.launch(arrayOf("*/*"))
        }
    }

    val runNativeEngine: () -> Unit = {
        val activeTool = tool
        if (activeTool != null && !isProcessing) {
            isProcessing = true
            scope.launch {
                val paramA = fieldValues["a"].orEmpty()
                val paramB = fieldValues["b"].orEmpty()
                val uiRes = when (activeTool.kind) {
                    ToolKind.NATIVE_IMAGE_OP -> {
                        val uri = selectedUris.firstOrNull()
                        if (uri == null) {
                            StudioUiResult(summary = "Select an image first", isError = true)
                        } else {
                            appContainer.nativeImageEngine.processImageOp(uri, activeTool.nativeOp, paramA, paramB)
                                .fold(
                                    onSuccess = { r -> StudioUiResult(r.outputFile, r.mimeType, r.summary, r.detailText, r.copyText) },
                                    onFailure = { e -> StudioUiResult(summary = e.message ?: "Image processing failed", isError = true) }
                                )
                        }
                    }
                    ToolKind.NATIVE_PDF_OP -> {
                        appContainer.nativePdfEngine.processPdfOp(selectedUris, activeTool.nativeOp, paramA, paramB)
                            .fold(
                                onSuccess = { r -> StudioUiResult(r.outputFile, r.mimeType, r.summary, r.detailText, r.copyText) },
                                onFailure = { e -> StudioUiResult(summary = e.message ?: "PDF processing failed", isError = true) }
                            )
                    }
                    ToolKind.NATIVE_FILE_OP, ToolKind.NATIVE_MEDIA_OP -> {
                        appContainer.nativeFileCryptoEngine.processFileOp(selectedUris, activeTool.nativeOp, paramA)
                            .fold(
                                onSuccess = { r -> StudioUiResult(r.outputFile, r.mimeType, r.summary, r.detailText, r.copyText) },
                                onFailure = { e -> StudioUiResult(summary = e.message ?: "Operation failed", isError = true) }
                            )
                    }
                    else -> StudioUiResult(summary = "Unsupported studio tool", isError = true)
                }
                result = uiRes
                isProcessing = false
            }
        }
    }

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
                        text = tool?.title ?: "Studio Tool",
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
                            .testTag("native_studio_back")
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
                Text("Tool not found", modifier = Modifier.padding(24.dp))
                return@Box
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "studio_header") {
                    val badge = remember(tool.id) { ToolVisuals.badgeColorsFor(tool) }
                    val toolIcon = remember(tool.id) { ToolVisuals.toolIcon(tool) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = badge.container
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = toolIcon,
                                    contentDescription = null,
                                    tint = badge.iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${tool.category.title} · Local Native Engine",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badge.iconTint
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

                if (!isDirectTextPdf) {
                    item(key = "file_picker_card") {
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val selectedSummary = remember(selectedUris) {
                                    if (selectedUris.isEmpty()) null
                                    else selectedUris.joinToString(", ") { uri ->
                                        runCatching {
                                            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                                                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                                        }.getOrNull() ?: uri.lastPathSegment ?: "Selected file"
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selectedUris.isEmpty()) Icons.Rounded.FolderOpen else Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (selectedUris.isEmpty()) {
                                                if (usesMultiDocs || usesPhotoPickerMulti) "Select Local Files" else "Select Local File"
                                            } else {
                                                "${selectedUris.size} file(s) ready"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = selectedSummary ?: "Processed safely on your device in temp cache.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = launchPicker,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("studio_pick_file_button")
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        when {
                                            selectedUris.isNotEmpty() -> "Change Selection"
                                            usesPhotoPickerSingle -> "Choose Photo"
                                            usesPhotoPickerMulti -> "Choose Photos (Multi)"
                                            usesVideoPicker -> "Choose Video"
                                            usesMultiDocs -> "Choose Files"
                                            tool.kind == ToolKind.NATIVE_PDF_OP -> "Choose PDF"
                                            else -> "Choose File"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (tool.fields.isNotEmpty()) {
                    item(key = "studio_params_card") {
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                tool.fields.forEach { field ->
                                    when (field) {
                                        is ToolField.NumberField -> {
                                            OutlinedTextField(
                                                value = fieldValues[field.key].orEmpty(),
                                                onValueChange = { fieldValues[field.key] = it },
                                                label = { Text(field.label) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = if (field.allowDecimal) KeyboardType.Decimal else KeyboardType.Number
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("studio_field_${field.key}")
                                            )
                                        }
                                        is ToolField.TextField -> {
                                            OutlinedTextField(
                                                value = fieldValues[field.key].orEmpty(),
                                                onValueChange = { fieldValues[field.key] = it },
                                                label = { Text(field.label) },
                                                singleLine = field.singleLine,
                                                minLines = if (field.singleLine) 1 else field.minLines,
                                                maxLines = if (field.singleLine) 1 else 10,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("studio_field_${field.key}")
                                            )
                                        }
                                        is ToolField.ChoiceField -> Unit
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "studio_run_button") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = runNativeEngine,
                            enabled = !isProcessing && (isDirectTextPdf || selectedUris.isNotEmpty()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("studio_run_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(if (isProcessing) "Processing locally…" else if (isDirectTextPdf) "Generate PDF" else "Process File")
                        }

                        if (isProcessing) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                val uiRes = result
                if (uiRes != null) {
                    item(key = "studio_result_card") {
                        StudioResultCard(
                            tool = tool,
                            result = uiRes,
                            onSave = {
                                val outFile = uiRes.outputFile ?: return@StudioResultCard
                                if (uiRes.mimeType.startsWith("image/") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    scope.launch {
                                        val ok = appContainer.cacheManager.saveToGalleryQPlus(outFile, outFile.name, uiRes.mimeType)
                                        onShowMessage(if (ok) "Saved to Pictures/Rare Tools" else "Could not save image")
                                    }
                                } else {
                                    safExportLauncher.launch(outFile.name)
                                }
                            },
                            onShare = {
                                val outFile = uiRes.outputFile ?: return@StudioResultCard
                                val intent = appContainer.cacheManager.getShareIntent(outFile, uiRes.mimeType, "Share ${tool.title}")
                                if (intent != null) context.startActivity(intent)
                            },
                            onCopy = {
                                val txt = uiRes.copyText.ifBlank { uiRes.detailText.ifBlank { uiRes.summary } }
                                clipboard.setText(AnnotatedString(txt))
                                onShowMessage("Copied to clipboard")
                            }
                        )
                    }
                }

                item(key = "studio_bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun StudioResultCard(
    tool: UtilityToolDef,
    result: StudioUiResult,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit
) {
    val context = LocalContext.current
    val bg = if (result.isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    val border = if (result.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_result_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (result.isError) "Error" else "Output Ready",
                style = MaterialTheme.typography.labelLarge,
                color = if (result.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = result.summary,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            val outFile = result.outputFile
            if (!result.isError && outFile != null && outFile.exists() && result.mimeType.startsWith("image/")) {
                val req = remember(outFile.absolutePath) {
                    ImageRequest.Builder(context).data(outFile).crossfade(false).build()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    AsyncImage(
                        model = req,
                        contentDescription = tool.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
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
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (!result.isError) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val hasFile = outFile != null && outFile.exists()
                    val hasCopy = result.copyText.isNotBlank() || result.detailText.isNotBlank()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasFile) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onSave,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("studio_save_button")
                                ) {
                                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (result.mimeType.startsWith("image/")) "Save Photo" else "Save File")
                                }
                                OutlinedButton(
                                    onClick = onShare,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("studio_share_button")
                                ) {
                                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(stringResource(R.string.action_share))
                                }
                            }
                        }
                        if (hasCopy) {
                            OutlinedButton(
                                onClick = onCopy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("studio_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Copy Output")
                            }
                        }
                    }
                }
            }
        }
    }
}
