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
    val previousYear: String,
    val previousYearTotalCrimes: Long?,
    val districtRankings: List<DistrictCrimeSummary>,
    val activeDistrictSummary: DistrictCrimeSummary?,
    val typeBreakdown: List<CrimeTypeBreakdown>,
    val stateTrendAscending: List<CrimeTrendPoint>,
    val status: DataFeedStatus
)

// --- AADK (drug_addicts_drugtype) & Jabatan Penjara (prisoners_state / prisoners_prison) ---

data class AadkDrugCategoryStat(
    val rawCategory: String,
    val count: Long
)

data class SafetyStateCount(
    val stateDisplay: String,
    val normalizedKey: String,
    val total: Long
)

data class AadkBundle(
    val latestYear: String,
    val malaysiaTotal: Long,
    val stateTotal: Long,
    val previousYear: String,
    val previousStateTotal: Long?,
    val stateCategoryBreakdown: List<AadkDrugCategoryStat>,
    val stateTrendAscending: List<CrimeTrendPoint>,
    val stateRankings: List<SafetyStateCount>,
    val status: DataFeedStatus
)

data class PrisonFacilityStat(
    val prisonName: String,
    val prisoners: Long
)

data class PrisonBundle(
    val latestYear: String,
    val malaysiaTotal: Long,
    val stateTotal: Long,
    val stateMale: Long,
    val stateFemale: Long,
    val previousYear: String,
    val previousStateTotal: Long?,
    val stateTrendAscending: List<CrimeTrendPoint>,
    val stateRankings: List<SafetyStateCount>,
    val stateFacilities: List<PrisonFacilityStat>,
    val status: DataFeedStatus
)

data class SafetyExtendedBundle(
    val stateName: String,
    val aadk: AadkBundle?,
    val prison: PrisonBundle?,
    val status: DataFeedStatus
)
