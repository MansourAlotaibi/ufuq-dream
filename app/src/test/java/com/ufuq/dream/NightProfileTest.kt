package com.ufuq.dream

import android.view.View
import android.widget.TextView
import com.ufuq.dream.smart.DeviceTime
import com.ufuq.dream.smart.SmartSettings
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28,34],qualifiers="w960dp-h540dp-land-xhdpi")
class NightProfileTest {
    @get:Rule val saudiTimeZone = SaudiTimeZoneRule()
    private val context get() = RuntimeEnvironment.getApplication()
    private fun at(time: String) = Date.from(LocalDateTime.parse("2026-11-03T$time").atZone(ZoneId.systemDefault()).toInstant())
    @Before fun reset() {
        context.getSharedPreferences("dream_settings",0).edit().clear().commit()
        DeviceTime.reset()
    }

    @Test fun localWindowSpansMidnightAndStartsOnlyAfterOptIn() {
        assertFalse(NightMode.quietProfile(at("21:59"),true))
        assertTrue(NightMode.quietProfile(at("22:00"),true))
        assertTrue(NightMode.quietProfile(at("00:00"),true))
        assertTrue(NightMode.quietProfile(at("06:29"),true))
        assertFalse(NightMode.quietProfile(at("06:30"),true))
        assertFalse(NightMode.quietProfile(at("23:30"),false))
    }

    @Test fun profilePersistsIndependentlyAndNeverOverwritesDaytimeOptions() {
        val repo=SettingsRepository(context)
        assertFalse(repo.load().nightProfile)
        val baseline=repo.load().copy(nightProfile=true,seconds=true,smart=SmartSettings(
            prayers=true,prayerCity="jeddah",prayerMethod=1,hanafiAsr=true,weather=true,reflectionMode=4,occasion=3,prayerSource=1
        ))
        repo.save(baseline)
        val saved=repo.load()
        val quiet=NightMode.quietSettings(saved)
        assertTrue(saved.nightProfile)
        assertFalse(saved.nightDim)
        assertTrue(saved.seconds)
        assertTrue(saved.smart.weather)
        assertTrue(saved.smart.hasReflection)
        assertFalse(quiet.seconds)
        assertFalse(quiet.smart.weather)
        assertFalse(quiet.smart.hasReflection)
        assertEquals(0,quiet.smart.occasion)
        assertTrue(quiet.smart.prayers)
        assertEquals("jeddah",quiet.smart.prayerCity)
        assertEquals(1,quiet.smart.prayerMethod)
        assertEquals(1,quiet.smart.prayerSource)
        assertTrue(quiet.smart.hanafiAsr)
        assertEquals(saved,repo.load())
    }

    @Test fun nightShowsOnlyClockAndAvailableNextPrayerThenRestoresDaytimeWidgets() {
        val repo=SettingsRepository(context)
        var value=repo.load().copy(smart=SmartSettings(
            prayers=true,prayerSource=1,weather=true,reflectionMode=1
        ))
        val display=AmbientDisplay(context,{value},imageLimit=640)
        fun tagged(tag:String)=display.findViewWithTag<View>(tag)
        fun visible(tag:String)=tagged(tag).visibility==View.VISIBLE
        fun prayerGrid()=(tagged("prayer_0").parent as View).visibility
        fun refresh(time:String){display.testNow=at(time);display.refresh()}
        try{
            refresh("23:45")
            assertTrue(visible("place_label"))
            assertTrue(visible("supplementary_row"))
            assertEquals(View.VISIBLE,prayerGrid())
            assertEquals(0f,display.backgroundRenderer.nightLevel,0f)

            value=value.copy(nightProfile=true)
            refresh("23:45")
            assertTrue(visible("clock_digits"))
            assertFalse(visible("place_label"))
            assertFalse(visible("supplementary_row"))
            assertEquals(View.GONE,prayerGrid())
            assertTrue(visible("prayer_header"))
            val prayer=(tagged("prayer_header") as TextView).text.toString()
            assertTrue(prayer.contains("الفجر"))
            assertFalse(prayer.contains("الرياض"))
            assertEquals(NightMode.BACKGROUND_DIM,display.backgroundRenderer.nightLevel,0f)

            refresh("06:30")
            assertTrue(visible("place_label"))
            assertTrue(visible("supplementary_row"))
            assertEquals(View.VISIBLE,prayerGrid())
            assertEquals(0f,display.backgroundRenderer.nightLevel,0f)

            value=value.copy(smart=value.smart.copy(prayers=false))
            refresh("23:45")
            assertEquals(View.GONE,display.smartPanel.visibility)
        }finally{display.stop()}
    }
}
