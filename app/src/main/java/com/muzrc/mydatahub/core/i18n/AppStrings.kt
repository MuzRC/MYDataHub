package com.muzrc.mydatahub.core.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.muzrc.mydatahub.core.preferences.AppLanguage

@Immutable
interface AppStrings {
    val appName: String
    val appTagline: String
    // Bottom Navigation
    val navHome: String
    val navCategories: String
    val navWatchlist: String
    val navSettings: String
    val navInfo: String
    // Dashboard
    val activeLocationLabel: String
    val changeLocation: String
    val coreStatusTitle: String
    val rustEngineActive: String
    val rustEngineFallback: String
    val quickCategoriesTitle: String
    val phase0NoticeTitle: String
    val phase0NoticeBody: String
    val updateBannerTitle: String
    val updateBannerAction: String
    val dashboardRefreshBtn: String
    val dashboardWeatherCardTitle: String
    val dashboardFuelCardTitle: String
    val dashboardAlertActive: String
    val dashboardViewAll: String
    // Categories Hub
    val allCategoriesTitle: String
    val searchCategoryHint: String
    val statusActive: String
    val statusPhase1Next: String
    val statusComingSoon: String
    val templateLabel: String
    val plannedPhaseLabel: String
    val plannedEndpointsLabel: String
    val pinCategorySample: String
    val unpinCategorySample: String
    val templatePreviewTitle: String
    val templatePreviewHint: String
    // Watchlist (Pantau)
    val watchlistTitle: String
    val watchlistEmptyTitle: String
    val watchlistEmptyBody: String
    val removePin: String
    // Settings
    val settingsTitle: String
    val sectionLocation: String
    val stateLabel: String
    val districtLabel: String
    val sectionAppearance: String
    val languageLabel: String
    val themeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val sectionStorage: String
    val cacheSizeLabel: String
    val clearCacheBtn: String
    val clearApiCacheOnlyBtn: String
    val clearAllStorageBtn: String
    val cacheClearedMsg: String
    val apiCacheClearedMsg: String
    val sectionUpdate: String
    val currentVersionLabel: String
    val checkUpdateBtn: String
    val checkingUpdate: String
    val upToDateMsg: String
    val updateAvailableTitle: String
    val downloadAndInstallBtn: String
    val downloadingTitle: String
    val screenOffSafeHint: String
    val verifyingApkMsg: String
    val readyToInstallMsg: String
    val installNowBtn: String
    val grantInstallPermissionBtn: String
    val installPermissionHint: String
    val cancelDownloadBtn: String
    val updateErrorPrefix: String
    val sectionAbout: String
    val attributionBody: String
    // Data Status Banner
    val dataLoading: String
    val dataCachedPrefix: String
    val dataRateLimitedCache: String
    val dataErrorRetry: String
    val closeBtn: String
    val selectLocationTitle: String
    // Hybrid Current Location (Auto + Manual Fallback)
    val locationModeAutoBadge: String
    val locationModeManualBadge: String
    val locationAutoToggleTitle: String
    val locationAutoToggleSub: String
    val locationDetectNowBtn: String
    val locationDetectingMsg: String
    val locationDetectedFormat: String
    val locationPermissionDeniedMsg: String
    val locationDisabledMsg: String
    val locationOutsideMsiaMsg: String
    val locationUnavailableMsg: String
    val locationManualHint: String
    // Phase 1: Weather & Earthquakes
    val weatherTabForecast: String
    val weatherTabAlerts: String
    val weatherTabQuakes: String
    val weatherSearchHint: String
    val weatherSearchBtn: String
    val weatherResetLocationBtn: String
    val weatherTodayTitle: String
    val weatherMorning: String
    val weatherAfternoon: String
    val weatherNight: String
    val weatherTempRange: String
    val weatherSevenDayTitle: String
    val weatherNoForecast: String
    val weatherNoWarningsTitle: String
    val weatherNoWarningsBody: String
    val weatherIssuedLabel: String
    val weatherValidLabel: String
    val weatherNoQuakes: String
    val quakeDepthLabel: String
    val quakeDistanceFromYou: String
    val quakeRustComputedTag: String
    val pinDistrictBtn: String
    val unpinDistrictBtn: String
    // Phase 1 Fix: Structured Weather Warnings
    val warningAffectsYourState: String
    val warningAffectsYourDistrict: String
    val warningAffectedAreasLabel: String
    val warningSafetyAdviceLabel: String
    val warningShowFullBtn: String
    val warningHideDetailsBtn: String
    val warningMoreAreasFormat: String
    val warningMarkReadBtn: String
    val warningMarkAllReadBtn: String
    val warningReadBadge: String
    // Phase 1: Fuel Prices
    val fuelScreenTitle: String
    val fuelEffectiveDateLabel: String
    val fuelRon95Label: String
    val fuelRon97Label: String
    val fuelDieselPeninsularLabel: String
    val fuelDieselEastMsiaLabel: String
    val fuelSubsidizedTitle: String
    val fuelMarketPriceTitle: String
    val fuelRon95BudiLabel: String
    val fuelDieselBudiLabel: String
    val fuelUnchanged: String
    val fuelPerLitre: String
    val fuelTrendChartTitle: String
    val fuelRange3M: String
    val fuelRange6M: String
    val fuelRange1Y: String
    val fuelHistoryTitle: String
    val fuelNoData: String
    val priceCatcherPhase2Title: String
    val priceCatcherPhase2Body: String
    // Phase 1.5: Auto-Sync, Notification Bar & Floating Update Banner
    val sectionAutoSyncNotif: String
    val autoSyncToggleTitle: String
    val autoSyncToggleSub: String
    val syncIntervalLabel: String
    val notifyWarningsTitle: String
    val notifyWarningsScopeLabel: String
    val notifyScopeMyState: String
    val notifyScopeMyDistrict: String
    val notifyScopeAllMsia: String
    val notifyQuakesTitle: String
    val notifyFloodPpsTitle: String
    val notifyFloodPpsScopeLabel: String
    val notifyDataUpdatesTitle: String
    val notifyAppUpdatesTitle: String
    val notifPermissionNeeded: String
    val grantNotifPermissionBtn: String
    val testNotificationBtn: String
    val testNotificationSentMsg: String
    val floatingUpdateTitle: String
    val floatingDownloadNowBtn: String
    val floatingLaterBtn: String
    // Phase 2: PriceCatcher (Rust Fast Index & Store Comparison)
    val pricesTabFuel: String
    val pricesTabPriceCatcher: String
    val pcTitle: String
    val pcSubtitle: String
    val pcDownloadStartBtn: String
    val pcRedownloadBtn: String
    val pcDownloadingLabel: String
    val pcIndexingRustLabel: String
    val pcReadySummaryFormat: String
    val pcSearchHint: String
    val pcAllDistricts: String
    val pcAllCategories: String
    val pcSortName: String
    val pcSortCheapest: String
    val pcSortMostStores: String
    val pcCheapestBadge: String
    val pcAvgPriceLabel: String
    val pcPriceRangeLabel: String
    val pcStoresCountFormat: String
    val pcNoResults: String
    val pcCompareStoresTitle: String
    val pcCheapestAtLabel: String
    val pcPinItemBtn: String
    val pcUnpinItemBtn: String
    val pcDataSourceNote: String
    val pcStorageUsageLabel: String
    val pcDashboardCardTitle: String
    val pcDashboardCardHint: String
    // Phase 3: Transit GTFS Realtime, Economy & JPJ Vehicles
    val transitTitle: String
    val transitSearchHint: String
    val transitActiveCountFormat: String
    val transitNoVehicles: String
    val transitOpenMapBtn: String
    val transitSpeedFormat: String
    val transitRouteLabel: String
    val transitRadarTitle: String
    val transitProtobufTag: String
    val econTitle: String
    val econTabFx: String
    val econTabInflation: String
    val econTabLabour: String
    val econTabEpf: String
    val econOprTitle: String
    val econConverterTitle: String
    val econAmountMyrHint: String
    val econBuySellFormat: String
    val econFxTrendTitle: String
    val econFxRange30D: String
    val econFxRange90D: String
    val econFxTapCardHint: String
    val econFxSelectedChartTag: String
    val econFxNoHistory: String
    val econFxPeriodChangeLabel: String
    val econCpiLatestLabel: String
    val econCpiYoYLabel: String
    val econCpiChartTitle: String
    val econStateInflationTitle: String
    val econYourStateInflationLabel: String
    val econInflationMomLabel: String
    val econStateTrendChartTitle: String
    val econAllStatesInflationTitle: String
    val econEpfConventionalLabel: String
    val econEpfShariahLabel: String
    val econEpfChartTitle: String
    val econEpfHistoryTitle: String
    val econEpfNoShariahLabel: String
    val econUnemploymentLabel: String
    val econParticipationLabel: String
    val econEmployedLabel: String
    val econLabourChartTitle: String
    val econNoData: String
    // Economy Plain-Language Guides (All 4 Tabs)
    val econGuideTitle: String
    val econGuideTapHint: String
    val econFxGuideOprTitle: String
    val econFxGuideOprBody: String
    val econFxGuideRateTitle: String
    val econFxGuideRateBody: String
    val econFxGuideColorTitle: String
    val econFxGuideColorBody: String
    val econCpiGuideDiffTitle: String
    val econCpiGuideDiffBody: String
    val econCpiGuideIndexTitle: String
    val econCpiGuideIndexBody: String
    val econCpiGuideYoyMomTitle: String
    val econCpiGuideYoyMomBody: String
    val econLabourGuideUnempTitle: String
    val econLabourGuideUnempBody: String
    val econLabourGuideLfprTitle: String
    val econLabourGuideLfprBody: String
    val econLabourGuideEmpTitle: String
    val econLabourGuideEmpBody: String
    val econEpfGuideConvTitle: String
    val econEpfGuideConvBody: String
    val econEpfGuideShariahTitle: String
    val econEpfGuideShariahBody: String
    val econEpfGuideRateTitle: String
    val econEpfGuideRateBody: String
    val vehTitle: String
    val vehTabRidership: String
    val vehTabJpj: String
    val vehTabFuelTrend: String
    val vehTotalRailLabel: String
    val vehTotalBusLabel: String
    val vehRidershipChartTitle: String
    val vehRidershipBreakdownTitle: String
    val vehJpjIntroTitle: String
    val vehJpjIntroSub: String
    val vehJpjDownloadBtn: String
    val vehJpjScopeMalaysia: String
    val vehJpjTotalRegLabel: String
    val vehJpjEvHybridLabel: String
    val vehJpjTopMakersTitle: String
    val vehJpjFuelTitle: String
    val vehJpjSearchModelHint: String
    val vehJpjStorageLabel: String
    val vehRegMonthlyTotalLabel: String
    val vehRegEvHybridShareLabel: String
    val vehRegTrendChartTitle: String
    val vehRegEvTrendChartTitle: String
    val vehRegFuelBreakdownTitle: String
    val vehRegTypeBreakdownTitle: String
    val vehRegNoData: String
    // Phase 4: Demography, Public Safety & Health/Education
    val demoTitle: String
    val demoTabPop: String
    val demoTabHousehold: String
    val demoTabBirths: String
    val demoStatePopLabel: String
    val demoDistrictPopLabel: String
    val demoPopTrendTitle: String
    val demoDistrictRankingTitle: String
    val demoIncomeMedianLabel: String
    val demoIncomeMeanLabel: String
    val demoExpenditureLabel: String
    val demoGiniPovertyLabel: String
    val demoDailyBirthsTitle: String
    val demoLatestBirthsLabel: String
    val demoAvgBirthsLabel: String
    val demoNoData: String
    val demoPerMonthLabel: String
    val demoPovertyPrefix: String
    // Demography Source & Methodology Guides (All 3 Tabs)
    val demoGuideTitle: String
    val demoGuideTapHint: String
    val demoHiesBannerSourceNote: String
    val demoPopGuideSourceTitle: String
    val demoPopGuideSourceBody: String
    val demoPopGuideMethodTitle: String
    val demoPopGuideMethodBody: String
    val demoPopGuideUnitTitle: String
    val demoPopGuideUnitBody: String
    val demoHiesGuideSourceTitle: String
    val demoHiesGuideSourceBody: String
    val demoHiesGuideHowTitle: String
    val demoHiesGuideHowBody: String
    val demoHiesGuideMedianMeanTitle: String
    val demoHiesGuideMedianMeanBody: String
    val demoHiesGuideExpTitle: String
    val demoHiesGuideExpBody: String
    val demoHiesGuideGiniPovTitle: String
    val demoHiesGuideGiniPovBody: String
    val demoBirthsGuideSourceTitle: String
    val demoBirthsGuideSourceBody: String
    val demoBirthsGuideMethodTitle: String
    val demoBirthsGuideMethodBody: String
    val demoBirthsGuideLagTitle: String
    val demoBirthsGuideLagBody: String
    val safetyTitle: String
    val safetyTabOverview: String
    val safetyTabDistricts: String
    val safetyTotalCrimesLabel: String
    val safetyAssaultLabel: String
    val safetyPropertyLabel: String
    val safetyTrendChartTitle: String
    val safetyTypeBreakdownTitle: String
    val safetyDistrictRankingTitle: String
    val safetyNoData: String
    val safetyTabAadkPrison: String
    val safetyPdrmYearNoticeFormat: String
    val safetyChipAadk: String
    val safetyChipPrison: String
    val safetyAadkBannerNote: String
    val safetyAadkStateTotalLabel: String
    val safetyAadkMalaysiaTotalLabel: String
    val safetyAadkTrendTitle: String
    val safetyAadkCategoryTitle: String
    val safetyAadkStateRankingTitle: String
    val safetyAadkNoData: String
    val safetyPrisonAgencyName: String
    val safetyPrisonBannerNote: String
    val safetyPrisonStateTotalLabel: String
    val safetyPrisonMalaysiaTotalLabel: String
    val safetyPrisonMaleLabel: String
    val safetyPrisonFemaleLabel: String
    val safetyPrisonTrendTitle: String
    val safetyPrisonFacilitiesTitle: String
    val safetyPrisonStateRankingTitle: String
    val safetyPrisonNoData: String
    // Public Safety Source & Methodology Guides
    val safetyGuideTitle: String
    val safetyGuideTapHint: String
    val safetyPdrmGuideSourceTitle: String
    val safetyPdrmGuideSourceBody: String
    val safetyPdrmGuideIndexTitle: String
    val safetyPdrmGuideIndexBody: String
    val safetyPdrmGuideSplitTitle: String
    val safetyPdrmGuideSplitBody: String
    val safetyPdrmGuideIpdTitle: String
    val safetyPdrmGuideIpdBody: String
    val safetyAadkGuideSourceTitle: String
    val safetyAadkGuideSourceBody: String
    val safetyAadkGuideAtsTitle: String
    val safetyAadkGuideAtsBody: String
    val safetyAadkGuideCountTitle: String
    val safetyAadkGuideCountBody: String
    val safetyPrisonGuideSourceTitle: String
    val safetyPrisonGuideSourceBody: String
    val safetyPrisonGuideMethodTitle: String
    val safetyPrisonGuideMethodBody: String
    val socialTitle: String
    val socialTabHealth: String
    val socialTabEducation: String
    val healthDailyDonationsLabel: String
    val healthLast30DaysLabel: String
    val healthDonationChartTitle: String
    val healthFacilitiesTitle: String
    val healthNoData: String
    val eduTotalSchoolsLabel: String
    val eduTotalStudentsLabel: String
    val eduPrimarySecondaryFormat: String
    val eduDistrictListTitle: String
    val eduNoData: String
    val healthBannerNote: String
    val healthBedsTitle: String
    val healthStaffTitle: String
    val healthNationalFallbackTag: String
    val eduBannerNote: String
    val eduStudentSplitFormat: String
    // Health & Education Source & Methodology Guides
    val socialGuideTitle: String
    val socialGuideTapHint: String
    val healthGuideBloodTitle: String
    val healthGuideBloodBody: String
    val healthGuideBedsStaffTitle: String
    val healthGuideBedsStaffBody: String
    val healthGuideFreqTitle: String
    val healthGuideFreqBody: String
    val eduGuideSourceTitle: String
    val eduGuideSourceBody: String
    val eduGuideScopeTitle: String
    val eduGuideScopeBody: String
    val eduGuidePpdTitle: String
    val eduGuidePpdBody: String
    // Phase 5: Environment & Utilities + Science, Digital & Lookup Codes
    val envTitle: String
    val envTabWater: String
    val envTabEnergyAir: String
    val envWaterConsLabel: String
    val envWaterProdLabel: String
    val envDomesticNonDomFormat: String
    val envWaterTrendTitle: String
    val envWaterRankingTitle: String
    val envWaterNoData: String
    val envElecTotalLabel: String
    val envElecTrendTitle: String
    val envElecSectorTitle: String
    val envAirPollutantsTitle: String
    val envEnergyNoData: String
    val envWaterBannerNote: String
    val envEnergyBannerNote: String
    val envEnergyAgencyTitle: String
    // Environment & Utilities Source & Methodology Guides
    val envGuideTitle: String
    val envGuideTapHint: String
    val envWaterGuideSourceTitle: String
    val envWaterGuideSourceBody: String
    val envWaterGuideMldTitle: String
    val envWaterGuideMldBody: String
    val envWaterGuideProdConsTitle: String
    val envWaterGuideProdConsBody: String
    val envWaterGuideSectorTitle: String
    val envWaterGuideSectorBody: String
    val envEnergyGuideSourceTitle: String
    val envEnergyGuideSourceBody: String
    val envEnergyGuideGwhTitle: String
    val envEnergyGuideGwhBody: String
    val envAirGuideDiffTitle: String
    val envAirGuideDiffBody: String
    val digTitle: String
    val digTabIct: String
    val digTabCodes: String
    val digInternetLabel: String
    val digMobileLabel: String
    val digComputerLabel: String
    val digBroadbandLabel: String
    val digIndicatorsTitle: String
    val digNoData: String
    val digCodeSearchHint: String
    val digMsicLabel: String
    val digMcoicopLabel: String
    val digBuiltInRefBadge: String
    val digNoCodesFound: String
    // Dedicated Module: Flood & PPS (InfoBencana JKM v2 + Open-Meteo Flood + JPS)
    val floodTitle: String
    val floodTabPps: String
    val floodTabRiverJps: String
    val floodPpsBannerNote: String
    val floodRiverBannerNote: String
    val floodStatePpsLabel: String
    val floodMalaysiaPpsLabel: String
    val floodVictimsFamiliesFormat: String
    val floodFilterMyState: String
    val floodFilterAllStates: String
    val floodFilterFloodOnly: String
    val floodFilterAllDisasters: String
    val floodSearchPpsHint: String
    val floodNoPpsStateTitle: String
    val floodNoPpsStateBody: String
    val floodNoPpsMalaysiaTitle: String
    val floodNoPpsMalaysiaBody: String
    val floodNoPpsMatchFilter: String
    val floodStateBreakdownTitle: String
    val floodActivePpsListTitle: String
    val floodCapacityLabel: String
    val floodOpenMapBtn: String
    val floodDistanceFormat: String
    val floodMetRainAlertTitle: String
    val floodViewMetAlertsBtn: String
    val floodRiverTodayLabel: String
    val floodRiverPeakLabel: String
    val floodRiverChartTitle: String
    val floodRiverDailyListTitle: String
    val floodRiverTrendRising: String
    val floodRiverTrendFalling: String
    val floodRiverTrendStable: String
    val floodRiverNoData: String
    val floodOfficialPortalsTitle: String
    val floodOpenJpsWaterBtn: String
    val floodOpenJpsWaterSubFormat: String
    val floodOpenJkmPortalBtn: String
    val floodOpenJkmPortalSub: String
    val floodGuideTitle: String
    val floodGuideTapHint: String
    val floodPpsGuideSourceTitle: String
    val floodPpsGuideSourceBody: String
    val floodPpsGuideDisasterTitle: String
    val floodPpsGuideDisasterBody: String
    val floodPpsGuideBackupTitle: String
    val floodPpsGuideBackupBody: String
    val floodRiverGuideSourceTitle: String
    val floodRiverGuideSourceBody: String
    val floodRiverGuideUnitTitle: String
    val floodRiverGuideUnitBody: String
    val floodRiverGuideJpsTitle: String
    val floodRiverGuideJpsBody: String
    val digIctBannerNote: String
    val digCodesBannerNote: String
    val digUrbanInternetLabel: String
    val digRuralInternetShort: String
    val digCopiedBadge: String
    // Science, Digital & Codes Source & Methodology Guides
    val digGuideTitle: String
    val digGuideTapHint: String
    val digIctGuideSourceTitle: String
    val digIctGuideSourceBody: String
    val digIctGuideHhIndTitle: String
    val digIctGuideHhIndBody: String
    val digIctGuideStrataTitle: String
    val digIctGuideStrataBody: String
    val digCodesGuideMsicTitle: String
    val digCodesGuideMsicBody: String
    val digCodesGuideMcoicopTitle: String
    val digCodesGuideMcoicopBody: String
    val digCodesGuideModeTitle: String
    val digCodesGuideModeBody: String
    // Compliance, Legal Disclaimer & Dedicated Info Tab
    val disclaimerBannerShort: String
    val disclaimerSourceLine: String
    val disclaimerEmergencyNote: String
    val aboutIndependentTitle: String
    val aboutIndependentBody: String
    val aboutLicenseTitle: String
    val aboutSourcesBody: String
    val aboutPrivacyTitle: String
    val aboutPrivacyBody: String
    val aboutOfficialPortalsTitle: String
    val infoScreenTitle: String
    val infoDeveloperCredit: String
    val infoMitLicenseTitle: String
    val infoMitLicenseBody: String
    val infoMitLicenseLinkLabel: String
    val infoContactDevTitle: String
    val infoContactDevBody: String
    val infoGithubCommentBtn: String
    val infoGithubRepoBtn: String
    val infoQuickGuideTitle: String
    val infoGuidePinTip: String
    val infoGuideCacheTip: String
    val infoGuideCsvTip: String
    val infoOpenUpdateSettingsBtn: String
}

object StringsBM : AppStrings {
    override val appName: String = "MYDataHub"
    override val appTagline: String = "Hab Data Terbuka Malaysia"
    override val navHome: String = "Utama"
    override val navCategories: String = "Kategori"
    override val navWatchlist: String = "Pantau"
    override val navSettings: String = "Tetapan"
    override val navInfo: String = "Info"
    override val activeLocationLabel: String = "Lokasi Aktif Sejagat"
    override val changeLocation: String = "Tukar"
    override val coreStatusTitle: String = "Status Teras Enjin"
    override val rustEngineActive: String = "Enjin Rust JNI Aktif"
    override val rustEngineFallback: String = "Mod Sandaran Kotlin"
    override val quickCategoriesTitle: String = "Laluan Pantas Kategori"
    override val phase0NoticeTitle: String = "Rangka Teras Sedia (Fasa 0)"
    override val phase0NoticeBody: String = "Navigasi modular, konteks lokasi sejagat, pemampatan cache Rust, dwibahasa BM/EN, dan sistem kemas kini manual sudah aktif."
    override val updateBannerTitle: String = "Kemas kini baharu tersedia"
    override val updateBannerAction: String = "Kemas Kini"
    override val dashboardRefreshBtn: String = "Segar Semula"
    override val dashboardWeatherCardTitle: String = "Cuaca Hari Ini (MET)"
    override val dashboardFuelCardTitle: String = "Harga Minyak Minggu Ini"
    override val dashboardAlertActive: String = "Amaran Cuaca Aktif"
    override val dashboardViewAll: String = "Lihat Penuh"
    override val allCategoriesTitle: String = "11 Kategori Data Malaysia"
    override val searchCategoryHint: String = "Cari kategori atau set data..."
    override val statusActive: String = "Aktif"
    override val statusPhase1Next: String = "Fasa 1 Seterusnya"
    override val statusComingSoon: String = "Akan Datang"
    override val templateLabel: String = "Templat Paparan"
    override val plannedPhaseLabel: String = "Fasa Pelaksanaan"
    override val plannedEndpointsLabel: String = "Sumber API Dirancang"
    override val pinCategorySample: String = "Pin ke Pantau"
    override val unpinCategorySample: String = "Nyahpin"
    override val templatePreviewTitle: String = "Rangka Templat Sedia Disambung"
    override val templatePreviewHint: String = "Skrin ini menggunakan templat modular guna semula yang akan menerima data langsung dari api.data.gov.my apabila fasa ini diaktifkan."
    override val watchlistTitle: String = "Senarai Pantau"
    override val watchlistEmptyTitle: String = "Tiada item dipantau lagi"
    override val watchlistEmptyBody: String = "Pin daerah cuaca, harga minyak, barang PriceCatcher, atau kategori kegemaran anda di sini untuk semakan pantas."
    override val removePin: String = "Buang"
    override val settingsTitle: String = "Tetapan"
    override val sectionLocation: String = "Lokasi Sejagat"
    override val stateLabel: String = "Negeri"
    override val districtLabel: String = "Daerah / Bandar"
    override val sectionAppearance: String = "Bahasa & Paparan"
    override val languageLabel: String = "Bahasa Aplikasi"
    override val themeLabel: String = "Tema Warna"
    override val themeSystem: String = "Sistem"
    override val themeLight: String = "Cerah"
    override val themeDark: String = "Gelap"
    override val sectionStorage: String = "Storan & Cache Rust"
    override val cacheSizeLabel: String = "Saiz Cache API Termampat"
    override val clearCacheBtn: String = "Kosongkan Cache"
    override val clearApiCacheOnlyBtn: String = "Kosongkan Cache API Sahaja"
    override val clearAllStorageBtn: String = "Padam Semua Cache & Fail CSV"
    override val cacheClearedMsg: String = "Semua cache tempatan dan fail CSV telah dipadam."
    override val apiCacheClearedMsg: String = "Cache API dikosongkan. Data CSV PriceCatcher & JPJ dikekalkan."
    override val sectionUpdate: String = "Kemas Kini Aplikasi (Manual)"
    override val currentVersionLabel: String = "Versi Semasa"
    override val checkUpdateBtn: String = "Semak Kemas Kini"
    override val checkingUpdate: String = "Menyemak versi terkini dari GitHub..."
    override val upToDateMsg: String = "Aplikasi anda sudah menggunakan versi terkini."
    override val updateAvailableTitle: String = "Versi baharu tersedia"
    override val downloadAndInstallBtn: String = "Muat Turun & Pasang Automatik"
    override val downloadingTitle: String = "Memuat turun kemas kini..."
    override val screenOffSafeHint: String = "Muat turun berjalan di latar belakang walaupun skrin dipadam."
    override val verifyingApkMsg: String = "Mengesahkan fail APK..."
    override val readyToInstallMsg: String = "Muat turun selesai. Sedia untuk pemasangan."
    override val installNowBtn: String = "Pasang Sekarang"
    override val grantInstallPermissionBtn: String = "Benarkan Pemasangan APK"
    override val installPermissionHint: String = "Sila benarkan pemasangan daripada sumber ini supaya auto-install berjalan lancar."
    override val cancelDownloadBtn: String = "Batal"
    override val updateErrorPrefix: String = "Ralat kemas kini: "
    override val sectionAbout: String = "Tentang, Penafian & Lesen Data"
    override val attributionBody: String = "Sumber data terbuka rasmi kerajaan Malaysia daripada data.gov.my di bawah lesen CC BY 4.0. Aplikasi bebas ini bukan aplikasi rasmi kerajaan."
    override val dataLoading: String = "Memuatkan data..."
    override val dataCachedPrefix: String = "Data Cache Tempatan"
    override val dataRateLimitedCache: String = "Had kadar API aktif — memaparkan data cache tempatan."
    override val dataErrorRetry: String = "Gagal menyambung. Ketik untuk cuba lagi."
    override val closeBtn: String = "Tutup"
    override val selectLocationTitle: String = "Pilih Lokasi Sejagat"
    override val locationModeAutoBadge: String = "Auto"
    override val locationModeManualBadge: String = "Manual"
    override val locationAutoToggleTitle: String = "Auto kesan lokasi semasa"
    override val locationAutoToggleSub: String = "Kemas kini daerah terdekat secara automatik setiap kali app dibuka (diproses offline)"
    override val locationDetectNowBtn: String = "Kesan Lokasi Semasa"
    override val locationDetectingMsg: String = "Mengesan lokasi semasa..."
    override val locationDetectedFormat: String = "Lokasi dikesan: %s, %s (~%.0f km)"
    override val locationPermissionDeniedMsg: String = "Izin lokasi ditolak. Menggunakan lokasi pilihan manual."
    override val locationDisabledMsg: String = "Lokasi/GPS telefon dimatikan. Hidupkan lokasi atau pilih secara manual."
    override val locationOutsideMsiaMsg: String = "Koordinat di luar Malaysia. Mengekalkan lokasi manual semasa."
    override val locationUnavailableMsg: String = "Isyarat lokasi tidak ditemui buat masa ini. Cuba lagi atau pilih manual."
    override val locationManualHint: String = "Atau pilih negeri & daerah secara manual:"
    override val weatherTabForecast: String = "Ramalan 7 Hari"
    override val weatherTabAlerts: String = "Amaran"
    override val weatherTabQuakes: String = "Gempa Bumi"
    override val weatherSearchHint: String = "Cari daerah/bandar lain (cth: Sandakan)..."
    override val weatherSearchBtn: String = "Cari"
    override val weatherResetLocationBtn: String = "Lokasi Saya"
    override val weatherTodayTitle: String = "Ramalan Hari Ini"
    override val weatherMorning: String = "Pagi"
    override val weatherAfternoon: String = "Petang"
    override val weatherNight: String = "Malam"
    override val weatherTempRange: String = "Suhu"
    override val weatherSevenDayTitle: String = "Ramalan 7 Hari Akan Datang"
    override val weatherNoForecast: String = "Tiada rekod ramalan ditemui untuk kawasan ini."
    override val weatherNoWarningsTitle: String = "Tiada amaran cuaca aktif"
    override val weatherNoWarningsBody: String = "MET Malaysia tidak mengeluarkan sebarang amaran cuaca buruk buat masa ini."
    override val weatherIssuedLabel: String = "Dikeluarkan"
    override val weatherValidLabel: String = "Sah hingga"
    override val weatherNoQuakes: String = "Tiada rekod gempa bumi terkini daripada MET Malaysia."
    override val quakeDepthLabel: String = "Kedalaman"
    override val quakeDistanceFromYou: String = "Jarak dari lokasi anda"
    override val quakeRustComputedTag: String = "Kiraan Haversine Rust"
    override val pinDistrictBtn: String = "Pin Daerah Ini"
    override val unpinDistrictBtn: String = "Nyahpin Daerah"
    override val warningAffectsYourState: String = "Melibatkan Negeri Anda"
    override val warningAffectsYourDistrict: String = "Melibatkan Daerah Anda"
    override val warningAffectedAreasLabel: String = "Kawasan Terlibat"
    override val warningSafetyAdviceLabel: String = "Nasihat Keselamatan"
    override val warningShowFullBtn: String = "Lihat Butiran Penuh"
    override val warningHideDetailsBtn: String = "Ringkaskan"
    override val warningMoreAreasFormat: String = "+%d lagi"
    override val warningMarkReadBtn: String = "Tanda Dibaca"
    override val warningMarkAllReadBtn: String = "Tanda Semua Dibaca"
    override val warningReadBadge: String = "Sudah Dibaca"
    override val fuelScreenTitle: String = "Harga & Kos Sara Hidup"
    override val fuelEffectiveDateLabel: String = "Berkuat kuasa mulai"
    override val fuelRon95Label: String = "RON95"
    override val fuelRon97Label: String = "RON97"
    override val fuelDieselPeninsularLabel: String = "Diesel (Semenanjung)"
    override val fuelDieselEastMsiaLabel: String = "Diesel (Sabah/Sarawak/Labuan)"
    override val fuelSubsidizedTitle: String = "Harga Bersubsidi (BUDI)"
    override val fuelMarketPriceTitle: String = "Harga Pasaran (Tanpa Subsidi)"
    override val fuelRon95BudiLabel: String = "RON95 (BUDI95)"
    override val fuelDieselBudiLabel: String = "Diesel (BUDI)"
    override val fuelUnchanged: String = "Kekal"
    override val fuelPerLitre: String = "/ liter"
    override val fuelTrendChartTitle: String = "Graf Sejarah Harga Minyak (RM)"
    override val fuelRange3M: String = "3 Bulan"
    override val fuelRange6M: String = "6 Bulan"
    override val fuelRange1Y: String = "1 Tahun"
    override val fuelHistoryTitle: String = "Rekod Mingguan Terkini"
    override val fuelNoData: String = "Data harga minyak belum dapat dimuatkan."
    override val priceCatcherPhase2Title: String = "PriceCatcher Barang Runcit"
    override val priceCatcherPhase2Body: String = "Banding harga barang runcit mengikut premis & daerah menggunakan enjin indeks pantas Rust."
    override val sectionAutoSyncNotif: String = "Auto-Segar Data & Notifikasi"
    override val autoSyncToggleTitle: String = "Auto-segar data di latar belakang"
    override val autoSyncToggleSub: String = "Kemas kini data berkala mengikut had kadar api.data.gov.my"
    override val syncIntervalLabel: String = "Selang Semakan"
    override val notifyWarningsTitle: String = "Notifikasi Amaran Cuaca (MET)"
    override val notifyWarningsScopeLabel: String = "Skop Amaran"
    override val notifyScopeMyState: String = "Negeri Saya"
    override val notifyScopeMyDistrict: String = "Daerah Saya"
    override val notifyScopeAllMsia: String = "Semua Negeri"
    override val notifyQuakesTitle: String = "Notifikasi Gempa Bumi"
    override val notifyFloodPpsTitle: String = "Notifikasi Banjir & PPS (JKM)"
    override val notifyFloodPpsScopeLabel: String = "Skop Notifikasi PPS"
    override val notifyDataUpdatesTitle: String = "Notifikasi Kemas Kini Data"
    override val notifyAppUpdatesTitle: String = "Notifikasi Versi Baharu App"
    override val notifPermissionNeeded: String = "Benarkan notifikasi supaya amaran cuaca & kemas kini muncul di notification bar."
    override val grantNotifPermissionBtn: String = "Benarkan Notifikasi"
    override val testNotificationBtn: String = "Uji Notifikasi"
    override val testNotificationSentMsg: String = "Notifikasi ujian telah dihantar ke notification bar."
    override val floatingUpdateTitle: String = "Kemas Kini Terkini Tersedia"
    override val floatingDownloadNowBtn: String = "Muat Turun Sekarang"
    override val floatingLaterBtn: String = "Nanti"
    override val pricesTabFuel: String = "Harga Minyak"
    override val pricesTabPriceCatcher: String = "PriceCatcher"
    override val pcTitle: String = "Banding Harga Barang Runcit"
    override val pcSubtitle: String = "Data rasmi KPDN (storage.data.gov.my) diproses terus di telefon menggunakan enjin Rust JNI."
    override val pcDownloadStartBtn: String = "Muat Turun & Indeks Data Negeri"
    override val pcRedownloadBtn: String = "Kemas Kini Data CSV"
    override val pcDownloadingLabel: String = "Memuat turun fail KPDN..."
    override val pcIndexingRustLabel: String = "Enjin Rust sedang mengindeks data negeri"
    override val pcReadySummaryFormat: String = "%d barang • %d premis • Terkini: %s"
    override val pcSearchHint: String = "Cari barang (cth: ayam, telur, beras, minyak)..."
    override val pcAllDistricts: String = "Semua Daerah"
    override val pcAllCategories: String = "Semua Kategori"
    override val pcSortName: String = "Nama A-Z"
    override val pcSortCheapest: String = "Termurah"
    override val pcSortMostStores: String = "Banyak Kedai"
    override val pcCheapestBadge: String = "Termurah"
    override val pcAvgPriceLabel: String = "Purata"
    override val pcPriceRangeLabel: String = "Julat"
    override val pcStoresCountFormat: String = "%d premis"
    override val pcNoResults: String = "Tiada barang sepadan ditemui di kawasan ini."
    override val pcCompareStoresTitle: String = "Perbandingan Harga Premis"
    override val pcCheapestAtLabel: String = "Termurah di"
    override val pcPinItemBtn: String = "Pin Barang"
    override val pcUnpinItemBtn: String = "Nyahpin"
    override val pcDataSourceNote: String = "Sumber: KPDN PriceCatcher • Diproses offline oleh Rust JNI"
    override val pcStorageUsageLabel: String = "Storan Data PriceCatcher"
    override val pcDashboardCardTitle: String = "PriceCatcher Barang Runcit"
    override val pcDashboardCardHint: String = "Cari & banding harga termurah di premis sekitar anda"
    override val transitTitle: String = "Pengangkutan Awam GTFS"
    override val transitSearchHint: String = "Cari laluan, no plat atau ID bas/tren..."
    override val transitActiveCountFormat: String = "%d kenderaan aktif dikesan"
    override val transitNoVehicles: String = "Tiada kenderaan aktif dihantar oleh agensi ini buat masa ini."
    override val transitOpenMapBtn: String = "Buka Peta"
    override val transitSpeedFormat: String = "%.0f km/j"
    override val transitRouteLabel: String = "Laluan"
    override val transitRadarTitle: String = "Taburan GPS Masa Nyata"
    override val transitProtobufTag: String = "Nyahkod Protobuf Rust JNI"
    override val econTitle: String = "Kewangan, Ekonomi & Buruh"
    override val econTabFx: String = "Mata Wang & OPR"
    override val econTabInflation: String = "Inflasi CPI"
    override val econTabLabour: String = "Tenaga Buruh"
    override val econTabEpf: String = "Dividen KWSP"
    override val econOprTitle: String = "Kadar Dasar Semalaman (OPR)"
    override val econConverterTitle: String = "Penukar Pantas MYR"
    override val econAmountMyrHint: String = "Jumlah RM"
    override val econBuySellFormat: String = "Beli %.4f • Jual %.4f"
    override val econFxTrendTitle: String = "Carta Trend Kadar Tukaran (MYR)"
    override val econFxRange30D: String = "30 Hari"
    override val econFxRange90D: String = "90 Hari"
    override val econFxTapCardHint: String = "Ketik mana-mana mata wang di bawah untuk lihat carta trend"
    override val econFxSelectedChartTag: String = "Carta Aktif"
    override val econFxNoHistory: String = "Sejarah trend belum tersedia untuk mata wang ini."
    override val econFxPeriodChangeLabel: String = "Perubahan tempoh"
    override val econCpiLatestLabel: String = "Indeks CPI Teras"
    override val econCpiYoYLabel: String = "Inflasi Teras Malaysia (YoY)"
    override val econCpiChartTitle: String = "Trend Indeks Harga Pengguna (CPI Teras)"
    override val econStateInflationTitle: String = "Inflasi Mengikut Negeri"
    override val econYourStateInflationLabel: String = "Inflasi Negeri Anda"
    override val econInflationMomLabel: String = "Bulanan (MoM)"
    override val econStateTrendChartTitle: String = "Trend Inflasi Tahunan Negeri (%)"
    override val econAllStatesInflationTitle: String = "Perbandingan Inflasi Semua Negeri (YoY)"
    override val econEpfConventionalLabel: String = "KWSP Konvensional"
    override val econEpfShariahLabel: String = "KWSP Simpanan Shariah"
    override val econEpfChartTitle: String = "Trend Sejarah Dividen KWSP (%)"
    override val econEpfHistoryTitle: String = "Rekod Dividen Tahunan KWSP"
    override val econEpfNoShariahLabel: String = "Belum diperkenalkan"
    override val econUnemploymentLabel: String = "Kadar Pengangguran"
    override val econParticipationLabel: String = "Penyertaan Buruh"
    override val econEmployedLabel: String = "Penduduk Bekerja"
    override val econLabourChartTitle: String = "Trend Kadar Pengangguran (%)"
    override val econNoData: String = "Data ekonomi belum dapat dimuatkan."
    override val econGuideTitle: String = "Apa maksud istilah ini?"
    override val econGuideTapHint: String = "Ketik untuk panduan ringkas"
    override val econFxGuideOprTitle: String = "OPR (Kadar Dasar Semalaman)"
    override val econFxGuideOprBody: String = "Kadar faedah penanda aras Bank Negara Malaysia. Jika OPR naik, ansuran pinjaman kadar terapung biasanya naik; simpanan tetap pula beri pulangan lebih tinggi."
    override val econFxGuideRateTitle: String = "Kadar Pertengahan, Beli & Jual"
    override val econFxGuideRateBody: String = "Kadar rujukan BNM dalam Ringgit (MYR). Harga sebenar di kaunter pengurup wang atau bank mungkin berbeza sedikit."
    override val econFxGuideColorTitle: String = "Warna Carta Trend"
    override val econFxGuideColorBody: String = "Warna hijau / perubahan negatif bermaksud Ringgit mengukuh (lebih murah beli mata wang asing), manakala merah bermaksud Ringgit menyusut."
    override val econCpiGuideDiffTitle: String = "Inflasi Negeri vs Teras Malaysia"
    override val econCpiGuideDiffBody: String = "Inflasi negeri mengukur semua barangan & perkhidmatan di negeri anda (termasuk makanan segar & bahan api), manakala CPI Teras Malaysia mengecualikan barangan mudah turun naik."
    override val econCpiGuideIndexTitle: String = "Indeks CPI Teras (cth: 137.0)"
    override val econCpiGuideIndexBody: String = "Paras harga purata berbanding tahun asas 2010 = 100. Angka 137 bermakna harga teras sekitar 37% lebih tinggi berbanding tahun 2010."
    override val econCpiGuideYoyMomTitle: String = "YoY (Tahunan) & MoM (Bulanan)"
    override val econCpiGuideYoyMomBody: String = "YoY membandingkan harga bulan ini dengan bulan sama tahun lepas. MoM membandingkan dengan bulan lalu (nilai negatif bermakna harga purata sedikit menurun)."
    override val econLabourGuideUnempTitle: String = "Kadar Pengangguran"
    override val econLabourGuideUnempBody: String = "Peratusan tenaga buruh yang aktif mencari kerja tetapi belum bekerja. Kadar lebih rendah menandakan pasaran kerja lebih sihat."
    override val econLabourGuideLfprTitle: String = "Penyertaan Buruh (LFPR)"
    override val econLabourGuideLfprBody: String = "Peratusan penduduk umur bekerja (15–64 tahun) yang sedang bekerja atau aktif mencari pekerjaan."
    override val econLabourGuideEmpTitle: String = "Penduduk Bekerja"
    override val econLabourGuideEmpBody: String = "Anggaran jumlah keseluruhan individu yang mempunyai pekerjaan di Malaysia (dalam juta orang)."
    override val econEpfGuideConvTitle: String = "KWSP Konvensional"
    override val econEpfGuideConvBody: String = "Akaun simpanan persaraan biasa KWSP yang melabur dalam pelbagai aset patuh dan bukan patuh syariah."
    override val econEpfGuideShariahTitle: String = "KWSP Simpanan Shariah"
    override val econEpfGuideShariahBody: String = "Akaun yang diurus dan dilaburkan sepenuhnya mengikut prinsip Syariah (diperkenalkan bermula tahun 2017)."
    override val econEpfGuideRateTitle: String = "Kadar Dividen Tahunan (%)"
    override val econEpfGuideRateBody: String = "Pulangan tahunan yang diisytiharkan KWSP bagi tahun kewangan tersebut dan dikreditkan terus ke baki simpanan ahli."
    override val vehTitle: String = "Pengangkutan & Kenderaan"
    override val vehTabRidership: String = "Penumpang Rel/Bas"
    override val vehTabJpj: String = "Pendaftaran JPJ"
    override val vehTabFuelTrend: String = "Trend Bahan Api"
    override val vehTotalRailLabel: String = "Penumpang Rel Harian"
    override val vehTotalBusLabel: String = "Penumpang Bas Rapid"
    override val vehRidershipChartTitle: String = "Trend Harian Penumpang Rel (ribu)"
    override val vehRidershipBreakdownTitle: String = "Pecahan Laluan Terkini"
    override val vehJpjIntroTitle: String = "Statistik Pendaftaran Kenderaan JPJ"
    override val vehJpjIntroSub: String = "Fail CSV rasmi JPJ (storage.data.gov.my) dianalisis terus di telefon oleh enjin Rust JNI."
    override val vehJpjDownloadBtn: String = "Muat Turun & Analisis CSV JPJ"
    override val vehJpjScopeMalaysia: String = "Seluruh Malaysia"
    override val vehJpjTotalRegLabel: String = "Jumlah Pendaftaran"
    override val vehJpjEvHybridLabel: String = "EV & Hibrid"
    override val vehJpjTopMakersTitle: String = "Jenama Paling Popular"
    override val vehJpjFuelTitle: String = "Pecahan Jenis Bahan Api"
    override val vehJpjSearchModelHint: String = "Cari jenama/model (cth: Bezza, Saga, Myvi, BYD)..."
    override val vehJpjStorageLabel: String = "Storan Data JPJ"
    override val vehRegMonthlyTotalLabel: String = "Pendaftaran Bulanan"
    override val vehRegEvHybridShareLabel: String = "EV & Hibrid Bulanan"
    override val vehRegTrendChartTitle: String = "Trend Bulanan Pendaftaran Kenderaan (ribu)"
    override val vehRegEvTrendChartTitle: String = "Trend Bulanan Pendaftaran EV & Hibrid"
    override val vehRegFuelBreakdownTitle: String = "Pecahan Mengikut Bahan Api"
    override val vehRegTypeBreakdownTitle: String = "Pecahan Mengikut Jenis Kenderaan"
    override val vehRegNoData: String = "Data pendaftaran bahan api belum dapat dimuatkan."
    override val demoTitle: String = "Demografi & Isi Rumah"
    override val demoTabPop: String = "Populasi"
    override val demoTabHousehold: String = "Isi Rumah"
    override val demoTabBirths: String = "Kelahiran"
    override val demoStatePopLabel: String = "Populasi Negeri"
    override val demoDistrictPopLabel: String = "Populasi Daerah"
    override val demoPopTrendTitle: String = "Trend Populasi Daerah (ribu)"
    override val demoDistrictRankingTitle: String = "Taburan Populasi Mengikut Daerah"
    override val demoIncomeMedianLabel: String = "Pendapatan Penengah"
    override val demoIncomeMeanLabel: String = "Pendapatan Purata"
    override val demoExpenditureLabel: String = "Perbelanjaan Purata"
    override val demoGiniPovertyLabel: String = "Gini & Kemiskinan"
    override val demoDailyBirthsTitle: String = "Trend Kelahiran Hidup Harian (Malaysia)"
    override val demoLatestBirthsLabel: String = "Kelahiran Terkini"
    override val demoAvgBirthsLabel: String = "Purata 30 Hari"
    override val demoNoData: String = "Data demografi belum dapat dimuatkan."
    override val demoPerMonthLabel: String = "/ bulan"
    override val demoPovertyPrefix: String = "Kemiskinan"
    override val demoGuideTitle: String = "Sumber Data & Cara Kiraan"
    override val demoGuideTapHint: String = "Ketik untuk lihat sumber rasmi & cara angka dikira"
    override val demoHiesBannerSourceNote: String = "Sumber rasmi DOSM (Survei HIES) — pendapatan kasar gabungan seisi rumah, bukan gaji seorang."
    override val demoPopGuideSourceTitle: String = "Sumber Rasmi (DOSM / OpenDOSM)"
    override val demoPopGuideSourceBody: String = "Anggaran penduduk tahunan mengikut daerah daripada Jabatan Perangkaan Malaysia (DOSM) melalui data terbuka rasmi OpenDOSM (population_district)."
    override val demoPopGuideMethodTitle: String = "Cara Kiraan Populasi"
    override val demoPopGuideMethodBody: String = "Berdasarkan Banci Penduduk Malaysia yang dikemas kini setiap tahun menggunakan rekod kelahiran, kematian dan penghijrahan (merangkumi warganegara serta bukan warganegara)."
    override val demoPopGuideUnitTitle: String = "Unit Ribu (k) & Juta"
    override val demoPopGuideUnitBody: String = "Jumlah negeri ialah gabungan penduduk semua daerah. Contohnya 75.8k bermaksud sekitar 75,800 orang penduduk."
    override val demoHiesGuideSourceTitle: String = "Sumber Rasmi (DOSM — Survei HIES)"
    override val demoHiesGuideSourceBody: String = "Diperoleh terus daripada Survei Pendapatan & Perbelanjaan Isi Rumah (HIES) oleh Jabatan Perangkaan Malaysia menerusi API rasmi OpenDOSM (hies_district), bukan angka rekaan aplikasi."
    override val demoHiesGuideHowTitle: String = "Bukan Gaji Seorang (Kiraan Seisi Rumah)"
    override val demoHiesGuideHowBody: String = "HIES menjumlahkan pendapatan kasar bulanan semua ahli dalam satu rumah sebelum potongan — termasuk gaji/upah, elaun, bonus, hasil niaga/kebun, bantuan tunai kerajaan dan anggaran nilai sewa rumah sendiri."
    override val demoHiesGuideMedianMeanTitle: String = "Beza Penengah (Median) vs Purata (Mean)"
    override val demoHiesGuideMedianMeanBody: String = "Penengah ialah nilai tengah sebenar (separuh isi rumah di bawah angka ini, separuh di atas) yang lebih dekat dengan penduduk biasa. Purata biasanya lebih tinggi kerana ditarik naik oleh segelintir isi rumah berpendapatan tinggi."
    override val demoHiesGuideExpTitle: String = "Perbelanjaan Purata Bulanan"
    override val demoHiesGuideExpBody: String = "Purata perbelanjaan bulanan satu isi rumah meliputi makanan, bil utiliti, pengangkutan, tempat tinggal serta keperluan harian lain."
    override val demoHiesGuideGiniPovTitle: String = "Pekali Gini & Kadar Kemiskinan (PGK)"
    override val demoHiesGuideGiniPovBody: String = "Gini (skala 0 hingga 1) mengukur jurang pendapatan — makin kecil nilainya, makin sekata. Kemiskinan (%) pula ialah peratusan isi rumah di bawah Pendapatan Garis Kemiskinan (PGK) rasmi DOSM."
    override val demoBirthsGuideSourceTitle: String = "Sumber Rasmi (JPN / data.gov.my)"
    override val demoBirthsGuideSourceBody: String = "Statistik rasmi kelahiran hidup harian seluruh Malaysia daripada Jabatan Pendaftaran Negara (JPN) menerusi portal terbuka data.gov.my (set data births)."
    override val demoBirthsGuideMethodTitle: String = "Kiraan Kebangsaan & Purata 30 Hari"
    override val demoBirthsGuideMethodBody: String = "Angka merujuk kepada jumlah pendaftaran kelahiran hidup seluruh negara pada tarikh tersebut (bukan satu daerah sahaja), manakala purata 30 hari dikira daripada 30 rekod harian terkini."
    override val demoBirthsGuideLagTitle: String = "Kenapa Tarikh Sedikit Lewat?"
    override val demoBirthsGuideLagBody: String = "Tarikh rekod terkini biasanya beberapa hari atau minggu di belakang tarikh hari ini bagi memberi ruang proses pendaftaran rasmi sijil lahir di JPN sebelum diterbitkan."
    override val safetyTitle: String = "Keselamatan Awam"
    override val safetyTabOverview: String = "Ringkasan"
    override val safetyTabDistricts: String = "Daerah"
    override val safetyTotalCrimesLabel: String = "Jumlah Jenayah Indeks"
    override val safetyAssaultLabel: String = "Jenayah Kekerasan"
    override val safetyPropertyLabel: String = "Jenayah Harta Benda"
    override val safetyTrendChartTitle: String = "Trend Tahunan Jenayah Indeks"
    override val safetyTypeBreakdownTitle: String = "Pecahan Jenis Jenayah (PDRM)"
    override val safetyDistrictRankingTitle: String = "Statistik Mengikut Daerah Polis"
    override val safetyNoData: String = "Data keselamatan awam belum dapat dimuatkan."
    override val safetyTabAadkPrison: String = "AADK/Penjara"
    override val safetyPdrmYearNoticeFormat: String = "Nota: Data terbuka rasmi PDRM di data.gov.my diterbitkan secara tahunan; tahun terkini yang tersedia ialah %s."
    override val safetyChipAadk: String = "Dadah AADK"
    override val safetyChipPrison: String = "Penjara"
    override val safetyAadkBannerNote: String = "Sumber rasmi Agensi Antidadah Kebangsaan (AADK) melalui data.gov.my (drug_addicts_drugtype)."
    override val safetyAadkStateTotalLabel: String = "Kes Negeri"
    override val safetyAadkMalaysiaTotalLabel: String = "Jumlah Malaysia"
    override val safetyAadkTrendTitle: String = "Trend Tahunan Penagih Dikesan"
    override val safetyAadkCategoryTitle: String = "Pecahan Jenis Dadah"
    override val safetyAadkStateRankingTitle: String = "Statistik AADK Mengikut Negeri"
    override val safetyAadkNoData: String = "Data AADK belum dapat dimuatkan."
    override val safetyPrisonAgencyName: String = "Jabatan Penjara"
    override val safetyPrisonBannerNote: String = "Sumber rasmi Jabatan Penjara Malaysia melalui data.gov.my (prisoners_state & prisoners_prison)."
    override val safetyPrisonStateTotalLabel: String = "Banduan Negeri"
    override val safetyPrisonMalaysiaTotalLabel: String = "Jumlah Malaysia"
    override val safetyPrisonMaleLabel: String = "Banduan Lelaki"
    override val safetyPrisonFemaleLabel: String = "Banduan Wanita"
    override val safetyPrisonTrendTitle: String = "Trend Tahunan Banduan"
    override val safetyPrisonFacilitiesTitle: String = "Institusi Penjara di Negeri Anda"
    override val safetyPrisonStateRankingTitle: String = "Statistik Banduan Mengikut Negeri"
    override val safetyPrisonNoData: String = "Data Jabatan Penjara belum dapat dimuatkan."
    override val safetyGuideTitle: String = "Sumber Data & Cara Kiraan"
    override val safetyGuideTapHint: String = "Ketik untuk lihat sumber rasmi & maksud istilah"
    override val safetyPdrmGuideSourceTitle: String = "Sumber Rasmi PDRM & Had Tahun Terbitan"
    override val safetyPdrmGuideSourceBody: String = "Data diperoleh terus daripada Polis Diraja Malaysia (PDRM) melalui portal terbuka data.gov.my (crime_district). PDRM menerbitkan statistik daerah secara tahunan selepas semakan rasmi, dan set data awam terkini ialah sehingga tahun 2023."
    override val safetyPdrmGuideIndexTitle: String = "Apa itu Jenayah Indeks?"
    override val safetyPdrmGuideIndexBody: String = "Jenayah Indeks merujuk kepada jenayah berat yang dilaporkan dan dipantau secara konsisten sebagai penanda aras keselamatan (tidak termasuk kes jenayah komersial/scam dalam talian, dadah atau saman trafik)."
    override val safetyPdrmGuideSplitTitle: String = "Jenayah Kekerasan vs Harta Benda"
    override val safetyPdrmGuideSplitBody: String = "Jenayah Kekerasan merangkumi bunuh, rogol, samun dan mencederakan. Jenayah Harta Benda merangkumi pecah rumah, curi kenderaan (motokar, motosikal, lori/van) dan kecurian lain."
    override val safetyPdrmGuideIpdTitle: String = "Daerah Polis (IPD) vs Daerah Pentadbiran"
    override val safetyPdrmGuideIpdBody: String = "Statistik disusun mengikut kawasan pentadbiran Ibu Pejabat Polis Daerah (IPD) PDRM. Sempadan sesetengah IPD mungkin menggabungkan beberapa pekan berdekatan dan berbeza sedikit daripada daerah majlis tempatan."
    override val safetyAadkGuideSourceTitle: String = "Sumber Rasmi (AADK — data.gov.my)"
    override val safetyAadkGuideSourceBody: String = "Statistik penagih dan penyalahguna dadah serta bahan yang dikesan oleh Agensi Antidadah Kebangsaan (AADK) mengikut negeri dan jenis dadah (set data drug_addicts_drugtype)."
    override val safetyAadkGuideAtsTitle: String = "Apa itu Kategori ATS?"
    override val safetyAadkGuideAtsBody: String = "ATS (Amphetamine-Type Stimulants) ialah kumpulan dadah sintetik perangsang seperti syabu (methamphetamine), pil kuda dan ekstasi — kategori paling banyak dikesan di Malaysia."
    override val safetyAadkGuideCountTitle: String = "Cara Kiraan Kes"
    override val safetyAadkGuideCountBody: String = "Angka merujuk kepada bilangan individu/kes yang berjaya dikesan dan direkodkan oleh AADK dalam tahun tersebut bagi negeri berkenaan."
    override val safetyPrisonGuideSourceTitle: String = "Sumber Rasmi (Jabatan Penjara Malaysia)"
    override val safetyPrisonGuideSourceBody: String = "Statistik tahunan banduan yang direkodkan oleh Jabatan Penjara Malaysia menerusi data.gov.my (prisoners_state bagi ringkasan negeri/jantina dan prisoners_prison bagi setiap institusi)."
    override val safetyPrisonGuideMethodTitle: String = "Kiraan Mengikut Lokasi Institusi"
    override val safetyPrisonGuideMethodBody: String = "Angka negeri mencerminkan jumlah banduan yang ditempatkan di penjara dan pusat koreksional dalam negeri tersebut pada tahun direkodkan, bukannya negeri asal banduan."
    override val socialTitle: String = "Kesihatan & Pendidikan"
    override val socialTabHealth: String = "Kesihatan (KKM)"
    override val socialTabEducation: String = "Pendidikan (KPM)"
    override val healthDailyDonationsLabel: String = "Derma Darah Harian"
    override val healthLast30DaysLabel: String = "Jumlah 30 Hari"
    override val healthDonationChartTitle: String = "Trend Derma Darah Harian (KKMNOW)"
    override val healthFacilitiesTitle: String = "Fasiliti Kesihatan Negeri"
    override val healthNoData: String = "Data kesihatan belum dapat dimuatkan."
    override val eduTotalSchoolsLabel: String = "Jumlah Sekolah"
    override val eduTotalStudentsLabel: String = "Jumlah Murid"
    override val eduPrimarySecondaryFormat: String = "Rendah %s • Menengah %s"
    override val eduDistrictListTitle: String = "Sekolah & Enrolmen Mengikut Daerah"
    override val eduNoData: String = "Data pendidikan belum dapat dimuatkan."
    override val healthBannerNote: String = "Sumber rasmi KKMNOW & KKM melalui data.gov.my (derma darah harian, katil hospital & kakitangan kesihatan)."
    override val healthBedsTitle: String = "Katil Hospital Negeri (KKM)"
    override val healthStaffTitle: String = "Kakitangan Kesihatan Negeri (KKM)"
    override val healthNationalFallbackTag: String = "Malaysia (Data Kebangsaan)"
    override val eduBannerNote: String = "Sumber rasmi Kementerian Pendidikan Malaysia (KPM) melalui data.gov.my (schools_district & enrolment_school_district)."
    override val eduStudentSplitFormat: String = "Murid: Rendah %s • Menengah %s"
    override val socialGuideTitle: String = "Sumber Data & Cara Kiraan"
    override val socialGuideTapHint: String = "Ketik untuk lihat sumber rasmi & skop data"
    override val healthGuideBloodTitle: String = "Sumber Rasmi Derma Darah (KKMNOW)"
    override val healthGuideBloodBody: String = "Statistik harian bilangan beg darah yang didermakan di pusat darah seluruh Malaysia melalui repositori rasmi KKMNOW (blood_donations_state.csv). Jika negeri tertentu tiada pecahan negeri, aplikasi memaparkan jumlah seluruh Malaysia sebagai sandaran."
    override val healthGuideBedsStaffTitle: String = "Katil Hospital & Kakitangan Kesihatan (KKM)"
    override val healthGuideBedsStaffBody: String = "Diperoleh daripada set data hospital_beds dan healthcare_staff di data.gov.my. Katil dan kakitangan dipaparkan dalam kad berasingan kerana unitnya berbeza (bilangan katil berbanding bilangan petugas profesional)."
    override val healthGuideFreqTitle: String = "Kekerapan Kemas Kini"
    override val healthGuideFreqBody: String = "Rekod derma darah KKMNOW dikemas kini secara berkala hampir setiap hari, manakala statistik katil hospital dan kakitangan kesihatan diterbitkan secara tahunan oleh KKM."
    override val eduGuideSourceTitle: String = "Sumber Rasmi KPM (data.gov.my)"
    override val eduGuideSourceBody: String = "Bilangan sekolah dan enrolmen murid diperoleh terus daripada set data rasmi Kementerian Pendidikan Malaysia (schools_district dan enrolment_school_district) menerusi api.data.gov.my."
    override val eduGuideScopeTitle: String = "Skop Sekolah & Murid"
    override val eduGuideScopeBody: String = "Merangkumi sekolah kerajaan dan sekolah bantuan kerajaan di bawah KPM bagi peringkat Rendah (SK, SJKC, SJKT, dll.) dan Menengah (SMK, SMKA, SBP, dll.). Tidak termasuk sekolah swasta, sekolah antarabangsa atau tadika swasta."
    override val eduGuidePpdTitle: String = "Daerah Pendidikan (PPD) vs Daerah Pentadbiran"
    override val eduGuidePpdBody: String = "Susunan daerah mengikut pentadbiran Pejabat Pendidikan Daerah (PPD) KPM. Sesetengah PPD mungkin merangkumi gabungan kawasan kecil yang sedikit berbeza daripada sempadan daerah majlis tempatan."
    override val envTitle: String = "Alam Sekitar & Utiliti"
    override val envTabWater: String = "Bekalan Air"
    override val envTabEnergyAir: String = "Tenaga & Udara"
    override val envWaterConsLabel: String = "Penggunaan Air"
    override val envWaterProdLabel: String = "Pengeluaran Air"
    override val envDomesticNonDomFormat: String = "Domestik %s • Bukan Domestik %s"
    override val envWaterTrendTitle: String = "Trend Penggunaan Air Negeri (MLD)"
    override val envWaterRankingTitle: String = "Penggunaan Air Mengikut Negeri (MLD)"
    override val envWaterNoData: String = "Data bekalan air belum dapat dimuatkan."
    override val envElecTotalLabel: String = "Penggunaan Elektrik"
    override val envElecTrendTitle: String = "Trend Penggunaan Elektrik (GWh)"
    override val envElecSectorTitle: String = "Pecahan Mengikut Sektor"
    override val envAirPollutantsTitle: String = "Purata Bahan Pencemar Udara"
    override val envEnergyNoData: String = "Data tenaga & alam sekitar belum dapat dimuatkan."
    override val envWaterBannerNote: String = "Sumber rasmi Suruhanjaya Perkhidmatan Air Negara (SPAN) & DOSM melalui data.gov.my (water_consumption & water_production)."
    override val envEnergyBannerNote: String = "Sumber rasmi Suruhanjaya Tenaga / DOSM & Jabatan Alam Sekitar (JAS) melalui data.gov.my (electricity_consumption & air_pollution)."
    override val envEnergyAgencyTitle: String = "Tenaga & Kualiti Udara • Malaysia"
    override val envGuideTitle: String = "Sumber Data & Cara Kiraan"
    override val envGuideTapHint: String = "Ketik untuk lihat sumber rasmi & maksud unit"
    override val envWaterGuideSourceTitle: String = "Sumber Rasmi (SPAN / DOSM — data.gov.my)"
    override val envWaterGuideSourceBody: String = "Statistik penggunaan dan pengeluaran air terawat tahunan mengikut negeri diperoleh terus daripada set data water_consumption dan water_production di portal terbuka data.gov.my."
    override val envWaterGuideMldTitle: String = "Apa itu Unit MLD?"
    override val envWaterGuideMldBody: String = "MLD bermaksud Juta Liter Sehari (Million Litres per Day). Contohnya 1,000 MLD bersamaan 1 bilion liter air terawat setiap hari."
    override val envWaterGuideProdConsTitle: String = "Kenapa Pengeluaran Lebih Tinggi daripada Penggunaan?"
    override val envWaterGuideProdConsBody: String = "Pengeluaran ialah jumlah air terawat yang disalurkan dari loji rawatan air, manakala penggunaan ialah jumlah air bermeter yang dibilkan. Perbezaannya merangkumi Air Tidak Berhasil (NRW) seperti kebocoran paip, penyelenggaraan dan penggunaan tidak bermeter."
    override val envWaterGuideSectorTitle: String = "Domestik vs Bukan Domestik"
    override val envWaterGuideSectorBody: String = "Domestik merujuk kepada penggunaan isi rumah kediaman, manakala Bukan Domestik meliputi premis komersial, kilang/industri, bangunan kerajaan dan institusi."
    override val envEnergyGuideSourceTitle: String = "Sumber Rasmi Tenaga & Udara (data.gov.my)"
    override val envEnergyGuideSourceBody: String = "Data penggunaan elektrik mengikut sektor (electricity_consumption) dan purata kepekatan bahan pencemar udara (air_pollution) diambil terus daripada portal terbuka data.gov.my pada peringkat kebangsaan."
    override val envEnergyGuideGwhTitle: String = "Apa itu Unit GWh?"
    override val envEnergyGuideGwhBody: String = "GWh ialah Gigawatt-jam (1 GWh = 1,000,000 kWh). Sebagai perbandingan, sebuah rumah biasa di Malaysia menggunakan sekitar 300 hingga 500 kWh elektrik sebulan."
    override val envAirGuideDiffTitle: String = "Purata Tahunan Pencemar Udara vs IPU Masa Nyata"
    override val envAirGuideDiffBody: String = "Angka PM2.5, PM10 (µg/m³) dan gas pencemar (ppm) di sini ialah purata kepekatan tahunan seluruh stesen pemantauan JAS/DOSM — bukan bacaan Indeks Pencemaran Udara (IPU/API) masa nyata mengikut jam."
    override val digTitle: String = "Sains, Digital & Kamus"
    override val digTabIct: String = "Digital & ICT"
    override val digTabCodes: String = "Kamus Kod"
    override val digInternetLabel: String = "Akses Internet"
    override val digMobileLabel: String = "Telefon Bimbit"
    override val digComputerLabel: String = "Akses Komputer"
    override val digBroadbandLabel: String = "Jalur Lebar"
    override val digIndicatorsTitle: String = "Indikator Akses ICT Isi Rumah (%)"
    override val digNoData: String = "Data akses ICT belum dapat dimuatkan."
    override val digCodeSearchHint: String = "Cari kod atau keterangan (cth: sawit, 62010, makanan)..."
    override val digMsicLabel: String = "MSIC (Industri)"
    override val digMcoicopLabel: String = "MCOICOP (Perbelanjaan)"
    override val digBuiltInRefBadge: String = "Mod Rujukan Pantas DOSM"
    override val digNoCodesFound: String = "Tiada kod sepadan ditemui."
    override val floodTitle: String = "Banjir & PPS"
    override val floodTabPps: String = "PPS & Bencana"
    override val floodTabRiverJps: String = "Sungai & JPS"
    override val floodPpsBannerNote: String = "Data Pusat Pemindahan Sementara (PPS) masa nyata daripada InfoBencana JKM v2 beserta sorotan amaran hujan MET Malaysia."
    override val floodRiverBannerNote: String = "Ramalan aliran sungai 7 hari (Open-Meteo GloFAS) mengikut koordinat lokasi aktif + pautan terus paras air sungai rasmi JPS."
    override val floodStatePpsLabel: String = "PPS Aktif Negeri"
    override val floodMalaysiaPpsLabel: String = "PPS Seluruh Malaysia"
    override val floodVictimsFamiliesFormat: String = "%s mangsa • %s keluarga"
    override val floodFilterMyState: String = "Negeri Saya"
    override val floodFilterAllStates: String = "Semua Negeri"
    override val floodFilterFloodOnly: String = "Banjir Sahaja"
    override val floodFilterAllDisasters: String = "Semua Bencana"
    override val floodSearchPpsHint: String = "Cari nama PPS, daerah atau negeri..."
    override val floodNoPpsStateTitle: String = "Tiada PPS aktif di negeri anda"
    override val floodNoPpsStateBody: String = "InfoBencana JKM tidak merekodkan sebarang Pusat Pemindahan Sementara (PPS) yang dibuka di negeri ini buat masa ini."
    override val floodNoPpsMalaysiaTitle: String = "Tiada PPS aktif di seluruh Malaysia"
    override val floodNoPpsMalaysiaBody: String = "InfoBencana JKM tidak merekodkan sebarang PPS aktif buat masa ini. Sentiasa pantau amaran cuaca MET & paras air sungai JPS."
    override val floodNoPpsMatchFilter: String = "Tiada PPS sepadan dengan penapis atau carian anda."
    override val floodStateBreakdownTitle: String = "Ringkasan PPS Mengikut Negeri"
    override val floodActivePpsListTitle: String = "Senarai PPS Aktif"
    override val floodCapacityLabel: String = "Kapasiti"
    override val floodOpenMapBtn: String = "Buka Peta"
    override val floodDistanceFormat: String = "~%.0f km dari lokasi anda"
    override val floodMetRainAlertTitle: String = "Amaran Hujan / Ribut Aktif (MET)"
    override val floodViewMetAlertsBtn: String = "Lihat Amaran MET"
    override val floodRiverTodayLabel: String = "Aliran Hari Ini"
    override val floodRiverPeakLabel: String = "Kemuncak 7 Hari"
    override val floodRiverChartTitle: String = "Ramalan Aliran Sungai 7 Hari (m³/s)"
    override val floodRiverDailyListTitle: String = "Unjuran Harian Aliran Sungai"
    override val floodRiverTrendRising: String = "Trend Meningkat"
    override val floodRiverTrendFalling: String = "Trend Menurun"
    override val floodRiverTrendStable: String = "Trend Stabil"
    override val floodRiverNoData: String = "Ramalan aliran sungai Open-Meteo belum dapat dimuatkan untuk koordinat ini."
    override val floodOfficialPortalsTitle: String = "Pautan Rasmi Paras Air & Bencana"
    override val floodOpenJpsWaterBtn: String = "Semak Paras Air Sungai (Public InfoBanjir JPS)"
    override val floodOpenJpsWaterSubFormat: String = "Buka jadual paras air rasmi JPS bagi negeri %s (Kod: %s)"
    override val floodOpenJkmPortalBtn: String = "Buka Portal InfoBencana JKM"
    override val floodOpenJkmPortalSub: String = "Rujukan rasmi langsung jumlah mangsa & PPS seluruh Malaysia"
    override val floodGuideTitle: String = "Sumber Data & Cara Kiraan"
    override val floodGuideTapHint: String = "Ketik untuk lihat sumber rasmi & maksud unit"
    override val floodPpsGuideSourceTitle: String = "Sumber Rasmi PPS (InfoBencana JKM v2)"
    override val floodPpsGuideSourceBody: String = "Data PPS aktif, bilangan mangsa, keluarga dan kapasiti diambil daripada portal InfoBencana Jabatan Kebajikan Masyarakat (JKM). Jarak PPS dikira secara offline menggunakan enjin Rust Haversine."
    override val floodPpsGuideDisasterTitle: String = "Banjir vs Bencana Lain"
    override val floodPpsGuideDisasterBody: String = "InfoBencana JKM merekodkan semua PPS yang dibuka termasuk banjir, kebakaran, tanah runtuh atau ribut. Gunakan penapis 'Banjir Sahaja' untuk fokus kepada banjir."
    override val floodPpsGuideBackupTitle: String = "Nota Kestabilan & Kecemasan"
    override val floodPpsGuideBackupBody: String = "Jika pelayan portal JKM mengalami trafik tinggi ketika musim tengkujuh, gunakan butang 'Buka Portal InfoBencana JKM' dan sentiasa patuhi arahan NADMA, APM, BOMBA dan PDRM."
    override val floodRiverGuideSourceTitle: String = "Sumber Ramalan Aliran Sungai (Open-Meteo GloFAS)"
    override val floodRiverGuideSourceBody: String = "Unjuran 7 hari dijana oleh sistem hidrologi global GloFAS melalui Open-Meteo Flood API berdasarkan koordinat kawasan aktif anda."
    override val floodRiverGuideUnitTitle: String = "Apa itu Unit m³/s?"
    override val floodRiverGuideUnitBody: String = "Meter padu sesaat (m³/s) mengukur isi padu air yang mengalir melalui lembangan sungai setiap saat. Ia menunjukkan kecenderungan aliran meningkat atau surut — bukan kedalaman air dalam meter."
    override val floodRiverGuideJpsTitle: String = "Kenapa Paras Air Rasmi Dibuka di Portal JPS?"
    override val floodRiverGuideJpsBody: String = "Public InfoBanjir JPS tidak menyediakan API JSON terbuka untuk bacaan stesen sungai (Normal/Waspada/Amaran/Bahaya). Butang terus JPS membawa anda tepat ke jadual stesen rasmi negeri anda."
    override val digIctBannerNote: String = "Sumber rasmi DOSM / OpenDOSM (Survei ICT & Penggunaan oleh Individu dan Isi Rumah — ICTHS)."
    override val digCodesBannerNote: String = "Kamus kod klasifikasi rasmi DOSM menerusi data.gov.my (msic & mcoicop). Ketik ikon salin untuk menyalin kod."
    override val digUrbanInternetLabel: String = "Internet Bandar"
    override val digRuralInternetShort: String = "Luar Bandar"
    override val digCopiedBadge: String = "Kod disalin"
    override val digGuideTitle: String = "Sumber Data & Cara Kiraan"
    override val digGuideTapHint: String = "Ketik untuk lihat sumber rasmi & kegunaan kod"
    override val digIctGuideSourceTitle: String = "Sumber Rasmi (DOSM / OpenDOSM — ICTHS)"
    override val digIctGuideSourceBody: String = "Statistik akses internet isi rumah, peranti ICT dan penggunaan telefon bimbit diperoleh daripada Survei Penggunaan dan Akses ICT oleh Individu dan Isi Rumah (ICTHS) DOSM melalui OpenDOSM (hh_access_internet, icths_internet_device & icths_mobile_sex)."
    override val digIctGuideHhIndTitle: String = "Akses Isi Rumah vs Penggunaan Individu"
    override val digIctGuideHhIndBody: String = "Peratusan akses internet diukur pada peringkat isi rumah yang mempunyai capaian internet di kediaman, manakala telefon bimbit merujuk kepada peratusan individu (umur 15 tahun ke atas) yang menggunakannya."
    override val digIctGuideStrataTitle: String = "Jurang Bandar vs Luar Bandar"
    override val digIctGuideStrataBody: String = "Strata Bandar dan Luar Bandar menunjukkan tahap liputan capaian digital antara kawasan bandar dengan pedalaman di seluruh Malaysia secara tahunan."
    override val digCodesGuideMsicTitle: String = "Apa itu Kod MSIC?"
    override val digCodesGuideMsicBody: String = "MSIC (Malaysia Standard Industrial Classification) ialah kod 5 digit klasifikasi aktiviti perniagaan & industri rasmi DOSM — kerap digunakan untuk pendaftaran perniagaan SSM, e-Invois LHDN dan banci ekonomi."
    override val digCodesGuideMcoicopTitle: String = "Apa itu Kod MCOICOP?"
    override val digCodesGuideMcoicopBody: String = "MCOICOP ialah kod klasifikasi perbelanjaan isi rumah mengikut tujuan (makanan, utiliti, pengangkutan, kesihatan, dll.) yang digunakan oleh DOSM bagi mengira inflasi CPI dan Survei HIES."
    override val digCodesGuideModeTitle: String = "Carian API Langsung & Mod Rujukan Pantas"
    override val digCodesGuideModeBody: String = "Anda boleh mencari menggunakan perkataan (BM/EN) atau nombor kod terus (cth: 62010 atau 0111). Jika sambungan terhad atau tiada padanan API, aplikasi memaparkan rujukan offline DOSM terbina dalam."
    override val disclaimerBannerShort: String = "Aplikasi bebas pihak ketiga • Bukan aplikasi rasmi kerajaan"
    override val disclaimerSourceLine: String = "Sumber data: data.gov.my (CC BY 4.0) • Ketik untuk info & lesen"
    override val disclaimerEmergencyNote: String = "Data dipaparkan seadanya dan mungkin dicache. Bagi situasi kecemasan, rujuk saluran rasmi MET, NADMA, KKM atau PDRM."
    override val aboutIndependentTitle: String = "Penafian Aplikasi Bebas"
    override val aboutIndependentBody: String = "MYDataHub dibangunkan secara bebas oleh pihak ketiga dan BUKAN aplikasi rasmi, tidak bergabung dengan, serta tidak disokong oleh Kerajaan Malaysia atau mana-mana agensi kerajaan."
    override val aboutLicenseTitle: String = "Lesen & Sumber Data Terbuka (CC BY 4.0)"
    override val aboutSourcesBody: String = "Data diperoleh terus daripada API terbuka awam: data.gov.my, OpenDOSM (DOSM), MET Malaysia, Bank Negara Malaysia (BNM Open API), KPDN (PriceCatcher), JPJ, PDRM, KKM (KKMNOW), KPM dan suapan GTFS terbuka."
    override val aboutPrivacyTitle: String = "Privasi (PDPA 2010)"
    override val aboutPrivacyBody: String = "Aplikasi ini tidak mengumpul, menjejak atau menjual data peribadi pengguna. Jika izin lokasi dibenarkan, koordinat peranti hanya diproses secara offline di dalam telefon bagi memadankan daerah terdekat dan tidak pernah dihantar ke pelayan luar."
    override val aboutOfficialPortalsTitle: String = "Portal Rasmi Sumber Data"
    override val infoScreenTitle: String = "Info, Lesen & Bantuan"
    override val infoDeveloperCredit: String = "Pembangun: Musa Bin Sarudin (MuzRC)"
    override val infoMitLicenseTitle: String = "Lesen Kod Sumber (MIT License)"
    override val infoMitLicenseBody: String = "Kod sumber MYDataHub dilesenkan di bawah MIT License dan disediakan seadanya (\"AS IS\") tanpa sebarang jaminan. Lesen ini hanya terpakai kepada kod aplikasi; data awam kekal di bawah lesen CC BY 4.0 agensi sumber."
    override val infoMitLicenseLinkLabel: String = "Baca Fail LICENSE (MIT) di GitHub"
    override val infoContactDevTitle: String = "Ada Masalah atau Cadangan?"
    override val infoContactDevBody: String = "Jika terdapat ralat data, bug, atau cadangan penambahbaikan, sila hubungi pembangun terus di ruang komen GitHub rasmi aplikasi ini."
    override val infoGithubCommentBtn: String = "Ruang Komen & Lapor Masalah (GitHub)"
    override val infoGithubRepoBtn: String = "Buka Repositori GitHub (MuzRC/MYDataHub)"
    override val infoQuickGuideTitle: String = "Panduan Ringkas Pengguna"
    override val infoGuidePinTip: String = "Ketik ikon Pin pada daerah cuaca atau barang PriceCatcher untuk akses pantas di tab Pantau."
    override val infoGuideCacheTip: String = "Data dicache secara tempatan (Rust zlib) bagi mematuhi had kadar pelayan kerajaan dan mempercepatkan paparan."
    override val infoGuideCsvTip: String = "Data PriceCatcher & JPJ hanya perlu dimuat turun sekali dan diproses terus secara offline di telefon anda."
    override val infoOpenUpdateSettingsBtn: String = "Semak Kemas Kini di Tetapan"
}

object StringsEN : AppStrings {
    override val appName: String = "MYDataHub"
    override val appTagline: String = "Malaysia Open Data Hub"
    override val navHome: String = "Home"
    override val navCategories: String = "Categories"
    override val navWatchlist: String = "Watchlist"
    override val navSettings: String = "Settings"
    override val navInfo: String = "Info"
    override val activeLocationLabel: String = "Global Active Location"
    override val changeLocation: String = "Change"
    override val coreStatusTitle: String = "Core Engine Status"
    override val rustEngineActive: String = "Rust JNI Engine Active"
    override val rustEngineFallback: String = "Kotlin Fallback Mode"
    override val quickCategoriesTitle: String = "Quick Category Shortcuts"
    override val phase0NoticeTitle: String = "Core Architecture Ready (Phase 0)"
    override val phase0NoticeBody: String = "Modular navigation, global location context, Rust compressed cache, BM/EN localization, and manual background updater are live."
    override val updateBannerTitle: String = "New update available"
    override val updateBannerAction: String = "Update"
    override val dashboardRefreshBtn: String = "Refresh"
    override val dashboardWeatherCardTitle: String = "Today's Weather (MET)"
    override val dashboardFuelCardTitle: String = "Weekly Fuel Prices"
    override val dashboardAlertActive: String = "Active Weather Warning"
    override val dashboardViewAll: String = "View Full"
    override val allCategoriesTitle: String = "11 Malaysia Data Categories"
    override val searchCategoryHint: String = "Search categories or datasets..."
    override val statusActive: String = "Active"
    override val statusPhase1Next: String = "Phase 1 Next"
    override val statusComingSoon: String = "Coming Soon"
    override val templateLabel: String = "UI Template"
    override val plannedPhaseLabel: String = "Target Phase"
    override val plannedEndpointsLabel: String = "Planned API Sources"
    override val pinCategorySample: String = "Pin to Watchlist"
    override val unpinCategorySample: String = "Unpin"
    override val templatePreviewTitle: String = "Plug-and-Play Template Ready"
    override val templatePreviewHint: String = "This screen uses a shared modular template ready to bind live api.data.gov.my streams when this phase is enabled."
    override val watchlistTitle: String = "Watchlist"
    override val watchlistEmptyTitle: String = "No pinned items yet"
    override val watchlistEmptyBody: String = "Pin weather districts, fuel prices, PriceCatcher groceries, or favorite categories here for instant monitoring."
    override val removePin: String = "Remove"
    override val settingsTitle: String = "Settings"
    override val sectionLocation: String = "Global Location"
    override val stateLabel: String = "State"
    override val districtLabel: String = "District / City"
    override val sectionAppearance: String = "Language & Appearance"
    override val languageLabel: String = "App Language"
    override val themeLabel: String = "Color Theme"
    override val themeSystem: String = "System"
    override val themeLight: String = "Light"
    override val themeDark: String = "Dark"
    override val sectionStorage: String = "Storage & Rust Cache"
    override val cacheSizeLabel: String = "Compressed API Cache"
    override val clearCacheBtn: String = "Clear Cache"
    override val clearApiCacheOnlyBtn: String = "Clear API Cache Only"
    override val clearAllStorageBtn: String = "Clear All Cache & CSV Files"
    override val cacheClearedMsg: String = "All local cache and CSV files cleared."
    override val apiCacheClearedMsg: String = "API cache cleared. PriceCatcher & JPJ CSV files preserved."
    override val sectionUpdate: String = "App Update (Manual)"
    override val currentVersionLabel: String = "Current Version"
    override val checkUpdateBtn: String = "Check for Updates"
    override val checkingUpdate: String = "Checking latest version from GitHub..."
    override val upToDateMsg: String = "You are already on the latest version."
    override val updateAvailableTitle: String = "New version available"
    override val downloadAndInstallBtn: String = "Download & Auto-Install"
    override val downloadingTitle: String = "Downloading update..."
    override val screenOffSafeHint: String = "Download continues smoothly even when screen is off."
    override val verifyingApkMsg: String = "Verifying APK integrity..."
    override val readyToInstallMsg: String = "Download complete. Ready to install."
    override val installNowBtn: String = "Install Now"
    override val grantInstallPermissionBtn: String = "Allow APK Installs"
    override val installPermissionHint: String = "Please allow installs from this source for seamless auto-install."
    override val cancelDownloadBtn: String = "Cancel"
    override val updateErrorPrefix: String = "Update error: "
    override val sectionAbout: String = "About, Disclaimer & Data License"
    override val attributionBody: String = "Powered by official Malaysia open datasets from data.gov.my under CC BY 4.0 license. This independent app is not an official government app."
    override val dataLoading: String = "Loading data..."
    override val dataCachedPrefix: String = "Local Cached Data"
    override val dataRateLimitedCache: String = "API rate limit active — showing cached local data."
    override val dataErrorRetry: String = "Connection failed. Tap to retry."
    override val closeBtn: String = "Close"
    override val selectLocationTitle: String = "Select Global Location"
    override val locationModeAutoBadge: String = "Auto"
    override val locationModeManualBadge: String = "Manual"
    override val locationAutoToggleTitle: String = "Auto-detect current location"
    override val locationAutoToggleSub: String = "Automatically match nearest district whenever app opens (processed offline)"
    override val locationDetectNowBtn: String = "Detect Current Location"
    override val locationDetectingMsg: String = "Detecting current location..."
    override val locationDetectedFormat: String = "Location detected: %s, %s (~%.0f km)"
    override val locationPermissionDeniedMsg: String = "Location permission denied. Using manual location."
    override val locationDisabledMsg: String = "Device location/GPS is off. Enable location or select manually."
    override val locationOutsideMsiaMsg: String = "Coordinates outside Malaysia. Keeping current manual location."
    override val locationUnavailableMsg: String = "Location signal unavailable right now. Retry or select manually."
    override val locationManualHint: String = "Or select state & district manually:"
    override val weatherTabForecast: String = "7-Day Forecast"
    override val weatherTabAlerts: String = "Warnings"
    override val weatherTabQuakes: String = "Earthquakes"
    override val weatherSearchHint: String = "Search another district/town (e.g. Sandakan)..."
    override val weatherSearchBtn: String = "Search"
    override val weatherResetLocationBtn: String = "My Location"
    override val weatherTodayTitle: String = "Today's Forecast"
    override val weatherMorning: String = "Morning"
    override val weatherAfternoon: String = "Afternoon"
    override val weatherNight: String = "Night"
    override val weatherTempRange: String = "Temp"
    override val weatherSevenDayTitle: String = "Upcoming 7-Day Forecast"
    override val weatherNoForecast: String = "No forecast records found for this area."
    override val weatherNoWarningsTitle: String = "No active weather warnings"
    override val weatherNoWarningsBody: String = "MET Malaysia has not issued any severe weather warnings at the moment."
    override val weatherIssuedLabel: String = "Issued"
    override val weatherValidLabel: String = "Valid until"
    override val weatherNoQuakes: String = "No recent earthquake records from MET Malaysia."
    override val quakeDepthLabel: String = "Depth"
    override val quakeDistanceFromYou: String = "Distance from your location"
    override val quakeRustComputedTag: String = "Rust Haversine Calc"
    override val pinDistrictBtn: String = "Pin This District"
    override val unpinDistrictBtn: String = "Unpin District"
    override val warningAffectsYourState: String = "Affects Your State"
    override val warningAffectsYourDistrict: String = "Affects Your District"
    override val warningAffectedAreasLabel: String = "Affected Areas"
    override val warningSafetyAdviceLabel: String = "Safety Advice"
    override val warningShowFullBtn: String = "View Full Details"
    override val warningHideDetailsBtn: String = "Collapse"
    override val warningMoreAreasFormat: String = "+%d more"
    override val warningMarkReadBtn: String = "Mark as Read"
    override val warningMarkAllReadBtn: String = "Mark All Read"
    override val warningReadBadge: String = "Read"
    override val fuelScreenTitle: String = "Prices & Cost of Living"
    override val fuelEffectiveDateLabel: String = "Effective from"
    override val fuelRon95Label: String = "RON95"
    override val fuelRon97Label: String = "RON97"
    override val fuelDieselPeninsularLabel: String = "Diesel (Peninsular)"
    override val fuelDieselEastMsiaLabel: String = "Diesel (Sabah/Sarawak/Labuan)"
    override val fuelSubsidizedTitle: String = "Subsidized Prices (BUDI)"
    override val fuelMarketPriceTitle: String = "Market Prices (Unsubsidized)"
    override val fuelRon95BudiLabel: String = "RON95 (BUDI95)"
    override val fuelDieselBudiLabel: String = "Diesel (BUDI)"
    override val fuelUnchanged: String = "Unchanged"
    override val fuelPerLitre: String = "/ litre"
    override val fuelTrendChartTitle: String = "Historical Fuel Price Trend (RM)"
    override val fuelRange3M: String = "3 Months"
    override val fuelRange6M: String = "6 Months"
    override val fuelRange1Y: String = "1 Year"
    override val fuelHistoryTitle: String = "Recent Weekly Records"
    override val fuelNoData: String = "Unable to load fuel price data yet."
    override val priceCatcherPhase2Title: String = "PriceCatcher Groceries"
    override val priceCatcherPhase2Body: String = "Compare grocery prices across premises & districts powered by the Rust fast index engine."
    override val sectionAutoSyncNotif: String = "Auto-Refresh & Notifications"
    override val autoSyncToggleTitle: String = "Background data auto-refresh"
    override val autoSyncToggleSub: String = "Periodically refreshes data within api.data.gov.my limits"
    override val syncIntervalLabel: String = "Check Interval"
    override val notifyWarningsTitle: String = "Weather Warning Alerts (MET)"
    override val notifyWarningsScopeLabel: String = "Warning Scope"
    override val notifyScopeMyState: String = "My State"
    override val notifyScopeMyDistrict: String = "My District"
    override val notifyScopeAllMsia: String = "All States"
    override val notifyQuakesTitle: String = "Earthquake Alerts"
    override val notifyFloodPpsTitle: String = "Flood & PPS Alerts (JKM)"
    override val notifyFloodPpsScopeLabel: String = "PPS Alert Scope"
    override val notifyDataUpdatesTitle: String = "Data Update Alerts"
    override val notifyAppUpdatesTitle: String = "App Update Alerts"
    override val notifPermissionNeeded: String = "Allow notifications so weather alerts & updates appear in your notification bar."
    override val grantNotifPermissionBtn: String = "Allow Notifications"
    override val testNotificationBtn: String = "Test Notification"
    override val testNotificationSentMsg: String = "Test notification sent to notification bar."
    override val floatingUpdateTitle: String = "New Update Available"
    override val floatingDownloadNowBtn: String = "Download Now"
    override val floatingLaterBtn: String = "Later"
    override val pricesTabFuel: String = "Fuel Prices"
    override val pricesTabPriceCatcher: String = "PriceCatcher"
    override val pcTitle: String = "Compare Grocery Prices"
    override val pcSubtitle: String = "Official KPDN data (storage.data.gov.my) indexed locally on-device by Rust JNI."
    override val pcDownloadStartBtn: String = "Download & Index State Data"
    override val pcRedownloadBtn: String = "Update CSV Data"
    override val pcDownloadingLabel: String = "Downloading KPDN files..."
    override val pcIndexingRustLabel: String = "Rust engine indexing state data"
    override val pcReadySummaryFormat: String = "%d items • %d stores • Latest: %s"
    override val pcSearchHint: String = "Search groceries (e.g. chicken, eggs, rice, oil)..."
    override val pcAllDistricts: String = "All Districts"
    override val pcAllCategories: String = "All Categories"
    override val pcSortName: String = "Name A-Z"
    override val pcSortCheapest: String = "Cheapest"
    override val pcSortMostStores: String = "Most Stores"
    override val pcCheapestBadge: String = "Cheapest"
    override val pcAvgPriceLabel: String = "Average"
    override val pcPriceRangeLabel: String = "Range"
    override val pcStoresCountFormat: String = "%d stores"
    override val pcNoResults: String = "No matching items found in this area."
    override val pcCompareStoresTitle: String = "Store Price Comparison"
    override val pcCheapestAtLabel: String = "Cheapest at"
    override val pcPinItemBtn: String = "Pin Item"
    override val pcUnpinItemBtn: String = "Unpin"
    override val pcDataSourceNote: String = "Source: KPDN PriceCatcher • Offline Rust JNI Engine"
    override val pcStorageUsageLabel: String = "PriceCatcher Local Data"
    override val pcDashboardCardTitle: String = "PriceCatcher Groceries"
    override val pcDashboardCardHint: String = "Search & compare cheapest grocery prices near you"
    override val transitTitle: String = "Public Transit GTFS"
    override val transitSearchHint: String = "Search route, plate or vehicle ID..."
    override val transitActiveCountFormat: String = "%d active vehicles tracked"
    override val transitNoVehicles: String = "No active vehicles reported by this agency right now."
    override val transitOpenMapBtn: String = "Open Map"
    override val transitSpeedFormat: String = "%.0f km/h"
    override val transitRouteLabel: String = "Route"
    override val transitRadarTitle: String = "Live GPS Distribution"
    override val transitProtobufTag: String = "Rust JNI Protobuf Decoder"
    override val econTitle: String = "Finance, Economy & Labour"
    override val econTabFx: String = "FX & OPR"
    override val econTabInflation: String = "CPI Inflation"
    override val econTabLabour: String = "Labour Force"
    override val econTabEpf: String = "EPF Dividend"
    override val econOprTitle: String = "Overnight Policy Rate (OPR)"
    override val econConverterTitle: String = "Quick MYR Converter"
    override val econAmountMyrHint: String = "Amount RM"
    override val econBuySellFormat: String = "Buy %.4f • Sell %.4f"
    override val econFxTrendTitle: String = "Exchange Rate Trend Chart (MYR)"
    override val econFxRange30D: String = "30 Days"
    override val econFxRange90D: String = "90 Days"
    override val econFxTapCardHint: String = "Tap any currency below to view its trend chart"
    override val econFxSelectedChartTag: String = "Active Chart"
    override val econFxNoHistory: String = "Historical trend is not available for this currency yet."
    override val econFxPeriodChangeLabel: String = "Period change"
    override val econCpiLatestLabel: String = "Core CPI Index"
    override val econCpiYoYLabel: String = "Malaysia Core Inflation (YoY)"
    override val econCpiChartTitle: String = "Consumer Price Index Trend (Core CPI)"
    override val econStateInflationTitle: String = "Inflation by State"
    override val econYourStateInflationLabel: String = "Your State Inflation"
    override val econInflationMomLabel: String = "Monthly (MoM)"
    override val econStateTrendChartTitle: String = "State YoY Inflation Trend (%)"
    override val econAllStatesInflationTitle: String = "All States YoY Inflation Comparison"
    override val econEpfConventionalLabel: String = "EPF Conventional"
    override val econEpfShariahLabel: String = "EPF Shariah"
    override val econEpfChartTitle: String = "EPF Historical Dividend Trend (%)"
    override val econEpfHistoryTitle: String = "Annual EPF Dividend Records"
    override val econEpfNoShariahLabel: String = "Not yet introduced"
    override val econUnemploymentLabel: String = "Unemployment Rate"
    override val econParticipationLabel: String = "Participation Rate"
    override val econEmployedLabel: String = "Employed Persons"
    override val econLabourChartTitle: String = "Unemployment Rate Trend (%)"
    override val econNoData: String = "Unable to load economic data yet."
    override val econGuideTitle: String = "What do these terms mean?"
    override val econGuideTapHint: String = "Tap for a quick guide"
    override val econFxGuideOprTitle: String = "OPR (Overnight Policy Rate)"
    override val econFxGuideOprBody: String = "Bank Negara Malaysia's benchmark interest rate. When OPR rises, floating loan repayments usually rise while fixed deposit returns also increase."
    override val econFxGuideRateTitle: String = "Middle, Buy & Sell Rates"
    override val econFxGuideRateBody: String = "BNM reference rates in Ringgit (MYR). Actual retail rates at banks or money changers may differ slightly."
    override val econFxGuideColorTitle: String = "Trend Chart Colors"
    override val econFxGuideColorBody: String = "Green / negative change means Ringgit strengthened (cheaper to buy foreign currency), while red means Ringgit weakened."
    override val econCpiGuideDiffTitle: String = "State Inflation vs Malaysia Core"
    override val econCpiGuideDiffBody: String = "State inflation tracks all goods & services in your state (including fresh food & fuel), whereas Malaysia Core CPI excludes volatile items."
    override val econCpiGuideIndexTitle: String = "Core CPI Index (e.g. 137.0)"
    override val econCpiGuideIndexBody: String = "Average price level compared to base year 2010 = 100. An index of 137 means core prices are roughly 37% higher than in 2010."
    override val econCpiGuideYoyMomTitle: String = "YoY (Annual) & MoM (Monthly)"
    override val econCpiGuideYoyMomBody: String = "YoY compares this month's prices with the same month last year. MoM compares with last month (negative means average prices dipped slightly)."
    override val econLabourGuideUnempTitle: String = "Unemployment Rate"
    override val econLabourGuideUnempBody: String = "Share of the labour force actively seeking work without a job. Lower rates signal a healthier job market."
    override val econLabourGuideLfprTitle: String = "Participation Rate (LFPR)"
    override val econLabourGuideLfprBody: String = "Share of the working-age population (15–64 years) currently employed or actively looking for work."
    override val econLabourGuideEmpTitle: String = "Employed Persons"
    override val econLabourGuideEmpBody: String = "Estimated total number of individuals currently employed across Malaysia (in millions)."
    override val econEpfGuideConvTitle: String = "EPF Conventional"
    override val econEpfGuideConvBody: String = "Standard EPF retirement account invested across both Shariah and conventional assets."
    override val econEpfGuideShariahTitle: String = "EPF Simpanan Shariah"
    override val econEpfGuideShariahBody: String = "Account managed and invested strictly in accordance with Shariah principles (introduced from 2017)."
    override val econEpfGuideRateTitle: String = "Annual Dividend Rate (%)"
    override val econEpfGuideRateBody: String = "Annual return declared by EPF for that financial year and credited directly into members' savings."
    override val vehTitle: String = "Transport & Vehicles"
    override val vehTabRidership: String = "Rail/Bus Ridership"
    override val vehTabJpj: String = "JPJ Registrations"
    override val vehTabFuelTrend: String = "Fuel Trends"
    override val vehTotalRailLabel: String = "Daily Rail Ridership"
    override val vehTotalBusLabel: String = "Rapid Bus Ridership"
    override val vehRidershipChartTitle: String = "Daily Rail Ridership Trend (k)"
    override val vehRidershipBreakdownTitle: String = "Latest Line Breakdown"
    override val vehJpjIntroTitle: String = "JPJ Vehicle Registration Stats"
    override val vehJpjIntroSub: String = "Official JPJ CSV datasets (storage.data.gov.my) aggregated locally by Rust JNI."
    override val vehJpjDownloadBtn: String = "Download & Analyze JPJ CSV"
    override val vehJpjScopeMalaysia: String = "All Malaysia"
    override val vehJpjTotalRegLabel: String = "Total Registrations"
    override val vehJpjEvHybridLabel: String = "EV & Hybrid"
    override val vehJpjTopMakersTitle: String = "Top Vehicle Makers"
    override val vehJpjFuelTitle: String = "Fuel Type Breakdown"
    override val vehJpjSearchModelHint: String = "Search maker/model (e.g. Bezza, Saga, Myvi, BYD)..."
    override val vehJpjStorageLabel: String = "JPJ Local Data"
    override val vehRegMonthlyTotalLabel: String = "Monthly Registrations"
    override val vehRegEvHybridShareLabel: String = "Monthly EV & Hybrid"
    override val vehRegTrendChartTitle: String = "Monthly Vehicle Registrations Trend (k)"
    override val vehRegEvTrendChartTitle: String = "Monthly EV & Hybrid Registrations Trend"
    override val vehRegFuelBreakdownTitle: String = "Breakdown by Fuel Type"
    override val vehRegTypeBreakdownTitle: String = "Breakdown by Vehicle Type"
    override val vehRegNoData: String = "Unable to load fuel registration data yet."
    override val demoTitle: String = "Demography & Households"
    override val demoTabPop: String = "Population"
    override val demoTabHousehold: String = "Households"
    override val demoTabBirths: String = "Births"
    override val demoStatePopLabel: String = "State Population"
    override val demoDistrictPopLabel: String = "District Population"
    override val demoPopTrendTitle: String = "District Population Trend (k)"
    override val demoDistrictRankingTitle: String = "Population by District"
    override val demoIncomeMedianLabel: String = "Median Income"
    override val demoIncomeMeanLabel: String = "Mean Income"
    override val demoExpenditureLabel: String = "Mean Expenditure"
    override val demoGiniPovertyLabel: String = "Gini & Poverty"
    override val demoDailyBirthsTitle: String = "Daily Live Births Trend (Malaysia)"
    override val demoLatestBirthsLabel: String = "Latest Daily Births"
    override val demoAvgBirthsLabel: String = "30-Day Average"
    override val demoNoData: String = "Unable to load demography data yet."
    override val demoPerMonthLabel: String = "/ month"
    override val demoPovertyPrefix: String = "Poverty"
    override val demoGuideTitle: String = "Data Source & How It Is Calculated"
    override val demoGuideTapHint: String = "Tap for official source & calculation method"
    override val demoHiesBannerSourceNote: String = "Official DOSM HIES survey — combined gross monthly household income, not individual salary."
    override val demoPopGuideSourceTitle: String = "Official Source (DOSM / OpenDOSM)"
    override val demoPopGuideSourceBody: String = "Annual district population estimates from the Department of Statistics Malaysia (DOSM) via official OpenDOSM open data (population_district)."
    override val demoPopGuideMethodTitle: String = "How Population Is Estimated"
    override val demoPopGuideMethodBody: String = "Based on Malaysia Census benchmarks updated yearly using official birth, death, and migration records (covering both citizens and non-citizens)."
    override val demoPopGuideUnitTitle: String = "Units (k & Millions)"
    override val demoPopGuideUnitBody: String = "State total is the sum of all districts. For example, 75.8k represents roughly 75,800 residents."
    override val demoHiesGuideSourceTitle: String = "Official Source (DOSM — HIES Survey)"
    override val demoHiesGuideSourceBody: String = "Fetched directly from the Household Income & Expenditure Survey (HIES) by the Department of Statistics Malaysia via OpenDOSM (hies_district), not app-generated estimates."
    override val demoHiesGuideHowTitle: String = "Whole Household, Not One Person Salary"
    override val demoHiesGuideHowBody: String = "HIES totals gross monthly income of all earners in one household before deductions — including wages, allowances, bonuses, business/farm income, government cash aid, and imputed rent for owner-occupied homes."
    override val demoHiesGuideMedianMeanTitle: String = "Median vs Mean Income"
    override val demoHiesGuideMedianMeanBody: String = "Median is the exact midpoint (half of households earn below it, half above) and better reflects typical households. Mean is usually higher as top-earning households pull the average up."
    override val demoHiesGuideExpTitle: String = "Mean Monthly Expenditure"
    override val demoHiesGuideExpBody: String = "Average monthly spending per household covering food, utilities, transport, housing, and daily necessities."
    override val demoHiesGuideGiniPovTitle: String = "Gini Coefficient & Poverty Rate (PLI)"
    override val demoHiesGuideGiniPovBody: String = "Gini (0 to 1 scale) measures income inequality — lower means more equal. Poverty (%) is the share of households below DOSM official Poverty Line Income (PLI)."
    override val demoBirthsGuideSourceTitle: String = "Official Source (NRD / data.gov.my)"
    override val demoBirthsGuideSourceBody: String = "Official Malaysia-wide daily live birth registrations from the National Registration Department (JPN/NRD) via data.gov.my (births dataset)."
    override val demoBirthsGuideMethodTitle: String = "National Count & 30-Day Average"
    override val demoBirthsGuideMethodBody: String = "Figures show total nationwide live births registered on that date (not a single district), while the 30-day average is calculated from the latest 30 daily records."
    override val demoBirthsGuideLagTitle: String = "Why Is the Latest Date Delayed?"
    override val demoBirthsGuideLagBody: String = "The latest date typically trails today by several days or weeks to account for official birth certificate registration processing at JPN before publication."
    override val safetyTitle: String = "Public Safety"
    override val safetyTabOverview: String = "Overview"
    override val safetyTabDistricts: String = "Districts"
    override val safetyTotalCrimesLabel: String = "Total Index Crimes"
    override val safetyAssaultLabel: String = "Assault Crimes"
    override val safetyPropertyLabel: String = "Property Crimes"
    override val safetyTrendChartTitle: String = "Annual Index Crime Trend"
    override val safetyTypeBreakdownTitle: String = "Crime Type Breakdown (PDRM)"
    override val safetyDistrictRankingTitle: String = "By Police District"
    override val safetyNoData: String = "Unable to load public safety data yet."
    override val safetyTabAadkPrison: String = "AADK/Prisons"
    override val safetyPdrmYearNoticeFormat: String = "Note: Official PDRM open data on data.gov.my is published annually; the latest available release is %s."
    override val safetyChipAadk: String = "AADK Drugs"
    override val safetyChipPrison: String = "Prisons"
    override val safetyAadkBannerNote: String = "Official National Anti-Drugs Agency (AADK) open data via data.gov.my (drug_addicts_drugtype)."
    override val safetyAadkStateTotalLabel: String = "State Cases"
    override val safetyAadkMalaysiaTotalLabel: String = "Malaysia Total"
    override val safetyAadkTrendTitle: String = "Annual Detected Cases Trend"
    override val safetyAadkCategoryTitle: String = "Breakdown by Drug Category"
    override val safetyAadkStateRankingTitle: String = "AADK Cases by State"
    override val safetyAadkNoData: String = "Unable to load AADK data yet."
    override val safetyPrisonAgencyName: String = "Prisons Dept"
    override val safetyPrisonBannerNote: String = "Official Malaysian Prison Department open data via data.gov.my (prisoners_state & prisoners_prison)."
    override val safetyPrisonStateTotalLabel: String = "State Inmates"
    override val safetyPrisonMalaysiaTotalLabel: String = "Malaysia Total"
    override val safetyPrisonMaleLabel: String = "Male Inmates"
    override val safetyPrisonFemaleLabel: String = "Female Inmates"
    override val safetyPrisonTrendTitle: String = "Annual Inmates Trend"
    override val safetyPrisonFacilitiesTitle: String = "Prison Facilities in Your State"
    override val safetyPrisonStateRankingTitle: String = "Prisoners by State"
    override val safetyPrisonNoData: String = "Unable to load Prison Department data yet."
    override val safetyGuideTitle: String = "Data Source & How It Is Calculated"
    override val safetyGuideTapHint: String = "Tap for official source & term definitions"
    override val safetyPdrmGuideSourceTitle: String = "Official PDRM Source & Publication Year"
    override val safetyPdrmGuideSourceBody: String = "Fetched directly from Royal Malaysia Police (PDRM) open data on data.gov.my (crime_district). District crime figures are published annually after official audit, with 2023 being the latest public release."
    override val safetyPdrmGuideIndexTitle: String = "What Are Index Crimes?"
    override val safetyPdrmGuideIndexBody: String = "Index Crimes cover serious reported offences tracked consistently as a public safety benchmark (excluding online scams/commercial crimes, drug offences, and traffic summonses)."
    override val safetyPdrmGuideSplitTitle: String = "Assault vs Property Crimes"
    override val safetyPdrmGuideSplitBody: String = "Assault crimes include murder, rape, robbery, and causing injury. Property crimes include house break-ins, vehicle thefts (cars, motorcycles, lorries/vans), and other thefts."
    override val safetyPdrmGuideIpdTitle: String = "Police District (IPD) vs Administrative District"
    override val safetyPdrmGuideIpdBody: String = "Figures are grouped by PDRM District Police Headquarters (IPD) jurisdictions, whose boundaries may combine nearby towns and differ slightly from local council districts."
    override val safetyAadkGuideSourceTitle: String = "Official Source (AADK — data.gov.my)"
    override val safetyAadkGuideSourceBody: String = "Statistics on drug addicts and substance abusers detected by the National Anti-Drugs Agency (AADK) by state and drug category (drug_addicts_drugtype)."
    override val safetyAadkGuideAtsTitle: String = "What Is ATS?"
    override val safetyAadkGuideAtsBody: String = "ATS (Amphetamine-Type Stimulants) covers synthetic stimulants such as methamphetamine (syabu), yaba (pil kuda), and ecstasy — the largest detected category in Malaysia."
    override val safetyAadkGuideCountTitle: String = "How Cases Are Counted"
    override val safetyAadkGuideCountBody: String = "Counts represent individuals/cases detected and recorded by AADK during that reporting year for the respective state."
    override val safetyPrisonGuideSourceTitle: String = "Official Source (Malaysian Prison Department)"
    override val safetyPrisonGuideSourceBody: String = "Annual inmate statistics published by the Malaysian Prison Department via data.gov.my (prisoners_state for state/gender totals and prisoners_prison for individual institutions)."
    override val safetyPrisonGuideMethodTitle: String = "Counted by Facility Location"
    override val safetyPrisonGuideMethodBody: String = "State totals reflect inmates housed in prisons and correctional centres located within that state during the recorded year, rather than the inmates' home state."
    override val socialTitle: String = "Health & Education"
    override val socialTabHealth: String = "Health (MOH)"
    override val socialTabEducation: String = "Education (MOE)"
    override val healthDailyDonationsLabel: String = "Daily Blood Donations"
    override val healthLast30DaysLabel: String = "30-Day Total"
    override val healthDonationChartTitle: String = "Daily Blood Donations Trend (KKMNOW)"
    override val healthFacilitiesTitle: String = "State Healthcare Facilities"
    override val healthNoData: String = "Unable to load health data yet."
    override val eduTotalSchoolsLabel: String = "Total Schools"
    override val eduTotalStudentsLabel: String = "Total Students"
    override val eduPrimarySecondaryFormat: String = "Primary %s • Secondary %s"
    override val eduDistrictListTitle: String = "Schools & Enrolment by District"
    override val eduNoData: String = "Unable to load education data yet."
    override val healthBannerNote: String = "Official KKMNOW & MOH open data via data.gov.my (daily blood donations, hospital beds & healthcare staff)."
    override val healthBedsTitle: String = "State Hospital Beds (MOH)"
    override val healthStaffTitle: String = "State Healthcare Staff (MOH)"
    override val healthNationalFallbackTag: String = "Malaysia (National)"
    override val eduBannerNote: String = "Official Ministry of Education (MOE) open data via data.gov.my (schools_district & enrolment_school_district)."
    override val eduStudentSplitFormat: String = "Students: Primary %s • Secondary %s"
    override val socialGuideTitle: String = "Data Source & How It Is Calculated"
    override val socialGuideTapHint: String = "Tap for official source & data scope"
    override val healthGuideBloodTitle: String = "Official Blood Donations Source (KKMNOW)"
    override val healthGuideBloodBody: String = "Daily count of blood bags donated at blood centres across Malaysia from KKMNOW official open data (blood_donations_state.csv). If a territory has no state-level split, the app transparently falls back to Malaysia nationwide totals."
    override val healthGuideBedsStaffTitle: String = "Hospital Beds & Healthcare Staff (MOH)"
    override val healthGuideBedsStaffBody: String = "Fetched from hospital_beds and healthcare_staff datasets on data.gov.my. Beds and staff are shown in separate cards because they use different units (bed capacity vs healthcare workforce headcount)."
    override val healthGuideFreqTitle: String = "Update Frequency"
    override val healthGuideFreqBody: String = "KKMNOW blood donation figures update regularly on a near-daily basis, whereas hospital bed capacity and healthcare workforce totals are published annually by MOH."
    override val eduGuideSourceTitle: String = "Official MOE Source (data.gov.my)"
    override val eduGuideSourceBody: String = "School counts and student enrolment figures come directly from official Ministry of Education Malaysia open datasets (schools_district and enrolment_school_district) via api.data.gov.my."
    override val eduGuideScopeTitle: String = "Schools & Enrolment Scope"
    override val eduGuideScopeBody: String = "Covers government and government-aided MOE schools across Primary (SK, SJKC, SJKT, etc.) and Secondary (SMK, SMKA, SBP, etc.) levels. Excludes private schools, international schools, and private kindergartens."
    override val eduGuidePpdTitle: String = "Education District (PPD) vs Administrative District"
    override val eduGuidePpdBody: String = "District groupings follow MOE District Education Office (PPD) jurisdictions, which may occasionally combine nearby sub-districts differently from local council boundaries."
    override val envTitle: String = "Environment & Utilities"
    override val envTabWater: String = "Water Supply"
    override val envTabEnergyAir: String = "Energy & Air"
    override val envWaterConsLabel: String = "Water Usage"
    override val envWaterProdLabel: String = "Water Output"
    override val envDomesticNonDomFormat: String = "Domestic %s • Non-Domestic %s"
    override val envWaterTrendTitle: String = "State Water Usage Trend (MLD)"
    override val envWaterRankingTitle: String = "Water Usage by State (MLD)"
    override val envWaterNoData: String = "Unable to load water utility data yet."
    override val envElecTotalLabel: String = "Electricity Usage"
    override val envElecTrendTitle: String = "Electricity Consumption Trend (GWh)"
    override val envElecSectorTitle: String = "Breakdown by Sector"
    override val envAirPollutantsTitle: String = "Average Air Pollutant Levels"
    override val envEnergyNoData: String = "Unable to load energy & air quality data yet."
    override val envWaterBannerNote: String = "Official National Water Services Commission (SPAN) & DOSM open data via data.gov.my (water_consumption & water_production)."
    override val envEnergyBannerNote: String = "Official Energy Commission / DOSM & Department of Environment (DOE/JAS) open data via data.gov.my (electricity_consumption & air_pollution)."
    override val envEnergyAgencyTitle: String = "Energy & Air Quality • Malaysia"
    override val envGuideTitle: String = "Data Source & How It Is Calculated"
    override val envGuideTapHint: String = "Tap for official source & unit definitions"
    override val envWaterGuideSourceTitle: String = "Official Source (SPAN / DOSM — data.gov.my)"
    override val envWaterGuideSourceBody: String = "Annual treated water consumption and production figures by state are fetched directly from water_consumption and water_production datasets on data.gov.my."
    override val envWaterGuideMldTitle: String = "What Is MLD?"
    override val envWaterGuideMldBody: String = "MLD stands for Million Litres per Day. For example, 1,000 MLD equals 1 billion litres of treated water per day."
    override val envWaterGuideProdConsTitle: String = "Why Is Production Higher Than Usage?"
    override val envWaterGuideProdConsBody: String = "Production measures treated water supplied from treatment plants into the grid, while usage measures metered billed consumption. The gap includes Non-Revenue Water (NRW) such as pipe leaks, flushing, and unmetered use."
    override val envWaterGuideSectorTitle: String = "Domestic vs Non-Domestic"
    override val envWaterGuideSectorBody: String = "Domestic covers residential households, whereas Non-Domestic includes commercial premises, factories/industries, government buildings, and institutions."
    override val envEnergyGuideSourceTitle: String = "Official Energy & Air Sources (data.gov.my)"
    override val envEnergyGuideSourceBody: String = "Electricity consumption by sector (electricity_consumption) and air pollutant concentration averages (air_pollution) are fetched from national open datasets on data.gov.my."
    override val envEnergyGuideGwhTitle: String = "What Is GWh?"
    override val envEnergyGuideGwhBody: String = "GWh stands for Gigawatt-hour (1 GWh = 1,000,000 kWh). For context, a typical Malaysian household consumes roughly 300 to 500 kWh of electricity per month."
    override val envAirGuideDiffTitle: String = "Annual Pollutant Averages vs Real-Time API"
    override val envAirGuideDiffBody: String = "PM2.5, PM10 (µg/m³) and gas readings (ppm) shown here are annual averages across DOE/JAS monitoring stations — not live hourly Air Pollutant Index (API/IPU) scores."
    override val digTitle: String = "Science, Digital & Codes"
    override val digTabIct: String = "Digital & ICT"
    override val digTabCodes: String = "Code Lookup"
    override val digInternetLabel: String = "Internet Access"
    override val digMobileLabel: String = "Mobile Phone"
    override val digComputerLabel: String = "Computer Access"
    override val digBroadbandLabel: String = "Broadband"
    override val digIndicatorsTitle: String = "Household ICT Access Indicators (%)"
    override val digNoData: String = "Unable to load ICT access data yet."
    override val digCodeSearchHint: String = "Search code or description (e.g. palm, 62010, food)..."
    override val digMsicLabel: String = "MSIC (Industry)"
    override val digMcoicopLabel: String = "MCOICOP (Spending)"
    override val digBuiltInRefBadge: String = "DOSM Quick Reference Mode"
    override val digNoCodesFound: String = "No matching codes found."
    override val floodTitle: String = "Flood & PPS"
    override val floodTabPps: String = "PPS & Relief"
    override val floodTabRiverJps: String = "River & JPS"
    override val floodPpsBannerNote: String = "Real-time Temporary Relief Centre (PPS) status from InfoBencana JKM v2 alongside active MET Malaysia rain warnings."
    override val floodRiverBannerNote: String = "7-day river discharge forecast (Open-Meteo GloFAS) for your active coordinates + direct official JPS water level portal link."
    override val floodStatePpsLabel: String = "Active State PPS"
    override val floodMalaysiaPpsLabel: String = "Malaysia Total PPS"
    override val floodVictimsFamiliesFormat: String = "%s victims • %s families"
    override val floodFilterMyState: String = "My State"
    override val floodFilterAllStates: String = "All States"
    override val floodFilterFloodOnly: String = "Flood Only"
    override val floodFilterAllDisasters: String = "All Disasters"
    override val floodSearchPpsHint: String = "Search PPS name, district or state..."
    override val floodNoPpsStateTitle: String = "No active PPS in your state"
    override val floodNoPpsStateBody: String = "InfoBencana JKM currently reports no open Temporary Relief Centres (PPS) in this state."
    override val floodNoPpsMalaysiaTitle: String = "No active PPS nationwide"
    override val floodNoPpsMalaysiaBody: String = "InfoBencana JKM currently reports no active relief centres across Malaysia. Continue monitoring MET weather warnings and JPS river levels."
    override val floodNoPpsMatchFilter: String = "No relief centres match your current filter or search."
    override val floodStateBreakdownTitle: String = "PPS Breakdown by State"
    override val floodActivePpsListTitle: String = "Active Relief Centres (PPS)"
    override val floodCapacityLabel: String = "Capacity"
    override val floodOpenMapBtn: String = "Open Map"
    override val floodDistanceFormat: String = "~%.0f km from your location"
    override val floodMetRainAlertTitle: String = "Active Rain / Storm Alert (MET)"
    override val floodViewMetAlertsBtn: String = "View MET Alerts"
    override val floodRiverTodayLabel: String = "Today's Flow"
    override val floodRiverPeakLabel: String = "7-Day Peak"
    override val floodRiverChartTitle: String = "7-Day River Discharge Forecast (m³/s)"
    override val floodRiverDailyListTitle: String = "Daily River Flow Outlook"
    override val floodRiverTrendRising: String = "Rising Trend"
    override val floodRiverTrendFalling: String = "Falling Trend"
    override val floodRiverTrendStable: String = "Stable Trend"
    override val floodRiverNoData: String = "Open-Meteo river discharge forecast is currently unavailable for these coordinates."
    override val floodOfficialPortalsTitle: String = "Official Water Level & Disaster Portals"
    override val floodOpenJpsWaterBtn: String = "Check River Water Levels (Public InfoBanjir JPS)"
    override val floodOpenJpsWaterSubFormat: String = "Open official JPS station water level table for %s (Code: %s)"
    override val floodOpenJkmPortalBtn: String = "Open InfoBencana JKM Portal"
    override val floodOpenJkmPortalSub: String = "Direct official reference for relief centres and evacuees nationwide"
    override val floodGuideTitle: String = "Data Source & How It Is Calculated"
    override val floodGuideTapHint: String = "Tap for official sources & unit explanations"
    override val floodPpsGuideSourceTitle: String = "Official PPS Source (InfoBencana JKM v2)"
    override val floodPpsGuideSourceBody: String = "Active relief centres, evacuee counts, families, and capacity percentages come from the Social Welfare Department (JKM) InfoBencana portal. Distances are computed offline using the Rust Haversine engine."
    override val floodPpsGuideDisasterTitle: String = "Flood vs Other Disasters"
    override val floodPpsGuideDisasterBody: String = "InfoBencana JKM tracks all open relief centres including floods, fires, landslides, and storms. Use the 'Flood Only' chip to focus strictly on flood evacuations."
    override val floodPpsGuideBackupTitle: String = "Reliability & Emergency Note"
    override val floodPpsGuideBackupBody: String = "During heavy monsoon peaks, the JKM portal may experience high traffic. Use 'Open InfoBencana JKM Portal' as backup and always follow official NADMA, APM, BOMBA, and PDRM instructions."
    override val floodRiverGuideSourceTitle: String = "River Forecast Source (Open-Meteo GloFAS)"
    override val floodRiverGuideSourceBody: String = "7-day forecasts are powered by the Global Flood Awareness System (GloFAS) hydrological model via Open-Meteo Flood API for your active coordinates."
    override val floodRiverGuideUnitTitle: String = "What Does m³/s Mean?"
    override val floodRiverGuideUnitBody: String = "Cubic metres per second (m³/s) measures river discharge volume passing through the basin per second. It signals whether river runoff is building up or receding — not water depth in metres."
    override val floodRiverGuideJpsTitle: String = "Why Do Official Water Levels Open in JPS?"
    override val floodRiverGuideJpsBody: String = "JPS Public InfoBanjir does not expose a public JSON API for station levels (Normal/Alert/Warning/Danger). The direct JPS button opens your state's live official station table directly."
    override val digIctBannerNote: String = "Official DOSM / OpenDOSM data (ICT Use and Access by Individuals and Households Survey — ICTHS)."
    override val digCodesBannerNote: String = "Official DOSM classification lookup via data.gov.my (msic & mcoicop). Tap the copy icon to copy any code."
    override val digUrbanInternetLabel: String = "Urban Internet"
    override val digRuralInternetShort: String = "Rural"
    override val digCopiedBadge: String = "Code copied"
    override val digGuideTitle: String = "Data Source & How It Is Calculated"
    override val digGuideTapHint: String = "Tap for official source & code usage"
    override val digIctGuideSourceTitle: String = "Official Source (DOSM / OpenDOSM — ICTHS)"
    override val digIctGuideSourceBody: String = "Household internet access, ICT device ownership, and mobile phone usage come directly from DOSM's ICT Use and Access by Individuals and Households Survey (ICTHS) via OpenDOSM (hh_access_internet, icths_internet_device & icths_mobile_sex)."
    override val digIctGuideHhIndTitle: String = "Household Access vs Individual Usage"
    override val digIctGuideHhIndBody: String = "Internet access percentage measures households with home internet access, whereas mobile phone usage measures the share of individuals (aged 15+) using a mobile phone."
    override val digIctGuideStrataTitle: String = "Urban vs Rural Strata"
    override val digIctGuideStrataBody: String = "Urban and Rural strata track digital connectivity parity between cities and rural areas across Malaysia on an annual survey basis."
    override val digCodesGuideMsicTitle: String = "What Is an MSIC Code?"
    override val digCodesGuideMsicBody: String = "MSIC (Malaysia Standard Industrial Classification) is DOSM's official 5-digit industry classification code — widely used for SSM business registration, LHDN e-Invoice, and economic censuses."
    override val digCodesGuideMcoicopTitle: String = "What Is an MCOICOP Code?"
    override val digCodesGuideMcoicopBody: String = "MCOICOP classifies household spending by purpose (food, utilities, transport, health, etc.) and is used by DOSM to compute CPI inflation and HIES household expenditure statistics."
    override val digCodesGuideModeTitle: String = "Live API Search & Offline Quick Reference"
    override val digCodesGuideModeBody: String = "Search using keywords (BM/EN) or direct code numbers (e.g. 62010 or 0111). If the API is unavailable or returns no matches, the app falls back to the built-in DOSM offline reference."
    override val disclaimerBannerShort: String = "Independent third-party app • Not an official government app"
    override val disclaimerSourceLine: String = "Data source: data.gov.my (CC BY 4.0) • Tap for info & licenses"
    override val disclaimerEmergencyNote: String = "Data is provided as-is and may be cached. For emergencies, always refer to official MET, NADMA, MOH or PDRM channels."
    override val aboutIndependentTitle: String = "Independent App Disclaimer"
    override val aboutIndependentBody: String = "MYDataHub is an independent third-party application and is NOT an official app, nor affiliated with or endorsed by the Government of Malaysia or any government agency."
    override val aboutLicenseTitle: String = "Open Data License & Sources (CC BY 4.0)"
    override val aboutSourcesBody: String = "Data is fetched directly from official public APIs: data.gov.my, OpenDOSM (DOSM), MET Malaysia, Bank Negara Malaysia (BNM Open API), KPDN (PriceCatcher), JPJ, PDRM, MOH (KKMNOW), MOE and public GTFS feeds."
    override val aboutPrivacyTitle: String = "Privacy (PDPA 2010)"
    override val aboutPrivacyBody: String = "This app does not collect, track or sell personal user data. If location permission is granted, device coordinates are processed strictly offline on-device to match the nearest district and are never transmitted to external servers."
    override val aboutOfficialPortalsTitle: String = "Official Data Source Portals"
    override val infoScreenTitle: String = "Info, Licenses & Support"
    override val infoDeveloperCredit: String = "Developer: Musa Bin Sarudin (MuzRC)"
    override val infoMitLicenseTitle: String = "Source Code License (MIT License)"
    override val infoMitLicenseBody: String = "MYDataHub source code is licensed under the MIT License and provided \"AS IS\" without warranty of any kind. This license covers app code only; public datasets remain under CC BY 4.0 and source agency terms."
    override val infoMitLicenseLinkLabel: String = "Read LICENSE (MIT) on GitHub"
    override val infoContactDevTitle: String = "Issues or Suggestions?"
    override val infoContactDevBody: String = "Found a data bug, display issue, or feature idea? Contact the developer directly in the official GitHub comment & issues section."
    override val infoGithubCommentBtn: String = "Comments & Report Issues (GitHub)"
    override val infoGithubRepoBtn: String = "Open GitHub Repository (MuzRC/MYDataHub)"
    override val infoQuickGuideTitle: String = "Quick User Guide"
    override val infoGuidePinTip: String = "Tap the Pin icon on weather districts or PriceCatcher groceries for instant access in the Watchlist tab."
    override val infoGuideCacheTip: String = "Data is cached locally (Rust zlib) to respect government API rate limits and speed up loading."
    override val infoGuideCsvTip: String = "PriceCatcher & JPJ CSV datasets only need to be downloaded once and are indexed offline on your device."
    override val infoOpenUpdateSettingsBtn: String = "Check Updates in Settings"
}

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.EN) StringsEN else StringsBM

val LocalAppStrings = compositionLocalOf<AppStrings> { StringsBM }
