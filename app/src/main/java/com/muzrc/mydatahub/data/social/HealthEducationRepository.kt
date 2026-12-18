package com.muzrc.mydatahub.data.social

import com.muzrc.mydatahub.core.network.ApiFetchResult
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.net.URLEncoder

class HealthEducationRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val TTL_BLOOD_MS = 12L * 60L * 60L * 1000L       // 12 hours
        private const val TTL_SOCIAL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    }

    suspend fun loadHealthBundle(
        state: String,
        forceRefresh: Boolean = false
    ): HealthBundle = withContext(Dispatchers.IO) {
        val stateQuery = state.replace("W.P. ", "", ignoreCase = true).trim()
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. KKMNOW Daily Blood Donations by State (fallback to national if state has no rows)
        val bloodRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=blood_donations_state&contains=$encodedState@state&sort=-date&limit=45",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "health_blood_$stateSlug",
            ttlMs = TTL_BLOOD_MS,
            forceRefresh = forceRefresh
        )
        var donations = parseBloodDonations(extractPayload(bloodRes))
        var status = toStatus(bloodRes)

        if (donations.isEmpty() && bloodRes !is ApiFetchResult.Error) {
            val natBlood = apiClient.getJson(
                endpointPathAndQuery = "/data-catalogue?id=blood_donations&sort=-date&limit=45",
                bucket = BUCKET_CATALOGUE,
                cacheKey = "health_blood_malaysia",
                ttlMs = TTL_BLOOD_MS,
                forceRefresh = forceRefresh
            )
            donations = parseBloodDonations(extractPayload(natBlood))
            status = toStatus(natBlood)
        }

        // 2. KKM Healthcare Facilities in user's state
        val facRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=healthcare_facilities&contains=$encodedState@state&sort=-date&limit=80",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "health_facilities_$stateSlug",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh
        )
        val (facYear, facilities) = parseFacilities(extractPayload(facRes))

        if (status is DataFeedStatus.Error && facilities.isNotEmpty()) {
            status = toStatus(facRes)
        }

        val last30 = donations.takeLast(30)
        HealthBundle(
            stateName = state,
            latestDonationDate = donations.lastOrNull()?.date.orEmpty(),
            latestDailyDonations = donations.lastOrNull()?.dailyCount ?: 0L,
            totalLast30DaysDonations = last30.sumOf { it.dailyCount },
            donationTrendAscending = last30,
            facilitiesYear = facYear,
            facilities = facilities,
            status = status
        )
    }

    suspend fun loadEducationBundle(
        state: String,
        district: String,
        forceRefresh: Boolean = false
    ): EducationBundle = withContext(Dispatchers.IO) {
        val stateQuery = state.replace("W.P. ", "", ignoreCase = true).trim()
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. KPM Schools by District
        val schoolsRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=schools_district&contains=$encodedState@state&sort=-date&limit=250",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "edu_schools_$stateSlug",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh
        )
        val schoolRows = parseSchoolRows(extractPayload(schoolsRes))

        // 2. KPM Student Enrolment by District
        val enrolRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=enrolment_school_district&contains=$encodedState@state&sort=-date&limit=250",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "edu_enrol_$stateSlug",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh
        )
        val enrolRows = parseEnrolmentRows(extractPayload(enrolRes))

        val latestSchoolDate = schoolRows.maxOfOrNull { it.date }.orEmpty()
        val latestEnrolDate = enrolRows.maxOfOrNull { it.date }.orEmpty()
        val latestYear = latestSchoolDate.take(4).ifBlank { latestEnrolDate.take(4) }

        val schoolLatest = schoolRows.filter {
            it.date == latestSchoolDate && !it.district.equals("All", true) && it.district.isNotBlank()
        }
        val enrolLatest = enrolRows.filter {
            it.date == latestEnrolDate && !it.district.equals("All", true) && it.district.isNotBlank()
        }

        val allDistrictNames = (schoolLatest.map { it.district } + enrolLatest.map { it.district })
            .distinctBy { it.lowercase() }

        val districts = allDistrictNames.map { distName ->
            val sRows = schoolLatest.filter { it.district.equals(distName, true) }
            val eRows = enrolLatest.filter { it.district.equals(distName, true) }

            val pSchools = sRows.filter { it.stage.contains("primary", true) || it.stage.contains("rendah", true) }
                .sumOf { it.count }
            val sSchools = sRows.filter { it.stage.contains("secondary", true) || it.stage.contains("menengah", true) }
                .sumOf { it.count }
            val totSchools = if (pSchools + sSchools > 0L) pSchools + sSchools else sRows.sumOf { it.count }

            val pStudents = eRows.filter { it.stage.contains("primary", true) || it.stage.contains("rendah", true) }
                .sumOf { it.count }
            val sStudents = eRows.filter { it.stage.contains("secondary", true) || it.stage.contains("menengah", true) }
                .sumOf { it.count }
            val totStudents = if (pStudents + sStudents > 0L) pStudents + sStudents else eRows.sumOf { it.count }

            DistrictEducationItem(
                district = distName,
                year = latestYear,
                primarySchools = pSchools,
                secondarySchools = sSchools,
                totalSchools = totSchools,
                primaryStudents = pStudents,
                secondaryStudents = sStudents,
                totalStudents = totStudents
            )
        }.sortedByDescending { it.totalStudents.coerceAtLeast(it.totalSchools) }

        val target = district.trim().lowercase()
        val activeDist = districts.firstOrNull { it.district.equals(target, true) }
            ?: districts.firstOrNull {
                val d = it.district.lowercase()
                d.contains(target) || target.contains(d)
            }

        var status = toStatus(schoolsRes)
        if (status is DataFeedStatus.Error && enrolRows.isNotEmpty()) {
            status = toStatus(enrolRes)
        }

        EducationBundle(
            stateName = state,
            latestYear = latestYear,
            totalSchools = districts.sumOf { it.totalSchools },
            totalPrimarySchools = districts.sumOf { it.primarySchools },
            totalSecondarySchools = districts.sumOf { it.secondarySchools },
            totalStudents = districts.sumOf { it.totalStudents },
            activeDistrict = activeDist,
            districts = districts,
            status = status
        )
    }

    private data class EduRawRow(
        val district: String,
        val date: String,
        val stage: String,
        val count: Long
    )

    private fun parseBloodDonations(payload: String?): List<BloodDonationPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        val grouped = mutableMapOf<String, Long>()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val date = obj.str("date")
            if (date.isBlank()) continue
            val count = obj.longVal("daily") ?: obj.longVal("donations") ?: continue
            grouped[date] = (grouped[date] ?: 0L) + count
        }
        return grouped.entries
            .map { BloodDonationPoint(date = it.key, dailyCount = it.value) }
            .sortedBy { it.date }
    }

    private fun parseFacilities(payload: String?): Pair<String, List<HealthFacilityStat>> {
        if (payload.isNullOrBlank()) return "" to emptyList()
        val arr = parseJsonArray(payload) ?: return "" to emptyList()
        val rows = arr.mapNotNull { it as? JsonObject }
        val latestDate = rows.mapNotNull { it.str("date").ifBlank { null } }.maxOrNull().orEmpty()
        val latestRows = if (latestDate.isNotBlank()) rows.filter { it.str("date") == latestDate } else rows

        val agg = mutableMapOf<String, Long>()
        for (obj in latestRows) {
            val type = obj.str("facility").ifBlank { obj.str("type") }
            if (type.isBlank()) continue
            val count = obj.longVal("facilities") ?: obj.longVal("count") ?: continue
            if (count > 0L) {
                agg[type] = (agg[type] ?: 0L) + count
            }
        }
        val stats = agg.entries
            .map { HealthFacilityStat(facilityType = it.key, count = it.value) }
            .sortedByDescending { it.count }
        return latestDate.take(4) to stats
    }

    private fun parseSchoolRows(payload: String?): List<EduRawRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val dist = obj.str("district")
            val date = obj.str("date")
            val stage = obj.str("stage").ifBlank { obj.str("type") }
            val count = obj.longVal("schools") ?: obj.longVal("total") ?: return@mapNotNull null
            if (dist.isBlank() || date.isBlank()) return@mapNotNull null
            EduRawRow(district = dist, date = date, stage = stage, count = count)
        }
    }

    private fun parseEnrolmentRows(payload: String?): List<EduRawRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val dist = obj.str("district")
            val date = obj.str("date")
            val stage = obj.str("stage").ifBlank { obj.str("level") }
            // Avoid double-counting sex breakdown if "both" exists
            val sex = obj.str("sex")
            if (sex.isNotBlank() && !sex.equals("both", ignoreCase = true) && !sex.equals("overall", ignoreCase = true)) {
                return@mapNotNull null
            }
            val count = obj.longVal("students") ?: obj.longVal("enrolment") ?: return@mapNotNull null
            if (dist.isBlank() || date.isBlank()) return@mapNotNull null
            EduRawRow(district = dist, date = date, stage = stage, count = count)
        }
    }

    private fun extractPayload(res: ApiFetchResult): String? = when (res) {
        is ApiFetchResult.Fresh -> res.payload
        is ApiFetchResult.FromCache -> res.payload
        is ApiFetchResult.Error -> null
    }

    private fun toStatus(res: ApiFetchResult): DataFeedStatus = when (res) {
        is ApiFetchResult.Fresh -> DataFeedStatus.Fresh(DataGovApiClient.formatTimestamp(res.fetchedAtEpochMs))
        is ApiFetchResult.FromCache -> DataFeedStatus.Cached(
            updatedLabel = DataGovApiClient.formatTimestamp(res.savedAtEpochMs),
            rateLimited = res.rateLimited
        )
        is ApiFetchResult.Error -> DataFeedStatus.Error(res.message)
    }

    private fun parseJsonArray(payload: String): JsonArray? = runCatching {
        val el: JsonElement = json.parseToJsonElement(payload)
        when (el) {
            is JsonArray -> el
            is JsonObject -> el["data"] as? JsonArray ?: el["results"] as? JsonArray
            else -> null
        }
    }.getOrNull()

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.longVal(key: String): Long? =
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
}
