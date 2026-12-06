package com.raremind.tools.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raremind.tools.R
import com.raremind.tools.data.local.CacheStats
import com.raremind.tools.data.local.HistoryRecordEntity
import com.raremind.tools.data.local.ToolType
import com.raremind.tools.ui.components.HistoryItemRow
import com.raremind.tools.ui.components.StorageCacheBanner
import com.raremind.tools.ui.viewmodel.HistoryFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    historyItems: List<HistoryRecordEntity>,
    activeFilter: HistoryFilter,
    onFilterChange: (HistoryFilter) -> Unit,
    cacheStats: CacheStats,
    existingFilePaths: Set<String>,
    onItemClick: (HistoryRecordEntity) -> Unit,
    onDeleteItem: (HistoryRecordEntity) -> Unit,
    onClearCacheClick: () -> Unit,
    onOpenCompressor: () -> Unit,
    onOpenQrGenerator: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredItems = remember(historyItems, activeFilter) {
        when (activeFilter) {
            HistoryFilter.ALL -> historyItems
            HistoryFilter.COMPRESSED -> historyItems.filter { it.parsedToolType == ToolType.IMAGE_COMPRESSOR }
            HistoryFilter.QR_CODES -> historyItems.filter { it.parsedToolType == ToolType.QR_GENERATOR }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "history_header") {
                Text(
                    text = stringResource(R.string.history_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item(key = "history_cache_banner") {
                StorageCacheBanner(
                    cacheStats = cacheStats,
                    onClearCacheClick = onClearCacheClick
                )
            }

            item(key = "history_filters") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = activeFilter == HistoryFilter.ALL,
                        onClick = { onFilterChange(HistoryFilter.ALL) },
                        label = { Text(stringResource(R.string.history_filter_all)) },
                        modifier = Modifier.testTag("history_filter_all"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    FilterChip(
                        selected = activeFilter == HistoryFilter.COMPRESSED,
                        onClick = { onFilterChange(HistoryFilter.COMPRESSED) },
                        label = { Text(stringResource(R.string.history_filter_compressed)) },
                        modifier = Modifier.testTag("history_filter_compressed"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    FilterChip(
                        selected = activeFilter == HistoryFilter.QR_CODES,
                        onClick = { onFilterChange(HistoryFilter.QR_CODES) },
                        label = { Text(stringResource(R.string.history_filter_qr)) },
                        modifier = Modifier.testTag("history_filter_qr"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "history_empty_state") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val context = LocalContext.current
                            val emptyRequest = remember(context) {
                                ImageRequest.Builder(context)
                                    .data(R.drawable.img_rare_empty_white)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = emptyRequest,
                                contentDescription = stringResource(R.string.history_empty_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = stringResource(R.string.history_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.history_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenCompressor,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("empty_history_compressor_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoSizeSelectLarge,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Compress")
                                }
                                OutlinedButton(
                                    onClick = onOpenQrGenerator,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("empty_history_qr_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Create QR")
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredItems,
                    key = { "history_row_${it.id}" }
                ) { record ->
                    HistoryItemRow(
                        record = record,
                        fileExists = record.filePath in existingFilePaths,
                        onClick = { onItemClick(record) },
                        onDelete = { onDeleteItem(record) }
                    )
                }
            }

            item(key = "history_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
