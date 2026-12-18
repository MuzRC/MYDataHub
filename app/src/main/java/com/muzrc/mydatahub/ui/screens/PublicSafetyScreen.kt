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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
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
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.safety.CrimeTrendPoint
import com.muzrc.mydatahub.data.safety.CrimeTypeBreakdown
import com.muzrc.mydatahub.data.safety.DistrictCrimeSummary
import com.muzrc.mydatahub.data.safety.PublicSafetyBundle
import com.muzrc.mydatahub.data.safety.PublicSafetyRepository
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

    var selectedTab by remember { mutableIntStateOf(0) }
    var bundle by remember { mutableStateOf<PublicSafetyBundle?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun loadSafety(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            bundle = publicSafetyRepository.loadSafetyBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isLoading = false
        }
    }

    LaunchedEffect(prefs.selectedState, prefs.selectedDistrict) {
        loadSafety(forceRefresh = false)
    }

    val pinId = "safety_${prefs.selectedState.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_PUBLIC_SAFETY && it.id == pinId
    }

    val status = when {
        isLoading -> DataFeedStatus.Loading
        bundle != null -> bundle!!.status
        else -> DataFeedStatus.Loading
    }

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
                                "${prefs.selectedState}: ${formatSafetyCount(total)} kes (${bundle?.latestYear.orEmpty()})"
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
                    IconButton(onClick = { loadSafety(forceRefresh = true) }) {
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
                    text = { Text(strings.safetyTabOverview, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.safetyTabDistricts, maxLines = 1) }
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
                        onRetry = { loadSafety(forceRefresh = true) }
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
                    // Header Banner
                    item {
                        Surface(
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "PDRM • ${prefs.selectedState} (${data.latestYear})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                        }
                    }

                    // Total + Active District KPI
                    item {
                        StatKpiCardTemplate(
                            label = "${strings.safetyTotalCrimesLabel} (${prefs.selectedState})",
                            value = formatSafetyCount(data.stateTotalCrimes),
                            deltaText = data.activeDistrictSummary?.let {
                                "${it.district}: ${formatSafetyCount(it.totalCrimes)}"
                            } ?: "PDRM ${data.latestYear}",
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
                            CrimeTrendChartCard(
                                title = "${strings.safetyTrendChartTitle} (${prefs.selectedState})",
                                points = data.stateTrendAscending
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
                } else {
                    // Tab 2: By Police District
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
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun CrimeTrendChartCard(
    title: String,
    points: List<CrimeTrendPoint>
) {
    val rawMin = points.minOf { it.totalCrimes }.toDouble()
    val rawMax = points.maxOf { it.totalCrimes }.toDouble()
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(10.0)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)
    val lineColor = Color(0xFFEF4444)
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

private fun formatSafetyCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)
