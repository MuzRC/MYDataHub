package com.muzrc.mydatahub.data.economy

import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class CurrencyRateItem(
    val code: String,
    val unit: Int,
    val buyingRate: Double?,
    val sellingRate: Double?,
    val middleRate: Double,
    val date: String
)

data class FxHistoryPoint(
    val date: String,
    val ratePerOne: Double
)

data class CurrencyMeta(
    val code: String,
    val flag: String,
    val symbol: String,
    val nameBm: String,
    val nameEn: String
) {
    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.EN) nameEn else nameBm
}

object CurrencyCatalog {

    private val entriesMap: Map<String, CurrencyMeta> = listOf(
        CurrencyMeta("USD", "\uD83C\uDDFA\uD83C\uDDF8", "$", "Dolar Amerika Syarikat", "US Dollar"),
        CurrencyMeta("SGD", "\uD83C\uDDF8\uD83C\uDDEC", "S$", "Dolar Singapura", "Singapore Dollar"),
        CurrencyMeta("GBP", "\uD83C\uDDEC\uD83C\uDDE7", "£", "Paun Sterling UK", "British Pound"),
        CurrencyMeta("EUR", "\uD83C\uDDEA\uD83C\uDDFA", "€", "Euro", "Euro"),
        CurrencyMeta("JPY", "\uD83C\uDDEF\uD83C\uDDF5", "¥", "Yen Jepun", "Japanese Yen"),
        CurrencyMeta("AUD", "\uD83C\uDDE6\uD83C\uDDFA", "A$", "Dolar Australia", "Australian Dollar"),
        CurrencyMeta("CNY", "\uD83C\uDDE8\uD83C\uDDF3", "¥", "Yuan China", "Chinese Yuan"),
        CurrencyMeta("RMB", "\uD83C\uDDE8\uD83C\uDDF3", "¥", "Yuan China", "Chinese Yuan"),
        CurrencyMeta("THB", "\uD83C\uDDF9\uD83C\uDDED", "฿", "Baht Thailand", "Thai Baht"),
        CurrencyMeta("IDR", "\uD83C\uDDEE\uD83C\uDDE9", "Rp", "Rupiah Indonesia", "Indonesian Rupiah"),
        CurrencyMeta("BND", "\uD83C\uDDE7\uD83C\uDDF3", "B$", "Dolar Brunei", "Brunei Dollar"),
        CurrencyMeta("SAR", "\uD83C\uDDF8\uD83C\uDDE6", "﷼", "Riyal Arab Saudi", "Saudi Riyal"),
        CurrencyMeta("KRW", "\uD83C\uDDF0\uD83C\uDDF7", "₩", "Won Korea Selatan", "South Korean Won"),
        CurrencyMeta("HKD", "\uD83C\uDDED\uD83C\uDDF0", "HK$", "Dolar Hong Kong", "Hong Kong Dollar"),
        CurrencyMeta("CAD", "\uD83C\uDDE8\uD83C\uDDE6", "C$", "Dolar Kanada", "Canadian Dollar"),
        CurrencyMeta("CHF", "\uD83C\uDDE8\uD83C\uDDED", "Fr", "Franc Switzerland", "Swiss Franc"),
        CurrencyMeta("NZD", "\uD83C\uDDF3\uD83C\uDDFF", "NZ$", "Dolar New Zealand", "New Zealand Dollar"),
        CurrencyMeta("INR", "\uD83C\uDDEE\uD83C\uDDF3", "₹", "Rupee India", "Indian Rupee"),
        CurrencyMeta("PHP", "\uD83C\uDDF5\uD83C\uDDED", "₱", "Peso Filipina", "Philippine Peso"),
        CurrencyMeta("VND", "\uD83C\uDDFB\uD83C\uDDF3", "₫", "Dong Vietnam", "Vietnamese Dong"),
        CurrencyMeta("AED", "\uD83C\uDDE6\uD83C\uDDEA", "AED", "Dirham UAE", "UAE Dirham"),
        CurrencyMeta("TWD", "\uD83C\uDDF9\uD83C\uDDFC", "NT$", "Dolar Taiwan", "New Taiwan Dollar"),
        CurrencyMeta("EGP", "\uD83C\uDDEA\uD83C\uDDEC", "E£", "Paun Mesir", "Egyptian Pound"),
        CurrencyMeta("KHR", "\uD83C\uDDF0\uD83C\uDDED", "៛", "Riel Kemboja", "Cambodian Riel"),
        CurrencyMeta("MMK", "\uD83C\uDDF2\uD83C\uDDF2", "K", "Kyat Myanmar", "Myanmar Kyat"),
        CurrencyMeta("NPR", "\uD83C\uDDF3\uD83C\uDDF5", "Rs", "Rupee Nepal", "Nepalese Rupee"),
        CurrencyMeta("PKR", "\uD83C\uDDF5\uD83C\uDDF0", "Rs", "Rupee Pakistan", "Pakistani Rupee"),
        CurrencyMeta("XDR", "", "SDR", "Hak Pengeluaran Khas (IMF)", "IMF Special Drawing Rights"),
        CurrencyMeta("SDR", "", "SDR", "Hak Pengeluaran Khas (IMF)", "IMF Special Drawing Rights")
    ).associateBy { it.code }

    fun find(code: String): CurrencyMeta {
        val norm = code.trim().uppercase()
        return entriesMap[norm] ?: CurrencyMeta(
            code = norm,
            flag = "",
            symbol = norm,
            nameBm = norm,
            nameEn = norm
        )
    }
}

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
    val fxHistoryByCode: Map<String, List<FxHistoryPoint>> = emptyMap(),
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
    fun fxHistoryFor(code: String, unit: Int): List<Pair<String, Double>> {
        val norm = code.trim().uppercase()
        val series = fxHistoryByCode[norm]
            ?: when (norm) {
                "RMB" -> fxHistoryByCode["CNY"]
                "CNY" -> fxHistoryByCode["RMB"]
                "SDR" -> fxHistoryByCode["XDR"]
                else -> null
            }
            ?: emptyList()
        val mult = unit.coerceAtLeast(1).toDouble()
        return series.map { it.date to (it.ratePerOne * mult) }
    }

    fun hasFxHistory(code: String): Boolean = fxHistoryFor(code, 1).size >= 2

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
