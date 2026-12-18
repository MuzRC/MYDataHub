package com.muzrc.mydatahub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.PinnedItem
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.registry.CategoryModule
import com.muzrc.mydatahub.core.registry.UiTemplateType
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import com.muzrc.mydatahub.ui.components.DataStatusBanner
import com.muzrc.mydatahub.ui.components.MapCanvasPlaceholderTemplate
import com.muzrc.mydatahub.ui.components.SearchFilterBarTemplate
import com.muzrc.mydatahub.ui.components.StatKpiCardTemplate
import com.muzrc.mydatahub.ui.components.StatusAlertCardTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPlaceholderScreen(
    module: CategoryModule,
    prefs: UserPreferences,
    onBack: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val pinId = "module_${module.id}"
    val isPinned = prefs.pinnedItems.any { it.categoryId == module.id && it.id == pinId }
    var demoQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(module.title(prefs.language), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DataStatusBanner(
                    status = DataFeedStatus.Fresh("${prefs.selectedDistrict}, ${prefs.selectedState} • ${module.phaseTag}")
                )
            }

            item {
                FilledTonalButton(
                    onClick = {
                        onTogglePin(
                            PinnedItem(
                                id = pinId,
                                categoryId = module.id,
                                title = module.title(prefs.language),
                                subtitle = "${prefs.selectedDistrict}, ${prefs.selectedState} (${module.phaseTag})"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null)
                    Text(
                        text = "  ${if (isPinned) strings.unpinCategorySample else strings.pinCategorySample}"
                    )
                }
            }

            item {
                Text(
                    text = strings.templatePreviewTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.templatePreviewHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                when (module.templateType) {
                    UiTemplateType.STATUS_ALERT -> {
                        StatusAlertCardTemplate(
                            badgeText = module.phaseTag,
                            headline = "${module.title(prefs.language)} — ${prefs.selectedDistrict}",
                            detail = module.shortDesc(prefs.language),
                            accentColor = module.accentColor
                        )
                    }

                    UiTemplateType.STATS_CHART -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatKpiCardTemplate(
                                label = prefs.selectedDistrict,
                                value = "--",
                                deltaText = module.phaseTag,
                                modifier = Modifier.weight(1f)
                            )
                            StatKpiCardTemplate(
                                label = prefs.selectedState,
                                value = "--",
                                deltaText = "data.gov.my",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    UiTemplateType.SEARCH_DIRECTORY -> {
                        SearchFilterBarTemplate(
                            query = demoQuery,
                            onQueryChange = { demoQuery = it },
                            placeholder = module.title(prefs.language),
                            chips = listOf(prefs.selectedDistrict, prefs.selectedState, "Malaysia"),
                            selectedChip = prefs.selectedDistrict,
                            onChipSelect = {}
                        )
                    }

                    UiTemplateType.MAP_REALTIME -> {
                        MapCanvasPlaceholderTemplate(
                            title = module.title(prefs.language),
                            subtitle = "${prefs.selectedDistrict}, ${prefs.selectedState} • GTFS / GeoJSON"
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${strings.templateLabel}: " +
                                if (prefs.language == AppLanguage.EN) module.templateType.labelEn
                                else module.templateType.labelBm,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${strings.plannedPhaseLabel}: ${module.phaseTag}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.plannedEndpointsLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        module.plannedEndpoints.forEach { ep ->
                            Text(
                                text = "• $ep",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
