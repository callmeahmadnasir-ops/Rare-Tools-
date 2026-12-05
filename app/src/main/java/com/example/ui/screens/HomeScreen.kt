package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CacheStats
import com.example.data.local.HistoryRecordEntity
import com.example.data.local.ToolType
import com.example.ui.components.HistoryItemRow
import com.example.ui.components.PrivacyStatusPill
import com.example.ui.components.StorageCacheBanner
import com.example.ui.components.ToolFeatureCard
import com.example.ui.viewmodel.ToolDescriptor

@Composable
fun HomeScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    allTools: List<ToolDescriptor>,
    historyItems: List<HistoryRecordEntity>,
    cacheStats: CacheStats,
    fileExistsCheck: (String) -> Boolean,
    onOpenCompressor: () -> Unit,
    onOpenQrGenerator: () -> Unit,
    onViewAllHistory: () -> Unit,
    onHistoryItemClick: (HistoryRecordEntity) -> Unit,
    onDeleteHistoryItem: (HistoryRecordEntity) -> Unit,
    onClearCacheClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmedQuery = searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()

    val matchingTools = remember(trimmedQuery, allTools) {
        if (trimmedQuery.isEmpty()) allTools
        else allTools.filter { tool ->
            tool.title.contains(trimmedQuery, ignoreCase = true) ||
                tool.shortSubtitle.contains(trimmedQuery, ignoreCase = true) ||
                tool.keywords.any { it.contains(trimmedQuery, ignoreCase = true) }
        }
    }

    val matchingHistory = remember(trimmedQuery, historyItems) {
        if (trimmedQuery.isEmpty()) historyItems.take(3)
        else historyItems.filter { item ->
            item.title.contains(trimmedQuery, ignoreCase = true) ||
                item.summary.contains(trimmedQuery, ignoreCase = true) ||
                item.extraPayload.contains(trimmedQuery, ignoreCase = true)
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Editorial Top Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    PrivacyStatusPill()
                }
            }

            // M3 Pill Search Bar
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.home_search_placeholder),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }

            if (!isSearching) {
                // Hero Atmospheric On-Device Privacy Card
                item(key = "hero_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_local_hero_1796421898934),
                                contentDescription = stringResource(R.string.home_hero_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x22083B3B),
                                                Color(0xD9072E2E)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_hero_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = stringResource(R.string.home_hero_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE3F2F0)
                                )
                            }
                        }
                    }
                }

                // Local Temporary Storage & Cache Clearing Strip
                item(key = "cache_banner") {
                    StorageCacheBanner(
                        cacheStats = cacheStats,
                        onClearCacheClick = onClearCacheClick
                    )
                }
            }

            // Section Title: Tools / Search Results
            item(key = "tools_section_header") {
                Text(
                    text = if (isSearching) {
                        stringResource(R.string.home_search_results)
                    } else {
                        stringResource(R.string.home_quick_tools_title)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Empty search result notice
            if (isSearching && matchingTools.isEmpty() && matchingHistory.isEmpty()) {
                item(key = "empty_search") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.home_search_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // The ONLY 2 Tools
            items(
                items = matchingTools,
                key = { "home_tool_${it.type.name}" }
            ) { tool ->
                when (tool.type) {
                    ToolType.IMAGE_COMPRESSOR -> {
                        ToolFeatureCard(
                            title = stringResource(R.string.tool_compressor_title),
                            subtitle = stringResource(R.string.tool_compressor_short),
                            tags = listOf("JPEG", "WebP", "PNG", "Resize"),
                            icon = Icons.Outlined.PhotoSizeSelectLarge,
                            accentContainer = MaterialTheme.colorScheme.primaryContainer,
                            accentContent = MaterialTheme.colorScheme.onPrimaryContainer,
                            tagName = "home_tool_compressor_card",
                            onClick = onOpenCompressor
                        )
                    }

                    ToolType.QR_GENERATOR -> {
                        ToolFeatureCard(
                            title = stringResource(R.string.tool_qr_title),
                            subtitle = stringResource(R.string.tool_qr_short),
                            tags = listOf("Text", "URL", "Wi-Fi", "PNG"),
                            icon = Icons.Outlined.QrCode2,
                            accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                            accentContent = MaterialTheme.colorScheme.onSecondaryContainer,
                            tagName = "home_tool_qr_card",
                            onClick = onOpenQrGenerator
                        )
                    }
                }
            }

            // Recent Activity Section
            if (matchingHistory.isNotEmpty()) {
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_recent_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (!isSearching) {
                            TextButton(
                                onClick = onViewAllHistory,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_view_all_history_button")
                            ) {
                                Text(stringResource(R.string.home_view_all))
                            }
                        }
                    }
                }

                items(
                    items = matchingHistory,
                    key = { "home_history_${it.id}" }
                ) { record ->
                    HistoryItemRow(
                        record = record,
                        fileExists = fileExistsCheck(record.filePath),
                        onClick = { onHistoryItemClick(record) },
                        onDelete = { onDeleteHistoryItem(record) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
