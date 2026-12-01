package com.atlas.app.util

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Titik koordinat sederhana yang dipakai di seluruh layer (UI, Room, service)
 * supaya tidak bergantung langsung ke class Google Maps.
 */
data class GeoPoint(val lat: Double, val lng: Double)

object Geo {

    /** Jarak dua koordinat dalam meter (haversine). */
    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val earthRadius = 6371000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * earthRadius * asin(min(1.0, sqrt(h)))
    }

    /** Geser sebuah titik sejauh [meters] ke arah [bearingDeg] (0 = utara). */
    fun offset(from: GeoPoint, meters: Double, bearingDeg: Double): GeoPoint {
        val earthRadius = 6371000.0
        val angular = meters / earthRadius
        val bearing = Math.toRadians(bearingDeg)
        val lat1 = Math.toRadians(from.lat)
        val lng1 = Math.toRadians(from.lng)

        val lat2 = asin(sin(lat1) * cos(angular) + cos(lat1) * sin(angular) * cos(bearing))
        val lng2 = lng1 + kotlin.math.atan2(
            sin(bearing) * sin(angular) * cos(lat1),
            cos(angular) - sin(lat1) * sin(lat2)
        )
        return GeoPoint(Math.toDegrees(lat2), Math.toDegrees(lng2))
    }
}
