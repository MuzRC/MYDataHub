package com.muzrc.mydatahub.data.economy

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class CurrencyRateItem(
    val code: String,
    val unit: Int,
    val buyingRate: Double?,
    val sellingRate: Double?,
    val middleRate: Double,
    val date: String
)

data class OprInfo(
    val ratePercent: Double,
    val effectiveDate: String,
    val changeBps: Double?
)

data class CpiPoint(
    val date: String,
    val indexValue: Double
)

data class LabourPoint(
    val date: String,
    val unemploymentRate: Double?,
    val participationRate: Double?,
    val employedThousands: Double?,
    val unemployedThousands: Double?
)

data class EconomyBundle(
    val currencies: List<CurrencyRateItem>,
    val fxDate: String,
    val opr: OprInfo?,
    val cpiSeriesAscending: List<CpiPoint>,
    val cpiYoYPercent: Double?,
    val labourSeriesAscending: List<LabourPoint>,
    val status: DataFeedStatus
)
