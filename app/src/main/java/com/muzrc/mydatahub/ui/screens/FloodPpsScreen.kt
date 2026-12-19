package com.muzrc.mydatahub.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.flood.FloodPpsBundle
import com.muzrc.mydatahub.data.flood.FloodRepository
import com.muzrc.mydatahub.data.flood.PpsCenterItem
import com.muzrc.mydatahub.data.flood.PpsStateSummary
import com.muzrc.mydatahub.data.flood.RiverDischargeDay
import com.muzrc.mydatahub.data.flood.RiverDischargeForecast
import com.muzrc.mydatahub.data.flood.RiverTrendDirection
import com.muzrc.mydatahub.data.weather.FormattedWarning
import com.muzrc.mydatahub.data.weather.WarningFormatter
import com.muzrc.mydatahub.data.weather.WeatherBundle
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FloodPpsScreen(
    prefs: UserPreferences,
    floodRepository: FloodRepository,
    weatherBundle: WeatherBundle?,
    onOpenWeatherWarnings: () -> Unit,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var scopeAllStates by rememberSaveable { mutableStateOf(false) } // false = My State, true = All States
    var floodOnly by rememberSaveable { mutableStateOf(true) }       // true = Flood Only, false = All Disasters
    var ppsSearch by rememberSaveable { mutableStateOf("") }

    var bundle by remember { mutableStateOf<FloodPpsBundle?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun loadFlood(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            bundle = floodRepository.loadFloodPpsBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isLoading = false
        }
    }

    LaunchedEffect(prefs.selectedState, prefs.selectedDistrict) {
        loadFlood(forceRefresh = false)
    }

    // Filter MET Malaysia warnings for rain / thunderstorm / flood relevance
    val rainAlerts = remember(weatherBundle?.warnings, prefs.language, prefs.selectedState, prefs.selectedDistrict) {
        val raw = weatherBundle?.warnings.orEmpty()
        WarningFormatter.formatList(
            warnings = raw,
            language = prefs.language,
            userState = prefs.selectedState,
            userDistrict = prefs.selectedDistrict
        ).filter { fw ->
            val combined = "${fw.badgeTitle} ${fw.raw.titleBm} ${fw.raw.titleEn} ${fw.raw.headingBm} ${fw.raw.headingEn}".lowercase()
            combined.contains("hujan") ||
                combined.contains("rain") ||
                combined.contains("ribut") ||
                combined.contains("thunder") ||
                combined.contains("banjir") ||
                combined.contains("flood")
        }
    }

    val pinId = "flood_${prefs.selectedState.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_FLOOD_PPS && it.id == pinId
    }

    val activeStatus = when {
        isLoading -> DataFeedStatus.Loading
        selectedTab == 0 && bundle != null -> bundle!!.ppsStatus
        selectedTab == 1 && bundle?.riverForecast != null -> bundle!!.riverForecast!!.status
        bundle != null -> bundle!!.overallStatus
        else -> DataFeedStatus.Loading
    }

    val fallbackJpsUrl = remember(prefs.selectedState) {
        FloodRepository.jpsWaterLevelUrlFor(prefs.selectedState)
    }
    val fallbackJpsCode = remember(prefs.selectedState) {
        FloodRepository.jpsStateCodeFor(prefs.selectedState)
    }

    fun openExternalUrl(url: String) {
        runCatching { uriHandler.openUri(url) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.floodTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val stPps = bundle?.stateSummary?.ppsCount ?: 0
                            val stVictims = bundle?.stateSummary?.totalVictims ?: 0
                            val sub = "${prefs.selectedState}: $stPps PPS • ${formatFloodInt(stVictims)} mangsa"
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_FLOOD_PPS,
                                    title = "${strings.floodTitle} (${prefs.selectedState})",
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
                    IconButton(onClick = { loadFlood(forceRefresh = true) }) {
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
                            text = strings.floodTabPps,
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
                            text = strings.floodTabRiverJps,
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
                        onRetry = { loadFlood(forceRefresh = true) }
                    )
                }

                val data = bundle
                if (isLoading && data == null) {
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
                } else if (selectedTab == 0) {
                    // ==========================================================
                    // TAB 1: PPS & BENCANA (InfoBencana JKM v2 + MET Rain Alerts)
                    // ==========================================================
                    item {
                        Surface(
                            color = Color(0xFF0284C7).copy(alpha = 0.12f),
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
                                        Icons.Rounded.Waves,
                                        contentDescription = null,
                                        tint = Color(0xFF0369A1),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "InfoBencana JKM v2 • ${prefs.selectedState}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0369A1)
                                    )
                                }
                                Text(
                                    text = strings.floodPpsBannerNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Auto 1-line Plain-Language Summary
                    if (data != null && data.ppsStatus !is DataFeedStatus.Error) {
                        item {
                            val st = data.stateSummary
                            val my = data.malaysiaSummary
                            val summaryText = if (prefs.language == AppLanguage.EN) {
                                when {
                                    st.ppsCount > 0 ->
                                        "${prefs.selectedState} currently has ${st.ppsCount} active PPS housing ${formatFloodInt(st.totalVictims)} evacuees (${formatFloodInt(st.totalFamilies)} families); ${my.ppsCount} PPS open nationwide."
                                    my.ppsCount > 0 ->
                                        "No active PPS in ${prefs.selectedState} right now. Nationwide, ${my.ppsCount} PPS are open with ${formatFloodInt(my.totalVictims)} evacuees."
                                    else ->
                                        "No active PPS reported in ${prefs.selectedState} or nationwide by InfoBencana JKM right now."
                                }
                            } else {
                                when {
                                    st.ppsCount > 0 ->
                                        "${prefs.selectedState} kini mempunyai ${st.ppsCount} PPS aktif menempatkan ${formatFloodInt(st.totalVictims)} mangsa (${formatFloodInt(st.totalFamilies)} keluarga); ${my.ppsCount} PPS dibuka seluruh negara."
                                    my.ppsCount > 0 ->
                                        "Tiada PPS aktif di ${prefs.selectedState} buat masa ini. Di seluruh Malaysia, ${my.ppsCount} PPS dibuka melibatkan ${formatFloodInt(my.totalVictims)} mangsa."
                                    else ->
                                        "Tiada PPS aktif direkodkan di ${prefs.selectedState} mahupun seluruh Malaysia oleh InfoBencana JKM buat masa ini."
                                }
                            }
                            FloodQuickSummaryNote(text = summaryText)
                        }
                    }

                    // Active MET Rain / Storm Warning Spotlight (reusing WeatherRepository warnings)
                    if (rainAlerts.isNotEmpty()) {
                        item {
                            MetRainWarningSpotlightCard(
                                warnings = rainAlerts,
                                userState = prefs.selectedState,
                                userDistrict = prefs.selectedDistrict,
                                onOpenWeatherWarnings = onOpenWeatherWarnings
                            )
                        }
                    }

                    if (data != null) {
                        // State vs Malaysia KPI Summary
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatKpiCardTemplate(
                                    label = "${strings.floodStatePpsLabel} (${prefs.selectedState})",
                                    value = "${data.stateSummary.ppsCount} PPS",
                                    deltaText = strings.floodVictimsFamiliesFormat.format(
                                        formatFloodInt(data.stateSummary.totalVictims),
                                        formatFloodInt(data.stateSummary.totalFamilies)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                StatKpiCardTemplate(
                                    label = strings.floodMalaysiaPpsLabel,
                                    value = "${data.malaysiaSummary.ppsCount} PPS",
                                    deltaText = strings.floodVictimsFamiliesFormat.format(
                                        formatFloodInt(data.malaysiaSummary.totalVictims),
                                        formatFloodInt(data.malaysiaSummary.totalFamilies)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Filter Chips: Scope (My State vs All States) & Disaster Type (Flood vs All)
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = !scopeAllStates,
                                    onClick = { scopeAllStates = false },
                                    label = { Text("${strings.floodFilterMyState} (${data.stateSummary.ppsCount})") }
                                )
                                FilterChip(
                                    selected = scopeAllStates,
                                    onClick = { scopeAllStates = true },
                                    label = { Text("${strings.floodFilterAllStates} (${data.malaysiaSummary.ppsCount})") }
                                )
                                FilterChip(
                                    selected = floodOnly,
                                    onClick = { floodOnly = true },
                                    label = { Text(strings.floodFilterFloodOnly) }
                                )
                                FilterChip(
                                    selected = !floodOnly,
                                    onClick = { floodOnly = false },
                                    label = { Text(strings.floodFilterAllDisasters) }
                                )
                            }
                        }

                        // Search bar when there are active PPS nationwide
                        if (data.allActivePps.isNotEmpty()) {
                            item {
                                OutlinedTextField(
                                    value = ppsSearch,
                                    onValueChange = { ppsSearch = it },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (ppsSearch.isNotEmpty()) {
                                            IconButton(onClick = { ppsSearch = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = null)
                                            }
                                        }
                                    },
                                    placeholder = { Text(strings.floodSearchPpsHint) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        val q = ppsSearch.trim().lowercase()
                        val filteredPps = data.allActivePps.filter { pps ->
                            val matchesScope = scopeAllStates || pps.stateKey == data.userStateKey
                            val matchesDisaster = !floodOnly || pps.isFlood
                            val matchesQuery = q.isBlank() ||
                                pps.name.lowercase().contains(q) ||
                                pps.district.lowercase().contains(q) ||
                                pps.state.lowercase().contains(q) ||
                                pps.mukim.lowercase().contains(q)
                            matchesScope && matchesDisaster && matchesQuery
                        }

                        // State breakdown card when viewing All States & multiple states have PPS
                        if (scopeAllStates && data.stateBreakdown.isNotEmpty()) {
                            item {
                                PpsStateBreakdownCard(
                                    title = strings.floodStateBreakdownTitle,
                                    items = data.stateBreakdown,
                                    userStateKey = data.userStateKey
                                )
                            }
                        }

                        if (filteredPps.isEmpty()) {
                            item {
                                val (emptyTitle, emptyBody, isAllClear) = when {
                                    data.allActivePps.isEmpty() -> Triple(
                                        strings.floodNoPpsMalaysiaTitle,
                                        strings.floodNoPpsMalaysiaBody,
                                        true
                                    )
                                    !scopeAllStates && data.stateSummary.ppsCount == 0 && q.isBlank() -> Triple(
                                        strings.floodNoPpsStateTitle,
                                        strings.floodNoPpsStateBody,
                                        true
                                    )
                                    else -> Triple(
                                        strings.floodActivePpsListTitle,
                                        strings.floodNoPpsMatchFilter,
                                        false
                                    )
                                }
                                PpsEmptyStatusCard(
                                    title = emptyTitle,
                                    body = emptyBody,
                                    isAllClear = isAllClear,
                                    showSwitchAllBtn = !scopeAllStates && data.malaysiaSummary.ppsCount > 0,
                                    switchAllLabel = "${strings.floodFilterAllStates} (${data.malaysiaSummary.ppsCount})",
                                    onSwitchAll = { scopeAllStates = true }
                                )
                            }
                        } else {
                            item {
                                Text(
                                    text = "${strings.floodActivePpsListTitle} (${filteredPps.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            items(filteredPps, key = { it.id }) { pps ->
                                PpsCenterCard(
                                    item = pps,
                                    onOpenMap = { lat, lon, label ->
                                        openMapCoordinate(context, lat, lon, label)
                                    }
                                )
                            }
                        }
                    }

                    // Official Portal Shortcuts (Always available even if API is down)
                    item {
                        OfficialFloodPortalsCard(
                            stateName = prefs.selectedState,
                            jpsStateCode = data?.jpsStateCode ?: fallbackJpsCode,
                            onOpenJps = { openExternalUrl(data?.jpsWaterLevelUrl ?: fallbackJpsUrl) },
                            onOpenJkm = { openExternalUrl(data?.jkmPortalUrl ?: FloodRepository.JKM_PORTAL_URL) }
                        )
                    }

                    // Collapsible Guide — PPS & InfoBencana JKM
                    item {
                        FloodCollapsibleGuideCard(
                            title = strings.floodGuideTitle,
                            tapHint = strings.floodGuideTapHint,
                            items = listOf(
                                strings.floodPpsGuideSourceTitle to strings.floodPpsGuideSourceBody,
                                strings.floodPpsGuideDisasterTitle to strings.floodPpsGuideDisasterBody,
                                strings.floodPpsGuideBackupTitle to strings.floodPpsGuideBackupBody
                            )
                        )
                    }
                } else {
                    // ==========================================================
                    // TAB 2: SUNGAI & JPS (Open-Meteo GloFAS 7-Day + JPS Portal)
                    // ==========================================================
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
                                        Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Open-Meteo GloFAS & JPS • ${prefs.selectedDistrict}, ${prefs.selectedState}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0284C7)
                                    )
                                }
                                Text(
                                    text = strings.floodRiverBannerNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val river = data?.riverForecast
                    if (river == null) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Text(
                                    text = strings.floodRiverNoData,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        val trendLabel = when (river.trendDirection) {
                            RiverTrendDirection.RISING -> strings.floodRiverTrendRising
                            RiverTrendDirection.FALLING -> strings.floodRiverTrendFalling
                            RiverTrendDirection.STABLE -> strings.floodRiverTrendStable
                        }
                        val trendColor = when (river.trendDirection) {
                            RiverTrendDirection.RISING -> Color(0xFFD97706)
                            RiverTrendDirection.FALLING -> Color(0xFF16A34A)
                            RiverTrendDirection.STABLE -> Color(0xFF0284C7)
                        }

                        // Auto 1-line River Summary
                        item {
                            val todayStr = formatDischarge(river.todayDischargeM3s ?: 0.0)
                            val peakStr = formatDischarge(river.peakDischargeM3s ?: 0.0)
                            val summaryText = if (prefs.language == AppLanguage.EN) {
                                "Modelled river flow near ${prefs.selectedDistrict} is $todayStr m³/s today, peaking at $peakStr m³/s on ${river.peakDate} ($trendLabel)."
                            } else {
                                "Anggaran aliran sungai sekitar ${prefs.selectedDistrict} hari ini ialah $todayStr m³/s dengan kemuncak $peakStr m³/s pada ${river.peakDate} ($trendLabel)."
                            }
                            FloodQuickSummaryNote(text = summaryText)
                        }

                        // KPI Cards: Today vs 7-Day Peak
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatKpiCardTemplate(
                                    label = strings.floodRiverTodayLabel,
                                    value = "${formatDischarge(river.todayDischargeM3s ?: 0.0)} m³/s",
                                    deltaText = trendLabel,
                                    modifier = Modifier.weight(1f)
                                )
                                StatKpiCardTemplate(
                                    label = strings.floodRiverPeakLabel,
                                    value = "${formatDischarge(river.peakDischargeM3s ?: 0.0)} m³/s",
                                    deltaText = river.peakDate,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 7-Day Trend Line Chart
                        if (river.days.size >= 2) {
                            item {
                                RiverDischargeChartCard(
                                    title = "${strings.floodRiverChartTitle} — ${prefs.selectedDistrict}",
                                    forecast = river,
                                    trendLabel = trendLabel,
                                    trendColor = trendColor
                                )
                            }
                        }

                        // Compact Daily Breakdown List
                        item {
                            RiverDailyBreakdownCard(
                                title = strings.floodRiverDailyListTitle,
                                days = river.days,
                                peakDate = river.peakDate
                            )
                        }
                    }

                    // Official JPS & JKM Portal Card (Primary highlight on Tab 2)
                    item {
                        OfficialFloodPortalsCard(
                            stateName = prefs.selectedState,
                            jpsStateCode = data?.jpsStateCode ?: fallbackJpsCode,
                            onOpenJps = { openExternalUrl(data?.jpsWaterLevelUrl ?: fallbackJpsUrl) },
                            onOpenJkm = { openExternalUrl(data?.jkmPortalUrl ?: FloodRepository.JKM_PORTAL_URL) }
                        )
                    }

                    // Collapsible Guide — River Flow & JPS
                    item {
                        FloodCollapsibleGuideCard(
                            title = strings.floodGuideTitle,
                            tapHint = strings.floodGuideTapHint,
                            items = listOf(
                                strings.floodRiverGuideSourceTitle to strings.floodRiverGuideSourceBody,
                                strings.floodRiverGuideUnitTitle to strings.floodRiverGuideUnitBody,
                                strings.floodRiverGuideJpsTitle to strings.floodRiverGuideJpsBody
                            )
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun FloodQuickSummaryNote(text: String) {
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
private fun MetRainWarningSpotlightCard(
    warnings: List<FormattedWarning>,
    userState: String,
    userDistrict: String,
    onOpenWeatherWarnings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val affectingDistrict = warnings.firstOrNull { it.affectsUserDistrict }
    val affectingState = warnings.firstOrNull { it.affectsUserLocation }
    val topWarning = affectingDistrict ?: affectingState ?: warnings.first()
    val accent = if (affectingDistrict != null) Color(0xFFDC2626) else Color(0xFFD97706)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${strings.floodMetRainAlertTitle} (${warnings.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
            }
            if (affectingDistrict != null) {
                Text(
                    text = "${strings.warningAffectsYourDistrict}: $userDistrict",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            } else if (affectingState != null) {
                Text(
                    text = "${strings.warningAffectsYourState}: $userState",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
            Text(
                text = topWarning.displayHeadline ?: topWarning.summaryPreview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onOpenWeatherWarnings) {
                    Text(
                        text = strings.floodViewMetAlertsBtn,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun PpsStateBreakdownCard(
    title: String,
    items: List<PpsStateSummary>,
    userStateKey: String
) {
    val strings = LocalAppStrings.current
    val maxVictims = items.maxOfOrNull { it.totalVictims }?.coerceAtLeast(1) ?: 1

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            items.forEach { st ->
                val isUser = st.normalizedKey == userStateKey
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${st.stateDisplay} (${st.ppsCount} PPS)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isUser) FontWeight.Bold else FontWeight.Medium,
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.floodVictimsFamiliesFormat.format(
                                formatFloodInt(st.totalVictims),
                                formatFloodInt(st.totalFamilies)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (st.totalVictims.toFloat() / maxVictims.toFloat()).coerceIn(0f, 1f) },
                        color = if (isUser) MaterialTheme.colorScheme.primary else Color(0xFF0284C7),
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
private fun PpsCenterCard(
    item: PpsCenterItem,
    onOpenMap: (Double, Double, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val badgeColor = if (item.isFlood) Color(0xFF0284C7) else Color(0xFFD97706)
    val locSubtitle = listOf(item.mukim, item.district, item.state)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (locSubtitle.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = locSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = item.disasterType,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.floodVictimsFamiliesFormat.format(
                            formatFloodInt(item.victims),
                            formatFloodInt(item.families)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (item.distanceFromUserKm != null) {
                    Text(
                        text = strings.floodDistanceFormat.format(item.distanceFromUserKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val cap = item.capacityPercent
            if (cap != null && cap > 0.0) {
                val capColor = when {
                    cap >= 85.0 -> Color(0xFFDC2626)
                    cap >= 60.0 -> Color(0xFFD97706)
                    else -> Color(0xFF16A34A)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.floodCapacityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "%.1f%%".format(Locale.US, cap),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = capColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (cap / 100.0).toFloat().coerceIn(0f, 1f) },
                        color = capColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            if (item.lat != null && item.lon != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { onOpenMap(item.lat, item.lon, item.name) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Map,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = strings.floodOpenMapBtn,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PpsEmptyStatusCard(
    title: String,
    body: String,
    isAllClear: Boolean,
    showSwitchAllBtn: Boolean,
    switchAllLabel: String,
    onSwitchAll: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isAllClear) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                    contentDescription = null,
                    tint = if (isAllClear) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (showSwitchAllBtn) {
                OutlinedButton(
                    onClick = onSwitchAll,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(switchAllLabel)
                }
            }
        }
    }
}

@Composable
private fun RiverDischargeChartCard(
    title: String,
    forecast: RiverDischargeForecast,
    trendLabel: String,
    trendColor: Color
) {
    val points = forecast.days
    val rawMin = points.minOf { it.dischargeM3s }
    val rawMax = points.maxOf { it.dischargeM3s }
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(0.5)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(0.5)
    val lineColor = Color(0xFF0284C7)
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)

    val trendIcon = when (forecast.trendDirection) {
        RiverTrendDirection.RISING -> Icons.Rounded.TrendingUp
        RiverTrendDirection.FALLING -> Icons.Rounded.TrendingDown
        RiverTrendDirection.STABLE -> Icons.Rounded.TrendingFlat
    }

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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = trendColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            trendIcon,
                            contentDescription = null,
                            tint = trendColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = trendLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = trendColor
                        )
                    }
                }
            }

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
                    Text(formatDischarge(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDischarge((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDischarge(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    points.forEachIndexed { idx, ptData ->
                        val x = idx * stepX
                        val norm = ((ptData.dischargeM3s - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    points.forEachIndexed { idx, ptData ->
                        val x = idx * stepX
                        val norm = ((ptData.dischargeM3s - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        val isPeak = ptData.date == forecast.peakDate
                        drawCircle(
                            color = if (isPeak) trendColor else lineColor,
                            radius = if (isPeak) 8f else 5f,
                            center = Offset(x, y)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(points.first().date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(points.last().date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RiverDailyBreakdownCard(
    title: String,
    days: List<RiverDischargeDay>,
    peakDate: String
) {
    val maxFlow = days.maxOfOrNull { it.dischargeM3s }?.coerceAtLeast(0.1) ?: 1.0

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
            days.forEach { d ->
                val isPeak = d.date == peakDate
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = d.date,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPeak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatDischarge(d.dischargeM3s)} m³/s",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPeak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (d.dischargeM3s / maxFlow).toFloat().coerceIn(0f, 1f) },
                        color = if (isPeak) Color(0xFFD97706) else Color(0xFF0284C7),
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
private fun OfficialFloodPortalsCard(
    stateName: String,
    jpsStateCode: String,
    onOpenJps: () -> Unit,
    onOpenJkm: () -> Unit
) {
    val strings = LocalAppStrings.current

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
                Icon(
                    Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.floodOfficialPortalsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onOpenJps,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = strings.floodOpenJpsWaterBtn,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = strings.floodOpenJpsWaterSubFormat.format(stateName, jpsStateCode),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onOpenJkm,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = strings.floodOpenJkmPortalBtn,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = strings.floodOpenJkmPortalSub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FloodCollapsibleGuideCard(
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

private fun openMapCoordinate(context: Context, lat: Double, lon: Double, label: String) {
    val geoUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(mapIntent)
        true
    }.getOrDefault(false)
    if (!opened) {
        runCatching {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    }
}

private fun formatFloodInt(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

private fun formatDischarge(value: Double): String =
    if (value >= 100.0) {
        NumberFormat.getIntegerInstance(Locale.US).format(value.toLong())
    } else {
        "%.1f".format(Locale.US, value)
    }
