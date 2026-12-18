package com.muzrc.mydatahub.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ElectricCar
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.OutlinedTextField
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
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.vehicles.JpjSyncState
import com.muzrc.mydatahub.data.vehicles.RankedVehicleCount
import com.muzrc.mydatahub.data.vehicles.RidershipBundle
import com.muzrc.mydatahub.data.vehicles.RidershipDayRecord
import com.muzrc.mydatahub.data.vehicles.VehicleModelStat
import com.muzrc.mydatahub.data.vehicles.VehiclesRepository
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesTransportScreen(
    prefs: UserPreferences,
    vehiclesRepository: VehiclesRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var ridershipBundle by remember { mutableStateOf<RidershipBundle?>(null) }
    var isRidershipLoading by remember { mutableStateOf(false) }

    // JPJ State (All Malaysia vs User's active state)
    var jpjScopeStateOnly by remember { mutableStateOf(false) }
    val activeJpjFilter = if (jpjScopeStateOnly) prefs.selectedState else ""
    var jpjSyncState by remember(activeJpjFilter) { mutableStateOf<JpjSyncState>(JpjSyncState.Idle) }
    var modelQuery by remember { mutableStateOf("") }
    var modelResults by remember { mutableStateOf<List<VehicleModelStat>>(emptyList()) }

    fun loadRidership(forceRefresh: Boolean) {
        scope.launch {
            isRidershipLoading = true
            ridershipBundle = vehiclesRepository.loadRidership(forceRefresh = forceRefresh)
            isRidershipLoading = false
        }
    }

    fun triggerJpjSync(forceRefresh: Boolean) {
        scope.launch {
            vehiclesRepository.syncAndIndexJpj(
                stateFilter = activeJpjFilter,
                forceRefresh = forceRefresh,
                onProgress = { st -> jpjSyncState = st }
            )
        }
    }

    LaunchedEffect(Unit) {
        loadRidership(forceRefresh = false)
    }

    LaunchedEffect(activeJpjFilter) {
        val cached = vehiclesRepository.loadCachedJpjReady(activeJpjFilter)
        jpjSyncState = cached ?: JpjSyncState.Idle
    }

    LaunchedEffect(jpjSyncState, modelQuery) {
        val ready = jpjSyncState as? JpjSyncState.Ready ?: return@LaunchedEffect
        if (modelQuery.isNotBlank()) delay(120L)
        modelResults = vehiclesRepository.searchModels(ready.indexFilePath, modelQuery, limit = 60)
    }

    val pinId = "vehicles_jpj_main"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_VEHICLES_JPJ && it.id == pinId
    }

    val ridershipStatus = when {
        isRidershipLoading -> DataFeedStatus.Loading
        ridershipBundle != null -> ridershipBundle!!.status
        else -> DataFeedStatus.Loading
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.vehTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val latest = ridershipBundle?.latest
                            val sub = if (latest != null) {
                                "${strings.vehTotalRailLabel}: ${formatCount(latest.totalRail)} (${latest.date})"
                            } else {
                                strings.vehTitle
                            }
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_VEHICLES_JPJ,
                                    title = strings.vehTitle,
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
                    IconButton(
                        onClick = {
                            if (selectedTab == 0) loadRidership(forceRefresh = true) else triggerJpjSync(true)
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
                    text = { Text(strings.vehTabRidership, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.vehTabJpj, maxLines = 1) }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    item {
                        DataStatusBanner(
                            status = ridershipStatus,
                            onRetry = { loadRidership(forceRefresh = true) }
                        )
                    }

                    val latest = ridershipBundle?.latest
                    val history = ridershipBundle?.historyAscending.orEmpty()

                    if (isRidershipLoading && latest == null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (latest != null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatKpiCardTemplate(
                                    label = strings.vehTotalRailLabel,
                                    value = formatCount(latest.totalRail),
                                    deltaText = latest.date,
                                    modifier = Modifier.weight(1f)
                                )
                                StatKpiCardTemplate(
                                    label = strings.vehTotalBusLabel,
                                    value = formatCount(latest.totalBus),
                                    deltaText = latest.date,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (history.size >= 2) {
                            item {
                                RidershipTrendChartCard(
                                    title = strings.vehRidershipChartTitle,
                                    records = history
                                )
                            }
                        }

                        item {
                            RidershipBreakdownCard(
                                title = "${strings.vehRidershipBreakdownTitle} (${latest.date})",
                                latest = latest
                            )
                        }
                    }
                } else {
                    // Scope Chips: All Malaysia vs User State
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !jpjScopeStateOnly,
                                onClick = { jpjScopeStateOnly = false },
                                label = { Text(strings.vehJpjScopeMalaysia) }
                            )
                            FilterChip(
                                selected = jpjScopeStateOnly,
                                onClick = { jpjScopeStateOnly = true },
                                label = { Text(prefs.selectedState) }
                            )
                        }
                    }

                    when (val st = jpjSyncState) {
                        is JpjSyncState.Idle -> {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFEC4899).copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DirectionsCar,
                                                    contentDescription = null,
                                                    tint = Color(0xFFEC4899)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.vehJpjIntroTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = activeJpjFilter.ifBlank { strings.vehJpjScopeMalaysia },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Text(
                                            text = strings.vehJpjIntroSub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { triggerJpjSync(false) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(strings.vehJpjDownloadBtn)
                                        }
                                    }
                                }
                            }
                        }

                        is JpjSyncState.Downloading -> {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "cars_${st.yearTag}.csv (${st.progressPercent}%)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (st.totalBytes > 0L) {
                                            LinearProgressIndicator(
                                                progress = { st.progressPercent / 100f },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }
                        }

                        is JpjSyncState.IndexingRust -> {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                        Text(
                                            text = "Rust JNI • ${st.scopeLabel}...",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        is JpjSyncState.Error -> {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = st.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Button(
                                            onClick = { triggerJpjSync(true) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(strings.vehJpjDownloadBtn)
                                        }
                                    }
                                }
                            }
                        }

                        is JpjSyncState.Ready -> {
                            val summary = st.summary

                            // Summary Banner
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
                                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "JPJ ${summary.yearTag} • ${summary.stateFilter.ifBlank { strings.vehJpjScopeMalaysia }} • ${summary.latestDate}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            // KPI Row
                            item {
                                val greenTotal = summary.evCount + summary.hybridCount
                                val greenPct = if (summary.totalRegistrations > 0) {
                                    (greenTotal * 100.0) / summary.totalRegistrations
                                } else 0.0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCardTemplate(
                                        label = strings.vehJpjTotalRegLabel,
                                        value = formatCount(summary.totalRegistrations.toLong()),
                                        deltaText = "JPJ ${summary.yearTag}",
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCardTemplate(
                                        label = strings.vehJpjEvHybridLabel,
                                        value = formatCount(greenTotal.toLong()),
                                        deltaText = "%.1f%% (EV ${formatCount(summary.evCount.toLong())})".format(greenPct),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Search Models (Rust JNI Offline Search)
                            item {
                                OutlinedTextField(
                                    value = modelQuery,
                                    onValueChange = { modelQuery = it },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (modelQuery.isNotEmpty()) {
                                            IconButton(onClick = { modelQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = null)
                                            }
                                        }
                                    },
                                    placeholder = { Text(strings.vehJpjSearchModelHint) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (modelQuery.isNotBlank()) {
                                items(modelResults, key = { "${it.maker}_${it.model}" }) { m ->
                                    VehicleModelRowCard(m)
                                }
                            } else {
                                // Top Makers Card
                                if (summary.topMakers.isNotEmpty()) {
                                    item {
                                        RankedBarCard(
                                            title = strings.vehJpjTopMakersTitle,
                                            items = summary.topMakers.take(10),
                                            barColor = Color(0xFFEC4899)
                                        )
                                    }
                                }

                                // Fuel Breakdown Card
                                if (summary.fuelBreakdown.isNotEmpty()) {
                                    item {
                                        RankedBarCard(
                                            title = strings.vehJpjFuelTitle,
                                            items = summary.fuelBreakdown,
                                            barColor = Color(0xFF10B981)
                                        )
                                    }
                                }

                                // Top Models Preview
                                items(summary.topModels.take(15), key = { "${it.maker}_${it.model}" }) { m ->
                                    VehicleModelRowCard(m)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun RidershipTrendChartCard(
    title: String,
    records: List<RidershipDayRecord>
) {
    val points = records.map { it.date to (it.totalRail / 1000.0) }
    val rawMin = points.minOf { it.second }
    val rawMax = points.maxOf { it.second }
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(10.0)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)
    val lineColor = Color(0xFFEC4899)
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)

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
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .height(165.dp)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("%.0fk".format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.0fk".format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.0fk".format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(165.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    for (i in 0..2) {
                        val y = h * (i / 2f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                    }
                    val stepX = if (points.size > 1) w / (points.size - 1).toFloat() else w
                    val path = Path()
                    var lastPt: Offset? = null
                    points.forEachIndexed { idx, (_, v) ->
                        val x = idx * stepX
                        val norm = ((v - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        val pt = Offset(x, y)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        lastPt = pt
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    lastPt?.let { drawCircle(color = lineColor, radius = 8f, center = it) }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(points.first().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(points.last().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RidershipBreakdownCard(
    title: String,
    latest: RidershipDayRecord
) {
    val lines = listOf(
        "LRT Kelana Jaya" to latest.railLrtKj,
        "MRT Kajang" to latest.railMrtKajang,
        "LRT Ampang / Sri Petaling" to latest.railLrtAmpang,
        "MRT Putrajaya" to latest.railMrtPutrajaya,
        "Bas Rapid" to latest.busRapidKl,
        "KL Monorail" to latest.railMonorail,
        "KTM Komuter" to latest.railKomuter,
        "KTM ETS" to latest.railEts
    ).filter { it.second > 0L }.sortedByDescending { it.second }

    val maxVal = lines.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L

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
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            lines.forEach { (name, count) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(formatCount(count), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedBarCard(
    title: String,
    items: List<RankedVehicleCount>,
    barColor: Color
) {
    val maxCount = items.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1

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
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            items.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${formatCount(item.count.toLong())} (%.1f%%)".format(item.sharePct),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f) },
                        color = barColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleModelRowCard(stat: VehicleModelStat) {
    val isEv = stat.primaryFuel.contains("EV", true) || stat.primaryFuel.contains("Hibrid", true)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isEv) Color(0xFF10B981).copy(alpha = 0.14f)
                        else Color(0xFFEC4899).copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isEv) Icons.Rounded.ElectricCar else Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = if (isEv) Color(0xFF10B981) else Color(0xFFEC4899),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stat.maker} ${stat.model}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stat.primaryFuel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCount(stat.count.toLong()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "%.1f%%".format(stat.sharePct),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)
