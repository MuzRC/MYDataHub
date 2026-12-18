package com.muzrc.mydatahub.data.transit

import com.muzrc.mydatahub.ui.components.DataFeedStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class TransitAgencyOption(
    val id: String,
    val displayName: String,
    val regionLabel: String,
    val endpointPath: String
)

@Serializable
data class GtfsVehicleRecord(
    @SerialName("entity_id") val entityId: String = "",
    @SerialName("vehicle_id") val vehicleId: String = "",
    val label: String = "",
    @SerialName("license_plate") val licensePlate: String = "",
    @SerialName("route_id") val routeId: String = "",
    @SerialName("trip_id") val tripId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val bearing: Float = 0f,
    @SerialName("speed_kmh") val speedKmh: Float = 0f,
    val timestamp: Long = 0L,
    val status: String = "IN_TRANSIT",
    @SerialName("stop_id") val stopId: String = "",
    @SerialName("distance_km") val distanceKm: Double = 0.0
)

@Serializable
data class GtfsDecodedPayload(
    val ok: Boolean = false,
    val error: String = "",
    @SerialName("feed_timestamp") val feedTimestamp: Long = 0L,
    @SerialName("total_vehicles") val totalVehicles: Int = 0,
    val vehicles: List<GtfsVehicleRecord> = emptyList()
)

data class TransitFeedBundle(
    val agency: TransitAgencyOption,
    val feedTimestampSec: Long,
    val vehicles: List<GtfsVehicleRecord>,
    val status: DataFeedStatus
)
