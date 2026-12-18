package com.muzrc.mydatahub.data.demography

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class DistrictPopulationItem(
    val state: String,
    val district: String,
    val date: String,
    val populationThousands: Double
)

data class DistrictHouseholdItem(
    val state: String,
    val district: String,
    val date: String,
    val incomeMeanRm: Double?,
    val incomeMedianRm: Double?,
    val expenditureMeanRm: Double?,
    val gini: Double?,
    val povertyRate: Double?
)

data class DailyBirthPoint(
    val date: String,
    val births: Long
)

data class DemographyBundle(
    val stateName: String,
    val latestPopYear: String,
    val totalStatePopThousands: Double,
    val activeDistrictPop: DistrictPopulationItem?,
    val activeDistrictPopTrend: List<DistrictPopulationItem>,
    val districtPopRanking: List<DistrictPopulationItem>,
    val activeDistrictHousehold: DistrictHouseholdItem?,
    val districtHouseholds: List<DistrictHouseholdItem>,
    val recentBirthsAscending: List<DailyBirthPoint>,
    val status: DataFeedStatus
)
