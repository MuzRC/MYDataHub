package com.muzrc.mydatahub.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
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
import com.muzrc.mydatahub.data.demography.DemographyBundle
import com.muzrc.mydatahub.data.demography.DemographyRepository
import com.muzrc.mydatahub.data.demography.DistrictHouseholdItem
import com.muzrc.mydatahub.data.demography.DistrictPopulationItem
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemographyScreen(
    prefs: UserPreferences,
    demographyRepository: DemographyRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var bundle by remember { mutableStateOf<DemographyBundle?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun loadDemography(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            bundle = demographyRepository.loadDemographyBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isLoading = false
        }
    }

    LaunchedEffect(prefs.selectedState, prefs.selectedDistrict) {
        loadDemography(forceRefresh = false)
    }

    val pinId = "demo_${prefs.selectedState.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_DEMOGRAPHY && it.id == pinId
    }

    val status = when {
        isLoading -> DataFeedStatus.Loading
        bundle != null -> bundle!!.status
        else -> DataFeedStatus.Loading
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.demoTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val popVal = bundle?.totalStatePopThousands ?: 0.0
                            val sub = if (popVal > 0.0) {
                                "${prefs.selectedState}: ${formatThousands(popVal, prefs.language)} (${bundle?.latestPopYear.orEmpty()})"
                            } else {
                                "${prefs.selectedDistrict}, ${prefs.selectedState}"
                            }
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_DEMOGRAPHY,
                                    title = "${strings.demoTitle} (${prefs.selectedState})",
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
                    IconButton(onClick = { loadDemography(forceRefresh = true) }) {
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
                    text = { Text(strings.demoTabPop, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.demoTabHousehold, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.demoTabBirths, maxLines = 1) }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DataStatusBanner(
                        status = status,
                        onRetry = { loadDemography(forceRefresh = true) }
                    )
                }

                if (isLoading && bundle == null) {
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
                } else {
                    val data = bundle
                    when (selectedTab) {
                        0 -> {
                            val ranking = data?.districtPopRanking.orEmpty()
                            if (ranking.isEmpty()) {
                                item { EmptyDemoCard(strings.demoNoData) }
                            } else {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StatKpiCardTemplate(
                                            label = "${strings.demoStatePopLabel} (${prefs.selectedState})",
                                            value = formatThousands(data?.totalStatePopThousands ?: 0.0, prefs.language),
                                            deltaText = data?.latestPopYear?.ifBlank { null } ?: "OpenDOSM",
                                            modifier = Modifier.weight(1f)
                                        )
                                        val act = data?.activeDistrictPop
                                        StatKpiCardTemplate(
                                            label = "${strings.demoDistrictPopLabel} (${act?.district ?: prefs.selectedDistrict})",
                                            value = if (act != null) formatThousands(act.populationThousands, prefs.language) else "--",
                                            deltaText = act?.date?.take(4) ?: "",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                item {
                                    DemoMethodologyGuideCard(
                                        keyTag = "demo_guide_pop",
                                        items = listOf(
                                            strings.demoPopGuideSourceTitle to strings.demoPopGuideSourceBody,
                                            strings.demoPopGuideMethodTitle to strings.demoPopGuideMethodBody,
                                            strings.demoPopGuideUnitTitle to strings.demoPopGuideUnitBody
                                        )
                                    )
                                }

                                val trend = data?.activeDistrictPopTrend.orEmpty()
                                if (trend.size >= 2) {
                                    item {
                                        DemoLineChartCard(
                                            title = "${strings.demoPopTrendTitle} — ${data?.activeDistrictPop?.district ?: prefs.selectedDistrict}",
                                            points = trend.map { it.date.take(4) to it.populationThousands },
                                            lineColor = Color(0xFF8B5CF6),
                                            valueFormat = "%.1fk"
                                        )
                                    }
                                }

                                item {
                                    DistrictPopulationBarCard(
                                        title = "${strings.demoDistrictRankingTitle} (${data?.latestPopYear.orEmpty()})",
                                        items = ranking,
                                        highlightDistrict = data?.activeDistrictPop?.district ?: prefs.selectedDistrict,
                                        language = prefs.language
                                    )
                                }
                            }
                        }

                        1 -> {
                            val households = data?.districtHouseholds.orEmpty()
                            val activeH = data?.activeDistrictHousehold
                            if (households.isEmpty()) {
                                item { EmptyDemoCard(strings.demoNoData) }
                            } else {
                                if (activeH != null) {
                                    item {
                                        ActiveHouseholdHeroBanner(
                                            item = activeH,
                                            stateLabel = prefs.selectedState,
                                            language = prefs.language
                                        )
                                    }

                                    item {
                                        DemoMethodologyGuideCard(
                                            keyTag = "demo_guide_hies",
                                            items = listOf(
                                                strings.demoHiesGuideSourceTitle to strings.demoHiesGuideSourceBody,
                                                strings.demoHiesGuideHowTitle to strings.demoHiesGuideHowBody,
                                                strings.demoHiesGuideMedianMeanTitle to strings.demoHiesGuideMedianMeanBody,
                                                strings.demoHiesGuideExpTitle to strings.demoHiesGuideExpBody,
                                                strings.demoHiesGuideGiniPovTitle to strings.demoHiesGuideGiniPovBody
                                            )
                                        )
                                    }

                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StatKpiCardTemplate(
                                                label = strings.demoIncomeMedianLabel,
                                                value = formatRmInt(activeH.incomeMedianRm),
                                                deltaText = "DOSM HIES",
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatKpiCardTemplate(
                                                label = strings.demoIncomeMeanLabel,
                                                value = formatRmInt(activeH.incomeMeanRm),
                                                deltaText = activeH.date.take(4),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StatKpiCardTemplate(
                                                label = strings.demoExpenditureLabel,
                                                value = formatRmInt(activeH.expenditureMeanRm),
                                                deltaText = strings.demoPerMonthLabel,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val giniStr = activeH.gini?.let { "%.3f".format(it) } ?: "--"
                                            val povStr = activeH.povertyRate?.let { "%.1f%%".format(it) } ?: "--"
                                            StatKpiCardTemplate(
                                                label = strings.demoGiniPovertyLabel,
                                                value = giniStr,
                                                deltaText = "${strings.demoPovertyPrefix}: $povStr",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                } else {
                                    item {
                                        DemoMethodologyGuideCard(
                                            keyTag = "demo_guide_hies",
                                            items = listOf(
                                                strings.demoHiesGuideSourceTitle to strings.demoHiesGuideSourceBody,
                                                strings.demoHiesGuideHowTitle to strings.demoHiesGuideHowBody,
                                                strings.demoHiesGuideMedianMeanTitle to strings.demoHiesGuideMedianMeanBody,
                                                strings.demoHiesGuideExpTitle to strings.demoHiesGuideExpBody,
                                                strings.demoHiesGuideGiniPovTitle to strings.demoHiesGuideGiniPovBody
                                            )
                                        )
                                    }
                                }

                                items(households, key = { it.district }) { h ->
                                    HouseholdDistrictCard(
                                        item = h,
                                        isActive = activeH != null && h.district.equals(activeH.district, true)
                                    )
                                }
                            }
                        }

                        2 -> {
                            val births = data?.recentBirthsAscending.orEmpty()
                            if (births.isEmpty()) {
                                item { EmptyDemoCard(strings.demoNoData) }
                            } else {
                                val latest = births.last()
                                val last30 = births.takeLast(30)
                                val avg30 = if (last30.isNotEmpty()) last30.map { it.births }.average() else 0.0

                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StatKpiCardTemplate(
                                            label = strings.demoLatestBirthsLabel,
                                            value = formatIntCount(latest.births),
                                            deltaText = latest.date,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatKpiCardTemplate(
                                            label = strings.demoAvgBirthsLabel,
                                            value = formatIntCount(avg30.toLong()),
                                            deltaText = "JPN / data.gov.my",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                item {
                                    DemoMethodologyGuideCard(
                                        keyTag = "demo_guide_births",
                                        items = listOf(
                                            strings.demoBirthsGuideSourceTitle to strings.demoBirthsGuideSourceBody,
                                            strings.demoBirthsGuideMethodTitle to strings.demoBirthsGuideMethodBody,
                                            strings.demoBirthsGuideLagTitle to strings.demoBirthsGuideLagBody
                                        )
                                    )
                                }

                                if (last30.size >= 2) {
                                    item {
                                        DemoLineChartCard(
                                            title = strings.demoDailyBirthsTitle,
                                            points = last30.map { it.date to it.births.toDouble() },
                                            lineColor = Color(0xFF14B8A6),
                                            valueFormat = "%.0f"
                                        )
                                    }
                                }

                                item {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.ChildFriendly, contentDescription = null, tint = Color(0xFF14B8A6), modifier = Modifier.size(18.dp))
                                                Text(strings.demoTabBirths, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            }
                                            HorizontalDivider()
                                            births.takeLast(14).reversed().forEach { pt ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(pt.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(formatIntCount(pt.births), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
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
private fun ActiveHouseholdHeroBanner(
    item: DistrictHouseholdItem,
    stateLabel: String,
    language: AppLanguage
) {
    val strings = LocalAppStrings.current
    val plainSummary = remember(item, language) {
        buildHouseholdPlainSummary(item, language)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${item.district}, $stateLabel • DOSM HIES ${item.date.take(4)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = strings.demoHiesBannerSourceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            if (plainSummary.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = plainSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoMethodologyGuideCard(
    keyTag: String,
    items: List<Pair<String, String>>
) {
    val strings = LocalAppStrings.current
    var expanded by remember(keyTag) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.demoGuideTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!expanded) {
                        Text(
                            text = strings.demoGuideTapHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { (term, desc) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "• $term",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHouseholdPlainSummary(
    item: DistrictHouseholdItem,
    language: AppLanguage
): String {
    val med = item.incomeMedianRm
    val exp = item.expenditureMeanRm
    if (med == null && exp == null) return ""

    val medStr = formatRmInt(med)
    val expStr = formatRmInt(exp)

    return if (language == AppLanguage.EN) {
        when {
            med != null && exp != null ->
                "Half of households in ${item.district} earn $medStr or less/month combined (gross before deductions), with average spending of $expStr/month."
            med != null ->
                "Half of households in ${item.district} earn $medStr or less/month combined (gross before deductions)."
            else ->
                "Average monthly household spending in ${item.district} is $expStr/month."
        }
    } else {
        when {
            med != null && exp != null ->
                "Separuh isi rumah di ${item.district} berpendapatan kasar $medStr ke bawah sebulan (gabungan seisi rumah sebelum potongan), dengan purata belanja $expStr/bulan."
            med != null ->
                "Separuh isi rumah di ${item.district} berpendapatan kasar $medStr ke bawah sebulan (gabungan seisi rumah sebelum potongan)."
            else ->
                "Purata perbelanjaan bulanan isi rumah di ${item.district} ialah sekitar $expStr/bulan."
        }
    }
}

@Composable
private fun DistrictPopulationBarCard(
    title: String,
    items: List<DistrictPopulationItem>,
    highlightDistrict: String,
    language: AppLanguage
) {
    val maxVal = items.maxOfOrNull { it.populationThousands }?.coerceAtLeast(0.1) ?: 1.0
    val accent = Color(0xFF8B5CF6)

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
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEach { item ->
                val isUser = item.district.equals(highlightDistrict, ignoreCase = true)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.district,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isUser) FontWeight.Bold else FontWeight.Medium,
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatThousands(item.populationThousands, language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.populationThousands / maxVal).toFloat().coerceIn(0f, 1f) },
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
private fun HouseholdDistrictCard(
    item: DistrictHouseholdItem,
    isActive: Boolean
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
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
                    .background(Color(0xFF8B5CF6).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color(0xFF8B5CF6),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.district,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${strings.demoIncomeMeanLabel}: ${formatRmInt(item.incomeMeanRm)} • ${strings.demoExpenditureLabel}: ${formatRmInt(item.expenditureMeanRm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRmInt(item.incomeMedianRm),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.demoIncomeMedianLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DemoLineChartCard(
    title: String,
    points: List<Pair<String, Double>>,
    lineColor: Color,
    valueFormat: String
) {
    val rawMin = points.minOf { it.second }
    val rawMax = points.maxOf { it.second }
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
private fun EmptyDemoCard(message: String) {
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

private fun formatThousands(thousands: Double, language: AppLanguage = AppLanguage.BM): String {
    return if (thousands >= 1000.0) {
        val unit = if (language == AppLanguage.EN) "M" else "Juta"
        "%.2f %s".format(thousands / 1000.0, unit)
    } else {
        "%.1fk".format(thousands)
    }
}

private fun formatRmInt(value: Double?): String {
    if (value == null) return "--"
    return "RM ${NumberFormat.getIntegerInstance(Locale.US).format(value.toLong())}"
}

private fun formatIntCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)
