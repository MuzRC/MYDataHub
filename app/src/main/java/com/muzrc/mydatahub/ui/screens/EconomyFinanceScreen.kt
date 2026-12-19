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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.economy.CurrencyRateItem
import com.muzrc.mydatahub.data.economy.EconomyBundle
import com.muzrc.mydatahub.data.economy.EconomyRepository
import com.muzrc.mydatahub.data.economy.EpfDividendPoint
import com.muzrc.mydatahub.data.economy.StateInflationPoint
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch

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

                            // Quick MYR Converter Card
                            val currencies = bundle?.currencies.orEmpty()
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
                                        }
                                    }
                                }

                                items(currencies, key = { "${it.code}_${it.unit}" }) { fx ->
                                    CurrencyRateCard(
                                        item = fx,
                                        myrAmount = myrAmount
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
                                            point = userStateInflation
                                        )
                                    }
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
private fun ActiveStateInflationHeroCard(
    stateLabel: String,
    point: StateInflationPoint
) {
    val strings = LocalAppStrings.current
    val yoyText = point.yoyPercent?.let { "%+.1f%%".format(it) } ?: "--"
    val momText = point.momPercent?.let { "%+.1f%%".format(it) } ?: "--"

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

                    // Conventional line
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

                    // Shariah line (drawn across indices where shariahPercent is available)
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
    myrAmount: Double
) {
    val strings = LocalAppStrings.current
    val converted = if (item.middleRate > 0.0 && myrAmount > 0.0) {
        (myrAmount / item.middleRate) * item.unit
    } else null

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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.code,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${item.unit} ${item.code} = RM %.4f".format(item.middleRate),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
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
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "%.2f ${item.code}".format(converted),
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
