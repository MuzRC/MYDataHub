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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.net.URLEncoder

class HealthEducationRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val BUCKET_BLOOD_CSV = "kkm-blood-csv"
        private const val BLOOD_STATE_CSV_URL = "https://storage.data.gov.my/healthcare/blood_donations_state.csv"
        private const val TTL_BLOOD_CSV_MS = 24L * 60L * 60L * 1000L    // 24 hours
        private const val TTL_BLOOD_API_MS = 12L * 60L * 60L * 1000L    // 12 hours
        private const val TTL_SOCIAL_MS = 7L * 24L * 60L * 60L * 1000L  // 7 days
    }

    suspend fun loadHealthBundle(
        state: String,
        forceRefresh: Boolean = false
    ): HealthBundle = withContext(Dispatchers.IO) {
        val stateQuery = state.replace("W.P. ", "", ignoreCase = true).trim()
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. KKMNOW Daily Blood Donations by State (stream official KKM static CSV once, keep last 45 days per state)
        val bloodCsvRes = apiClient.getOrTransformStream(
            url = BLOOD_STATE_CSV_URL,
            bucket = BUCKET_BLOOD_CSV,
            cacheKey = "health_blood_state_csv_all_v2",
            ttlMs = TTL_BLOOD_CSV_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 1,
            minRefreshCooldownMs = 15L * 60L * 1000L
        ) { reader ->
            extractLatestBloodDonationsPerStateJson(reader, keepDaysPerState = 45)
        }

        val (csvDonations, usedNationalFromCsv) = parseStateBloodDonationsFromCache(
            extractPayload(bloodCsvRes),
            stateQuery
        )
        var donations = csvDonations
        var isNationalFallback = usedNationalFromCsv
        var status = toStatus(bloodCsvRes)

        // Fallback to national blood_donations API whenever state CSV is unavailable or state has no rows
        if (donations.isEmpty()) {
            val natBlood = apiClient.getJson(
                endpointPathAndQuery = "/data-catalogue?id=blood_donations&sort=-date&limit=200",
                bucket = BUCKET_CATALOGUE,
                cacheKey = "health_blood_malaysia_v2",
                ttlMs = TTL_BLOOD_API_MS,
                forceRefresh = forceRefresh,
                maxPerMinute = 6,
                cacheEmptyPayload = false
            )
            donations = parseNationalBloodDonations(extractPayload(natBlood))
            isNationalFallback = true
            if (donations.isNotEmpty() || status is DataFeedStatus.Error) {
                status = toStatus(natBlood)
            }
        }

        // 2. KKM Official Hospital Beds & Healthcare Staff
        val bedsRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=hospital_beds&contains=$encodedState@state&sort=-date&limit=150",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "health_hosp_beds_${stateSlug}_v3",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val staffRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=healthcare_staff&contains=$encodedState@state&sort=-date&limit=150",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "health_staff_${stateSlug}_v3",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )

        val (bedsYear, bedStats) = parseHospitalBeds(extractPayload(bedsRes))
        val (staffYear, staffStats) = parseHealthcareStaff(extractPayload(staffRes))

        val sortedBeds = bedStats.sortedByDescending { it.count }
        val sortedStaff = staffStats.sortedByDescending { it.count }
        val combinedFacilities = (sortedBeds + sortedStaff).sortedByDescending { it.count }
        val facYear = listOf(bedsYear, staffYear).filter { it.isNotBlank() }.maxOrNull().orEmpty()

        if (status is DataFeedStatus.Error && combinedFacilities.isNotEmpty()) {
            status = if (sortedBeds.isNotEmpty()) toStatus(bedsRes) else toStatus(staffRes)
        }

        val last30 = donations.takeLast(30)
        val total30 = last30.sumOf { it.dailyCount }
        val avg30 = if (last30.isNotEmpty()) total30.toDouble() / last30.size.toDouble() else 0.0

        HealthBundle(
            stateName = state,
            latestDonationDate = donations.lastOrNull()?.date.orEmpty(),
            latestDailyDonations = donations.lastOrNull()?.dailyCount ?: 0L,
            totalLast30DaysDonations = total30,
            donationTrendAscending = last30,
            facilitiesYear = facYear,
            facilities = combinedFacilities,
            status = status,
            isNationalDonationFallback = isNationalFallback,
            avgDailyDonations30Days = avg30,
            bedsYear = bedsYear,
            bedStats = sortedBeds,
            staffYear = staffYear,
            staffStats = sortedStaff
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

        // 1. KPM Schools by District (limit=1000 prevents truncation for large states with many districts & types)
        val schoolsRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=schools_district&contains=$encodedState@state&sort=-date&limit=1000",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "edu_schools_${stateSlug}_v3",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val schoolRows = parseSchoolRows(extractPayload(schoolsRes))

        // 2. KPM Student Enrolment by District
        val enrolRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=enrolment_school_district&contains=$encodedState@state&sort=-date&limit=1000",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "edu_enrol_${stateSlug}_v3",
            ttlMs = TTL_SOCIAL_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val enrolRows = parseEnrolmentRows(extractPayload(enrolRes))

        val latestSchoolDate = schoolRows.maxOfOrNull { it.date }.orEmpty()
        val latestEnrolDate = enrolRows.maxOfOrNull { it.date }.orEmpty()
        val latestYear = latestSchoolDate.take(4).ifBlank { latestEnrolDate.take(4) }

        val schoolLatest = schoolRows.filter {
            it.date == latestSchoolDate && !isAggregateLabel(it.district)
        }
        val enrolLatest = enrolRows.filter {
            it.date == latestEnrolDate && !isAggregateLabel(it.district)
        }

        val allDistrictNames = (schoolLatest.map { it.district } + enrolLatest.map { it.district })
            .distinctBy { it.lowercase() }

        val districts = allDistrictNames.map { distName ->
            val sRows = schoolLatest.filter { it.district.equals(distName, true) }
            val eRows = enrolLatest.filter { it.district.equals(distName, true) }

            val pSchools = sumStageAvoidingDoubleCount(sRows) { isPrimaryStage(it.stage) }
            val sSchools = sumStageAvoidingDoubleCount(sRows) { isSecondaryStage(it.stage) }
            val totSchools = if (pSchools + sSchools > 0L) {
                pSchools + sSchools
            } else {
                sumFallbackTotal(sRows)
            }

            val pStudents = sumStageAvoidingDoubleCount(eRows) { isPrimaryStage(it.stage) }
            val sStudents = sumStageAvoidingDoubleCount(eRows) { isSecondaryStage(it.stage) }
            val totStudents = if (pStudents + sStudents > 0L) {
                pStudents + sStudents
            } else {
                sumFallbackTotal(eRows)
            }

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
            status = status,
            totalPrimaryStudents = districts.sumOf { it.primaryStudents },
            totalSecondaryStudents = districts.sumOf { it.secondaryStudents }
        )
    }

    private data class EduRawRow(
        val district: String,
        val date: String,
        val stage: String,
        val subType: String,
        val count: Long
    )

    private fun isPrimaryStage(stage: String): Boolean {
        val s = stage.trim().lowercase()
        return s.contains("primary") || s.contains("rendah")
    }

    private fun isSecondaryStage(stage: String): Boolean {
        val s = stage.trim().lowercase()
        return s.contains("secondary") || s.contains("menengah")
    }

    private fun sumStageAvoidingDoubleCount(
        rows: List<EduRawRow>,
        predicate: (EduRawRow) -> Boolean
    ): Long {
        val matching = rows.filter(predicate)
        if (matching.isEmpty()) return 0L
        val explicitAllType = matching.filter { isAggregateLabel(it.subType) && it.subType.isNotBlank() }
        return if (explicitAllType.isNotEmpty()) {
            explicitAllType.sumOf { it.count }
        } else {
            matching.sumOf { it.count }
        }
    }

    private fun sumFallbackTotal(rows: List<EduRawRow>): Long {
        if (rows.isEmpty()) return 0L
        val allStageRows = rows.filter { isAggregateLabel(it.stage) && it.stage.isNotBlank() }
        if (allStageRows.isNotEmpty()) {
            val allType = allStageRows.filter { isAggregateLabel(it.subType) && it.subType.isNotBlank() }
            return if (allType.isNotEmpty()) allType.sumOf { it.count } else allStageRows.sumOf { it.count }
        }
        return rows.sumOf { it.count }
    }

    /**
     * Streams blood_donations_state.csv line-by-line (constant RAM) and keeps ONLY the latest
     * [keepDaysPerState] daily totals (blood_type == "all") for each state.
     */
    private fun extractLatestBloodDonationsPerStateJson(
        reader: BufferedReader,
        keepDaysPerState: Int
    ): String? {
        val headerLine = reader.readLine() ?: return null
        val headers = splitCsvLine(headerLine).map { it.trim().trim('﻿').lowercase() }
        val idxDate = headers.indexOf("date")
        val idxState = headers.indexOf("state")
        val idxBloodType = headers.indexOf("blood_type")
        val idxDonations = headers.indexOf("donations").takeIf { it >= 0 } ?: headers.indexOf("daily")
        if (idxDate < 0 || idxState < 0 || idxDonations < 0) return null

        val maxIdx = maxOf(idxDate, idxState, idxBloodType, idxDonations)
        val byState = LinkedHashMap<String, ArrayDeque<Pair<String, Long>>>()

        var line = reader.readLine()
        while (line != null) {
            if (line.isNotBlank()) {
                val cols = splitCsvLine(line)
                if (cols.size > maxIdx) {
                    val btOk = idxBloodType < 0 || cols[idxBloodType].trim().equals("all", ignoreCase = true)
                    if (btOk) {
                        val dt = cols[idxDate].trim()
                        val st = cols[idxState].trim()
                        val cnt = cols[idxDonations].trim().toLongOrNull()
                            ?: cols[idxDonations].trim().toDoubleOrNull()?.toLong()
                        if (dt.isNotBlank() && st.isNotBlank() && cnt != null) {
                            val q = byState.getOrPut(st) { ArrayDeque(keepDaysPerState + 2) }
                            q.addLast(dt to cnt)
                            if (q.size > keepDaysPerState * 2) {
                                while (q.size > keepDaysPerState) {
                                    q.removeFirst()
                                }
                            }
                        }
                    }
                }
            }
            line = reader.readLine()
        }

        if (byState.isEmpty()) return null

        val arr = buildJsonArray {
            for ((st, deque) in byState) {
                val latest = deque
                    .associate { it.first to it.second }
                    .entries
                    .sortedBy { it.key }
                    .takeLast(keepDaysPerState)
                for ((dt, cnt) in latest) {
                    add(
                        buildJsonObject {
                            put("state", st)
                            put("date", dt)
                            put("donations", cnt)
                        }
                    )
                }
            }
        }
        return arr.toString()
    }

    private fun parseStateBloodDonationsFromCache(
        payload: String?,
        stateQuery: String
    ): Pair<List<BloodDonationPoint>, Boolean> {
        if (payload.isNullOrBlank()) return emptyList<BloodDonationPoint>() to false
        val arr = parseJsonArray(payload) ?: return emptyList<BloodDonationPoint>() to false
        val q = stateQuery.trim().lowercase()
        val matched = mutableMapOf<String, Long>()
        val nationalFallback = mutableMapOf<String, Long>()

        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val st = obj.str("state")
            val dt = obj.str("date")
            val cnt = obj.longVal("donations") ?: continue
            if (dt.isBlank()) continue
            val stLower = st.lowercase()
            if (stLower == q || stLower.contains(q) || q.contains(stLower)) {
                matched[dt] = cnt
            } else if (stLower == "malaysia") {
                nationalFallback[dt] = cnt
            }
        }

        val usedFallback = matched.isEmpty() && nationalFallback.isNotEmpty()
        val chosen = if (matched.isNotEmpty()) matched else nationalFallback
        val points = chosen.entries
            .map { BloodDonationPoint(date = it.key, dailyCount = it.value) }
            .sortedBy { it.date }
        return points to usedFallback
    }

    private fun parseNationalBloodDonations(payload: String?): List<BloodDonationPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        val allTypeMap = mutableMapOf<String, Long>()
        val sumPartsMap = mutableMapOf<String, Long>()

        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val date = obj.str("date")
            if (date.isBlank()) continue
            val count = obj.longVal("donations") ?: obj.longVal("daily") ?: continue
            val bt = obj.str("blood_type")
            if (bt.isBlank() || bt.equals("all", ignoreCase = true)) {
                allTypeMap[date] = (allTypeMap[date] ?: 0L) + count
            } else {
                sumPartsMap[date] = (sumPartsMap[date] ?: 0L) + count
            }
        }
        val chosen = if (allTypeMap.isNotEmpty()) allTypeMap else sumPartsMap
        return chosen.entries
            .map { BloodDonationPoint(date = it.key, dailyCount = it.value) }
            .sortedBy { it.date }
    }

    private fun parseHospitalBeds(payload: String?): Pair<String, List<HealthFacilityStat>> {
        if (payload.isNullOrBlank()) return "" to emptyList()
        val arr = parseJsonArray(payload) ?: return "" to emptyList()
        val rows = arr.mapNotNull { it as? JsonObject }
        val latestDate = rows.mapNotNull { it.str("date").ifBlank { null } }.maxOrNull().orEmpty()
        val latestRows = if (latestDate.isNotBlank()) rows.filter { it.str("date") == latestDate } else rows

        val stateLevelRows = latestRows.filter {
            val d = it.str("district")
            d.isBlank() || isAggregateLabel(d)
        }.ifEmpty { latestRows }

        val nonAll = stateLevelRows.filterNot { it.str("type").equals("all", ignoreCase = true) }
        val targetRows = nonAll.ifEmpty { stateLevelRows }

        val agg = mutableMapOf<String, Long>()
        for (obj in targetRows) {
            val rawType = obj.str("type").trim().lowercase().ifBlank { "all" }
            val count = obj.longVal("beds") ?: continue
            if (count <= 0L) continue
            agg[rawType] = (agg[rawType] ?: 0L) + count
        }
        val stats = agg.entries.map { (rawKey, cnt) ->
            HealthFacilityStat(
                facilityType = mapBedTypeLabel(rawKey),
                count = cnt,
                category = "bed",
                rawType = rawKey
            )
        }
        return latestDate.take(4) to stats
    }

    private fun parseHealthcareStaff(payload: String?): Pair<String, List<HealthFacilityStat>> {
        if (payload.isNullOrBlank()) return "" to emptyList()
        val arr = parseJsonArray(payload) ?: return "" to emptyList()
        val rows = arr.mapNotNull { it as? JsonObject }
        val latestDate = rows.mapNotNull { it.str("date").ifBlank { null } }.maxOrNull().orEmpty()
        val latestRows = if (latestDate.isNotBlank()) rows.filter { it.str("date") == latestDate } else rows

        val nonAll = latestRows.filterNot { it.str("type").equals("all", ignoreCase = true) }
        val targetRows = nonAll.ifEmpty { latestRows }

        val agg = mutableMapOf<String, Long>()
        for (obj in targetRows) {
            val rawType = obj.str("type").trim().lowercase().ifBlank { "all" }
            val count = obj.longVal("staff") ?: continue
            if (count <= 0L) continue
            agg[rawType] = (agg[rawType] ?: 0L) + count
        }
        val stats = agg.entries.map { (rawKey, cnt) ->
            HealthFacilityStat(
                facilityType = mapStaffTypeLabel(rawKey),
                count = cnt,
                category = "staff",
                rawType = rawKey
            )
        }
        return latestDate.take(4) to stats
    }

    private fun mapBedTypeLabel(raw: String): String = when (raw.trim().lowercase()) {
        "all" -> "Jumlah Katil Hospital"
        "hospital_moh", "moh" -> "Katil Hospital KKM"
        "hospital_non_moh", "non_moh" -> "Katil Hospital Bukan KKM"
        "hospital_private", "private" -> "Katil Hospital Swasta"
        "special_medical_institution" -> "Katil Institusi Perubatan Khas"
        else -> "Katil: ${prettifyKey(raw)}"
    }

    private fun mapStaffTypeLabel(raw: String): String = when (raw.trim().lowercase()) {
        "all" -> "Jumlah Kakitangan Kesihatan"
        "doctor", "doctors" -> "Doktor"
        "nurse", "nurses" -> "Jururawat"
        "community_nurse", "community_nurses" -> "Jururawat Masyarakat"
        "dentist", "dentists" -> "Doktor Pergigian"
        "pharmacist", "pharmacists" -> "Ahli Farmasi"
        "optician", "opticians" -> "Juruoptik"
        "optometrist", "optometrists" -> "Optometris"
        "assistant_medical_officer", "amo" -> "Penolong Pegawai Perubatan"
        else -> prettifyKey(raw)
    }

    private fun prettifyKey(raw: String): String {
        return raw.trim()
            .replace("_", " ")
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            .ifBlank { "Lain-lain" }
    }

    private fun parseSchoolRows(payload: String?): List<EduRawRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val dist = obj.str("district")
            val date = obj.str("date")
            val rawStage = obj.str("stage")
            val rawType = obj.str("type")
            val stage = rawStage.ifBlank { rawType }
            val subType = if (rawStage.isNotBlank()) rawType else ""
            val count = obj.longVal("schools") ?: obj.longVal("total") ?: return@mapNotNull null
            if (dist.isBlank() || date.isBlank()) return@mapNotNull null
            EduRawRow(district = dist, date = date, stage = stage, subType = subType, count = count)
        }
    }

    private fun parseEnrolmentRows(payload: String?): List<EduRawRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val dist = obj.str("district")
            val date = obj.str("date")
            val rawStage = obj.str("stage").ifBlank { obj.str("level") }
            val rawType = obj.str("type")
            val stage = rawStage.ifBlank { rawType }
            val subType = if (rawStage.isNotBlank()) rawType else ""
            val sex = obj.str("sex")
            if (sex.isNotBlank() && !sex.equals("both", ignoreCase = true) && !sex.equals("overall", ignoreCase = true)) {
                return@mapNotNull null
            }
            val count = obj.longVal("students") ?: obj.longVal("enrolment") ?: return@mapNotNull null
            if (dist.isBlank() || date.isBlank()) return@mapNotNull null
            EduRawRow(district = dist, date = date, stage = stage, subType = subType, count = count)
        }
    }

    private fun isAggregateLabel(label: String): Boolean {
        val d = label.trim().lowercase()
        return d.isBlank() || d == "all" || d == "all districts" || d == "overall" || d == "semua" || d == "total"
    }

    private fun splitCsvLine(line: String): List<String> {
        if (!line.contains('"')) return line.split(',')
        val out = ArrayList<String>(6)
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
        }
        out.add(sb.toString())
        return out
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
