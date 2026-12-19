package com.muzrc.mydatahub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.safety.AadkDrugCategoryStat
import com.muzrc.mydatahub.data.safety.CrimeTrendPoint
import com.muzrc.mydatahub.data.safety.CrimeTypeBreakdown
import com.muzrc.mydatahub.data.safety.DistrictCrimeSummary
import com.muzrc.mydatahub.data.safety.PrisonFacilityStat
import com.muzrc.mydatahub.data.safety.PublicSafetyBundle
import com.muzrc.mydatahub.data.safety.PublicSafetyRepository
import com.muzrc.mydatahub.data.safety.SafetyExtendedBundle
import com.muzrc.mydatahub.data.safety.SafetyStateCount
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicSafetyScreen(
    prefs: UserPreferences,
    publicSafetyRepository: PublicSafetyRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var extendedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = AADK, 1 = Prisons

    var bundle by remember { mutableStateOf<PublicSafetyBundle?>(null) }
    var isLoadingPdrm by remember { mutableStateOf(false) }

    var extendedBundle by remember { mutableStateOf<SafetyExtendedBundle?>(null) }
    var isLoadingExtended by remember { mutableStateOf(false) }

    fun loadSafety(forceRefresh: Boolean) {
        scope.launch {
            isLoadingPdrm = true
            bundle = publicSafetyRepository.loadSafetyBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isLoadingPdrm = false
        }
    }

    fun loadExtended(forceRefresh: Boolean) {
        scope.launch {
            isLoadingExtended = true
            extendedBundle = publicSafetyRepository.loadExtendedSafetyBundle(
                state = prefs.selectedState,
                forceRefresh = forceRefresh
            )
            isLoadingExtended = false
        }
    }

    LaunchedEffect(prefs.selectedState, prefs.selectedDistrict) {
        loadSafety(forceRefresh = false)
        if (selectedTab == 2) {
            loadExtended(forceRefresh = false)
        } else {
            extendedBundle = null
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && extendedBundle == null && !isLoadingExtended) {
            loadExtended(forceRefresh = false)
        }
    }

    val pinId = "safety_${prefs.selectedState.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_PUBLIC_SAFETY && it.id == pinId
    }

    val activeStatus = if (selectedTab == 2) {
        when {
            isLoadingExtended -> DataFeedStatus.Loading
            extendedBundle != null -> extendedBundle!!.status
            else -> DataFeedStatus.Loading
        }
    } else {
        when {
            isLoadingPdrm -> DataFeedStatus.Loading
            bundle != null -> bundle!!.status
            else -> DataFeedStatus.Loading
        }
    }

    val userStateKey = remember(prefs.selectedState) { normalizeUiStateKey(prefs.selectedState) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.safetyTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val total = bundle?.stateTotalCrimes ?: 0L
                            val sub = if (total > 0L) {
                                "${prefs.selectedState}: ${formatSafetyCount(total)} (${bundle?.latestYear.orEmpty()})"
                            } else {
                                prefs.selectedState
                            }
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_PUBLIC_SAFETY,
                                    title = "${strings.safetyTitle} (${prefs.selectedState})",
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
                            if (selectedTab == 2) {
                                loadExtended(forceRefresh = true)
                            } else {
                                loadSafety(forceRefresh = true)
                            }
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
                    text = {
                        Text(
                            text = strings.safetyTabOverview,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = strings.safetyTabDistricts,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            text = strings.safetyTabAadkPrison,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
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
                            if (selectedTab == 2) loadExtended(forceRefresh = true)
                            else loadSafety(forceRefresh = true)
                        }
                    )
                }

                if (selectedTab == 0 || selectedTab == 1) {
                    val data = bundle
                    if (isLoadingPdrm && data == null) {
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
                    } else if (data == null || (data.stateTotalCrimes == 0L && data.districtRankings.isEmpty())) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Text(
                                    text = strings.safetyNoData,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else if (selectedTab == 0) {
                        // PDRM Header Banner + Official Release Year Note
                        item {
                            Surface(
                                color = Color(0xFFEF4444).copy(alpha = 0.12f),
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
                                            Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "PDRM • ${prefs.selectedState} (${data.latestYear})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFDC2626)
                                        )
                                    }
                                    Text(
                                        text = strings.safetyPdrmYearNoticeFormat.format(data.latestYear.ifBlank { "2023" }),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Auto 1-line Plain-Language Summary
                        item {
                            val propShare = if (data.stateTotalCrimes > 0L) {
                                (data.statePropertyCrimes * 100.0 / data.stateTotalCrimes).toInt()
                            } else 0
                            val yoyText = formatSafetyDeltaSentence(
                                current = data.stateTotalCrimes,
                                previous = data.previousYearTotalCrimes,
                                prevYear = data.previousYear,
                                lang = prefs.language
                            )
                            val summaryLine = if (prefs.language == AppLanguage.EN) {
                                "In ${data.latestYear}, property crimes made up $propShare% of index crimes in ${prefs.selectedState}$yoyText."
                            } else {
                                "Pada ${data.latestYear}, jenayah harta benda merangkumi $propShare% daripada jenayah indeks di ${prefs.selectedState}$yoyText."
                            }
                            SafetyQuickSummaryNote(text = summaryLine)
                        }

                        // Total + Active District KPI
                        item {
                            StatKpiCardTemplate(
                                label = "${strings.safetyTotalCrimesLabel} (${prefs.selectedState})",
                                value = formatSafetyCount(data.stateTotalCrimes),
                                deltaText = data.activeDistrictSummary?.let {
                                    "${it.district}: ${formatSafetyCount(it.totalCrimes)}"
                                } ?: formatYoYBadge(data.stateTotalCrimes, data.previousYearTotalCrimes, data.previousYear)
                                    .ifBlank { "PDRM ${data.latestYear}" },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Assault vs Property KPIs
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatKpiCardTemplate(
                                    label = strings.safetyAssaultLabel,
                                    value = formatSafetyCount(data.stateAssaultCrimes),
                                    deltaText = data.latestYear,
                                    modifier = Modifier.weight(1f)
                                )
                                StatKpiCardTemplate(
                                    label = strings.safetyPropertyLabel,
                                    value = formatSafetyCount(data.statePropertyCrimes),
                                    deltaText = data.latestYear,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Annual Trend Chart
                        if (data.stateTrendAscending.size >= 2) {
                            item {
                                SafetyTrendChartCard(
                                    title = "${strings.safetyTrendChartTitle} (${prefs.selectedState})",
                                    points = data.stateTrendAscending,
                                    lineColor = Color(0xFFEF4444)
                                )
                            }
                        }

                        // Crime Type Breakdown
                        if (data.typeBreakdown.isNotEmpty()) {
                            item {
                                CrimeTypeBreakdownCard(
                                    title = strings.safetyTypeBreakdownTitle,
                                    items = data.typeBreakdown,
                                    language = prefs.language
                                )
                            }
                        }

                        // Collapsible Guide — PDRM Overview
                        item {
                            SafetyCollapsibleGuideCard(
                                title = strings.safetyGuideTitle,
                                tapHint = strings.safetyGuideTapHint,
                                items = listOf(
                                    strings.safetyPdrmGuideSourceTitle to strings.safetyPdrmGuideSourceBody,
                                    strings.safetyPdrmGuideIndexTitle to strings.safetyPdrmGuideIndexBody,
                                    strings.safetyPdrmGuideSplitTitle to strings.safetyPdrmGuideSplitBody
                                )
                            )
                        }
                    } else {
                        // Tab 2: By Police District
                        item {
                            SafetyQuickSummaryNote(
                                text = strings.safetyPdrmYearNoticeFormat.format(data.latestYear.ifBlank { "2023" })
                            )
                        }

                        if (data.activeDistrictSummary != null) {
                            val act = data.activeDistrictSummary
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${act.district} (${data.latestYear})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${strings.safetyAssaultLabel}: ${formatSafetyCount(act.assaultCrimes)} • ${strings.safetyPropertyLabel}: ${formatSafetyCount(act.propertyCrimes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = formatSafetyCount(act.totalCrimes),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "${strings.safetyDistrictRankingTitle} (${data.latestYear})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        val maxDist = data.districtRankings.maxOfOrNull { it.totalCrimes }?.coerceAtLeast(1L) ?: 1L
                        items(data.districtRankings, key = { it.district }) { item ->
                            DistrictCrimeCard(
                                item = item,
                                maxTotal = maxDist,
                                isHighlighted = data.activeDistrictSummary?.district.equals(item.district, true)
                            )
                        }

                        // Collapsible Guide — Police District (IPD)
                        item {
                            SafetyCollapsibleGuideCard(
                                title = strings.safetyGuideTitle,
                                tapHint = strings.safetyGuideTapHint,
                                items = listOf(
                                    strings.safetyPdrmGuideIpdTitle to strings.safetyPdrmGuideIpdBody,
                                    strings.safetyPdrmGuideSourceTitle to strings.safetyPdrmGuideSourceBody,
                                    strings.safetyPdrmGuideIndexTitle to strings.safetyPdrmGuideIndexBody
                                )
                            )
                        }
                    }
                } else {
                    // Tab 3: AADK (2025) & Jabatan Penjara Malaysia (2024)
                    val ext = extendedBundle
                    val aadkYearTag = ext?.aadk?.latestYear?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val prisonYearTag = ext?.prison?.latestYear?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = extendedSubTab == 0,
                                onClick = { extendedSubTab = 0 },
                                label = { Text("${strings.safetyChipAadk}$aadkYearTag") }
                            )
                            FilterChip(
                                selected = extendedSubTab == 1,
                                onClick = { extendedSubTab = 1 },
                                label = { Text("${strings.safetyChipPrison}$prisonYearTag") }
                            )
                        }
                    }

                    if (isLoadingExtended && ext == null) {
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
                    } else if (extendedSubTab == 0) {
                        val aadk = ext?.aadk
                        if (aadk == null) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = strings.safetyAadkNoData,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            // AADK Header Banner
                            item {
                                Surface(
                                    color = Color(0xFFD97706).copy(alpha = 0.12f),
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
                                                Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = Color(0xFFB45309),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "AADK • ${prefs.selectedState} (${aadk.latestYear})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB45309)
                                            )
                                        }
                                        Text(
                                            text = strings.safetyAadkBannerNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Auto 1-line AADK Summary
                            item {
                                val topCat = aadk.stateCategoryBreakdown.firstOrNull()
                                val topPct = if (topCat != null && aadk.stateTotal > 0L) {
                                    (topCat.count * 100.0 / aadk.stateTotal).toInt()
                                } else 0
                                val yoyText = formatSafetyDeltaSentence(
                                    current = aadk.stateTotal,
                                    previous = aadk.previousStateTotal,
                                    prevYear = aadk.previousYear,
                                    lang = prefs.language
                                )
                                val topLabel = topCat?.let { formatAadkDrugLabel(it.rawCategory, prefs.language) }.orEmpty()
                                val summaryText = if (prefs.language == AppLanguage.EN) {
                                    if (topLabel.isNotBlank()) {
                                        "In ${aadk.latestYear}, ${prefs.selectedState} recorded ${formatSafetyCount(aadk.stateTotal)} cases$yoyText — led by $topLabel ($topPct%)."
                                    } else {
                                        "In ${aadk.latestYear}, ${prefs.selectedState} recorded ${formatSafetyCount(aadk.stateTotal)} cases$yoyText."
                                    }
                                } else {
                                    if (topLabel.isNotBlank()) {
                                        "Pada ${aadk.latestYear}, ${prefs.selectedState} mencatat ${formatSafetyCount(aadk.stateTotal)} kes$yoyText — tertinggi melibatkan $topLabel ($topPct%)."
                                    } else {
                                        "Pada ${aadk.latestYear}, ${prefs.selectedState} mencatat ${formatSafetyCount(aadk.stateTotal)} kes$yoyText."
                                    }
                                }
                                SafetyQuickSummaryNote(text = summaryText)
                            }

                            // AADK KPIs (State + Malaysia)
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCardTemplate(
                                        label = "${strings.safetyAadkStateTotalLabel} (${prefs.selectedState})",
                                        value = formatSafetyCount(aadk.stateTotal),
                                        deltaText = formatYoYBadge(aadk.stateTotal, aadk.previousStateTotal, aadk.previousYear)
                                            .ifBlank { aadk.latestYear },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCardTemplate(
                                        label = strings.safetyAadkMalaysiaTotalLabel,
                                        value = formatSafetyCount(aadk.malaysiaTotal),
                                        deltaText = aadk.latestYear,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // AADK Trend Chart
                            if (aadk.stateTrendAscending.size >= 2) {
                                item {
                                    SafetyTrendChartCard(
                                        title = "${strings.safetyAadkTrendTitle} (${prefs.selectedState})",
                                        points = aadk.stateTrendAscending,
                                        lineColor = Color(0xFFD97706)
                                    )
                                }
                            }

                            // AADK Drug Category Breakdown
                            if (aadk.stateCategoryBreakdown.isNotEmpty()) {
                                item {
                                    AadkCategoryBreakdownCard(
                                        title = "${strings.safetyAadkCategoryTitle} (${prefs.selectedState}, ${aadk.latestYear})",
                                        items = aadk.stateCategoryBreakdown,
                                        language = prefs.language
                                    )
                                }
                            }

                            // AADK State Ranking
                            if (aadk.stateRankings.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "${strings.safetyAadkStateRankingTitle} (${aadk.latestYear})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                val maxAadk = aadk.stateRankings.maxOfOrNull { it.total }?.coerceAtLeast(1L) ?: 1L
                                items(aadk.stateRankings, key = { "aadk_${it.normalizedKey}" }) { st ->
                                    StateCountRankingCard(
                                        item = st,
                                        maxTotal = maxAadk,
                                        barColor = Color(0xFFD97706),
                                        isHighlighted = st.normalizedKey == userStateKey
                                    )
                                }
                            }

                            // Collapsible Guide — AADK
                            item {
                                SafetyCollapsibleGuideCard(
                                    title = strings.safetyGuideTitle,
                                    tapHint = strings.safetyGuideTapHint,
                                    items = listOf(
                                        strings.safetyAadkGuideSourceTitle to strings.safetyAadkGuideSourceBody,
                                        strings.safetyAadkGuideAtsTitle to strings.safetyAadkGuideAtsBody,
                                        strings.safetyAadkGuideCountTitle to strings.safetyAadkGuideCountBody
                                    )
                                )
                            }
                        }
                    } else {
                        // Prisons Sub-tab (Jabatan Penjara Malaysia, up to 2024)
                        val prison = ext?.prison
                        if (prison == null) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = strings.safetyPrisonNoData,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            // Prison Header Banner
                            item {
                                Surface(
                                    color = Color(0xFF4F46E5).copy(alpha = 0.12f),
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
                                                Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = Color(0xFF4338CA),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "${strings.safetyPrisonAgencyName} • ${prefs.selectedState} (${prison.latestYear})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF4338CA)
                                            )
                                        }
                                        Text(
                                            text = strings.safetyPrisonBannerNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Auto 1-line Prison Summary
                            item {
                                val yoyText = formatSafetyDeltaSentence(
                                    current = prison.stateTotal,
                                    previous = prison.previousStateTotal,
                                    prevYear = prison.previousYear,
                                    lang = prefs.language
                                )
                                val summaryText = if (prefs.language == AppLanguage.EN) {
                                    "In ${prison.latestYear}, prisons in ${prefs.selectedState} recorded ${formatSafetyCount(prison.stateTotal)} inmates$yoyText (out of ${formatSafetyCount(prison.malaysiaTotal)} nationwide)."
                                } else {
                                    "Pada ${prison.latestYear}, institusi penjara di ${prefs.selectedState} merekodkan ${formatSafetyCount(prison.stateTotal)} banduan$yoyText (daripada ${formatSafetyCount(prison.malaysiaTotal)} seluruh negara)."
                                }
                                SafetyQuickSummaryNote(text = summaryText)
                            }

                            // Prison KPIs (State + Malaysia)
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCardTemplate(
                                        label = "${strings.safetyPrisonStateTotalLabel} (${prefs.selectedState})",
                                        value = formatSafetyCount(prison.stateTotal),
                                        deltaText = formatYoYBadge(prison.stateTotal, prison.previousStateTotal, prison.previousYear)
                                            .ifBlank { prison.latestYear },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCardTemplate(
                                        label = strings.safetyPrisonMalaysiaTotalLabel,
                                        value = formatSafetyCount(prison.malaysiaTotal),
                                        deltaText = prison.latestYear,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Male vs Female KPIs for Active State
                            if (prison.stateMale > 0L || prison.stateFemale > 0L) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StatKpiCardTemplate(
                                            label = strings.safetyPrisonMaleLabel,
                                            value = formatSafetyCount(prison.stateMale),
                                            deltaText = prison.latestYear,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatKpiCardTemplate(
                                            label = strings.safetyPrisonFemaleLabel,
                                            value = formatSafetyCount(prison.stateFemale),
                                            deltaText = prison.latestYear,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Prison Trend Chart (2017-2024)
                            if (prison.stateTrendAscending.size >= 2) {
                                item {
                                    SafetyTrendChartCard(
                                        title = "${strings.safetyPrisonTrendTitle} (${prefs.selectedState})",
                                        points = prison.stateTrendAscending,
                                        lineColor = Color(0xFF4F46E5)
                                    )
                                }
                            }

                            // Prison Facilities in Active State
                            if (prison.stateFacilities.isNotEmpty()) {
                                item {
                                    PrisonFacilitiesCard(
                                        title = "${strings.safetyPrisonFacilitiesTitle} (${prefs.selectedState}, ${prison.latestYear})",
                                        items = prison.stateFacilities
                                    )
                                }
                            }

                            // Prison State Ranking
                            if (prison.stateRankings.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "${strings.safetyPrisonStateRankingTitle} (${prison.latestYear})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                val maxPris = prison.stateRankings.maxOfOrNull { it.total }?.coerceAtLeast(1L) ?: 1L
                                items(prison.stateRankings, key = { "prison_${it.normalizedKey}" }) { st ->
                                    StateCountRankingCard(
                                        item = st,
                                        maxTotal = maxPris,
                                        barColor = Color(0xFF4F46E5),
                                        isHighlighted = st.normalizedKey == userStateKey
                                    )
                                }
                            }

                            // Collapsible Guide — Prisons
                            item {
                                SafetyCollapsibleGuideCard(
                                    title = strings.safetyGuideTitle,
                                    tapHint = strings.safetyGuideTapHint,
                                    items = listOf(
                                        strings.safetyPrisonGuideSourceTitle to strings.safetyPrisonGuideSourceBody,
                                        strings.safetyPrisonGuideMethodTitle to strings.safetyPrisonGuideMethodBody
                                    )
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
private fun SafetyQuickSummaryNote(text: String) {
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
private fun SafetyCollapsibleGuideCard(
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
private fun SafetyTrendChartCard(
    title: String,
    points: List<CrimeTrendPoint>,
    lineColor: Color
) {
    val rawMin = points.minOf { it.totalCrimes }.toDouble()
    val rawMax = points.maxOf { it.totalCrimes }.toDouble()
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(10.0)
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
                    Text("%.0f".format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.0f".format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.0f".format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        val norm = ((ptData.totalCrimes.toDouble() - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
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
private fun CrimeTypeBreakdownCard(
    title: String,
    items: List<CrimeTypeBreakdown>,
    language: AppLanguage
) {
    val maxVal = items.maxOfOrNull { it.crimes }?.coerceAtLeast(1L) ?: 1L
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
                val color = if (item.category.equals("assault", true)) Color(0xFFDC2626) else Color(0xFFD97706)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatCrimeTypeLabel(item.rawType, language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = formatSafetyCount(item.crimes),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.crimes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                        color = color,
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
private fun AadkCategoryBreakdownCard(
    title: String,
    items: List<AadkDrugCategoryStat>,
    language: AppLanguage
) {
    val maxVal = items.maxOfOrNull { it.count }?.coerceAtLeast(1L) ?: 1L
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
                        Text(
                            text = formatAadkDrugLabel(item.rawCategory, language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatSafetyCount(item.count),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                        color = Color(0xFFD97706),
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
private fun PrisonFacilitiesCard(
    title: String,
    items: List<PrisonFacilityStat>
) {
    val maxVal = items.maxOfOrNull { it.prisoners }?.coerceAtLeast(1L) ?: 1L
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
            items.forEach { fac ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = fac.prisonName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatSafetyCount(fac.prisoners),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (fac.prisoners.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                        color = Color(0xFF4F46E5),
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
private fun StateCountRankingCard(
    item: SafetyStateCount,
    maxTotal: Long,
    barColor: Color,
    isHighlighted: Boolean
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.stateDisplay,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatSafetyCount(item.total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            LinearProgressIndicator(
                progress = { (item.total.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) },
                color = if (isHighlighted) MaterialTheme.colorScheme.primary else barColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun DistrictCrimeCard(
    item: DistrictCrimeSummary,
    maxTotal: Long,
    isHighlighted: Boolean
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.district,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatSafetyCount(item.totalCrimes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "${strings.safetyAssaultLabel}: ${formatSafetyCount(item.assaultCrimes)} • ${strings.safetyPropertyLabel}: ${formatSafetyCount(item.propertyCrimes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(
                progress = { (item.totalCrimes.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) },
                color = if (isHighlighted) MaterialTheme.colorScheme.primary else Color(0xFFEF4444),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

private fun formatCrimeTypeLabel(raw: String, lang: AppLanguage): String {
    val key = raw.trim().lowercase()
    val bm = mapOf(
        "murder" to "Bunuh",
        "rape" to "Rogol",
        "robbery_gang_armed" to "Samun Berkawan Bersenjata",
        "robbery_gang_unarmed" to "Samun Berkawan Tanpa Senjata",
        "robbery_solo_armed" to "Samun Bersenjata",
        "robbery_solo_unarmed" to "Samun Tanpa Senjata",
        "causing_injury" to "Mencederakan",
        "break_in" to "Pecah Rumah & Curi",
        "theft_other" to "Curi Lain-lain",
        "theft_vehicle_motorcar" to "Curi Motokar",
        "theft_vehicle_motorcycle" to "Curi Motosikal",
        "theft_vehicle_lorry" to "Curi Lori / Van"
    )
    val en = mapOf(
        "murder" to "Murder",
        "rape" to "Rape",
        "robbery_gang_armed" to "Armed Gang Robbery",
        "robbery_gang_unarmed" to "Unarmed Gang Robbery",
        "robbery_solo_armed" to "Armed Solo Robbery",
        "robbery_solo_unarmed" to "Unarmed Solo Robbery",
        "causing_injury" to "Causing Injury",
        "break_in" to "House Break-in & Theft",
        "theft_other" to "Other Theft",
        "theft_vehicle_motorcar" to "Motorcar Theft",
        "theft_vehicle_motorcycle" to "Motorcycle Theft",
        "theft_vehicle_lorry" to "Lorry / Van Theft"
    )
    val table = if (lang == AppLanguage.EN) en else bm
    return table[key] ?: key.replace("_", " ").replaceFirstChar { it.titlecase() }
}

private fun formatAadkDrugLabel(raw: String, lang: AppLanguage): String {
    val u = raw.trim().uppercase()
    return if (lang == AppLanguage.EN) {
        when {
            u.contains("AMPHETAMINE") || u.contains("ATS") -> "Amphetamine-Type Stimulants (ATS)"
            u.contains("OPIAT") -> "Opiates (Heroin / Morphine)"
            u.contains("GANJA") || u.contains("CANNABIS") -> "Cannabis (Ganja)"
            u.contains("PSIKOTROPIK") -> "Psychotropic Pills"
            u.contains("LAIN") -> "Others"
            else -> u.lowercase().replaceFirstChar { it.titlecase() }
        }
    } else {
        when {
            u.contains("AMPHETAMINE") || u.contains("ATS") -> "ATS (Syabu / Pil Kuda / Ekstasi)"
            u.contains("OPIAT") -> "Opiat (Heroin / Morfin)"
            u.contains("GANJA") || u.contains("CANNABIS") -> "Ganja (Kanabis)"
            u.contains("PSIKOTROPIK") -> "Pil Psikotropik"
            u.contains("LAIN") -> "Lain-lain"
            else -> u.lowercase().replaceFirstChar { it.titlecase() }
        }
    }
}

private fun formatYoYBadge(current: Long, previous: Long?, prevYear: String): String {
    if (previous == null || previous <= 0L || prevYear.isBlank()) return ""
    val pct = ((current - previous).toDouble() / previous.toDouble()) * 100.0
    val sign = if (pct > 0.0) "+" else ""
    return "$sign%.1f%% vs $prevYear".format(Locale.US, pct)
}

private fun formatSafetyDeltaSentence(
    current: Long,
    previous: Long?,
    prevYear: String,
    lang: AppLanguage
): String {
    if (previous == null || previous <= 0L || prevYear.isBlank()) return ""
    val pct = ((current - previous).toDouble() / previous.toDouble()) * 100.0
    val absPct = "%.1f%%".format(Locale.US, kotlin.math.abs(pct))
    return if (lang == AppLanguage.EN) {
        when {
            pct > 0.1 -> " (up $absPct vs $prevYear)"
            pct < -0.1 -> " (down $absPct vs $prevYear)"
            else -> " (nearly unchanged vs $prevYear)"
        }
    } else {
        when {
            pct > 0.1 -> " (naik $absPct berbanding $prevYear)"
            pct < -0.1 -> " (turun $absPct berbanding $prevYear)"
            else -> " (hampir kekal berbanding $prevYear)"
        }
    }
}

private fun normalizeUiStateKey(raw: String): String {
    var s = raw.trim().lowercase()
        .replace(".", " ")
        .replace(Regex("""\s+"""), " ")
    s = s.removePrefix("wilayah persekutuan ").trim()
    s = s.removePrefix("w p ").trim()
    s = s.removePrefix("wp ").trim()
    return when (s) {
        "penang" -> "pulau pinang"
        "malacca" -> "melaka"
        "kl" -> "kuala lumpur"
        else -> s
    }
}

private fun formatSafetyCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)
