package com.atlas.app.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Fmt {

    fun distance(meters: Double): String =
        if (meters >= 1000) String.format(Locale.US, "%.2f km", meters / 1000.0)
        else String.format(Locale.US, "%.0f m", meters)

    fun duration(sec: Long): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    /** pace dalam detik/km */
    fun pace(secPerKm: Double): String {
        if (secPerKm <= 0 || secPerKm.isInfinite() || secPerKm.isNaN()) return "--'--\"/km"
        val total = secPerKm.toInt()
        return String.format(Locale.US, "%d'%02d\"/km", total / 60, total % 60)
    }

    fun timeAgo(epochMillis: Long): String {
        val diff = System.currentTimeMillis() - epochMillis
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        return when {
            diff < minute -> "baru saja"
            diff < hour -> "${diff / minute} menit lalu"
            diff < day -> "${diff / hour} jam lalu"
            diff < 7 * day -> "${diff / day} hari lalu"
            else -> date(epochMillis)
        }
    }

    fun date(epochMillis: Long): String =
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(epochMillis))
}
