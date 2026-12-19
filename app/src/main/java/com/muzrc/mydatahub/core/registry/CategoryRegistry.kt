package com.muzrc.mydatahub.core.registry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.muzrc.mydatahub.core.preferences.AppLanguage

enum class UiTemplateType(val labelBm: String, val labelEn: String) {
    STATUS_ALERT("A. Suapan Status & Amaran", "A. Status & Alert Feed"),
    STATS_CHART("B. Statistik & Graf", "B. Stats & Charts"),
    SEARCH_DIRECTORY("C. Carian & Banding", "C. Search & Compare"),
    MAP_REALTIME("D. Peta Masa Nyata", "D. Realtime Map")
}

enum class CategoryStatus {
    ACTIVE,
    PHASE_1_NEXT,
    COMING_SOON
}

data class CategoryModule(
    val id: String,
    val titleBm: String,
    val titleEn: String,
    val shortDescBm: String,
    val shortDescEn: String,
    val phaseTag: String,
    val status: CategoryStatus,
    val templateType: UiTemplateType,
    val icon: ImageVector,
    val accentColor: Color,
    val plannedEndpoints: List<String>
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.EN) titleEn else titleBm
    fun shortDesc(lang: AppLanguage): String = if (lang == AppLanguage.EN) shortDescEn else shortDescBm
}

object CategoryRegistry {

    const val ID_WEATHER_QUAKE = "weather_quake"
    const val ID_FLOOD_PPS = "flood_pps"
    const val ID_PRICES_COST = "prices_cost"
    const val ID_TRANSIT_GTFS = "transit_gtfs"
    const val ID_ECONOMY_FINANCE = "economy_finance"
    const val ID_VEHICLES_JPJ = "vehicles_jpj"
    const val ID_DEMOGRAPHY = "demography"
    const val ID_PUBLIC_SAFETY = "public_safety"
    const val ID_HEALTH_EDUCATION = "health_education"
    const val ID_ENVIRONMENT_UTILITIES = "environment_utilities"
    const val ID_SCIENCE_DIGITAL = "science_digital"

    val allModules: List<CategoryModule> = listOf(
        CategoryModule(
            id = ID_WEATHER_QUAKE,
            titleBm = "Cuaca & Gempa Bumi",
            titleEn = "Weather & Earthquakes",
            shortDescBm = "Ramalan 7 hari, amaran cuaca & gempa MET Malaysia",
            shortDescEn = "7-day forecast, weather & earthquake alerts (MET)",
            phaseTag = "MET",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATUS_ALERT,
            icon = Icons.Rounded.Cloud,
            accentColor = Color(0xFF0EA5E9),
            plannedEndpoints = listOf(
                "/weather/forecast",
                "/weather/warning",
                "/weather/warning/earthquake"
            )
        ),
        CategoryModule(
            id = ID_FLOOD_PPS,
            titleBm = "Banjir & PPS",
            titleEn = "Flood & PPS",
            shortDescBm = "PPS aktif & mangsa InfoBencana JKM, aliran sungai & paras air JPS",
            shortDescEn = "Live JKM relief centres (PPS), river flow forecast & JPS levels",
            phaseTag = "JKM • JPS • MET",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATUS_ALERT,
            icon = Icons.Rounded.Waves,
            accentColor = Color(0xFF0284C7),
            plannedEndpoints = listOf(
                "infobencanajkmv2.jkm.gov.my/api/pusat-buka.php",
                "flood-api.open-meteo.com/v1/flood",
                "publicinfobanjir.water.gov.my (Pautan Rasmi JPS)"
            )
        ),
        CategoryModule(
            id = ID_PRICES_COST,
            titleBm = "Harga & Kos Sara Hidup",
            titleEn = "Prices & Cost of Living",
            shortDescBm = "Harga minyak mingguan & barang runcit PriceCatcher",
            shortDescEn = "Weekly fuel prices & PriceCatcher grocery tracker",
            phaseTag = "MOF • KPDN",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.SEARCH_DIRECTORY,
            icon = Icons.Rounded.ShoppingCart,
            accentColor = Color(0xFFF59E0B),
            plannedEndpoints = listOf(
                "/data-catalogue?id=fuelprice",
                "storage.data.gov.my/pricecatcher (Rust Engine)"
            )
        ),
        CategoryModule(
            id = ID_TRANSIT_GTFS,
            titleBm = "Pengangkutan Awam GTFS",
            titleEn = "Public Transit GTFS",
            shortDescBm = "GPS bas & tren masa nyata KTMB, Prasarana & BAS.MY",
            shortDescEn = "Live GPS buses & trains for KTMB, Prasarana & BAS.MY",
            phaseTag = "GTFS",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.MAP_REALTIME,
            icon = Icons.Rounded.DirectionsBus,
            accentColor = Color(0xFF10B981),
            plannedEndpoints = listOf(
                "/gtfs-realtime/vehicle-position/ktmb",
                "/gtfs-realtime/vehicle-position/prasarana",
                "/gtfs-realtime/vehicle-position/mybas-*"
            )
        ),
        CategoryModule(
            id = ID_ECONOMY_FINANCE,
            titleBm = "Kewangan, Ekonomi & Buruh",
            titleEn = "Finance, Economy & Labour",
            shortDescBm = "Mata wang BNM, OPR, inflasi negeri, buruh & dividen KWSP",
            shortDescEn = "BNM FX, OPR, state inflation, labour & EPF dividend",
            phaseTag = "BNM • DOSM • KWSP",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATS_CHART,
            icon = Icons.Rounded.AccountBalance,
            accentColor = Color(0xFF6366F1),
            plannedEndpoints = listOf(
                "api.bnm.gov.my/public/exchange-rate & /opr",
                "/opendosm?id=cpi_core",
                "/opendosm?id=cpi_state_inflation",
                "/opendosm?id=lfs_month",
                "/data-catalogue?id=epf_dividend"
            )
        ),
        CategoryModule(
            id = ID_VEHICLES_JPJ,
            titleBm = "Pengangkutan & Kenderaan",
            titleEn = "Transport & Vehicles",
            shortDescBm = "Penumpang rel/bas, pendaftaran JPJ & trend bahan api/EV",
            shortDescEn = "Rail/bus ridership, JPJ registrations & fuel/EV trends",
            phaseTag = "JPJ • APAD",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.SEARCH_DIRECTORY,
            icon = Icons.Rounded.DirectionsCar,
            accentColor = Color(0xFFEC4899),
            plannedEndpoints = listOf(
                "/data-catalogue?id=ridership_headline",
                "/data-catalogue?id=registrations_type_fuel",
                "storage.data.gov.my/transportation/cars_YYYY.csv (Rust Engine)"
            )
        ),
        CategoryModule(
            id = ID_DEMOGRAPHY,
            titleBm = "Demografi & Isi Rumah",
            titleEn = "Demography & Households",
            shortDescBm = "Populasi daerah, kelahiran harian & pendapatan isi rumah",
            shortDescEn = "District population, daily births & household income",
            phaseTag = "DOSM",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATS_CHART,
            icon = Icons.Rounded.Groups,
            accentColor = Color(0xFF8B5CF6),
            plannedEndpoints = listOf(
                "/opendosm?id=population_district",
                "/opendosm?id=population_dun",
                "/opendosm?id=hies_district"
            )
        ),
        CategoryModule(
            id = ID_PUBLIC_SAFETY,
            titleBm = "Keselamatan Awam",
            titleEn = "Public Safety",
            shortDescBm = "Jenayah indeks PDRM, statistik dadah AADK & penjara",
            shortDescEn = "PDRM index crime, AADK drug & prison statistics",
            phaseTag = "PDRM • AADK • Penjara",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATS_CHART,
            icon = Icons.Rounded.Shield,
            accentColor = Color(0xFFEF4444),
            plannedEndpoints = listOf(
                "/data-catalogue?id=crime_district",
                "/data-catalogue?id=drug_addicts_drugtype",
                "/data-catalogue?id=prisoners_state",
                "/data-catalogue?id=prisoners_prison"
            )
        ),
        CategoryModule(
            id = ID_HEALTH_EDUCATION,
            titleBm = "Kesihatan & Pendidikan",
            titleEn = "Health & Education",
            shortDescBm = "Derma darah & fasiliti KKM, sekolah & enrolmen KPM",
            shortDescEn = "MOH blood donations & facilities, MOE schools & enrolment",
            phaseTag = "KKM • KPM",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATS_CHART,
            icon = Icons.Rounded.LocalHospital,
            accentColor = Color(0xFF14B8A6),
            plannedEndpoints = listOf(
                "storage.data.gov.my/healthcare/blood_donations_state.csv",
                "/data-catalogue?id=hospital_beds",
                "/data-catalogue?id=healthcare_staff",
                "/data-catalogue?id=schools_district",
                "/data-catalogue?id=enrolment_school_district"
            )
        ),
        CategoryModule(
            id = ID_ENVIRONMENT_UTILITIES,
            titleBm = "Alam Sekitar & Utiliti",
            titleEn = "Environment & Utilities",
            shortDescBm = "Penggunaan & pengeluaran air negeri, elektrik & kualiti udara",
            shortDescEn = "State water usage & production, electricity & air quality",
            phaseTag = "SPAN • DOSM • JAS",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.STATS_CHART,
            icon = Icons.Rounded.Eco,
            accentColor = Color(0xFF22C55E),
            plannedEndpoints = listOf(
                "/data-catalogue?id=water_consumption",
                "/data-catalogue?id=water_production",
                "/data-catalogue?id=electricity_consumption",
                "/data-catalogue?id=air_pollution"
            )
        ),
        CategoryModule(
            id = ID_SCIENCE_DIGITAL,
            titleBm = "Sains, Digital & Kamus",
            titleEn = "Science, Digital & Codes",
            shortDescBm = "Akses ICT isi rumah serta kamus kod MSIC & MCOICOP",
            shortDescEn = "Household ICT access & MSIC/MCOICOP lookup codes",
            phaseTag = "DOSM",
            status = CategoryStatus.ACTIVE,
            templateType = UiTemplateType.SEARCH_DIRECTORY,
            icon = Icons.Rounded.Memory,
            accentColor = Color(0xFF3B82F6),
            plannedEndpoints = listOf(
                "/opendosm?id=hh_access_internet",
                "/opendosm?id=icths_internet_device",
                "/opendosm?id=icths_mobile_sex",
                "/data-catalogue?id=msic",
                "/data-catalogue?id=mcoicop"
            )
        )
    )

    fun findById(id: String): CategoryModule? = allModules.firstOrNull { it.id == id }
}
