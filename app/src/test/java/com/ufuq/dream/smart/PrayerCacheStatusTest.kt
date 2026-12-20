package com.ufuq.dream.smart

import android.os.Looper
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28,34])
class PrayerCacheStatusTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val options = SmartSettings(prayers = true)
    private val city = SaudiCities.find(options.prayerCity)
    private val query = PrayerRequest(LocalDate.of(2026,11,2),city,0,false)
    private val first = Instant.parse("2026-11-02T10:00:00Z").toEpochMilli()
    private val last = query.date.plusDays(29)
    private fun fixture(name: String) = javaClass.getResourceAsStream("/smart/$name.json")!!.bufferedReader().use{it.readText()}
    private fun atStart(date: LocalDate) = date.atStartOfDay(city.zoneId).toInstant().toEpochMilli()

    @Before fun reset() {
        listOf("smart_prayer_calendar","smart_prayer_api_cache","smart_clock_anchor").forEach {
            context.getSharedPreferences(it,0).edit().clear().commit()
        }
        DeviceTime.reset()
    }

    @Test fun reportsContiguousInclusiveDatesOnlyForMatchingCityMethodAndAsr() {
        val reader = PrayerCacheStatusReader(context)
        PrayerCalendarCache(context).write(query,fixture("aladhan-range"),first)
        assertEquals(PrayerCacheStatus(city,PrayerCacheState.SAVED,last),reader.status(options,first))
        assertEquals(last,reader.status(options,atStart(last)).through)
        for (other in listOf(options.copy(prayerCity="makkah"),options.copy(prayerMethod=1),options.copy(hanafiAsr=true))) {
            assertEquals(PrayerCacheState.NOT_SAVED,reader.status(other,first).state)
        }
        assertEquals(PrayerCacheState.NOT_SAVED,reader.status(options,first-120000).state)
    }

    @Test fun noCountdownFromExpiredRowsOrMissingTomorrow() {
        val reader = PrayerCacheStatusReader(context)
        val session = PrayerApiSession(context,{})
        PrayerCalendarCache(context).write(query,fixture("aladhan-range"),first)
        val lastRequest = query.copy(date=last)
        val lastDay = session.read(lastRequest,atStart(last))!!
        val afterLastPrayer = lastDay.entries.last().instant.plusSeconds(1)
        assertNull(lastDay.next(afterLastPrayer,session.read(lastRequest.copy(date=last.plusDays(1)),afterLastPrayer.toEpochMilli())))
        val dayAfter = atStart(last.plusDays(1))
        assertEquals(PrayerCacheStatus(city,PrayerCacheState.EXPIRED),reader.status(options,dayAfter))
        assertNull(session.read(lastRequest,dayAfter))
        assertNull(session.read(lastRequest.copy(date=last.plusDays(1)),dayAfter))
    }

    @Test fun legacySingleDayIsNotReportedAsRollingOrUsedPastItsAgeLimit() {
        val reader = PrayerCacheStatusReader(context)
        val cache = PrayerApiCache(context)
        cache.write(query,fixture("aladhan-response"),first)
        assertEquals(PrayerCacheStatus(city,PrayerCacheState.SAVED_DAY),reader.status(options,first))
        // The stored day still matches, but its old 48-hour age limit does not.
        cache.write(query,fixture("aladhan-response"),first-49*3600000L)
        assertEquals(PrayerCacheState.NOT_SAVED,reader.status(options,first).state)
        assertNull(PrayerApiSession(context,{}).read(query,first))
    }

    @Test fun partialCalendarCannotClaimCoverageAndCalculationDoesNotDependOnCache() {
        val reader = PrayerCacheStatusReader(context)
        val cache = PrayerCalendarCache(context)
        val raw = JSONObject(fixture("aladhan-range"))
        raw.getJSONArray("data").remove(1)
        assertThrows(IllegalArgumentException::class.java) { cache.write(query,raw.toString(),first) }
        assertEquals(PrayerCacheState.NOT_SAVED,reader.status(options,first).state)
        assertEquals(PrayerCacheState.LOCAL_CALCULATION,reader.status(options.copy(prayerSource=1),first).state)
        assertEquals(PrayerCacheState.DISABLED,reader.status(options.copy(prayers=false),first).state)
        assertEquals(PrayerCacheState.INVALID_CLOCK,reader.status(options,0).state)
    }

    @Test fun writesRefreshTheStatusObserverAndUnregisterStopsUpdates() {
        val reader = PrayerCacheStatusReader(context)
        var changes = 0
        val unsubscribe = reader.observe { changes++ }
        val cache = PrayerCalendarCache(context)
        cache.write(query,fixture("aladhan-range"),first)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1,changes)
        unsubscribe()
        cache.write(query,fixture("aladhan-range"),first+1000)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1,changes)
    }
}
