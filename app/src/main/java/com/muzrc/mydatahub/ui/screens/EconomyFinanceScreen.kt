package com.muzrc.mydatahub.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.economy.CurrencyCatalog
import com.muzrc.mydatahub.data.economy.CurrencyRateItem
import com.muzrc.mydatahub.data.economy.EconomyBundle
import com.muzrc.mydatahub.data.economy.EconomyRepository
import com.muzrc.mydatahub.data.economy.EpfDividendPoint
import com.muzrc.mydatahub.data.economy.StateInflationPoint
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EconomyFinanceScreen(
    prefs: UserPreferences,
    economyRepository: EconomyRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var bundle by remember { mutableStateOf<EconomyBundle?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var myrInput by remember { mutableStateOf("100") }
    var selectedFxCode by remember { mutableStateOf("USD") }
    var fxRangeDays by remember { mutableIntStateOf(30) }

    fun loadEconomy(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            bundle = economyRepository.loadEconomyBundle(forceRefresh = forceRefresh)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadEconomy(forceRefresh = false)
    }

    val pinId = "economy_fx_opr"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_ECONOMY_FINANCE && it.id == pinId
    }

    val status = when {
        isLoading -> DataFeedStatus.Loading
        bundle != null -> bundle!!.status
        else -> DataFeedStatus.Loading
    }

    val myrAmount = myrInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.econTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val usd = bundle?.currencies?.firstOrNull { it.code == "USD" }
                            val opr = bundle?.opr
                            val sub = buildString {
                                if (usd != null) append("USD %.4f".format(usd.middleRate))
                                if (opr != null) {
                                    if (isNotEmpty()) append(" • ")
                                    append("OPR %.2f%%".format(opr.ratePercent))
                                }
                            }.ifBlank { strings.econTitle }
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_ECONOMY_FINANCE,
                                    title = strings.econTitle,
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
                    IconButton(onClick = { loadEconomy(forceRefresh = true) }) {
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
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.econTabFx, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.econTabInflation, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.econTabLabour, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(strings.econTabEpf, maxLines = 1) }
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
                        onRetry = { loadEconomy(forceRefresh = true) }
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
                    when (selectedTab) {
                        0 -> {
                            item {
                                EconomyTermGuideCard(
                                    keyTag = "guide_fx",
                                    items = listOf(
                                        strings.econFxGuideOprTitle to strings.econFxGuideOprBody,
                                        strings.econFxGuideRateTitle to strings.econFxGuideRateBody,
                                        strings.econFxGuideColorTitle to strings.econFxGuideColorBody
                                    )
                                )
                            }

                            // OPR Card
                            val opr = bundle?.opr
                            if (opr != null) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.AccountBalance,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.econOprTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "BNM • ${opr.effectiveDate}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                )
                                            }
                                            Text(
                                                text = "%.2f%%".format(opr.ratePercent),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            val currencies = bundle?.currencies.orEmpty()
                            val activeFx = currencies.firstOrNull { it.code.equals(selectedFxCode, ignoreCase = true) }
                                ?: currencies.firstOrNull()

                            // Interactive FX Trend Chart Card (exchangerates_daily_1200)
                            if (activeFx != null && bundle != null) {
                                val rawPoints = bundle!!.fxHistoryFor(activeFx.code, activeFx.unit)
                                val slicedPoints = sliceFxPointsByDays(rawPoints, fxRangeDays)
                                val quickCurrencies = buildQuickFxChipList(currencies, bundle!!, activeFx.code)

                                item {
                                    FxTrendChartCard(
                                        activeFx = activeFx,
                                        quickCurrencies = quickCurrencies,
                                        points = slicedPoints,
                                        rangeDays = fxRangeDays,
                                        language = prefs.language,
                                        onSelectCode = { selectedFxCode = it },
                                        onSelectRangeDays = { fxRangeDays = it }
                                    )
                                }
                            }

                            // Quick MYR Converter Card
                            if (currencies.isNotEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CurrencyExchange,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = strings.econConverterTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            OutlinedTextField(
                                                value = myrInput,
                                                onValueChange = { txt ->
                                                    if (txt.length <= 12 && txt.all { it.isDigit() || it == '.' }) {
                                                        myrInput = txt
                                                    }
                                                },
                                                singleLine = true,
                                                label = { Text(strings.econAmountMyrHint) },
                                                prefix = { Text("RM ") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                text = strings.econFxTapCardHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                items(currencies, key = { "${it.code}_${it.unit}" }) { fx ->
                                    val isSelected = activeFx?.code == fx.code
                                    CurrencyRateCard(
                                        item = fx,
                                        myrAmount = myrAmount,
                                        language = prefs.language,
                                        isSelected = isSelected,
                                        onClick = { selectedFxCode = fx.code }
                                    )
                                }
                            } else {
                                item {
                                    EmptyEconomyCard(strings.econNoData)
                                }
                            }
                        }

                        1 -> {
                            val cpiSeries = bundle?.cpiSeriesAscending.orEmpty()
                            val latestCpi = cpiSeries.lastOrNull()
                            val userStateInflation = bundle?.latestInflationForState(prefs.selectedState)
                            val userStateHistory = bundle?.inflationHistoryForState(prefs.selectedState).orEmpty()
                            val allStatesLatest = bundle?.stateInflationLatestByState.orEmpty()

                            if (latestCpi == null && allStatesLatest.isEmpty()) {
                                item { EmptyEconomyCard(strings.econNoData) }
                            } else {
                                // User's Active State Inflation Highlight (cpi_state_inflation)
                                if (userStateInflation != null) {
                                    item {
                                        ActiveStateInflationHeroCard(
                                            stateLabel = prefs.selectedState,
                                            point = userStateInflation,
                                            language = prefs.language
                                        )
                                    }
                                }

                                item {
                                    EconomyTermGuideCard(
                                        keyTag = "guide_cpi",
                                        items = listOf(
                                            strings.econCpiGuideDiffTitle to strings.econCpiGuideDiffBody,
                                            strings.econCpiGuideIndexTitle to strings.econCpiGuideIndexBody,
                                            strings.econCpiGuideYoyMomTitle to strings.econCpiGuideYoyMomBody
                                        )
                                    )
                                }

                                // National Core CPI KPIs
                                if (latestCpi != null) {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StatKpiCardTemplate(
                                                label = strings.econCpiLatestLabel,
                                                value = "%.1f".format(latestCpi.indexValue),
                                                deltaText = latestCpi.date,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val yoy = bundle?.cpiYoYPercent
                                            StatKpiCardTemplate(
                                                label = strings.econCpiYoYLabel,
                                                value = if (yoy != null) "%+.2f%%".format(yoy) else "--",
                                                deltaText = "OpenDOSM",
                                                isPositiveTrend = yoy?.let { it <= 2.5 },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Active State YoY Trend Chart
                                val userStateYoyPts = userStateHistory.mapNotNull { pt ->
                                    pt.yoyPercent?.let { pt.date.take(7) to it }
                                }
                                if (userStateYoyPts.size >= 2) {
                                    item {
                                        SimpleTrendLineChartCard(
                                            title = "${strings.econStateTrendChartTitle} • ${prefs.selectedState}",
                                            points = userStateYoyPts,
                                            lineColor = Color(0xFF10B981),
                                            valueFormat = "%.1f%%",
                                            allowNegative = true
                                        )
                                    }
                                }

                                // All States Inflation Comparison Card (cpi_state_inflation)
                                if (allStatesLatest.isNotEmpty()) {
                                    item {
                                        AllStatesInflationCard(
                                            title = strings.econAllStatesInflationTitle,
                                            latestDate = bundle?.stateInflationLatestDate.orEmpty(),
                                            selectedState = prefs.selectedState,
                                            states = allStatesLatest
                                        )
                                    }
                                }

                                // National Core CPI Trend Chart & Monthly Table
                                if (cpiSeries.size >= 2) {
                                    item {
                                        SimpleTrendLineChartCard(
                                            title = strings.econCpiChartTitle,
                                            points = cpiSeries.map { it.date.take(7) to it.indexValue },
                                            lineColor = Color(0xFF6366F1),
                                            valueFormat = "%.1f"
                                        )
                                    }
                                }

                                if (cpiSeries.isNotEmpty()) {
                                    item {
                                        Card(
                                            shape = RoundedCornerShape(18.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                cpiSeries.takeLast(12).reversed().forEach { pt ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(pt.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        Text("%.1f".format(pt.indexValue), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            val labour = bundle?.labourSeriesAscending.orEmpty()
                            val latestLfs = labour.lastOrNull()
                            if (latestLfs == null) {
                                item { EmptyEconomyCard(strings.econNoData) }
                            } else {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StatKpiCardTemplate(
                                            label = strings.econUnemploymentLabel,
                                            value = latestLfs.unemploymentRate?.let { "%.1f%%".format(it) } ?: "--",
                                            deltaText = latestLfs.date,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatKpiCardTemplate(
                                            label = strings.econParticipationLabel,
                                            value = latestLfs.participationRate?.let { "%.1f%%".format(it) } ?: "--",
                                            deltaText = "OpenDOSM",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                item {
                                    EconomyTermGuideCard(
                                        keyTag = "guide_labour",
                                        items = listOf(
                                            strings.econLabourGuideUnempTitle to strings.econLabourGuideUnempBody,
                                            strings.econLabourGuideLfprTitle to strings.econLabourGuideLfprBody,
                                            strings.econLabourGuideEmpTitle to strings.econLabourGuideEmpBody
                                        )
                                    )
                                }

                                if (latestLfs.employedThousands != null) {
                                    item {
                                        StatKpiCardTemplate(
                                            label = strings.econEmployedLabel,
                                            value = "%.2f Juta / M".format(latestLfs.employedThousands / 1000.0),
                                            deltaText = latestLfs.date,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                val uRatePts = labour.mapNotNull { pt ->
                                    pt.unemploymentRate?.let { pt.date.take(7) to it }
                                }
                                if (uRatePts.size >= 2) {
                                    item {
                                        SimpleTrendLineChartCard(
                                            title = strings.econLabourChartTitle,
                                            points = uRatePts,
                                            lineColor = Color(0xFF0EA5E9),
                                            valueFormat = "%.1f%%"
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
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            labour.takeLast(12).reversed().forEach { pt ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(pt.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    val uStr = pt.unemploymentRate?.let { "%.1f%%".format(it) } ?: "-"
                                                    val pStr = pt.participationRate?.let { "%.1f%%".format(it) } ?: "-"
                                                    Text("$uStr  •  LFPR $pStr", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            // Tab 4: EPF Dividend (Conventional vs Shariah)
                            val epfList = bundle?.epfDividendsAscending.orEmpty()
                            val latestEpf = epfList.lastOrNull()
                            if (latestEpf == null) {
                                item { EmptyEconomyCard(strings.econNoData) }
                            } else {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StatKpiCardTemplate(
                                            label = strings.econEpfConventionalLabel,
                                            value = "%.2f%%".format(latestEpf.conventionalPercent),
                                            deltaText = "KWSP • ${latestEpf.year}",
                                            isPositiveTrend = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatKpiCardTemplate(
                                            label = strings.econEpfShariahLabel,
                                            value = latestEpf.shariahPercent?.let { "%.2f%%".format(it) } ?: "--",
                                            deltaText = "KWSP • ${latestEpf.year}",
                                            isPositiveTrend = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                item {
                                    EconomyTermGuideCard(
                                        keyTag = "guide_epf",
                                        items = listOf(
                                            strings.econEpfGuideConvTitle to strings.econEpfGuideConvBody,
                                            strings.econEpfGuideShariahTitle to strings.econEpfGuideShariahBody,
                                            strings.econEpfGuideRateTitle to strings.econEpfGuideRateBody
                                        )
                                    )
                                }

                                if (epfList.size >= 2) {
                                    item {
                                        EpfDividendTrendChartCard(
                                            title = strings.econEpfChartTitle,
                                            records = epfList
                                        )
                                    }
                                }

                                item {
                                    EpfDividendHistoryCard(
                                        title = strings.econEpfHistoryTitle,
                                        recordsDescending = epfList.reversed()
                                    )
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
private fun CurrencyFlagBadge(
    code: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val meta = remember(code) { CurrencyCatalog.find(code) }
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (meta.flag.isNotEmpty()) {
            Text(
                text = meta.flag,
                fontSize = 22.sp
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = meta.code,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun FxTrendChartCard(
    activeFx: CurrencyRateItem,
    quickCurrencies: List<CurrencyRateItem>,
    points: List<Pair<String, Double>>,
    rangeDays: Int,
    language: AppLanguage,
    onSelectCode: (String) -> Unit,
    onSelectRangeDays: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val meta = remember(activeFx.code) { CurrencyCatalog.find(activeFx.code) }

    val firstVal = points.firstOrNull()?.second
    val lastVal = points.lastOrNull()?.second
    val deltaVal = if (firstVal != null && lastVal != null) lastVal - firstVal else null
    val deltaPct = if (firstVal != null && firstVal > 0.0 && deltaVal != null) (deltaVal / firstVal) * 100.0 else null

    // Lower MYR per foreign unit means stronger Ringgit (green), higher means weaker Ringgit (red)
    val deltaColor = when {
        deltaVal == null || abs(deltaVal) < 0.00005 -> MaterialTheme.colorScheme.onSurfaceVariant
        deltaVal < 0.0 -> Color(0xFF16A34A)
        else -> Color(0xFFDC2626)
    }
    val lineColor = if (deltaVal != null && deltaVal < 0.0) Color(0xFF10B981) else Color(0xFF6366F1)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CurrencyFlagBadge(code = activeFx.code, highlighted = true)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ShowChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${activeFx.code} • ${meta.displayName(language)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${activeFx.unit} ${activeFx.code} = RM %.4f".format(activeFx.middleRate),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (deltaVal != null && deltaPct != null) {
                    Surface(
                        color = deltaColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "%+.2f%%".format(deltaPct),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = deltaColor
                            )
                            Text(
                                text = "%+.4f".format(deltaVal),
                                style = MaterialTheme.typography.labelSmall,
                                color = deltaColor
                            )
                        }
                    }
                }
            }

            // Quick currency selector row
            if (quickCurrencies.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickCurrencies, key = { it.code }) { fx ->
                        val chipMeta = CurrencyCatalog.find(fx.code)
                        val chipLabel = if (chipMeta.flag.isNotEmpty()) "${chipMeta.flag} ${fx.code}" else fx.code
                        FilterChip(
                            selected = fx.code == activeFx.code,
                            onClick = { onSelectCode(fx.code) },
                            label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Time range chips + chart title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.econFxTrendTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = rangeDays == 30,
                        onClick = { onSelectRangeDays(30) },
                        label = { Text(strings.econFxRange30D, style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = rangeDays == 90,
                        onClick = { onSelectRangeDays(90) },
                        label = { Text(strings.econFxRange90D, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (points.size >= 2) {
                val rawMin = points.minOf { it.second }
                val rawMax = points.maxOf { it.second }
                val pad = ((rawMax - rawMin) * 0.16).coerceAtLeast(rawMax * 0.004).coerceAtLeast(0.0005)
                val yMin = (rawMin - pad).coerceAtLeast(0.0)
                val yMax = rawMax + pad
                val ySpan = (yMax - yMin).coerceAtLeast(0.0005)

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
                        Text("%.4f".format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%.4f".format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%.4f".format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        lastPt?.let { pt ->
                            drawCircle(color = lineColor, radius = 8f, center = pt)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(points.first().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(points.last().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(
                    text = strings.econFxNoHistory,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActiveStateInflationHeroCard(
    stateLabel: String,
    point: StateInflationPoint,
    language: AppLanguage
) {
    val strings = LocalAppStrings.current
    val yoyText = point.yoyPercent?.let { "%+.1f%%".format(it) } ?: "--"
    val momText = point.momPercent?.let { "%+.1f%%".format(it) } ?: "--"
    val plainSummary = remember(stateLabel, point, language) {
        buildStateInflationPlainSummary(stateLabel, point, language)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${strings.econYourStateInflationLabel} ($stateLabel)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${strings.econInflationMomLabel}: $momText • ${point.date.take(7)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = yoyText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "YoY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            if (plainSummary.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.42f),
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
private fun EconomyTermGuideCard(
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
                        text = strings.econGuideTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!expanded) {
                        Text(
                            text = strings.econGuideTapHint,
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

private fun buildStateInflationPlainSummary(
    stateLabel: String,
    point: StateInflationPoint,
    language: AppLanguage
): String {
    val yoy = point.yoyPercent
    val mom = point.momPercent
    if (yoy == null && mom == null) return ""

    return if (language == AppLanguage.EN) {
        val yoyPart = yoy?.let { v ->
            when {
                abs(v) < 0.05 -> "remained unchanged from last year"
                v > 0.0 -> "rose %.1f%% from last year".format(abs(v))
                else -> "dropped %.1f%% from last year".format(abs(v))
            }
        }
        val momPart = mom?.let { v ->
            when {
                abs(v) < 0.05 -> "stayed flat from last month"
                v > 0.0 -> "edged up %.1f%% from last month".format(abs(v))
                else -> "eased %.1f%% from last month".format(abs(v))
            }
        }
        when {
            yoyPart != null && momPart != null -> "Average prices in $stateLabel $yoyPart, and $momPart."
            yoyPart != null -> "Average prices in $stateLabel $yoyPart."
            else -> "Average prices in $stateLabel $momPart."
        }
    } else {
        val yoyPart = yoy?.let { v ->
            when {
                abs(v) < 0.05 -> "kekal sama berbanding tahun lepas"
                v > 0.0 -> "naik %.1f%% berbanding tahun lepas".format(abs(v))
                else -> "turun %.1f%% berbanding tahun lepas".format(abs(v))
            }
        }
        val momPart = mom?.let { v ->
            when {
                abs(v) < 0.05 -> "kekal mendatar berbanding bulan lalu"
                v > 0.0 -> "naik %.1f%% berbanding bulan lalu".format(abs(v))
                else -> "turun %.1f%% berbanding bulan lalu".format(abs(v))
            }
        }
        when {
            yoyPart != null && momPart != null -> "Purata harga di $stateLabel $yoyPart, dan $momPart."
            yoyPart != null -> "Purata harga di $stateLabel $yoyPart."
            else -> "Purata harga di $stateLabel $momPart."
        }
    }
}

@Composable
private fun AllStatesInflationCard(
    title: String,
    latestDate: String,
    selectedState: String,
    states: List<StateInflationPoint>
) {
    val strings = LocalAppStrings.current
    val selectedKey = EconomyBundle.normalizeStateKey(selectedState)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (latestDate.isNotBlank()) {
                    Text(
                        text = latestDate.take(7),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            states.forEach { st ->
                val isUserState = EconomyBundle.normalizeStateKey(st.state) == selectedKey
                val yoyVal = st.yoyPercent
                val yoyColor = when {
                    yoyVal == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    yoyVal >= 2.5 -> Color(0xFFDC2626)
                    yoyVal <= 1.0 -> Color(0xFF16A34A)
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isUserState) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        Color.Transparent
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = st.state,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isUserState) FontWeight.Bold else FontWeight.Medium,
                            color = if (isUserState) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            st.momPercent?.let { mom ->
                                Text(
                                    text = "${strings.econInflationMomLabel.substringBefore(" ")} %+.1f%%".format(mom),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = yoyVal?.let { "%+.1f%%".format(it) } ?: "--",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = yoyColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpfDividendTrendChartCard(
    title: String,
    records: List<EpfDividendPoint>
) {
    val strings = LocalAppStrings.current
    val allVals = buildList {
        records.forEach { pt ->
            add(pt.conventionalPercent)
            pt.shariahPercent?.let { add(it) }
        }
    }
    val rawMin = allVals.minOrNull() ?: 0.0
    val rawMax = allVals.maxOrNull() ?: 7.0
    val pad = ((rawMax - rawMin) * 0.18).coerceAtLeast(0.4)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(0.5)

    val convColor = Color(0xFF6366F1)
    val shariahColor = Color(0xFF10B981)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Savings, contentDescription = null, tint = convColor, modifier = Modifier.size(20.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDotLabel(color = convColor, label = strings.econEpfConventionalLabel)
                LegendDotLabel(color = shariahColor, label = strings.econEpfShariahLabel)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .height(170.dp)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("%.1f%%".format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.1f%%".format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.1f%%".format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(170.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    for (i in 0..2) {
                        val y = h * (i / 2f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                    }
                    val stepX = if (records.size > 1) w / (records.size - 1).toFloat() else w

                    val convPath = Path()
                    var lastConvPt: Offset? = null
                    records.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val norm = ((pt.conventionalPercent - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        val off = Offset(x, y)
                        if (idx == 0) convPath.moveTo(x, y) else convPath.lineTo(x, y)
                        lastConvPt = off
                    }
                    drawPath(
                        path = convPath,
                        color = convColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    lastConvPt?.let { drawCircle(color = convColor, radius = 8f, center = it) }

                    val shariahPath = Path()
                    var startedShariah = false
                    var lastShariahPt: Offset? = null
                    records.forEachIndexed { idx, pt ->
                        val sh = pt.shariahPercent ?: return@forEachIndexed
                        val x = idx * stepX
                        val norm = ((sh - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        val off = Offset(x, y)
                        if (!startedShariah) {
                            shariahPath.moveTo(x, y)
                            startedShariah = true
                        } else {
                            shariahPath.lineTo(x, y)
                        }
                        lastShariahPt = off
                    }
                    if (startedShariah) {
                        drawPath(
                            path = shariahPath,
                            color = shariahColor,
                            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        lastShariahPt?.let { drawCircle(color = shariahColor, radius = 7f, center = it) }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(records.first().year, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(records.last().year, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EpfDividendHistoryCard(
    title: String,
    recordsDescending: List<EpfDividendPoint>
) {
    val strings = LocalAppStrings.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            recordsDescending.forEach { pt ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pt.year,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Konv. %.2f%%".format(pt.conventionalPercent),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF6366F1)
                        )
                        Text(
                            text = pt.shariahPercent?.let { "Shariah %.2f%%".format(it) }
                                ?: strings.econEpfNoShariahLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (pt.shariahPercent != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (pt.shariahPercent != null) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CurrencyRateCard(
    item: CurrencyRateItem,
    myrAmount: Double,
    language: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val meta = remember(item.code) { CurrencyCatalog.find(item.code) }
    val converted = if (item.middleRate > 0.0 && myrAmount > 0.0) {
        (myrAmount / item.middleRate) * item.unit
    } else null

    val symbolPart = if (meta.symbol.isNotBlank() && !meta.symbol.equals(item.code, ignoreCase = true)) {
        " (${meta.symbol})"
    } else {
        ""
    }
    val currencySubtitle = "${item.code} • ${meta.displayName(language)}$symbolPart"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CurrencyFlagBadge(
                code = item.code,
                highlighted = isSelected
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = currencySubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.ShowChart,
                            contentDescription = strings.econFxSelectedChartTag,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "${item.unit} ${item.code} = RM %.4f".format(item.middleRate),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                if (item.buyingRate != null && item.sellingRate != null) {
                    Text(
                        text = strings.econBuySellFormat.format(item.buyingRate, item.sellingRate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (item.date.isNotBlank()) {
                    Text(
                        text = item.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (converted != null) {
                val formattedConv = if (converted >= 10000.0) {
                    "%,.0f ${item.code}".format(converted)
                } else {
                    "%.2f ${item.code}".format(converted)
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = formattedConv,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleTrendLineChartCard(
    title: String,
    points: List<Pair<String, Double>>,
    lineColor: Color,
    valueFormat: String,
    allowNegative: Boolean = false
) {
    val rawMin = points.minOf { it.second }
    val rawMax = points.maxOf { it.second }
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(0.1)
    val yMin = if (allowNegative) rawMin - pad else (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(0.1)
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
                    Text(valueFormat.format(yMax), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(valueFormat.format((yMin + yMax) / 2.0), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(valueFormat.format(yMin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    lastPt?.let { pt ->
                        drawCircle(color = lineColor, radius = 8f, center = pt)
                    }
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
private fun EmptyEconomyCard(message: String) {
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

private fun sliceFxPointsByDays(
    points: List<Pair<String, Double>>,
    rangeDays: Int
): List<Pair<String, Double>> {
    if (points.size <= 2) return points
    val latestStr = points.last().first.take(10)
    val cutoff = runCatching { LocalDate.parse(latestStr).minusDays(rangeDays.toLong()) }.getOrNull()
    if (cutoff != null) {
        val filtered = points.filter { (d, _) ->
            val parsed = runCatching { LocalDate.parse(d.take(10)) }.getOrNull()
            parsed != null && !parsed.isBefore(cutoff)
        }
        if (filtered.size >= 2) return filtered
    }
    val approxTradingDays = if (rangeDays <= 30) 22 else 65
    return points.takeLast(approxTradingDays)
}

private fun buildQuickFxChipList(
    currencies: List<CurrencyRateItem>,
    bundle: EconomyBundle,
    activeCode: String
): List<CurrencyRateItem> {
    val withHistory = currencies.filter { bundle.hasFxHistory(it.code) }
    val base = (if (withHistory.isNotEmpty()) withHistory else currencies).take(10).toMutableList()
    if (base.none { it.code == activeCode }) {
        currencies.firstOrNull { it.code == activeCode }?.let { base.add(0, it) }
    }
    return base
}
