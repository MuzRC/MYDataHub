package com.muzrc.mydatahub.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.weather.EarthquakeItem
import com.muzrc.mydatahub.data.weather.FormattedWarning
import com.muzrc.mydatahub.data.weather.WarningFormatter
import com.muzrc.mydatahub.data.weather.WarningSeverity
import com.muzrc.mydatahub.data.weather.WeatherBundle
import com.muzrc.mydatahub.data.weather.WeatherForecastDay
import com.muzrc.mydatahub.data.weather.WeatherRepository
import com.muzrc.mydatahub.data.weather.WeatherWarningItem
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import kotlinx.coroutines.launch

internal fun warningReadKey(w: WeatherWarningItem): String =
    WarningFormatter.warningKey(w)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherQuakeScreen(
    prefs: UserPreferences,
    weatherBundle: WeatherBundle?,
    isLoading: Boolean,
    initialTab: Int = 0,
    weatherRepository: WeatherRepository,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit,
    onMarkWarningRead: (String) -> Unit = {},
    onMarkAllWarningsRead: (List<String>) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var searchInput by remember { mutableStateOf("") }
    var customForecasts by remember { mutableStateOf<List<WeatherForecastDay>?>(null) }
    var customStatus by remember { mutableStateOf<DataFeedStatus?>(null) }
    var customQueryActive by remember { mutableStateOf<String?>(null) }
    var isSearching by remember { mutableStateOf(false) }

    val activeForecasts = customForecasts ?: weatherBundle?.forecasts.orEmpty()
    val activeLocationName = customQueryActive
        ?: weatherBundle?.districtMatchedName
        ?: prefs.selectedDistrict
    val activeStatus = when {
        isSearching || isLoading -> DataFeedStatus.Loading
        customStatus != null -> customStatus!!
        weatherBundle != null -> weatherBundle.status
        else -> DataFeedStatus.Loading
    }

    val rawWarnings = weatherBundle?.warnings.orEmpty()
    val formattedWarnings = remember(rawWarnings, prefs.language, prefs.selectedState, prefs.selectedDistrict) {
        WarningFormatter.formatList(
            warnings = rawWarnings,
            language = prefs.language,
            userState = prefs.selectedState,
            userDistrict = prefs.selectedDistrict
        )
    }
    val unreadWarningKeys = remember(formattedWarnings, prefs.readWarningIds) {
        formattedWarnings
            .map { warningReadKey(it.raw) }
            .filter { it !in prefs.readWarningIds }
    }
    val earthquakes = weatherBundle?.earthquakes.orEmpty()

    val pinId = "weather_${activeLocationName.lowercase().replace(" ", "_")}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_WEATHER_QUAKE && it.id == pinId
    }

    val titleText = CategoryRegistry.findById(CategoryRegistry.ID_WEATHER_QUAKE)
        ?.title(prefs.language) ?: "Cuaca & Gempa Bumi"

    val alertTabLabel = if (unreadWarningKeys.isNotEmpty()) {
        "${strings.weatherTabAlerts} (${unreadWarningKeys.size})"
    } else {
        strings.weatherTabAlerts
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleText, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val todaySummary = activeForecasts.firstOrNull()?.summaryForecast ?: "-"
                            onTogglePin(
                                PinnedItem(
                                    id = pinId,
                                    categoryId = CategoryRegistry.ID_WEATHER_QUAKE,
                                    title = "$activeLocationName (${strings.weatherTodayTitle})",
                                    subtitle = todaySummary
                                )
                            )
                        }
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) strings.unpinDistrictBtn else strings.pinDistrictBtn,
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val activeCustom = customQueryActive
                            if (activeCustom != null) {
                                scope.launch {
                                    isSearching = true
                                    val (items, st) = weatherRepository.searchForecastByLocationName(
                                        activeCustom,
                                        forceRefresh = true
                                    )
                                    customForecasts = items
                                    customStatus = st
                                    isSearching = false
                                }
                            } else {
                                onRefresh()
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
                    text = { Text(strings.weatherTabForecast, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(alertTabLabel, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.weatherTabQuakes, maxLines = 1) }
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
                        onRetry = onRefresh
                    )
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchInput,
                                    onValueChange = { searchInput = it },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    placeholder = { Text(strings.weatherSearchHint) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val q = searchInput.trim()
                                            if (q.isNotEmpty()) {
                                                scope.launch {
                                                    isSearching = true
                                                    val (items, st) = weatherRepository.searchForecastByLocationName(q)
                                                    customQueryActive = items.firstOrNull()?.locationName ?: q
                                                    customForecasts = items
                                                    customStatus = st
                                                    isSearching = false
                                                }
                                            }
                                        },
                                        enabled = searchInput.isNotBlank() && !isSearching,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.weatherSearchBtn)
                                    }
                                    if (customQueryActive != null) {
                                        OutlinedButton(
                                            onClick = {
                                                searchInput = ""
                                                customQueryActive = null
                                                customForecasts = null
                                                customStatus = null
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(strings.weatherResetLocationBtn)
                                        }
                                    }
                                }
                            }
                        }

                        if (activeForecasts.isEmpty() && !isLoading && !isSearching) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = strings.weatherNoForecast,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else if (activeForecasts.isNotEmpty()) {
                            val today = activeForecasts.first()
                            item {
                                TodayWeatherHeroCard(
                                    day = today,
                                    locationLabel = activeLocationName
                                )
                            }

                            item {
                                Text(
                                    text = strings.weatherSevenDayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            items(activeForecasts, key = { "${it.locationId}_${it.date}" }) { day ->
                                ForecastDayCard(day = day)
                            }
                        }
                    }

                    1 -> {
                        if (formattedWarnings.isEmpty() && !isLoading) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Column {
                                            Text(
                                                text = strings.weatherNoWarningsTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = strings.weatherNoWarningsBody,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (unreadWarningKeys.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { onMarkAllWarningsRead(unreadWarningKeys) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.DoneAll,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                text = strings.warningMarkAllReadBtn,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            val autoExpandSingle = formattedWarnings.size == 1
                            items(formattedWarnings, key = { it.raw.id }) { formatted ->
                                val readKey = warningReadKey(formatted.raw)
                                val isRead = readKey in prefs.readWarningIds
                                StructuredWeatherWarningCard(
                                    warning = formatted,
                                    userState = prefs.selectedState,
                                    userDistrict = prefs.selectedDistrict,
                                    initiallyExpanded = autoExpandSingle,
                                    isRead = isRead,
                                    onMarkRead = { onMarkWarningRead(readKey) }
                                )
                            }
                        }
                    }

                    2 -> {
                        if (earthquakes.isEmpty() && !isLoading) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        text = strings.weatherNoQuakes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(earthquakes, key = { it.id }) { quake ->
                                EarthquakeCard(
                                    quake = quake,
                                    formattedTime = WarningFormatter.formatDateTime(quake.localDateTime, prefs.language),
                                    userDistrictLabel = "${prefs.selectedDistrict}, ${prefs.selectedState}"
                                )
                            }
                        }
                    }
                }

                if (isLoading && activeForecasts.isEmpty() && selectedTab == 0) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun TodayWeatherHeroCard(
    day: WeatherForecastDay,
    locationLabel: String
) {
    val strings = LocalAppStrings.current
    val tempLabel = if (day.minTemp != null && day.maxTemp != null) {
        "${day.minTemp}°C – ${day.maxTemp}°C"
    } else {
        "--"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = locationLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "${strings.weatherTodayTitle} • ${day.date}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tempLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = day.summaryForecast,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = weatherIconFor(day.summaryForecast),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodSlot(
                    label = strings.weatherMorning,
                    forecast = day.morningForecast,
                    icon = Icons.Rounded.WbTwilight,
                    modifier = Modifier.weight(1f)
                )
                PeriodSlot(
                    label = strings.weatherAfternoon,
                    forecast = day.afternoonForecast,
                    icon = Icons.Rounded.WbSunny,
                    modifier = Modifier.weight(1f)
                )
                PeriodSlot(
                    label = strings.weatherNight,
                    forecast = day.nightForecast,
                    icon = Icons.Rounded.NightsStay,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PeriodSlot(
    label: String,
    forecast: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = forecast,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ForecastDayCard(day: WeatherForecastDay) {
    val strings = LocalAppStrings.current
    val tempLabel = if (day.minTemp != null && day.maxTemp != null) {
        "${day.minTemp}° / ${day.maxTemp}°C"
    } else {
        "--"
    }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = weatherIconFor(day.summaryForecast),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = day.date,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = day.summaryForecast,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = tempLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${strings.weatherMorning}: ${day.morningForecast}  •  ${strings.weatherAfternoon}: ${day.afternoonForecast}  •  ${strings.weatherNight}: ${day.nightForecast}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredWeatherWarningCard(
    warning: FormattedWarning,
    userState: String,
    userDistrict: String,
    initiallyExpanded: Boolean,
    isRead: Boolean,
    onMarkRead: () -> Unit
) {
    val strings = LocalAppStrings.current
    var expanded by remember(warning.raw.id, initiallyExpanded) { mutableStateOf(initiallyExpanded) }

    val accent = when (warning.raw.severityLevel) {
        WarningSeverity.SEVERE -> Color(0xFFDC2626)
        WarningSeverity.MODERATE -> Color(0xFFD97706)
        WarningSeverity.ADVISORY -> Color(0xFF0284C7)
    }

    val badgeIcon = warningIconFor(warning.badgeTitle)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRead) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            badgeIcon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = warning.badgeTitle,
                            color = accent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (warning.affectsUserDistrict) {
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${strings.warningAffectsYourDistrict} ($userDistrict)",
                                color = accent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (warning.affectsUserLocation) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${strings.warningAffectsYourState} ($userState)",
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (isRead) {
                    Surface(
                        color = Color(0xFF16A34A).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.warningReadBadge,
                                color = Color(0xFF16A34A),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!warning.displayHeadline.isNullOrBlank()) {
                Text(
                    text = warning.displayHeadline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }

            if (warning.affectedAreas.isNotEmpty()) {
                val maxPreviewChips = 5
                val visibleAreas = if (expanded) {
                    warning.affectedAreas
                } else {
                    warning.affectedAreas.take(maxPreviewChips)
                }
                val hiddenCount = (warning.affectedAreas.size - maxPreviewChips).coerceAtLeast(0)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.warningAffectedAreasLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleAreas.forEach { area ->
                            val isUserDistrictChip = WarningFormatter.matchesDistrictForUser(area, userDistrict)
                            val isUserStateChip = !isUserDistrictChip &&
                                WarningFormatter.matchesAreaForUser(area, userState, userDistrict)
                            Surface(
                                color = when {
                                    isUserDistrictChip -> accent.copy(alpha = 0.24f)
                                    isUserStateChip -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = area,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = when {
                                        isUserDistrictChip -> FontWeight.Bold
                                        isUserStateChip -> FontWeight.SemiBold
                                        else -> FontWeight.Medium
                                    },
                                    color = when {
                                        isUserDistrictChip -> accent
                                        isUserStateChip -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (!expanded && hiddenCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = strings.warningMoreAreasFormat.format(hiddenCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!expanded) {
                Text(
                    text = warning.summaryPreview,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    warning.sections.forEach { section ->
                        if (section.header.isNotBlank()) {
                            val secIcon = if (section.header.contains("perkapalan", true) ||
                                section.header.contains("shipping", true) ||
                                section.header.contains("perairan", true)
                            ) {
                                Icons.Rounded.DirectionsBoat
                            } else {
                                Icons.Rounded.Info
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    secIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = section.header,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        section.points.forEach { point ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (point.title.isNotBlank() || point.numberLabel.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (point.numberLabel.isNotBlank()) {
                                                Surface(
                                                    color = accent.copy(alpha = 0.18f),
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = point.numberLabel.removeSuffix(")"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (point.title.isNotBlank()) {
                                                Text(
                                                    text = point.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = point.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (warning.instruction.isNotBlank()) {
                        Surface(
                            color = accent.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = strings.warningSafetyAdviceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = warning.instruction,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 19.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (warning.formattedIssued.isNotBlank() || warning.formattedValidTo.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        val timeSummary = buildString {
                            if (warning.formattedIssued.isNotBlank()) {
                                append("${strings.weatherIssuedLabel}: ${warning.formattedIssued}")
                            }
                            if (warning.formattedValidTo.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("${strings.weatherValidLabel}: ${warning.formattedValidTo}")
                            }
                        }
                        Text(
                            text = timeSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!isRead) {
                        TextButton(onClick = onMarkRead) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = strings.warningMarkReadBtn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }

                    TextButton(onClick = { expanded = !expanded }) {
                        Text(
                            text = if (expanded) strings.warningHideDetailsBtn else strings.warningShowFullBtn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EarthquakeCard(
    quake: EarthquakeItem,
    formattedTime: String,
    userDistrictLabel: String
) {
    val strings = LocalAppStrings.current
    val magColor = when {
        quake.magnitude >= 6.0 -> Color(0xFFDC2626)
        quake.magnitude >= 5.0 -> Color(0xFFEA580C)
        quake.magnitude >= 4.0 -> Color(0xFFD97706)
        else -> Color(0xFF0284C7)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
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
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(magColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%.1f".format(quake.magnitude),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = magColor
                    )
                    Text(
                        text = quake.magType,
                        style = MaterialTheme.typography.labelSmall,
                        color = magColor
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = quake.location,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formattedTime.ifBlank { quake.localDateTime },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (quake.depthKm != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${strings.quakeDepthLabel}: %.0f km".format(quake.depthKm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (quake.distanceMyDesc.isNotBlank()) {
                    Text(
                        text = quake.distanceMyDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (quake.distanceFromUserKm != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${strings.quakeDistanceFromYou} ($userDistrictLabel): %.0f km".format(quake.distanceFromUserKm),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = strings.quakeRustComputedTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun warningIconFor(title: String): ImageVector {
    val t = title.lowercase()
    return when {
        t.contains("laut") || t.contains("ombak") || t.contains("sea") -> Icons.Rounded.Waves
        t.contains("angin") || t.contains("wind") -> Icons.Rounded.Air
        t.contains("ribut") || t.contains("thunder") -> Icons.Rounded.Thunderstorm
        t.contains("hujan") || t.contains("rain") -> Icons.Rounded.WaterDrop
        else -> Icons.Rounded.Bolt
    }
}

private fun weatherIconFor(summary: String): ImageVector {
    val s = summary.lowercase()
    return when {
        s.contains("ribut") || s.contains("thunder") || s.contains("petir") -> Icons.Rounded.Thunderstorm
        s.contains("hujan") || s.contains("rain") || s.contains("shower") -> Icons.Rounded.WaterDrop
        s.contains("tiada hujan") || s.contains("cerah") || s.contains("fair") || s.contains("sunny") -> Icons.Rounded.WbSunny
        else -> Icons.Rounded.Cloud
    }
}
