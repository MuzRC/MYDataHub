package com.muzrc.mydatahub.data.digital

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class IctIndicatorStat(
    val indicatorKey: String,
    val percentage: Double,
    val year: String
)

data class DigitalAccessBundle(
    val latestYear: String,
    val internetAccessPct: Double?,
    val mobilePhonePct: Double?,
    val computerAccessPct: Double?,
    val broadbandPct: Double?,
    val indicators: List<IctIndicatorStat>,
    val status: DataFeedStatus,
    val urbanInternetPct: Double? = null,
    val ruralInternetPct: Double? = null
)

enum class LookupCodeType(val id: String) {
    MSIC("msic"),
    MCOICOP("mcoicop")
}

data class LookupCodeEntry(
    val code: String,
    val titleBm: String,
    val titleEn: String,
    val groupLabel: String,
    val type: LookupCodeType
)

data class LookupDictionaryBundle(
    val type: LookupCodeType,
    val entries: List<LookupCodeEntry>,
    val fromBuiltInReference: Boolean,
    val status: DataFeedStatus
)
