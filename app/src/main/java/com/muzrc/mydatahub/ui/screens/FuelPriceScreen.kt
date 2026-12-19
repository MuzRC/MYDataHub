package com.muzrc.mydatahub.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.location.MalaysiaLocations
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.fuel.FuelPriceBundle
import com.muzrc.mydatahub.data.fuel.FuelPriceRecord
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherAutoSyncResult
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherRepository
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherSyncState
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class FuelSeriesFilter {
    ALL,
    RON97,
    DIESEL_PENINSULAR,
    RON95_AND_EAST_DIESEL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelPriceScreen(
    prefs: UserPreferences,
    fuelBundle: FuelPriceBundle?,
    isLoading: Boolean,
    initialTab: Int = 0,
    priceCatcherRepository: PriceCatcherRepository,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var rangeWeeks by remember { mutableIntStateOf(13) }
    var seriesFilter by remember { mutableStateOf(FuelSeriesFilter.ALL) }

    // PriceCatcher local Rust index state (auto-loads cached index instantly if available)
    var pcSyncState by remember(prefs.selectedState) {
        mutableStateOf<PriceCatcherSyncState>(PriceCatcherSyncState.Idle)
    }

    LaunchedEffect(prefs.selectedState) {
        val cached = priceCatcherRepository.loadCachedReadyState(prefs.selectedState)
        if (cached != null) {
            pcSyncState = cached
            // Silent daily refresh fallback if local CSV is >24h old (e.g., Doze delayed WorkManager)
            if (priceCatcherRepository.isPriceDataStale(prefs.selectedState)) {
                val res = priceCatcherRepository.autoSyncDailyForState(prefs.selectedState)
                if (res is PriceCatcherAutoSyncResult.Updated) {
                    pcSyncState = res.ready
                }
            }
        }
    }

    fun triggerPriceCatcherSync(forceRefresh: Boolean) {
        scope.launch {
            priceCatcherRepository.syncAndIndexForState(
                stateName = prefs.selectedState,
                forceRefresh = forceRefresh,
                onProgress = { progressState -> pcSyncState = progressState }
            )
        }
    }

    val userLoc = remember(prefs.selectedState, prefs.selectedDistrict) {
        MalaysiaLocations.find(prefs.selectedState, prefs.selectedDistrict)
    }

    val status = when {
        isLoading -> DataFeedStatus.Loading
        fuelBundle != null -> fuelBundle.status
        else -> DataFeedStatus.Loading
    }

    val latest = fuelBundle?.latest
    val delta = fuelBundle?.weeklyDelta
    val historyAll = fuelBundle?.historyAscending.orEmpty()
    val chartSlice = remember(historyAll, rangeWeeks) {
        if (historyAll.size > rangeWeeks) historyAll.takeLast(rangeWeeks) else historyAll
    }
    val recentRecords = remember(historyAll) { historyAll.takeLast(10).reversed() }

    val pinId = "fuel_weekly"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_PRICES_COST && it.id == pinId
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.fuelScreenTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (selectedTab == 0) {
                        IconButton(
                            onClick = {
                                val sub = if (latest != null) {
                                    "RON95 ${formatRm(latest.ron95)} • RON97 ${formatRm(latest.ron97)} • Diesel ${formatRm(if (userLoc.isEastMalaysia) latest.dieselEastMsia else latest.dieselPeninsular)}"
                                } else {
                                    strings.dashboardFuelCardTitle
                                }
                                onTogglePin(
                                    PinnedItem(
                                        id = pinId,
                                        categoryId = CategoryRegistry.ID_PRICES_COST,
                                        title = strings.dashboardFuelCardTitle,
                                        subtitle = sub
                                    )
                                )
                            }
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (selectedTab == 0) onRefresh() else triggerPriceCatcherSync(true)
                        }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.dashboardRefreshBtn)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.pricesTabFuel, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.pricesTabPriceCatcher, maxLines = 1) }
                )
            }

            if (selectedTab == 1) {
                PriceCatcherTabContent(
                    prefs = prefs,
                    repository = priceCatcherRepository,
                    syncState = pcSyncState,
                    onTriggerSync = { force -> triggerPriceCatcherSync(force) },
                    onTogglePin = onTogglePin
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        DataStatusBanner(status = status, onRetry = onRefresh)
                    }

                    if (isLoading && latest == null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (latest == null) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Text(
                                    text = strings.fuelNoData,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalGasStation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${strings.fuelEffectiveDateLabel}: ${latest.date}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        if (latest.ron95Budi95 != null || latest.dieselBudi != null) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = strings.fuelSubsidizedTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val (db95Text, db95Good) = formatFuelDelta(delta?.ron95Budi95Delta, strings.fuelUnchanged)
                                        StatKpiCardTemplate(
                                            label = strings.fuelRon95BudiLabel,
                                            value = formatRm(latest.ron95Budi95),
                                            deltaText = "$db95Text ${strings.fuelPerLitre}",
                                            isPositiveTrend = db95Good,
                                            modifier = Modifier.weight(1f)
                                        )

                                        val (dbdText, dbdGood) = formatFuelDelta(delta?.dieselBudiDelta, strings.fuelUnchanged)
                                        StatKpiCardTemplate(
                                            label = strings.fuelDieselBudiLabel,
                                            value = formatRm(latest.dieselBudi),
                                            deltaText = "$dbdText ${strings.fuelPerLitre}",
                                            isPositiveTrend = dbdGood,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (latest.ron95Skps != null || latest.dieselSkds != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "SKPS RON95: ${formatRm(latest.ron95Skps)}  •  SKDS Diesel: ${formatRm(latest.dieselSkds)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = strings.fuelMarketPriceTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val (d95Text, d95Good) = formatFuelDelta(delta?.ron95Delta, strings.fuelUnchanged)
                                    StatKpiCardTemplate(
                                        label = strings.fuelRon95Label,
                                        value = formatRm(latest.ron95),
                                        deltaText = "$d95Text ${strings.fuelPerLitre}",
                                        isPositiveTrend = d95Good,
                                        modifier = Modifier.weight(1f)
                                    )

                                    val (d97Text, d97Good) = formatFuelDelta(delta?.ron97Delta, strings.fuelUnchanged)
                                    StatKpiCardTemplate(
                                        label = strings.fuelRon97Label,
                                        value = formatRm(latest.ron97),
                                        deltaText = "$d97Text ${strings.fuelPerLitre}",
                                        isPositiveTrend = d97Good,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val (dPenText, dPenGood) = formatFuelDelta(delta?.dieselPeninsularDelta, strings.fuelUnchanged)
                                    StatKpiCardTemplate(
                                        label = strings.fuelDieselPeninsularLabel,
                                        value = formatRm(latest.dieselPeninsular),
                                        deltaText = "$dPenText ${strings.fuelPerLitre}",
                                        isPositiveTrend = dPenGood,
                                        modifier = Modifier.weight(1f)
                                    )

                                    val (dEastText, dEastGood) = formatFuelDelta(delta?.dieselEastMsiaDelta, strings.fuelUnchanged)
                                    StatKpiCardTemplate(
                                        label = strings.fuelDieselEastMsiaLabel,
                                        value = formatRm(latest.dieselEastMsia),
                                        deltaText = "$dEastText ${strings.fuelPerLitre}",
                                        isPositiveTrend = dEastGood,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (chartSlice.size >= 2) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = strings.fuelTrendChartTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = rangeWeeks == 13,
                                                onClick = { rangeWeeks = 13 },
                                                label = { Text(strings.fuelRange3M) }
                                            )
                                            FilterChip(
                                                selected = rangeWeeks == 26,
                                                onClick = { rangeWeeks = 26 },
                                                label = { Text(strings.fuelRange6M) }
                                            )
                                            FilterChip(
                                                selected = rangeWeeks == 52,
                                                onClick = { rangeWeeks = 52 },
                                                label = { Text(strings.fuelRange1Y) }
                                            )
                                        }

                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item {
                                                FilterChip(
                                                    selected = seriesFilter == FuelSeriesFilter.ALL,
                                                    onClick = { seriesFilter = FuelSeriesFilter.ALL },
                                                    label = { Text("Semua / All") }
                                                )
                                            }
                                            item {
                                                FilterChip(
                                                    selected = seriesFilter == FuelSeriesFilter.RON97,
                                                    onClick = { seriesFilter = FuelSeriesFilter.RON97 },
                                                    label = { Text("RON97") }
                                                )
                                            }
                                            item {
                                                FilterChip(
                                                    selected = seriesFilter == FuelSeriesFilter.DIESEL_PENINSULAR,
                                                    onClick = { seriesFilter = FuelSeriesFilter.DIESEL_PENINSULAR },
                                                    label = { Text("Diesel Sem.") }
                                                )
                                            }
                                            item {
                                                FilterChip(
                                                    selected = seriesFilter == FuelSeriesFilter.RON95_AND_EAST_DIESEL,
                                                    onClick = { seriesFilter = FuelSeriesFilter.RON95_AND_EAST_DIESEL },
                                                    label = { Text("RON95 & Sabah/Sarawak") }
                                                )
                                            }
                                        }

                                        FuelHistoryLineChart(
                                            records = chartSlice,
                                            filter = seriesFilter
                                        )
                                    }
                                }
                            }
                        }

                        if (recentRecords.isNotEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.fuelHistoryTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Text("Tarikh", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                                            Text("95", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                            Text("97", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                            Text("D.Sem", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                                            Text("D.SSL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                                        }
                                        HorizontalDivider()
                                        recentRecords.forEach { rec ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(rec.date, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.3f))
                                                Text(formatShortPrice(rec.ron95), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.8f))
                                                Text(formatShortPrice(rec.ron97), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.8f))
                                                Text(formatShortPrice(rec.dieselPeninsular), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.9f))
                                                Text(formatShortPrice(rec.dieselEastMsia), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.9f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Direct shortcut card to switch to PriceCatcher Tab 2
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTab = 1 }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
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
                                        text = strings.priceCatcherPhase2Title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.priceCatcherPhase2Body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(10.dp)) }
                }
            }
        }
    }
}

private data class ChartLineSpec(
    val label: String,
    val color: Color,
    val selector: (FuelPriceRecord) -> Double?
)

@Composable
private fun FuelHistoryLineChart(
    records: List<FuelPriceRecord>,
    filter: FuelSeriesFilter
) {
    val colorRon95 = Color(0xFFF59E0B)
    val colorRon97 = Color(0xFF16A34A)
    val colorDieselPen = Color(0xFF2563EB)
    val colorDieselEast = Color(0xFF9333EA)

    val activeLines = remember(filter) {
        when (filter) {
            FuelSeriesFilter.ALL -> listOf(
                ChartLineSpec("RON97", colorRon97) { it.ron97 },
                ChartLineSpec("Diesel Sem.", colorDieselPen) { it.dieselPeninsular },
                ChartLineSpec("Diesel S/S/L", colorDieselEast) { it.dieselEastMsia },
                ChartLineSpec("RON95", colorRon95) { it.ron95 }
            )
            FuelSeriesFilter.RON97 -> listOf(
                ChartLineSpec("RON97", colorRon97) { it.ron97 }
            )
            FuelSeriesFilter.DIESEL_PENINSULAR -> listOf(
                ChartLineSpec("Diesel Sem.", colorDieselPen) { it.dieselPeninsular }
            )
            FuelSeriesFilter.RON95_AND_EAST_DIESEL -> listOf(
                ChartLineSpec("RON95", colorRon95) { it.ron95 },
                ChartLineSpec("Diesel S/S/L", colorDieselEast) { it.dieselEastMsia }
            )
        }
    }

    val allValues = activeLines.flatMap { spec -> records.mapNotNull(spec.selector) }
    val rawMin = allValues.minOrNull() ?: 1.80
    val rawMax = allValues.maxOrNull() ?: 3.60
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(0.10)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(0.1)

    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(activeLines) { spec ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(spec.color)
                    )
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(185.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("%.2f".format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("%.2f".format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("%.2f".format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(185.dp)
            ) {
                val w = size.width
                val h = size.height

                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5f
                    )
                }

                val stepX = if (records.size > 1) w / (records.size - 1).toFloat() else w

                activeLines.forEach { spec ->
                    val path = Path()
                    var started = false
                    var lastPoint: Offset? = null

                    records.forEachIndexed { idx, rec ->
                        val v = spec.selector(rec)
                        if (v != null) {
                            val x = idx * stepX
                            val norm = ((v - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                            val y = h - (norm * h)
                            val pt = Offset(x, y)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                            lastPoint = pt
                        }
                    }

                    if (started) {
                        drawPath(
                            path = path,
                            color = spec.color,
                            style = Stroke(
                                width = 5f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        lastPoint?.let { pt ->
                            drawCircle(color = spec.color, radius = 8f, center = pt)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 38.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = records.firstOrNull()?.date.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = records.lastOrNull()?.date.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatRm(value: Double?): String =
    if (value != null) "RM %.2f".format(value) else "--"

private fun formatShortPrice(value: Double?): String =
    if (value != null) "%.2f".format(value) else "-"

private fun formatFuelDelta(delta: Double?, unchangedLabel: String): Pair<String, Boolean?> {
    if (delta == null || abs(delta) < 0.001) {
        return unchangedLabel to null
    }
    val sign = if (delta > 0) "+" else "-"
    val formatted = "${sign}RM %.2f".format(abs(delta))
    val isGoodForUser = delta < 0
    return formatted to isGoodForUser
}
