package com.muzrc.mydatahub.data.fuel

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class FuelPriceRecord(
    val date: String,
    val ron95: Double?,
    val ron97: Double?,
    val dieselPeninsular: Double?,
    val dieselEastMsia: Double?,
    val ron95Budi95: Double? = null,
    val ron95Skps: Double? = null,
    val dieselBudi: Double? = null,
    val dieselSkds: Double? = null
)

data class FuelDelta(
    val ron95Delta: Double?,
    val ron97Delta: Double?,
    val dieselPeninsularDelta: Double?,
    val dieselEastMsiaDelta: Double?,
    val ron95Budi95Delta: Double? = null,
    val dieselBudiDelta: Double? = null
)

data class FuelPriceBundle(
    val latest: FuelPriceRecord?,
    val weeklyDelta: FuelDelta,
    val historyAscending: List<FuelPriceRecord>,
    val status: DataFeedStatus
)
