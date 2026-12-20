package com.ufuq.dream.smart

import android.content.Context
import android.content.SharedPreferences
import java.time.Instant
import java.time.LocalDate

enum class PrayerCacheState { DISABLED, LOCAL_CALCULATION, SAVED, SAVED_DAY, EXPIRED, NOT_SAVED, INVALID_CLOCK }

data class PrayerCacheStatus(
    val city: AmbientCity,
    val state: PrayerCacheState,
    /** Inclusive last day of validated contiguous coverage, for SAVED only. */
    val through: LocalDate? = null
)

/** Settings-only status. Uses the same validators as the display and never starts I/O to the network. */
class PrayerCacheStatusReader(context: Context) {
    private val calendar = PrayerCalendarCache(context)
    private val daily = PrayerApiCache(context)
    private val prefs = listOf(context.applicationContext.getSharedPreferences("smart_prayer_calendar", Context.MODE_PRIVATE),
        context.applicationContext.getSharedPreferences("smart_prayer_api_cache", Context.MODE_PRIVATE))
    init { DeviceTime.initialize(context) }

    fun status(settings: SmartSettings, now: Long): PrayerCacheStatus {
        val city = SaudiCities.find(settings.prayerCity)
        fun result(state: PrayerCacheState, through: LocalDate? = null) = PrayerCacheStatus(city, state, through)
        if (!settings.prayers) return result(PrayerCacheState.DISABLED)
        if (!DeviceTime.valid(now)) return result(PrayerCacheState.INVALID_CLOCK)
        if (settings.prayerSource != 0) return result(PrayerCacheState.LOCAL_CALCULATION)
        val today = Instant.ofEpochMilli(now).atZone(city.zoneId).toLocalDate()
        val request = PrayerRequest(today, city, settings.prayerMethod, settings.hanafiAsr)
        val snapshot = calendar.validatedSnapshot(request,now)
        val covered = snapshot?.coverage(request) ?: 0
        if (covered > 0) return result(PrayerCacheState.SAVED, today.plusDays(covered.toLong() - 1))
        // Old one-day entries have a separate age limit and do not imply a rolling range.
        if (daily.read(request,now) != null) return result(PrayerCacheState.SAVED_DAY)
        if (snapshot?.days?.lastOrNull()?.request?.date?.let { it < today } == true)
            return result(PrayerCacheState.EXPIRED)
        return result(PrayerCacheState.NOT_SAVED)
    }

    /** Preferences listeners run on the main thread; the returned callback unregisters both. */
    fun observe(onChanged: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChanged() }
        prefs.forEach { it.registerOnSharedPreferenceChangeListener(listener) }
        return { prefs.forEach { it.unregisterOnSharedPreferenceChangeListener(listener) } }
    }
}
