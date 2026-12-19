package com.muzrc.mydatahub.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.digital.DigitalAccessBundle
import com.muzrc.mydatahub.data.digital.IctIndicatorStat
import com.muzrc.mydatahub.data.digital.LookupCodeEntry
import com.muzrc.mydatahub.data.digital.LookupCodeType
import com.muzrc.mydatahub.data.digital.LookupDictionaryBundle
import com.muzrc.mydatahub.data.digital.ScienceDigitalRepository
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScienceDigitalScreen(
    prefs: UserPreferences,
    scienceDigitalRepository: ScienceDigitalRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var ictBundle by remember { mutableStateOf<DigitalAccessBundle?>(null) }
    var isIctLoading by remember { mutableStateOf(false) }

    var selectedCodeIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedCodeType = if (selectedCodeIndex == 0) LookupCodeType.MSIC else LookupCodeType.MCOICOP
    var codeQuery by rememberSaveable { mutableStateOf("") }
    var dictBundle by remember { mutableStateOf<LookupDictionaryBundle?>(null) }
    var isDictLoading by remember { mutableStateOf(false) }
    var copiedCode by remember { mutableStateOf<String?>(null) }

    fun loadIct(forceRefresh: Boolean) {
        scope.launch {
            isIctLoading = true
            ictBundle = scienceDigitalRepository.loadDigitalAccessBundle(forceRefresh = forceRefresh)
            isIctLoading = false
        }
    }

    fun loadDict(forceRefresh: Boolean) {
        scope.launch {
            isDictLoading = true
            dictBundle = scienceDigitalRepository.loadLookupDictionary(
                type = selectedCodeType,
                query = codeQuery,
                forceRefresh = forceRefresh
            )
            isDictLoading = false
        }
    }

    // Load ICT tab lazily
    LaunchedEffect(selectedTab) {
        if (selectedTab == 0 && ictBundle == null) {
            loadIct(forceRefresh = false)
        }
    }

    // Debounced Lookup Dictionary loader for Tab 2
    LaunchedEffect(selectedTab, selectedCodeType, codeQuery) {
        if (selectedTab == 1) {
            if (codeQuery.isNotBlank()) delay(220L)
            loadDict(forceRefresh = false)
        }
    }

    LaunchedEffect(copiedCode) {
        if (copiedCode != null) {
            delay(1800L)
            copiedCode = null
        }
    }

    val pinId = "science_digital_main"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_SCIENCE_DIGITAL && it.id == pinId
    }

    val activeStatus = if (selectedTab == 0) {
        val currentIct = ictBundle
        when {
            isIctLoading -> DataFeedStatus.Loading
            currentIct != null -> currentIct.status
            else -> DataFeedStatus.Loading
        }
    } else {
        val currentDict = dictBundle
        when {
            isDictLoading -> DataFeedStatus.Loading
            currentDict != null -> currentDict.status
            else -> DataFeedStatus.Loading
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.digTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val inet = ictBundle?.internetAccessPct
                            val sub = if (inet != null) {
                                "${strings.digInternetLabel}: %.1f%% • MSIC / MCOICOP".format(Locale.US, inet)
                            } else {
                                "ICT & MSIC / MCOICOP"
                            }
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_SCIENCE_DIGITAL,
                                    title = strings.digTitle,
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
                            if (selectedTab == 0) loadIct(forceRefresh = true) else loadDict(forceRefresh = true)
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
                    text = { Text(strings.digTabIct, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.digTabCodes, maxLines = 1) }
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
                            if (selectedTab == 0) loadIct(forceRefresh = true) else loadDict(forceRefresh = true)
                        }
                    )
                }

                if (selectedTab == 0) {
                    val data = ictBundle
                    if (isIctLoading && data == null) {
                        item { DigLoadingBox() }
                    } else if (data == null || data.indicators.isEmpty()) {
                        item { DigEmptyCard(strings.digNoData) }
                    } else {
                        // Official DOSM ICTHS Header Banner
                        item {
                            Surface(
                                color = Color(0xFF3B82F6).copy(alpha = 0.12f),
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
                                            Icons.Rounded.Memory,
                                            contentDescription = null,
                                            tint = Color(0xFF1D4ED8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        val yrTag = data.latestYear.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                        Text(
                                            text = "DOSM / OpenDOSM • Malaysia$yrTag",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8)
                                        )
                                    }
                                    Text(
                                        text = strings.digIctBannerNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Auto 1-line Plain-Language Summary
                        if (data.internetAccessPct != null) {
                            item {
                                val inetStr = formatPct(data.internetAccessPct)
                                val yrLabel = data.latestYear.ifBlank { "terkini" }
                                val strataPart = if (data.urbanInternetPct != null && data.ruralInternetPct != null) {
                                    if (prefs.language == AppLanguage.EN) {
                                        " (${formatPct(data.urbanInternetPct)} urban vs ${formatPct(data.ruralInternetPct)} rural)"
                                    } else {
                                        " (${formatPct(data.urbanInternetPct)} bandar vs ${formatPct(data.ruralInternetPct)} luar bandar)"
                                    }
                                } else ""
                                val summaryText = if (prefs.language == AppLanguage.EN) {
                                    "In ${data.latestYear.ifBlank { "the latest survey" }}, $inetStr of Malaysian households had internet access$strataPart."
                                } else {
                                    "Pada $yrLabel, $inetStr isi rumah di Malaysia mempunyai akses internet$strataPart."
                                }
                                DigQuickSummaryNote(text = summaryText)
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatKpiCardTemplate(
                                    label = strings.digInternetLabel,
                                    value = formatPct(data.internetAccessPct),
                                    deltaText = data.latestYear.ifBlank { "DOSM ICT" },
                                    modifier = Modifier.weight(1f)
                                )
                                StatKpiCardTemplate(
                                    label = strings.digMobileLabel,
                                    value = formatPct(data.mobilePhonePct),
                                    deltaText = data.latestYear.ifBlank { "Malaysia" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val secondRightValue = data.broadbandPct ?: data.urbanInternetPct
                        val secondRightLabel = if (data.broadbandPct != null) {
                            strings.digBroadbandLabel
                        } else {
                            strings.digUrbanInternetLabel
                        }
                        val secondRightDelta = if (data.broadbandPct != null) {
                            data.latestYear
                        } else if (data.ruralInternetPct != null) {
                            "${strings.digRuralInternetShort}: ${formatPct(data.ruralInternetPct)}"
                        } else {
                            data.latestYear
                        }

                        if (data.computerAccessPct != null || secondRightValue != null) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCardTemplate(
                                        label = strings.digComputerLabel,
                                        value = formatPct(data.computerAccessPct),
                                        deltaText = data.latestYear,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCardTemplate(
                                        label = secondRightLabel,
                                        value = formatPct(secondRightValue),
                                        deltaText = secondRightDelta,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        item {
                            IctIndicatorsBarCard(
                                title = if (data.latestYear.isNotBlank()) {
                                    "${strings.digIndicatorsTitle} • ${data.latestYear}"
                                } else {
                                    strings.digIndicatorsTitle
                                },
                                items = data.indicators,
                                language = prefs.language
                            )
                        }

                        // Collapsible Guide — Digital & ICT
                        item {
                            DigCollapsibleGuideCard(
                                title = strings.digGuideTitle,
                                tapHint = strings.digGuideTapHint,
                                items = listOf(
                                    strings.digIctGuideSourceTitle to strings.digIctGuideSourceBody,
                                    strings.digIctGuideHhIndTitle to strings.digIctGuideHhIndBody,
                                    strings.digIctGuideStrataTitle to strings.digIctGuideStrataBody
                                )
                            )
                        }
                    }
                } else {
                    // Tab 2: MSIC & MCOICOP Searchable Lookup Dictionary
                    item {
                        Surface(
                            color = Color(0xFF3B82F6).copy(alpha = 0.12f),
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
                                        Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = Color(0xFF1D4ED8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "DOSM • MSIC 2008 & MCOICOP",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1D4ED8)
                                    )
                                }
                                Text(
                                    text = strings.digCodesBannerNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedCodeIndex == 0,
                                onClick = { selectedCodeIndex = 0 },
                                label = { Text(strings.digMsicLabel) }
                            )
                            FilterChip(
                                selected = selectedCodeIndex == 1,
                                onClick = { selectedCodeIndex = 1 },
                                label = { Text(strings.digMcoicopLabel) }
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = codeQuery,
                            onValueChange = { codeQuery = it },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (codeQuery.isNotEmpty()) {
                                    IconButton(onClick = { codeQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = null)
                                    }
                                }
                            },
                            placeholder = { Text(strings.digCodeSearchHint) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val dBundle = dictBundle
                    if (dBundle != null && dBundle.fromBuiltInReference) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.digBuiltInRefBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    val entries = dBundle?.entries.orEmpty()
                    if (isDictLoading && entries.isEmpty()) {
                        item { DigLoadingBox() }
                    } else if (entries.isEmpty()) {
                        item { DigEmptyCard(strings.digNoCodesFound) }
                    } else {
                        items(entries, key = { "${it.type.id}_${it.code}" }) { entry ->
                            LookupCodeCard(
                                entry = entry,
                                language = prefs.language,
                                isCopied = copiedCode == entry.code,
                                copiedLabel = strings.digCopiedBadge,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(entry.code))
                                    copiedCode = entry.code
                                }
                            )
                        }
                    }

                    // Collapsible Guide — MSIC & MCOICOP Lookup Codes
                    item {
                        DigCollapsibleGuideCard(
                            title = strings.digGuideTitle,
                            tapHint = strings.digGuideTapHint,
                            items = listOf(
                                strings.digCodesGuideMsicTitle to strings.digCodesGuideMsicBody,
                                strings.digCodesGuideMcoicopTitle to strings.digCodesGuideMcoicopBody,
                                strings.digCodesGuideModeTitle to strings.digCodesGuideModeBody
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
private fun DigQuickSummaryNote(text: String) {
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
private fun DigCollapsibleGuideCard(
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
private fun IctIndicatorsBarCard(
    title: String,
    items: List<IctIndicatorStat>,
    language: AppLanguage
) {
    val accent = Color(0xFF3B82F6)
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
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEach { item ->
                val icon = when {
                    item.indicatorKey.contains("internet", true) || item.indicatorKey.contains("broadband", true) -> Icons.Rounded.Wifi
                    item.indicatorKey.contains("mobile", true) || item.indicatorKey.contains("phone", true) -> Icons.Rounded.Smartphone
                    else -> Icons.Rounded.Computer
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Text(
                                text = formatIctIndicatorLabel(item.indicatorKey, language),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "%.1f%%".format(Locale.US, item.percentage),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (item.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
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
private fun LookupCodeCard(
    entry: LookupCodeEntry,
    language: AppLanguage,
    isCopied: Boolean,
    copiedLabel: String,
    onCopy: () -> Unit
) {
    val accent = Color(0xFF3B82F6)
    val mainTitle = if (language == AppLanguage.EN) entry.titleEn else entry.titleBm
    val altTitle = if (language == AppLanguage.EN) entry.titleBm else entry.titleEn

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
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = entry.code,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = mainTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (altTitle.isNotBlank() && !altTitle.equals(mainTitle, ignoreCase = true)) {
                    Text(
                        text = altTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isCopied) {
                    Text(
                        text = copiedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF16A34A)
                    )
                } else if (entry.groupLabel.isNotBlank()) {
                    Text(
                        text = entry.groupLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = if (isCopied) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DigLoadingBox() {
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
private fun DigEmptyCard(message: String) {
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

private fun formatIctIndicatorLabel(raw: String, lang: AppLanguage): String {
    val k = raw.trim().lowercase()
    val bm = mapOf(
        "internet_access_overall" to "Akses Internet Isi Rumah (Keseluruhan)",
        "internet_access_urban" to "Akses Internet (Bandar)",
        "internet_access_rural" to "Akses Internet (Luar Bandar)",
        "mobile_phone_individual" to "Penggunaan Telefon Bimbit (Individu)",
        "mobile_phone" to "Telefon Bimbit",
        "smartphone" to "Telefon Pintar",
        "computer" to "Komputer",
        "laptop" to "Komputer Riba (Laptop)",
        "desktop" to "Komputer Meja (Desktop)",
        "tablet" to "Tablet",
        "smart_tv" to "TV Pintar (Smart TV)",
        "game_console" to "Konsol Permainan",
        "fixed_broadband" to "Jalur Lebar Tetap",
        "mobile_broadband" to "Jalur Lebar Mudah Alih"
    )
    val en = mapOf(
        "internet_access_overall" to "Household Internet Access (Overall)",
        "internet_access_urban" to "Internet Access (Urban)",
        "internet_access_rural" to "Internet Access (Rural)",
        "mobile_phone_individual" to "Mobile Phone Usage (Individual)",
        "mobile_phone" to "Mobile Phone",
        "smartphone" to "Smartphone",
        "computer" to "Computer",
        "laptop" to "Laptop",
        "desktop" to "Desktop Computer",
        "tablet" to "Tablet",
        "smart_tv" to "Smart TV",
        "game_console" to "Game Console",
        "fixed_broadband" to "Fixed Broadband",
        "mobile_broadband" to "Mobile Broadband"
    )
    val table = if (lang == AppLanguage.EN) en else bm
    return table[k] ?: k.replace("_", " ").split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }
}

private fun formatPct(value: Double?): String =
    if (value != null) "%.1f%%".format(Locale.US, value) else "--"
