package com.muzrc.mydatahub.core.location

import com.muzrc.mydatahub.core.nativebridge.RustCore

data class DistrictLocation(
    val state: String,
    val district: String,
    val lat: Double,
    val lon: Double,
    val isEastMalaysia: Boolean = false
)

data class NearestLocationMatch(
    val location: DistrictLocation,
    val distanceKm: Double,
    val isWithinMalaysiaBounds: Boolean
)

object MalaysiaLocations {

    val all: List<DistrictLocation> = listOf(
        // Sabah
        DistrictLocation("Sabah", "Beaufort", 5.3473, 115.7455, true),
        DistrictLocation("Sabah", "Kota Kinabalu", 5.9804, 116.0735, true),
        DistrictLocation("Sabah", "Sandakan", 5.8402, 118.1179, true),
        DistrictLocation("Sabah", "Tawau", 4.2448, 117.8912, true),
        DistrictLocation("Sabah", "Lahad Datu", 5.0268, 118.3270, true),
        DistrictLocation("Sabah", "Keningau", 5.3378, 116.1602, true),
        DistrictLocation("Sabah", "Papar", 5.7333, 115.9333, true),
        DistrictLocation("Sabah", "Kudat", 6.8831, 116.8466, true),
        DistrictLocation("Sabah", "Semporna", 4.4818, 118.6112, true),
        DistrictLocation("Sabah", "Ranau", 5.9538, 116.6641, true),
        // Sarawak
        DistrictLocation("Sarawak", "Kuching", 1.5533, 110.3592, true),
        DistrictLocation("Sarawak", "Miri", 4.3995, 113.9914, true),
        DistrictLocation("Sarawak", "Sibu", 2.2873, 111.8305, true),
        DistrictLocation("Sarawak", "Bintulu", 3.1667, 113.0333, true),
        // W.P.
        DistrictLocation("W.P. Kuala Lumpur", "Kuala Lumpur", 3.1390, 101.6869, false),
        DistrictLocation("W.P. Putrajaya", "Putrajaya", 2.9264, 101.6964, false),
        DistrictLocation("W.P. Labuan", "Labuan", 5.2831, 115.2308, true),
        // Selangor
        DistrictLocation("Selangor", "Shah Alam", 3.0738, 101.5183, false),
        DistrictLocation("Selangor", "Petaling Jaya", 3.1073, 101.6067, false),
        DistrictLocation("Selangor", "Klang", 3.0449, 101.4456, false),
        DistrictLocation("Selangor", "Kajang", 2.9935, 101.7874, false),
        // Johor
        DistrictLocation("Johor", "Johor Bahru", 1.4927, 103.7414, false),
        DistrictLocation("Johor", "Batu Pahat", 1.8548, 102.9325, false),
        DistrictLocation("Johor", "Muar", 2.0442, 102.5689, false),
        DistrictLocation("Johor", "Kluang", 2.0301, 103.3185, false),
        // Pulau Pinang
        DistrictLocation("Pulau Pinang", "George Town", 5.4141, 100.3288, false),
        DistrictLocation("Pulau Pinang", "Butterworth", 5.3991, 100.3638, false),
        // Perak
        DistrictLocation("Perak", "Ipoh", 4.5975, 101.0901, false),
        DistrictLocation("Perak", "Taiping", 4.8500, 100.7333, false),
        // Pahang
        DistrictLocation("Pahang", "Kuantan", 3.8077, 103.3260, false),
        DistrictLocation("Pahang", "Temerloh", 3.4506, 102.4176, false),
        // Kedah & Perlis
        DistrictLocation("Kedah", "Alor Setar", 6.1248, 100.3678, false),
        DistrictLocation("Kedah", "Sungai Petani", 5.6470, 100.4877, false),
        DistrictLocation("Perlis", "Kangar", 6.4414, 100.1986, false),
        // Kelantan & Terengganu
        DistrictLocation("Kelantan", "Kota Bharu", 6.1254, 102.2381, false),
        DistrictLocation("Terengganu", "Kuala Terengganu", 5.3296, 103.1370, false),
        // Negeri Sembilan & Melaka
        DistrictLocation("Negeri Sembilan", "Seremban", 2.7297, 101.9381, false),
        DistrictLocation("Melaka", "Melaka Tengah", 2.1896, 102.2501, false)
    )

    val states: List<String> = all.map { it.state }.distinct()

    fun districtsFor(state: String): List<DistrictLocation> =
        all.filter { it.state.equals(state, ignoreCase = true) }

    fun find(state: String, district: String): DistrictLocation =
        all.firstOrNull {
            it.state.equals(state, ignoreCase = true) &&
                it.district.equals(district, ignoreCase = true)
        } ?: all.first()

    /**
     * Matches raw device coordinates to the closest Malaysian district offline
     * using the native Rust Haversine engine (with Kotlin fallback).
     */
    fun findNearest(
        lat: Double,
        lon: Double,
        maxDistanceKm: Double = 250.0
    ): NearestLocationMatch {
        var bestLoc = all.first()
        var bestDist = Double.MAX_VALUE

        for (loc in all) {
            val dist = RustCore.haversineKm(lat, lon, loc.lat, loc.lon)
            if (dist < bestDist) {
                bestDist = dist
                bestLoc = loc
            }
        }

        val inGeoBox = lat in 0.8..7.6 && lon in 99.4..119.5
        return NearestLocationMatch(
            location = bestLoc,
            distanceKm = bestDist,
            isWithinMalaysiaBounds = inGeoBox && bestDist <= maxDistanceKm
        )
    }
}
