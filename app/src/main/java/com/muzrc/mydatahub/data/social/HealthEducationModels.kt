package com.muzrc.mydatahub.data.social

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class BloodDonationPoint(
    val date: String,
    val dailyCount: Long
)

data class HealthFacilityStat(
    val facilityType: String,
    val count: Long,
    val category: String = "bed", // "bed" | "staff"
    val rawType: String = facilityType
)

data class HealthBundle(
    val stateName: String,
    val latestDonationDate: String,
    val latestDailyDonations: Long,
    val totalLast30DaysDonations: Long,
    val donationTrendAscending: List<BloodDonationPoint>,
    val facilitiesYear: String,
    val facilities: List<HealthFacilityStat>,
    val status: DataFeedStatus,
    val isNationalDonationFallback: Boolean = false,
    val avgDailyDonations30Days: Double = 0.0,
    val bedsYear: String = "",
    val bedStats: List<HealthFacilityStat> = emptyList(),
    val staffYear: String = "",
    val staffStats: List<HealthFacilityStat> = emptyList()
)

data class DistrictEducationItem(
    val district: String,
    val year: String,
    val primarySchools: Long,
    val secondarySchools: Long,
    val totalSchools: Long,
    val primaryStudents: Long,
    val secondaryStudents: Long,
    val totalStudents: Long
)

data class EducationBundle(
    val stateName: String,
    val latestYear: String,
    val totalSchools: Long,
    val totalPrimarySchools: Long,
    val totalSecondarySchools: Long,
    val totalStudents: Long,
    val activeDistrict: DistrictEducationItem?,
    val districts: List<DistrictEducationItem>,
    val status: DataFeedStatus,
    val totalPrimaryStudents: Long = 0L,
    val totalSecondaryStudents: Long = 0L
)
