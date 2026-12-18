package com.muzrc.mydatahub.data.social

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class BloodDonationPoint(
    val date: String,
    val dailyCount: Long
)

data class HealthFacilityStat(
    val facilityType: String,
    val count: Long
)

data class HealthBundle(
    val stateName: String,
    val latestDonationDate: String,
    val latestDailyDonations: Long,
    val totalLast30DaysDonations: Long,
    val donationTrendAscending: List<BloodDonationPoint>,
    val facilitiesYear: String,
    val facilities: List<HealthFacilityStat>,
    val status: DataFeedStatus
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
    val status: DataFeedStatus
)
