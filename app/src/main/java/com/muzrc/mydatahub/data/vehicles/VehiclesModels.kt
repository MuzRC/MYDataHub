package com.muzrc.mydatahub.data.vehicles

import com.muzrc.mydatahub.ui.components.DataFeedStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class RidershipDayRecord(
    val date: String,
    val railLrtKj: Long,
    val railLrtAmpang: Long,
    val railMrtKajang: Long,
    val railMrtPutrajaya: Long,
    val railMonorail: Long,
    val railKomuter: Long,
    val railEts: Long,
    val busRapidKl: Long,
    val totalRail: Long,
    val totalBus: Long
)

data class RidershipBundle(
    val latest: RidershipDayRecord?,
    val historyAscending: List<RidershipDayRecord>,
    val status: DataFeedStatus
)

@Serializable
data class RankedVehicleCount(
    val name: String = "",
    val count: Int = 0,
    @SerialName("share_pct") val sharePct: Double = 0.0
)

@Serializable
data class VehicleModelStat(
    val maker: String = "",
    val model: String = "",
    @SerialName("primary_fuel") val primaryFuel: String = "",
    val count: Int = 0,
    @SerialName("share_pct") val sharePct: Double = 0.0
)

@Serializable
data class VehiclesSummaryData(
    val ok: Boolean = false,
    val error: String = "",
    @SerialName("year_tag") val yearTag: String = "",
    @SerialName("state_filter") val stateFilter: String = "",
    @SerialName("latest_date") val latestDate: String = "",
    @SerialName("total_registrations") val totalRegistrations: Int = 0,
    @SerialName("ev_count") val evCount: Int = 0,
    @SerialName("hybrid_count") val hybridCount: Int = 0,
    @SerialName("top_makers") val topMakers: List<RankedVehicleCount> = emptyList(),
    @SerialName("top_models") val topModels: List<VehicleModelStat> = emptyList(),
    @SerialName("fuel_breakdown") val fuelBreakdown: List<RankedVehicleCount> = emptyList(),
    @SerialName("type_breakdown") val typeBreakdown: List<RankedVehicleCount> = emptyList(),
    @SerialName("state_breakdown") val stateBreakdown: List<RankedVehicleCount> = emptyList()
)

sealed interface JpjSyncState {
    data object Idle : JpjSyncState
    data class Downloading(
        val yearTag: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : JpjSyncState
    data class IndexingRust(val scopeLabel: String) : JpjSyncState
    data class Ready(
        val summary: VehiclesSummaryData,
        val indexFilePath: String
    ) : JpjSyncState
    data class Error(val message: String) : JpjSyncState
}
