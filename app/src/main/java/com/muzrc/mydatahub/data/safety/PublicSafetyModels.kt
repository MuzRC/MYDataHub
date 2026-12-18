package com.muzrc.mydatahub.data.safety

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class CrimeRecord(
    val state: String,
    val district: String,
    val category: String, // "assault" | "property"
    val type: String,     // "all", "murder", "break_in", etc.
    val date: String,
    val crimes: Long
)

data class DistrictCrimeSummary(
    val district: String,
    val totalCrimes: Long,
    val assaultCrimes: Long,
    val propertyCrimes: Long
)

data class CrimeTypeBreakdown(
    val rawType: String,
    val category: String,
    val crimes: Long
)

data class CrimeTrendPoint(
    val year: String,
    val totalCrimes: Long
)

data class PublicSafetyBundle(
    val stateName: String,
    val latestYear: String,
    val stateTotalCrimes: Long,
    val stateAssaultCrimes: Long,
    val statePropertyCrimes: Long,
    val districtRankings: List<DistrictCrimeSummary>,
    val activeDistrictSummary: DistrictCrimeSummary?,
    val typeBreakdown: List<CrimeTypeBreakdown>,
    val stateTrendAscending: List<CrimeTrendPoint>,
    val status: DataFeedStatus
)
