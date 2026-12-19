package com.muzrc.mydatahub.data.flood

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class PpsCenterItem(
    val id: String,
    val name: String,
    val state: String,
    val stateKey: String,
    val district: String,
    val mukim: String,
    val disasterType: String,
    val isFlood: Boolean,
    val victims: Int,
    val families: Int,
    val capacityPercent: Double?,
    val lat: Double?,
    val lon: Double?,
    val distanceFromUserKm: Double?
)

data class PpsAggregateStats(
    val ppsCount: Int,
    val totalVictims: Int,
    val totalFamilies: Int
)

data class PpsStateSummary(
    val stateDisplay: String,
    val normalizedKey: String,
    val ppsCount: Int,
    val totalVictims: Int,
    val totalFamilies: Int
)

data class RiverDischargeDay(
    val date: String,
    val dischargeM3s: Double
)

enum class RiverTrendDirection {
    RISING,
    FALLING,
    STABLE
}

data class RiverDischargeForecast(
    val locationLabel: String,
    val lat: Double,
    val lon: Double,
    val days: List<RiverDischargeDay>,
    val todayDischargeM3s: Double?,
    val peakDischargeM3s: Double?,
    val peakDate: String,
    val trendDirection: RiverTrendDirection,
    val status: DataFeedStatus
)

data class FloodPpsBundle(
    val stateName: String,
    val districtName: String,
    val userStateKey: String,
    val jpsStateCode: String,
    val jpsWaterLevelUrl: String,
    val jkmPortalUrl: String,
    val allActivePps: List<PpsCenterItem>,
    val stateSummary: PpsAggregateStats,
    val malaysiaSummary: PpsAggregateStats,
    val stateBreakdown: List<PpsStateSummary>,
    val ppsStatus: DataFeedStatus,
    val riverForecast: RiverDischargeForecast?,
    val overallStatus: DataFeedStatus
)
