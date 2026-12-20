package com.ufuq.dream

import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 34], qualifiers = "w960dp-h540dp-land-xhdpi")
class QuickSetupTest {
    private fun ok(view: View) {
        assertTrue(view.requestFocus())
        view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test fun quickSetupHasRemotePathAndOnlyOpensSystemSettings() {
        val context = RuntimeEnvironment.getApplication()
        val repository = SettingsRepository(context)
        repository.save(repository.load().copy(language = "en"))
        val before = repository.load()
        val originalDream = Settings.Secure.getString(context.contentResolver, "screensaver_components")
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        try {
            val a = controller.get()
            val root = a.window.decorView
            val quick = root.findViewWithTag<TextView>("quick_setup")
            val preview = root.findViewWithTag<View>("full_screen_preview")
            assertEquals("Quick setup", quick.text.toString())
            assertEquals(quick.id, preview.nextFocusRightId)
            assertSame(quick, preview.focusSearch(View.FOCUS_RIGHT))
            ok(quick)
            val dialog = ShadowDialog.getLatestDialog()
            val tryStep = dialog.window!!.decorView.findViewWithTag<View>("setup_preview")
            val city = dialog.window!!.decorView.findViewWithTag<View>("setup_city")
            val activate = dialog.window!!.decorView.findViewWithTag<View>("setup_activate")
            assertTrue(tryStep.hasFocus())
            assertEquals(city.id, tryStep.nextFocusDownId)
            assertEquals(activate.id, city.nextFocusDownId)
            ok(tryStep)
            assertEquals(PreviewActivity::class.java.name, shadowOf(a).nextStartedActivity.component?.className)
            assertTrue(dialog.isShowing)
            ok(activate)
            assertEquals(Settings.ACTION_DREAM_SETTINGS, shadowOf(a).nextStartedActivity.action)
            assertEquals(before, repository.load())
            assertEquals(originalDream, Settings.Secure.getString(context.contentResolver, "screensaver_components"))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test fun chosenCityEnablesPrayersOnlyAfterExplicitSave() {
        val repository = SettingsRepository(RuntimeEnvironment.getApplication())
        val before = repository.load()
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        try {
            val a = controller.get()
            val root = a.window.decorView
            // Starting from Smart information also must not steal focus from Save.
            root.findViewWithTag<View>("section_3").requestFocus()
            ok(root.findViewWithTag("quick_setup"))
            ok(ShadowDialog.getLatestDialog().window!!.decorView.findViewWithTag("setup_city"))
            ok(ShadowDialog.getLatestDialog().window!!.decorView.findViewWithTag("choice_3"))
            shadowOf(a.mainLooper).idle()
            assertEquals("jeddah", a.draft.current.smart.prayerCity)
            assertTrue(a.draft.current.smart.prayers)
            assertEquals(before, repository.load())
            val save = root.findViewWithTag<View>("save")
            assertTrue(save.hasFocus())
            assertTrue(root.findViewWithTag<TextView>("prayer_cache_status").text.toString().startsWith("جدة ·"))
            ok(save)
            assertEquals("jeddah", repository.load().smart.prayerCity)
            assertTrue(repository.load().smart.prayers)
            assertFalse(a.draft.dirty)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
