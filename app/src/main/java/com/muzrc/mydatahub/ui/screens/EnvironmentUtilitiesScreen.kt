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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.environment.EnergyEnvBundle
import com.muzrc.mydatahub.data.environment.EnvironmentRepository
import com.muzrc.mydatahub.data.environment.PollutantStat
import com.muzrc.mydatahub.data.environment.SectorEnergyStat
import com.muzrc.mydatahub.data.environment.StateWaterStat
import com.muzrc.mydatahub.data.environment.WaterBundle
import com.muzrc.mydatahub.data.environment.YearlyMetricPoint
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvironmentUtilitiesScreen(
    prefs: UserPreferences,
    environmentRepository: EnvironmentRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var waterBundle by remember { mutableStateOf<WaterBundle?>(null) }
    var energyBundle by remember { mutableStateOf<EnergyEnvBundle?>(null) }
    var isWaterLoading by remember { mutableStateOf(false) }
    var isEnergyLoading by remember { mutableStateOf(false) }

    fun loadWater(forceRefresh: Boolean) {
        scope.launch {
            isWaterLoading = true
            waterBundle = environmentRepository.loadWaterBundle(
                state = prefs.selectedState,
                forceRefresh = forceRefresh
            )
            isWaterLoading = false
        }
    }

    fun loadEnergy(forceRefresh: Boolean) {
        scope.launch {
            isEnergyLoading = true
            energyBundle = environmentRepository.loadEnergyEnvBundle(
                forceRefresh = forceRefresh
            )
            isEnergyLoading = false
        }
    }

    // Lazy load active tab to respect api.data.gov.my rate limit cleanly
    LaunchedEffect(selectedTab, prefs.selectedState) {
        if (selectedTab == 0) {
            val currentWater = waterBundle
            if (currentWater == null || currentWater.stateName != prefs.selectedState) {
                loadWater(forceRefresh = false)
            }
        } else {
            if (energyBundle == null) {
                loadEnergy(forceRefresh = false)
            }
        }
    }

    val pinId = "env_${prefs.selectedState.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_ENVIRONMENT_UTILITIES && it.id == pinId
    }

    val activeStatus = if (selectedTab == 0) {
        val currentWater = waterBundle
        when {
            isWaterLoading -> DataFeedStatus.Loading
            currentWater != null -> currentWater.status
            else -> DataFeedStatus.Loading
        }
    } else {
        val currentEnergy = energyBundle
        when {
            isEnergyLoading -> DataFeedStatus.Loading
            currentEnergy != null -> currentEnergy.status
            else -> DataFeedStatus.Loading
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.envTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val activeStat = waterBundle?.activeStateStat
                            val sub = if (activeStat != null) {
                                "${activeStat.state}: ${formatEnvNum(activeStat.totalConsumptionMld)} MLD (${activeStat.year})"
                            } else {
                                prefs.selectedState
                            }
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_ENVIRONMENT_UTILITIES,
                                    title = "${strings.envTitle} (${prefs.selectedState})",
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
                            if (selectedTab == 0) loadWater(forceRefresh = true) else loadEnergy(forceRefresh = true)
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
                    text = { Text(strings.envTabWater, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.envTabEnergyAir, maxLines = 1) }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DataStatusBanner(
                        status = activeStatus,
                        onRetry = {
                            if (selectedTab == 0) loadWater(forceRefresh = true) else loadEnergy(forceRefresh = true)
                        }
                    )
                }

                if (selectedTab == 0) {
                    val wData = waterBundle
                    if (isWaterLoading && wData == null) {
                        item { EnvLoadingBox() }
                    } else if (wData == null || wData.stateRankings.isEmpty()) {
                        item { EnvEmptyCard(strings.envWaterNoData) }
                    } else {
                        val active = wData.activeStateStat
                        if (active != null) {
                            item {
                                Surface(
                                    color = Color(0xFF0EA5E9).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${active.state} • SPAN / data.gov.my (${active.year})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0284C7)
                                        )
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCardTemplate(
                                        label = strings.envWaterConsLabel,
                                        value = "${formatEnvNum(active.totalConsumptionMld)} MLD",
                                        deltaText = strings.envDomesticNonDomFormat.format(
                                            formatEnvNum(active.domesticMld),
                                            formatEnvNum(active.nonDomesticMld)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    val prodVal = active.productionMld
                                    StatKpiCardTemplate(
                                        label = strings.envWaterProdLabel,
                                        value = if (prodVal != null) "${formatEnvNum(prodVal)} MLD" else "--",
                                        deltaText = active.year,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (wData.stateTrendAscending.size >= 2) {
                            item {
                                EnvLineChartCard(
                                    title = "${strings.envWaterTrendTitle} — ${active?.state ?: prefs.selectedState}",
                                    points = wData.stateTrendAscending,
                                    lineColor = Color(0xFF0EA5E9),
                                    valueFormat = "%.0f"
                                )
                            }
                        }

                        item {
                            WaterStateRankingCard(
                                title = "${strings.envWaterRankingTitle} (${wData.latestYear})",
                                items = wData.stateRankings,
                                highlightState = active?.state ?: prefs.selectedState
                            )
                        }
                    }
                } else {
                    val eData = energyBundle
                    if (isEnergyLoading && eData == null) {
                        item { EnvLoadingBox() }
                    } else if (eData == null || (eData.sectorBreakdown.isEmpty() && eData.pollutants.isEmpty())) {
                        item { EnvEmptyCard(strings.envEnergyNoData) }
                    } else {
                        if (eData.totalEnergyValue > 0.0) {
                            item {
                                StatKpiCardTemplate(
                                    label = strings.envElecTotalLabel,
                                    value = "${formatEnvNum(eData.totalEnergyValue)} ${eData.energyUnit}",
                                    deltaText = eData.latestEnergyDate.ifBlank { "data.gov.my" },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (eData.energyTrendAscending.size >= 2) {
                            item {
                                EnvLineChartCard(
                                    title = strings.envElecTrendTitle,
                                    points = eData.energyTrendAscending,
                                    lineColor = Color(0xFF22C55E),
                                    valueFormat = "%.0f"
                                )
                            }
                        }

                        if (eData.sectorBreakdown.isNotEmpty()) {
                            item {
                                EnergySectorBreakdownCard(
                                    title = strings.envElecSectorTitle,
                                    items = eData.sectorBreakdown
                                )
                            }
                        }

                        if (eData.pollutants.isNotEmpty()) {
                            item {
                                AirPollutantsCard(
                                    title = if (eData.latestAirYear.isNotBlank()) {
                                        "${strings.envAirPollutantsTitle} (${eData.latestAirYear})"
                                    } else {
                                        strings.envAirPollutantsTitle
                                    },
                                    items = eData.pollutants
                                )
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
private fun WaterStateRankingCard(
    title: String,
    items: List<StateWaterStat>,
    highlightState: String
) {
    val maxVal = items.maxOfOrNull { it.totalConsumptionMld }?.coerceAtLeast(1.0) ?: 1.0
    val accent = Color(0xFF0EA5E9)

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEach { item ->
                val isUser = item.state.equals(highlightState, ignoreCase = true)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.state,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isUser) FontWeight.Bold else FontWeight.Medium,
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatEnvNum(item.totalConsumptionMld)} MLD",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.totalConsumptionMld / maxVal).toFloat().coerceIn(0f, 1f) },
                        color = if (isUser) MaterialTheme.colorScheme.primary else accent,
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
private fun EnergySectorBreakdownCard(
    title: String,
    items: List<SectorEnergyStat>
) {
    val maxVal = items.maxOfOrNull { it.value }?.coerceAtLeast(1.0) ?: 1.0
    val accent = Color(0xFF22C55E)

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.sectorKey.replace("_", " ").replaceFirstChar { it.titlecase() },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${formatEnvNum(item.value)} ${item.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.value / maxVal).toFloat().coerceIn(0f, 1f) },
                        color = accent,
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
private fun AirPollutantsCard(
    title: String,
    items: List<PollutantStat>
) {
    val accent = Color(0xFF10B981)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Air, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEach { p ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Eco, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = p.pollutant,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "%.2f %s".format(p.value, p.unit),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvLineChartCard(
    title: String,
    points: List<YearlyMetricPoint>,
    lineColor: Color,
    valueFormat: String
) {
    val rawMin = points.minOf { it.value }
    val rawMax = points.maxOf { it.value }
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(1.0)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)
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
                    .height(160.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .height(160.dp)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(valueFormat.format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(valueFormat.format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(valueFormat.format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(160.dp)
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
                    points.forEachIndexed { idx, ptData ->
                        val x = idx * stepX
                        val norm = ((ptData.value - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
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
                Text(points.first().year, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(points.last().year, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EnvLoadingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EnvEmptyCard(message: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

private fun formatEnvNum(value: Double): String {
    return if (value >= 100.0) {
        NumberFormat.getIntegerInstance(Locale.US).format(value.toLong())
    } else {
        "%.1f".format(value)
    }
}
