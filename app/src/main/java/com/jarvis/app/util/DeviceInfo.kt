package com.jarvis.app.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import com.jarvis.app.data.LlmClient
import okhttp3.Request
import org.json.JSONObject

data class BatteryState(val percent: Int, val tempC: Float, val charging: Boolean)
data class WeatherState(val tempC: Double, val windKmh: Double, val label: String)

object DeviceInfo {
    fun battery(ctx: Context): BatteryState {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val temp = (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryState(level * 100 / scale, temp, charging)
    }

    /** Returns (lat, lon) from last known location, or null if no permission / no fix. */
    fun location(ctx: Context): Pair<Double, Double>? {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        return loc.latitude to loc.longitude
    }

    /** Open-Meteo, free, no API key. */
    fun weather(ctx: Context): WeatherState? {
        val loc = location(ctx) ?: return null
        return try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=${loc.first}&longitude=${loc.second}&current_weather=true"
            LlmClient.http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                val c = JSONObject(r.body!!.string()).getJSONObject("current_weather")
                WeatherState(c.getDouble("temperature"), c.getDouble("windspeed"), code(c.getInt("weathercode")))
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun code(c: Int) = when (c) {
        0 -> "Clear"; 1, 2, 3 -> "Cloudy"; 45, 48 -> "Fog"
        in 51..67 -> "Rain"; in 71..77 -> "Snow"; in 80..82 -> "Showers"; in 95..99 -> "Thunderstorm"
        else -> "—"
    }
}
