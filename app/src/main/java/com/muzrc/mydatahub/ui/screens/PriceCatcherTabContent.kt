package com.muzrc.mydatahub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherItemSummary
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherRepository
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherSortMode
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherStoreQuote
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherSyncState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceCatcherTabContent(
    prefs: UserPreferences,
    repository: PriceCatcherRepository,
    syncState: PriceCatcherSyncState,
    onTriggerSync: (forceRefresh: Boolean) -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedDistrict by remember(prefs.selectedState) { mutableStateOf("") }
    var selectedCategory by remember(prefs.selectedState) { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(PriceCatcherSortMode.NAME) }
    var didInitDistrict by remember(prefs.selectedState) { mutableStateOf(false) }

    var searchResults by remember { mutableStateOf<List<PriceCatcherItemSummary>>(emptyList()) }
    var isQuerying by remember { mutableStateOf(false) }

    var selectedItemForSheet by remember { mutableStateOf<PriceCatcherItemSummary?>(null) }
    var storeQuotes by remember { mutableStateOf<List<PriceCatcherStoreQuote>>(emptyList()) }
    var isLoadingStores by remember { mutableStateOf(false) }

    // Pre-select user's active district once the state index is ready
    LaunchedEffect(syncState, prefs.selectedDistrict) {
        if (syncState is PriceCatcherSyncState.Ready && !didInitDistrict) {
            val matched = syncState.meta.districts.firstOrNull { d ->
                d.equals(prefs.selectedDistrict, ignoreCase = true) ||
                    d.contains(prefs.selectedDistrict, ignoreCase = true) ||
                    prefs.selectedDistrict.contains(d, ignoreCase = true)
            }
            selectedDistrict = matched.orEmpty()
            didInitDistrict = true
        }
    }

    // Fast Rust JNI search (light 120ms debounce while typing)
    LaunchedEffect(syncState, searchQuery, selectedDistrict, selectedCategory, sortMode) {
        val ready = syncState as? PriceCatcherSyncState.Ready ?: return@LaunchedEffect
        if (searchQuery.isNotBlank()) {
            delay(120L)
        }
        isQuerying = true
        searchResults = repository.searchItems(
            indexFilePath = ready.indexFilePath,
            query = searchQuery,
            categoryFilter = selectedCategory,
            districtFilter = selectedDistrict,
            sortMode = sortMode,
            limit = 160
        )
        isQuerying = false
    }

    // Load store-by-store comparison when user taps an item
    LaunchedEffect(selectedItemForSheet, selectedDistrict, syncState) {
        val item = selectedItemForSheet ?: return@LaunchedEffect
        val ready = syncState as? PriceCatcherSyncState.Ready ?: return@LaunchedEffect
        isLoadingStores = true
        storeQuotes = repository.getItemStores(
            indexFilePath = ready.indexFilePath,
            itemCode = item.itemCode,
            districtFilter = selectedDistrict
        )
        isLoadingStores = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (syncState) {
            is PriceCatcherSyncState.Idle -> {
                item {
                    PriceCatcherIntroCard(
                        stateName = prefs.selectedState,
                        onStartSync = { onTriggerSync(false) }
                    )
                }
            }

            is PriceCatcherSyncState.Downloading -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${strings.pcDownloadingLabel} (${syncState.stepLabel})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (syncState.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { syncState.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${formatPcBytes(syncState.downloadedBytes)} / ${formatPcBytes(syncState.totalBytes)} (${syncState.progressPercent}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = formatPcBytes(syncState.downloadedBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            is PriceCatcherSyncState.IndexingRust -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.pcIndexingRustLabel} (${syncState.stateName})...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.pcDataSourceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            is PriceCatcherSyncState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = syncState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = { onTriggerSync(true) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.pcRedownloadBtn)
                            }
                        }
                    }
                }
            }

            is PriceCatcherSyncState.Ready -> {
                // Status summary + quick update CSV button
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${syncState.meta.state} • ${
                                        strings.pcReadySummaryFormat.format(
                                            syncState.meta.totalItems,
                                            syncState.meta.totalPremises,
                                            syncState.meta.latestDate.ifBlank { syncState.sourceMonthTag }
                                        )
                                    }",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = strings.pcDataSourceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = { onTriggerSync(true) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = strings.pcRedownloadBtn,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Instant Search Field
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                }
                            }
                        },
                        placeholder = { Text(strings.pcSearchHint) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // District Filter Chips
                if (syncState.meta.districts.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedDistrict.isEmpty(),
                                    onClick = { selectedDistrict = "" },
                                    label = { Text(strings.pcAllDistricts) }
                                )
                            }
                            items(syncState.meta.districts) { dist ->
                                FilterChip(
                                    selected = selectedDistrict.equals(dist, ignoreCase = true),
                                    onClick = {
                                        selectedDistrict = if (selectedDistrict.equals(dist, ignoreCase = true)) "" else dist
                                    },
                                    label = { Text(dist) }
                                )
                            }
                        }
                    }
                }

                // Category Filter Chips
                if (syncState.meta.categories.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory.isEmpty(),
                                    onClick = { selectedCategory = "" },
                                    label = { Text(strings.pcAllCategories) }
                                )
                            }
                            items(syncState.meta.categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory.equals(cat, ignoreCase = true),
                                    onClick = {
                                        selectedCategory = if (selectedCategory.equals(cat, ignoreCase = true)) "" else cat
                                    },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }

                // Sort Chips
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = sortMode == PriceCatcherSortMode.NAME,
                            onClick = { sortMode = PriceCatcherSortMode.NAME },
                            label = { Text(strings.pcSortName) }
                        )
                        FilterChip(
                            selected = sortMode == PriceCatcherSortMode.CHEAPEST,
                            onClick = { sortMode = PriceCatcherSortMode.CHEAPEST },
                            label = { Text(strings.pcSortCheapest) }
                        )
                        FilterChip(
                            selected = sortMode == PriceCatcherSortMode.MOST_STORES,
                            onClick = { sortMode = PriceCatcherSortMode.MOST_STORES },
                            label = { Text(strings.pcSortMostStores) }
                        )
                    }
                }

                if (isQuerying && searchResults.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                } else if (searchResults.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.pcNoResults,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (selectedDistrict.isNotEmpty() || selectedCategory.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedDistrict = ""
                                            selectedCategory = ""
                                        }
                                    ) {
                                        Text("${strings.pcAllDistricts} / ${strings.pcAllCategories}")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(searchResults, key = { it.itemCode }) { item ->
                        val pinId = "pc_${item.itemCode}"
                        val isPinned = prefs.pinnedItems.any {
                            it.categoryId == CategoryRegistry.ID_PRICES_COST && it.id == pinId
                        }
                        PriceCatcherItemCard(
                            item = item,
                            isPinned = isPinned,
                            onClick = { selectedItemForSheet = item },
                            onTogglePin = {
                                onTogglePin(
                                    PinnedItem(
                                        id = pinId,
                                        categoryId = CategoryRegistry.ID_PRICES_COST,
                                        title = if (item.unit.isNotBlank()) "${item.itemName} (${item.unit})" else item.itemName,
                                        subtitle = "RM %.2f • ${item.cheapestPremise} (${item.cheapestDistrict})".format(item.minPrice)
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    // Store Comparison ModalBottomSheet
    val sheetItem = selectedItemForSheet
    if (sheetItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val pinId = "pc_${sheetItem.itemCode}"
        val isPinned = prefs.pinnedItems.any {
            it.categoryId == CategoryRegistry.ID_PRICES_COST && it.id == pinId
        }

        ModalBottomSheet(
            onDismissRequest = { selectedItemForSheet = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pcCompareStoresTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sheetItem.itemName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val metaSub = listOf(sheetItem.unit, sheetItem.itemCategory.ifBlank { sheetItem.itemGroup })
                            .filter { it.isNotBlank() }
                            .joinToString(" • ")
                        if (metaSub.isNotBlank()) {
                            Text(
                                text = metaSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_PRICES_COST,
                                    title = if (sheetItem.unit.isNotBlank()) "${sheetItem.itemName} (${sheetItem.unit})" else sheetItem.itemName,
                                    subtitle = "RM %.2f • ${sheetItem.cheapestPremise} (${sheetItem.cheapestDistrict})".format(sheetItem.minPrice)
                                )
                            )
                        }
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) strings.pcUnpinItemBtn else strings.pcPinItemBtn,
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Summary Strip (Min / Avg / Range)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryMiniBox(
                        label = strings.pcCheapestBadge,
                        value = "RM %.2f".format(sheetItem.minPrice),
                        highlightColor = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMiniBox(
                        label = strings.pcAvgPriceLabel,
                        value = "RM %.2f".format(sheetItem.avgPrice),
                        highlightColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMiniBox(
                        label = strings.pcPriceRangeLabel,
                        value = "%.2f–%.2f".format(sheetItem.minPrice, sheetItem.maxPrice),
                        highlightColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()

                if (isLoadingStores) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(storeQuotes, key = { idx, q -> "${q.premiseCode}_$idx" }) { index, quote ->
                            StoreQuoteRowCard(
                                rank = index + 1,
                                quote = quote,
                                isCheapest = index == 0 || quote.price <= sheetItem.minPrice + 0.001
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceCatcherIntroCard(
    stateName: String,
    onStartSync: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = Color(0xFFD97706)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.pcTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stateName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = strings.pcSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onStartSync,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("${strings.pcDownloadStartBtn} ($stateName)")
            }
        }
    }
}

@Composable
private fun PriceCatcherItemCard(
    item: PriceCatcherItemSummary,
    isPinned: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val strings = LocalAppStrings.current
    val greenAccent = Color(0xFF16A34A)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.itemName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val unitCat = listOf(item.unit, item.itemGroup.ifBlank { item.itemCategory })
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (unitCat.isNotBlank()) {
                        Text(
                            text = unitCat,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = greenAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "RM %.2f".format(item.minPrice),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = greenAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${strings.pcAvgPriceLabel} RM %.2f".format(item.avgPrice),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${item.cheapestPremise} (${item.cheapestDistrict})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = strings.pcStoresCountFormat.format(item.storeCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) strings.pcUnpinItemBtn else strings.pcPinItemBtn,
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreQuoteRowCard(
    rank: Int,
    quote: PriceCatcherStoreQuote,
    isCheapest: Boolean
) {
    val strings = LocalAppStrings.current
    val greenAccent = Color(0xFF16A34A)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCheapest) {
                greenAccent.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCheapest) greenAccent.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isCheapest) greenAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = quote.premiseName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (quote.premiseType.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = quote.premiseType,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (quote.district.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = quote.district,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (quote.address.isNotBlank()) {
                    Text(
                        text = quote.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (quote.date.isNotBlank()) {
                    Text(
                        text = quote.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "RM %.2f".format(quote.price),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCheapest) greenAccent else MaterialTheme.colorScheme.onSurface
                )
                if (isCheapest) {
                    Surface(
                        color = greenAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocalOffer,
                                contentDescription = null,
                                tint = greenAccent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = strings.pcCheapestBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = greenAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniBox(
    label: String,
    value: String,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = highlightColor
            )
        }
    }
}

private fun formatPcBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
    }
}
