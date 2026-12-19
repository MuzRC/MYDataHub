package com.muzrc.mydatahub.data.environment

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class StateWaterStat(
    val state: String,
    val year: String,
    val domesticMld: Double,
    val nonDomesticMld: Double,
    val totalConsumptionMld: Double,
    val productionMld: Double?
)

data class YearlyMetricPoint(
    val year: String,
    val value: Double
)

data class WaterBundle(
    val stateName: String,
    val latestYear: String,
    val activeStateStat: StateWaterStat?,
    val stateTrendAscending: List<YearlyMetricPoint>,
    val stateRankings: List<StateWaterStat>,
    val status: DataFeedStatus,
    val previousYear: String = "",
    val previousConsumptionMld: Double? = null
)

data class SectorEnergyStat(
    val sectorKey: String,
    val value: Double,
    val unit: String
)

data class PollutantStat(
    val pollutant: String,
    val value: Double,
    val unit: String,
    val year: String
)

data class EnergyEnvBundle(
    val latestEnergyDate: String,
    val totalEnergyValue: Double,
    val energyUnit: String,
    val energyTrendAscending: List<YearlyMetricPoint>,
    val sectorBreakdown: List<SectorEnergyStat>,
    val latestAirYear: String,
    val pollutants: List<PollutantStat>,
    val status: DataFeedStatus,
    val previousEnergyDate: String = "",
    val previousEnergyValue: Double? = null
)
