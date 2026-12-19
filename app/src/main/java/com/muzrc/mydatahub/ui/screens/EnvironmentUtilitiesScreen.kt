package com.muzrc.mydatahub.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.muzrc.mydatahub.core.preferences.AppLanguage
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

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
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
                            // Water Agency Header Banner
                            item {
                                Surface(
                                    color = Color(0xFF0EA5E9).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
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
                                                text = "${active.state} • SPAN / DOSM (${active.year})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0284C7)
                                            )
                                        }
                                        Text(
                                            text = strings.envWaterBannerNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Auto 1-line Plain-Language Water Summary
                            item {
                                val domPct = if (active.totalConsumptionMld > 0.0) {
                                    ((active.domesticMld / active.totalConsumptionMld) * 100.0).toInt()
                                } else 0
                                val prodPart = active.productionMld?.takeIf { it > 0.0 }?.let { prod ->
                                    if (prefs.language == AppLanguage.EN) {
                                        " out of ${formatEnvNum(prod)} MLD produced"
                                    } else {
                                        " daripada ${formatEnvNum(prod)} MLD yang dikeluarkan"
                                    }
                                }.orEmpty()
                                val summaryText = if (prefs.language == AppLanguage.EN) {
                                    "In ${active.year}, ${active.state} recorded ${formatEnvNum(active.totalConsumptionMld)} MLD metered water usage$prodPart ($domPct% domestic)."
                                } else {
                                    "Pada ${active.year}, ${active.state} merekodkan penggunaan air bermeter sebanyak ${formatEnvNum(active.totalConsumptionMld)} MLD$prodPart ($domPct% domestik)."
                                }
                                EnvQuickSummaryNote(text = summaryText)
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

                        // Collapsible Guide — Water Supply
                        item {
                            EnvCollapsibleGuideCard(
                                title = strings.envGuideTitle,
                                tapHint = strings.envGuideTapHint,
                                items = listOf(
                                    strings.envWaterGuideSourceTitle to strings.envWaterGuideSourceBody,
                                    strings.envWaterGuideMldTitle to strings.envWaterGuideMldBody,
                                    strings.envWaterGuideProdConsTitle to strings.envWaterGuideProdConsBody,
                                    strings.envWaterGuideSectorTitle to strings.envWaterGuideSectorBody
                                )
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
                        // Energy & Air Header Banner
                        item {
                            Surface(
                                color = Color(0xFF22C55E).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Eco,
                                            contentDescription = null,
                                            tint = Color(0xFF15803D),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.envEnergyAgencyTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF15803D)
                                        )
                                    }
                                    Text(
                                        text = strings.envEnergyBannerNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Auto 1-line Plain-Language Energy Summary
                        if (eData.totalEnergyValue > 0.0) {
                            item {
                                val topSec = eData.sectorBreakdown.firstOrNull()
                                val topLabel = topSec?.let { formatEnergySectorLabel(it.sectorKey, prefs.language) }.orEmpty()
                                val topShare = if (topSec != null && eData.totalEnergyValue > 0.0) {
                                    ((topSec.value / eData.totalEnergyValue) * 100.0).toInt()
                                } else 0
                                val summaryText = if (prefs.language == AppLanguage.EN) {
                                    if (topLabel.isNotBlank()) {
                                        "Malaysia electricity usage reached ${formatEnvNum(eData.totalEnergyValue)} ${eData.energyUnit} (${eData.latestEnergyDate}), led by $topLabel ($topShare%)."
                                    } else {
                                        "Malaysia electricity usage reached ${formatEnvNum(eData.totalEnergyValue)} ${eData.energyUnit} (${eData.latestEnergyDate})."
                                    }
                                } else {
                                    if (topLabel.isNotBlank()) {
                                        "Penggunaan elektrik Malaysia mencecah ${formatEnvNum(eData.totalEnergyValue)} ${eData.energyUnit} (${eData.latestEnergyDate}), tertinggi daripada sektor $topLabel ($topShare%)."
                                    } else {
                                        "Penggunaan elektrik Malaysia mencecah ${formatEnvNum(eData.totalEnergyValue)} ${eData.energyUnit} (${eData.latestEnergyDate})."
                                    }
                                }
                                EnvQuickSummaryNote(text = summaryText)
                            }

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
                                    items = eData.sectorBreakdown,
                                    language = prefs.language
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
                                    items = eData.pollutants,
                                    language = prefs.language
                                )
                            }
                        }

                        // Collapsible Guide — Energy & Air Quality
                        item {
                            EnvCollapsibleGuideCard(
                                title = strings.envGuideTitle,
                                tapHint = strings.envGuideTapHint,
                                items = listOf(
                                    strings.envEnergyGuideSourceTitle to strings.envEnergyGuideSourceBody,
                                    strings.envEnergyGuideGwhTitle to strings.envEnergyGuideGwhBody,
                                    strings.envAirGuideDiffTitle to strings.envAirGuideDiffBody
                                )
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun EnvQuickSummaryNote(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun EnvCollapsibleGuideCard(
    title: String,
    tapHint: String,
    items: List<Pair<String, String>>
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (!expanded) {
                        Text(
                            text = tapHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    items.forEach { (itemTitle, itemBody) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = itemTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = itemBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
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
    items: List<SectorEnergyStat>,
    language: AppLanguage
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
                            text = formatEnergySectorLabel(item.sectorKey, language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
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
    items: List<PollutantStat>,
    language: AppLanguage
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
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
                            Column {
                                Text(
                                    text = p.pollutant,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val desc = formatPollutantSubtitle(p.pollutant, language)
                                if (desc.isNotBlank()) {
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = "%.2f %s".format(Locale.US, p.value, p.unit),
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

private fun formatEnergySectorLabel(raw: String, lang: AppLanguage): String {
    val k = raw.trim().lowercase().removePrefix("local_")
    val bm = mapOf(
        "domestic" to "Domestik (Kediaman)",
        "commercial" to "Komersial",
        "industrial" to "Perindustrian",
        "public_lighting" to "Lampu Awam",
        "agriculture" to "Pertanian",
        "mining" to "Perlombongan",
        "exports" to "Eksport",
        "export" to "Eksport",
        "others" to "Lain-lain"
    )
    val en = mapOf(
        "domestic" to "Domestic (Residential)",
        "commercial" to "Commercial",
        "industrial" to "Industrial",
        "public_lighting" to "Public Lighting",
        "agriculture" to "Agriculture",
        "mining" to "Mining",
        "exports" to "Exports",
        "export" to "Exports",
        "others" to "Others"
    )
    val table = if (lang == AppLanguage.EN) en else bm
    return table[k] ?: k.replace("_", " ").split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }
}

private fun formatPollutantSubtitle(pollutant: String, lang: AppLanguage): String {
    val p = pollutant.trim().uppercase()
    return if (lang == AppLanguage.EN) {
        when {
            p.contains("PM2.5") || p.contains("PM25") -> "Fine particulate matter"
            p.contains("PM10") -> "Coarse particulate matter"
            p == "NO2" -> "Nitrogen dioxide"
            p == "SO2" -> "Sulphur dioxide"
            p == "O3" -> "Ground-level ozone"
            p == "CO" -> "Carbon monoxide"
            else -> ""
        }
    } else {
        when {
            p.contains("PM2.5") || p.contains("PM25") -> "Habuk halus terampai"
            p.contains("PM10") -> "Habuk kasar terampai"
            p == "NO2" -> "Nitrogen dioksida"
            p == "SO2" -> "Sulfur dioksida"
            p == "O3" -> "Ozon permukaan"
            p == "CO" -> "Karbon monoksida"
            else -> ""
        }
    }
}

private fun formatEnvNum(value: Double): String {
    return if (value >= 100.0) {
        NumberFormat.getIntegerInstance(Locale.US).format(value.toLong())
    } else {
        "%.1f".format(Locale.US, value)
    }
}
