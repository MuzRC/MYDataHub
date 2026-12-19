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

data class StateInflationPoint(
    val date: String,
    val state: String,
    val yoyPercent: Double?,
    val momPercent: Double?
)

data class EpfDividendPoint(
    val year: String,
    val date: String,
    val conventionalPercent: Double,
    val shariahPercent: Double?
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
    val stateInflationLatestDate: String = "",
    val stateInflationLatestByState: List<StateInflationPoint> = emptyList(),
    val stateInflationAllAscending: List<StateInflationPoint> = emptyList(),
    val epfDividendsAscending: List<EpfDividendPoint> = emptyList(),
    val labourSeriesAscending: List<LabourPoint>,
    val status: DataFeedStatus
) {
    fun latestInflationForState(selectedState: String): StateInflationPoint? {
        val target = normalizeStateKey(selectedState)
        if (target.isBlank()) return null
        return stateInflationLatestByState.firstOrNull { normalizeStateKey(it.state) == target }
    }

    fun inflationHistoryForState(selectedState: String): List<StateInflationPoint> {
        val target = normalizeStateKey(selectedState)
        if (target.isBlank()) return emptyList()
        return stateInflationAllAscending
            .filter { normalizeStateKey(it.state) == target }
            .distinctBy { it.date }
            .sortedBy { it.date }
    }

    companion object {
        fun normalizeStateKey(raw: String): String {
            return raw.trim()
                .lowercase()
                .replace("wilayah persekutuan", "")
                .replace("w.p.", "")
                .replace("wp ", "")
                .replace("p. pinang", "pulau pinang")
                .replace("penang", "pulau pinang")
                .replace("n. sembilan", "negeri sembilan")
                .replace("malacca", "melaka")
                .filter { it.isLetterOrDigit() }
        }
    }
}
