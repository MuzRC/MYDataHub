package com.muzrc.mydatahub.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryRegistry
import com.muzrc.mydatahub.data.transit.GtfsVehicleRecord
import com.muzrc.mydatahub.data.transit.TransitFeedBundle
import com.muzrc.mydatahub.data.transit.TransitRepository
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransitGtfsScreen(
    prefs: UserPreferences,
    transitRepository: TransitRepository,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedAgency by remember { mutableStateOf(TransitRepository.agencies.first()) }
    var bundle by remember { mutableStateOf<TransitFeedBundle?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    fun loadAgency(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            bundle = transitRepository.loadLiveVehicles(
                agency = selectedAgency,
                userState = prefs.selectedState,
                userDistrict = prefs.selectedDistrict,
                forceRefresh = forceRefresh
            )
            isLoading = false
        }
    }

    LaunchedEffect(selectedAgency.id, prefs.selectedState, prefs.selectedDistrict) {
        loadAgency(forceRefresh = false)
    }

    val allVehicles = bundle?.vehicles.orEmpty()
    val filteredVehicles = remember(allVehicles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            allVehicles
        } else {
            allVehicles.filter { v ->
                v.routeId.lowercase().contains(q) ||
                    v.label.lowercase().contains(q) ||
                    v.licensePlate.lowercase().contains(q) ||
                    v.vehicleId.lowercase().contains(q) ||
                    v.stopId.lowercase().contains(q)
            }
        }
    }

    val pinId = "gtfs_${selectedAgency.id}"
    val isPinned = prefs.pinnedItems.any {
        it.categoryId == CategoryRegistry.ID_TRANSIT_GTFS && it.id == pinId
    }

    val status = when {
        isLoading -> DataFeedStatus.Loading
        bundle != null -> bundle!!.status
        else -> DataFeedStatus.Loading
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.transitTitle, fontWeight = FontWeight.Bold) },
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
                                    categoryId = CategoryRegistry.ID_TRANSIT_GTFS,
                                    title = selectedAgency.displayName,
                                    subtitle = "${selectedAgency.regionLabel} • ${strings.transitActiveCountFormat.format(allVehicles.size)}"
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
                    IconButton(onClick = { loadAgency(forceRefresh = true) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.dashboardRefreshBtn)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Agency selector strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TransitRepository.agencies, key = { it.id }) { agency ->
                        FilterChip(
                            selected = agency.id == selectedAgency.id,
                            onClick = {
                                selectedAgency = agency
                                searchQuery = ""
                            },
                            label = { Text(agency.displayName) }
                        )
                    }
                }
            }

            item {
                DataStatusBanner(
                    status = status,
                    onRetry = { loadAgency(forceRefresh = true) }
                )
            }

            // Live GPS Radar Plot Card
            if (filteredVehicles.isNotEmpty()) {
                item {
                    TransitGpsRadarCard(
                        agencyName = selectedAgency.displayName,
                        regionLabel = selectedAgency.regionLabel,
                        vehicles = filteredVehicles
                    )
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    placeholder = { Text(strings.transitSearchHint) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isLoading && allVehicles.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filteredVehicles.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = strings.transitNoVehicles,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredVehicles.take(100), key = { "${it.entityId}_${it.vehicleId}" }) { v ->
                    TransitVehicleCard(
                        vehicle = v,
                        isTrain = selectedAgency.id == "ktmb",
                        onOpenMap = {
                            val label = Uri.encode(v.routeId.ifBlank { v.label })
                            val uri = Uri.parse("geo:${v.latitude},${v.longitude}?q=${v.latitude},${v.longitude}($label)")
                            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun TransitGpsRadarCard(
    agencyName: String,
    regionLabel: String,
    vehicles: List<GtfsVehicleRecord>
) {
    val strings = LocalAppStrings.current
    val activeColor = Color(0xFF10B981)
    val stoppedColor = Color(0xFFF59E0B)
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)

    val minLat = vehicles.minOf { it.latitude }
    val maxLat = vehicles.maxOf { it.latitude }
    val minLon = vehicles.minOf { it.longitude }
    val maxLon = vehicles.maxOf { it.longitude }
    val latSpan = (maxLat - minLat).coerceAtLeast(0.01)
    val lonSpan = (maxLon - minLon).coerceAtLeast(0.01)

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.transitRadarTitle} • $agencyName",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${strings.transitActiveCountFormat.format(vehicles.size)} ($regionLabel)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = activeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = strings.transitProtobufTag,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = activeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Subtle coordinate grid
                    for (i in 1..3) {
                        val gx = w * (i / 4f)
                        val gy = h * (i / 4f)
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    }

                    vehicles.take(180).forEach { v ->
                        val nx = ((v.longitude - minLon) / lonSpan).toFloat().coerceIn(0f, 1f)
                        val ny = 1f - ((v.latitude - minLat) / latSpan).toFloat().coerceIn(0f, 1f)
                        val pt = Offset(nx * w, ny * h)
                        val dotColor = if (v.status == "STOPPED") stoppedColor else activeColor
                        drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 11f, center = pt)
                        drawCircle(color = dotColor, radius = 5.5f, center = pt)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitVehicleCard(
    vehicle: GtfsVehicleRecord,
    isTrain: Boolean,
    onOpenMap: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accent = if (vehicle.status == "STOPPED") Color(0xFFD97706) else Color(0xFF10B981)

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isTrain) Icons.Rounded.Train else Icons.Rounded.DirectionsBus,
                        contentDescription = null,
                        tint = accent
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val headline = if (vehicle.routeId.isNotBlank()) {
                        "${strings.transitRouteLabel} ${vehicle.routeId}"
                    } else {
                        vehicle.label.ifBlank { vehicle.vehicleId }
                    }
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = listOf(vehicle.label, vehicle.licensePlate)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" • ")
                    if (sub.isNotBlank()) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = vehicle.status.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.transitSpeedFormat.format(vehicle.speedKmh),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (vehicle.distanceKm > 0.0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "%.1f km".format(vehicle.distanceKm),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenMap,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.transitOpenMapBtn, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
