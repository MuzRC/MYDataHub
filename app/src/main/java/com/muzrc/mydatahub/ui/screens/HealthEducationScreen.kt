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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.social.BloodDonationPoint
import com.muzrc.mydatahub.data.social.DistrictEducationItem
import com.muzrc.mydatahub.data.social.EducationBundle
import com.muzrc.mydatahub.data.social.HealthBundle
import com.muzrc.mydatahub.data.social.HealthEducationRepository
import com.muzrc.mydatahub.data.social.HealthFacilityStat
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthEducationScreen(
    prefs: UserPreferences,
    healthEducationRepository: HealthEducationRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var healthBundle by remember { mutableStateOf<HealthBundle?>(null) }
    var educationBundle by remember { mutableStateOf<EducationBundle?>(null) }
    var isHealthLoading by remember { mutableStateOf(false) }
    var isEduLoading by remember { mutableStateOf(false) }
    var eduQuery by rememberSaveable { mutableStateOf("") }

    fun loadHealth(forceRefresh: Boolean) {
        scope.launch {
            isHealthLoading = true
            healthBundle = healthEducationRepository.loadHealthBundle(
                state = prefs.selectedState,
                forceRefresh = forceRefresh
            )
            isHealthLoading = false
        }
    }

    fun loadEducation(forceRefresh: Boolean) {
        scope.launch {
            isEduLoading = true
            educationBundle = healthEducationRepository.loadEducationBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isEduLoading = false
        }
    }

    // Load active tab lazily to stay safely within api.data.gov.my rate limits
    LaunchedEffect(selectedTab, prefs.selectedState, prefs.selectedDistrict) {
        if (selectedTab == 0) {
            if (healthBundle == null || healthBundle?.stateName != prefs.selectedState) {
                loadHealth(forceRefresh = false)
            }
        } else {
            if (educationBundle == null || educationBundle?.stateName != prefs.selectedState) {
                loadEducation(forceRefresh = false)
            }
        }
    }

    val pinId = "social_${prefs.selectedState.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_HEALTH_EDUCATION && it.id == pinId
    }

    val activeStatus = if (selectedTab == 0) {
        when {
            isHealthLoading -> DataFeedStatus.Loading
            healthBundle != null -> healthBundle!!.status
            else -> DataFeedStatus.Loading
        }
    } else {
        when {
            isEduLoading -> DataFeedStatus.Loading
            educationBundle != null -> educationBundle!!.status
            else -> DataFeedStatus.Loading
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.socialTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_HEALTH_EDUCATION,
                                    title = "${strings.socialTitle} (${prefs.selectedState})",
                                    subtitle = "${prefs.selectedDistrict}, ${prefs.selectedState}"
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
                            if (selectedTab == 0) loadHealth(forceRefresh = true) else loadEducation(forceRefresh = true)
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
                    text = { Text(strings.socialTabHealth, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.socialTabEducation, maxLines = 1) }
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
                            if (selectedTab == 0) loadHealth(forceRefresh = true) else loadEducation(forceRefresh = true)
                        }
                    )
                }

                if (selectedTab == 0) {
                    val hData = healthBundle
                    if (isHealthLoading && hData == null) {
                        item { CenteredSocialSpinner() }
                    } else if (hData == null || (hData.donationTrendAscending.isEmpty() && hData.facilities.isEmpty())) {
                        item { EmptySocialCard(strings.healthNoData) }
                    } else {
                        val donationScopeLabel = if (hData.isNationalDonationFallback) {
                            strings.healthNationalFallbackTag
                        } else {
                            prefs.selectedState
                        }

                        // Header Banner (KKM / KKMNOW)
                        item {
                            Surface(
                                color = Color(0xFF14B8A6).copy(alpha = 0.12f),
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
                                            Icons.Rounded.LocalHospital,
                                            contentDescription = null,
                                            tint = Color(0xFF0F766E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "KKM & KKMNOW • ${prefs.selectedState}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F766E)
                                        )
                                    }
                                    Text(
                                        text = strings.healthBannerNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Auto 1-line Plain-Language Summary
                        if (hData.donationTrendAscending.isNotEmpty()) {
                            item {
                                val avgRounded = formatSocialCount(hData.avgDailyDonations30Days.toLong())
                                val total30Str = formatSocialCount(hData.totalLast30DaysDonations)
                                val summaryText = if (prefs.language == AppLanguage.EN) {
                                    if (hData.isNationalDonationFallback) {
                                        "State blood bank split is unavailable for ${prefs.selectedState}; showing Malaysia average of ~$avgRounded donations/day ($total30Str in the latest 30 days)."
                                    } else {
                                        "Blood donations in ${prefs.selectedState} averaged ~$avgRounded bags/day over the latest 30 days ($total30Str total)."
                                    }
                                } else {
                                    if (hData.isNationalDonationFallback) {
                                        "Pecahan pusat darah khusus bagi ${prefs.selectedState} tiada; memaparkan purata Malaysia ~$avgRounded beg/hari ($total30Str dalam 30 hari terkini)."
                                    } else {
                                        "Derma darah di ${prefs.selectedState} mencatatkan purata ~$avgRounded beg/hari sepanjang 30 hari terkini (jumlah $total30Str beg)."
                                    }
                                }
                                SocialQuickSummaryNote(text = summaryText)
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCardTemplate(
                                        label = strings.healthDailyDonationsLabel,
                                        value = formatSocialCount(hData.latestDailyDonations),
                                        deltaText = hData.latestDonationDate,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCardTemplate(
                                        label = strings.healthLast30DaysLabel,
                                        value = formatSocialCount(hData.totalLast30DaysDonations),
                                        deltaText = donationScopeLabel,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (hData.donationTrendAscending.size >= 2) {
                                item {
                                    BloodDonationChartCard(
                                        title = "${strings.healthDonationChartTitle} ($donationScopeLabel)",
                                        points = hData.donationTrendAscending
                                    )
                                }
                            }
                        }

                        // Separate Card 1: Hospital Beds (so beds & staff don't share one bar scale)
                        if (hData.bedStats.isNotEmpty()) {
                            item {
                                val yrSuffix = hData.bedsYear.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                                HealthBreakdownCard(
                                    title = "${strings.healthBedsTitle} (${prefs.selectedState}$yrSuffix)",
                                    items = hData.bedStats,
                                    icon = Icons.Rounded.LocalHospital,
                                    accentColor = Color(0xFF14B8A6),
                                    language = prefs.language
                                )
                            }
                        }

                        // Separate Card 2: Healthcare Staff
                        if (hData.staffStats.isNotEmpty()) {
                            item {
                                val yrSuffix = hData.staffYear.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                                HealthBreakdownCard(
                                    title = "${strings.healthStaffTitle} (${prefs.selectedState}$yrSuffix)",
                                    items = hData.staffStats,
                                    icon = Icons.Rounded.Groups,
                                    accentColor = Color(0xFF0EA5E9),
                                    language = prefs.language
                                )
                            }
                        } else if (hData.bedStats.isEmpty() && hData.facilities.isNotEmpty()) {
                            item {
                                val yrSuffix = hData.facilitiesYear.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                                HealthBreakdownCard(
                                    title = "${strings.healthFacilitiesTitle} (${prefs.selectedState}$yrSuffix)",
                                    items = hData.facilities,
                                    icon = Icons.Rounded.LocalHospital,
                                    accentColor = Color(0xFF14B8A6),
                                    language = prefs.language
                                )
                            }
                        }

                        // Collapsible Guide — Health (KKM)
                        item {
                            SocialCollapsibleGuideCard(
                                title = strings.socialGuideTitle,
                                tapHint = strings.socialGuideTapHint,
                                items = listOf(
                                    strings.healthGuideBloodTitle to strings.healthGuideBloodBody,
                                    strings.healthGuideBedsStaffTitle to strings.healthGuideBedsStaffBody,
                                    strings.healthGuideFreqTitle to strings.healthGuideFreqBody
                                )
                            )
                        }
                    }
                } else {
                    val eData = educationBundle
                    if (isEduLoading && eData == null) {
                        item { CenteredSocialSpinner() }
                    } else if (eData == null || eData.districts.isEmpty()) {
                        item { EmptySocialCard(strings.eduNoData) }
                    } else {
                        // Header Banner (KPM)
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
                                            Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = Color(0xFF0369A1),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "KPM • ${prefs.selectedState} (${eData.latestYear})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0369A1)
                                        )
                                    }
                                    Text(
                                        text = strings.eduBannerNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Auto 1-line Plain-Language Summary
                        item {
                            val avgPerSchool = if (eData.totalSchools > 0L) {
                                formatSocialCount(eData.totalStudents / eData.totalSchools)
                            } else "0"
                            val summaryText = if (prefs.language == AppLanguage.EN) {
                                "In ${eData.latestYear}, ${prefs.selectedState} had ${formatSocialCount(eData.totalSchools)} MOE schools (${formatSocialCount(eData.totalPrimarySchools)} primary, ${formatSocialCount(eData.totalSecondarySchools)} secondary) with ${formatSocialCount(eData.totalStudents)} students (~$avgPerSchool per school)."
                            } else {
                                "Pada ${eData.latestYear}, ${prefs.selectedState} mempunyai ${formatSocialCount(eData.totalSchools)} sekolah KPM (${formatSocialCount(eData.totalPrimarySchools)} rendah, ${formatSocialCount(eData.totalSecondarySchools)} menengah) dengan ${formatSocialCount(eData.totalStudents)} murid (~$avgPerSchool murid/sekolah)."
                            }
                            SocialQuickSummaryNote(text = summaryText)
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatKpiCardTemplate(
                                    label = "${strings.eduTotalSchoolsLabel} (${prefs.selectedState})",
                                    value = formatSocialCount(eData.totalSchools),
                                    deltaText = strings.eduPrimarySecondaryFormat.format(
                                        formatSocialCount(eData.totalPrimarySchools),
                                        formatSocialCount(eData.totalSecondarySchools)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                StatKpiCardTemplate(
                                    label = strings.eduTotalStudentsLabel,
                                    value = formatSocialCount(eData.totalStudents),
                                    deltaText = "KPM ${eData.latestYear}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (eData.activeDistrict != null) {
                            val act = eData.activeDistrict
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
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${act.district} (${act.year})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${strings.eduTotalSchoolsLabel}: ${formatSocialCount(act.totalSchools)} (" +
                                                    strings.eduPrimarySecondaryFormat.format(
                                                        formatSocialCount(act.primarySchools),
                                                        formatSocialCount(act.secondarySchools)
                                                    ) + ")",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            if (act.primaryStudents > 0L || act.secondaryStudents > 0L) {
                                                Text(
                                                    text = strings.eduStudentSplitFormat.format(
                                                        formatSocialCount(act.primaryStudents),
                                                        formatSocialCount(act.secondaryStudents)
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatSocialCount(act.totalStudents),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = strings.eduTotalStudentsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = eduQuery,
                                onValueChange = { eduQuery = it },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (eduQuery.isNotEmpty()) {
                                        IconButton(onClick = { eduQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null)
                                        }
                                    }
                                },
                                placeholder = { Text(strings.districtLabel) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val filtered = eData.districts.filter {
                            eduQuery.isBlank() || it.district.contains(eduQuery.trim(), ignoreCase = true)
                        }

                        item {
                            Text(
                                text = "${strings.eduDistrictListTitle} (${eData.latestYear})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(filtered, key = { it.district }) { item ->
                            EducationDistrictRowCard(
                                item = item,
                                isActive = eData.activeDistrict?.district.equals(item.district, true)
                            )
                        }

                        // Collapsible Guide — Education (KPM)
                        item {
                            SocialCollapsibleGuideCard(
                                title = strings.socialGuideTitle,
                                tapHint = strings.socialGuideTapHint,
                                items = listOf(
                                    strings.eduGuideSourceTitle to strings.eduGuideSourceBody,
                                    strings.eduGuideScopeTitle to strings.eduGuideScopeBody,
                                    strings.eduGuidePpdTitle to strings.eduGuidePpdBody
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
private fun SocialQuickSummaryNote(text: String) {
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
private fun SocialCollapsibleGuideCard(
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
private fun BloodDonationChartCard(
    title: String,
    points: List<BloodDonationPoint>
) {
    val rawMin = points.minOf { it.dailyCount }.toDouble()
    val rawMax = points.maxOf { it.dailyCount }.toDouble()
    val pad = ((rawMax - rawMin) * 0.15).coerceAtLeast(5.0)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)
    val lineColor = Color(0xFFDC2626)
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
                Icon(Icons.Rounded.Bloodtype, contentDescription = null, tint = lineColor, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                        val norm = ((ptData.dailyCount.toDouble() - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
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
                Text(points.first().date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(points.last().date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HealthBreakdownCard(
    title: String,
    items: List<HealthFacilityStat>,
    icon: ImageVector,
    accentColor: Color,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatHealthStatLabel(item, language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatSocialCount(item.count),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                        color = accentColor,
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
private fun EducationDistrictRowCard(
    item: DistrictEducationItem,
    isActive: Boolean
) {
    val strings = LocalAppStrings.current
    val accent = Color(0xFF14B8A6)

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
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.district,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${strings.eduTotalSchoolsLabel}: ${formatSocialCount(item.totalSchools)} (" +
                        strings.eduPrimarySecondaryFormat.format(
                            formatSocialCount(item.primarySchools),
                            formatSocialCount(item.secondarySchools)
                        ) + ")",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatSocialCount(item.totalStudents),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = strings.eduTotalStudentsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CenteredSocialSpinner() {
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
private fun EmptySocialCard(message: String) {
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

private fun formatHealthStatLabel(item: HealthFacilityStat, lang: AppLanguage): String {
    val raw = item.rawType.trim().lowercase()
    return if (item.category == "bed") {
        val bm = mapOf(
            "all" to "Jumlah Katil Hospital",
            "hospital_moh" to "Katil Hospital KKM",
            "moh" to "Katil Hospital KKM",
            "hospital_non_moh" to "Katil Hospital Bukan KKM",
            "non_moh" to "Katil Hospital Bukan KKM",
            "hospital_private" to "Katil Hospital Swasta",
            "private" to "Katil Hospital Swasta",
            "special_medical_institution" to "Katil Institusi Perubatan Khas"
        )
        val en = mapOf(
            "all" to "Total Hospital Beds",
            "hospital_moh" to "MOH Hospital Beds",
            "moh" to "MOH Hospital Beds",
            "hospital_non_moh" to "Non-MOH Hospital Beds",
            "non_moh" to "Non-MOH Hospital Beds",
            "hospital_private" to "Private Hospital Beds",
            "private" to "Private Hospital Beds",
            "special_medical_institution" to "Special Medical Institution Beds"
        )
        val table = if (lang == AppLanguage.EN) en else bm
        table[raw] ?: item.facilityType.replace("_", " ").replaceFirstChar { it.titlecase() }
    } else {
        val bm = mapOf(
            "all" to "Jumlah Kakitangan Kesihatan",
            "doctor" to "Doktor",
            "doctors" to "Doktor",
            "nurse" to "Jururawat",
            "nurses" to "Jururawat",
            "community_nurse" to "Jururawat Masyarakat",
            "community_nurses" to "Jururawat Masyarakat",
            "dentist" to "Doktor Pergigian",
            "dentists" to "Doktor Pergigian",
            "pharmacist" to "Ahli Farmasi",
            "pharmacists" to "Ahli Farmasi",
            "optician" to "Juruoptik",
            "opticians" to "Juruoptik",
            "optometrist" to "Optometris",
            "optometrists" to "Optometris",
            "assistant_medical_officer" to "Penolong Pegawai Perubatan",
            "amo" to "Penolong Pegawai Perubatan"
        )
        val en = mapOf(
            "all" to "Total Healthcare Staff",
            "doctor" to "Doctors",
            "doctors" to "Doctors",
            "nurse" to "Nurses",
            "nurses" to "Nurses",
            "community_nurse" to "Community Nurses",
            "community_nurses" to "Community Nurses",
            "dentist" to "Dentists",
            "dentists" to "Dentists",
            "pharmacist" to "Pharmacists",
            "pharmacists" to "Pharmacists",
            "optician" to "Opticians",
            "opticians" to "Opticians",
            "optometrist" to "Optometrists",
            "optometrists" to "Optometrists",
            "assistant_medical_officer" to "Assistant Medical Officers",
            "amo" to "Assistant Medical Officers"
        )
        val table = if (lang == AppLanguage.EN) en else bm
        table[raw] ?: item.facilityType.replace("_", " ").replaceFirstChar { it.titlecase() }
    }
}

private fun formatSocialCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)
