package com.muzrc.mydatahub.ui.screens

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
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

    var selectedTab by remember { mutableIntStateOf(0) }
    var ictBundle by remember { mutableStateOf<DigitalAccessBundle?>(null) }
    var isIctLoading by remember { mutableStateOf(false) }

    var selectedCodeType by remember { mutableStateOf(LookupCodeType.MSIC) }
    var codeQuery by remember { mutableStateOf("") }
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
                                "${strings.digInternetLabel}: %.1f%% • MSIC / MCOICOP".format(inet)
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

                        if (data.computerAccessPct != null || data.broadbandPct != null) {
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
                                        label = strings.digBroadbandLabel,
                                        value = formatPct(data.broadbandPct),
                                        deltaText = data.latestYear,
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
                                items = data.indicators
                            )
                        }
                    }
                } else {
                    // Tab 2: MSIC & MCOICOP Searchable Lookup Dictionary
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedCodeType == LookupCodeType.MSIC,
                                onClick = { selectedCodeType = LookupCodeType.MSIC },
                                label = { Text(strings.digMsicLabel) }
                            )
                            FilterChip(
                                selected = selectedCodeType == LookupCodeType.MCOICOP,
                                onClick = { selectedCodeType = LookupCodeType.MCOICOP },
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
                                onCopy = {
                                    clipboard.setText(AnnotatedString(entry.code))
                                    copiedCode = entry.code
                                }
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
private fun IctIndicatorsBarCard(
    title: String,
    items: List<IctIndicatorStat>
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
                                text = item.indicatorKey.replace("_", " ").replaceFirstChar { it.titlecase() },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "%.1f%%".format(item.percentage),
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
                if (entry.groupLabel.isNotBlank()) {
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

private fun formatPct(value: Double?): String =
    if (value != null) "%.1f%%".format(value) else "--"
