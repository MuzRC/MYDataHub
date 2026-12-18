package com.muzrc.mydatahub.data.fuel

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class FuelPriceRecord(
    val date: String,
    val ron95: Double?,
    val ron97: Double?,
    val dieselPeninsular: Double?,
    val dieselEastMsia: Double?
)

data class FuelDelta(
    val ron95Delta: Double?,
    val ron97Delta: Double?,
    val dieselPeninsularDelta: Double?,
    val dieselEastMsiaDelta: Double?
)

data class FuelPriceBundle(
    val latest: FuelPriceRecord?,
    val weeklyDelta: FuelDelta,
    val historyAscending: List<FuelPriceRecord>,
    val status: DataFeedStatus
)
