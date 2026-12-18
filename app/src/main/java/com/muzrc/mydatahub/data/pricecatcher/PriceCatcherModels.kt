package com.muzrc.mydatahub.data.pricecatcher

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PriceCatcherIndexMeta(
    val ok: Boolean = false,
    val error: String = "",
    val state: String = "",
    @SerialName("latest_date") val latestDate: String = "",
    @SerialName("total_items") val totalItems: Int = 0,
    @SerialName("total_premises") val totalPremises: Int = 0,
    @SerialName("total_quotes") val totalQuotes: Int = 0,
    val categories: List<String> = emptyList(),
    val districts: List<String> = emptyList()
)

@Serializable
data class PriceCatcherItemSummary(
    @SerialName("item_code") val itemCode: String = "",
    @SerialName("item_name") val itemName: String = "",
    val unit: String = "",
    @SerialName("item_group") val itemGroup: String = "",
    @SerialName("item_category") val itemCategory: String = "",
    @SerialName("min_price") val minPrice: Double = 0.0,
    @SerialName("max_price") val maxPrice: Double = 0.0,
    @SerialName("avg_price") val avgPrice: Double = 0.0,
    @SerialName("store_count") val storeCount: Int = 0,
    @SerialName("cheapest_premise") val cheapestPremise: String = "",
    @SerialName("cheapest_district") val cheapestDistrict: String = "",
    @SerialName("latest_date") val latestDate: String = ""
)

@Serializable
data class PriceCatcherStoreQuote(
    @SerialName("premise_code") val premiseCode: String = "",
    @SerialName("premise_name") val premiseName: String = "",
    val address: String = "",
    @SerialName("premise_type") val premiseType: String = "",
    val state: String = "",
    val district: String = "",
    val price: Double = 0.0,
    val date: String = ""
)

enum class PriceCatcherSortMode(val rustKey: String) {
    NAME("name"),
    CHEAPEST("cheapest"),
    MOST_STORES("most_stores")
}

sealed interface PriceCatcherSyncState {
    data object Idle : PriceCatcherSyncState
    data class Downloading(
        val stepLabel: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : PriceCatcherSyncState
    data class IndexingRust(val stateName: String) : PriceCatcherSyncState
    data class Ready(
        val meta: PriceCatcherIndexMeta,
        val indexFilePath: String,
        val sourceMonthTag: String
    ) : PriceCatcherSyncState
    data class Error(val message: String) : PriceCatcherSyncState
}
