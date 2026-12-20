package com.ufuq.dream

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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 34], qualifiers = "w960dp-h540dp-land-xhdpi")
class FullScreenPreviewEntryTest {
    @Test fun previewIsLocalizedReachableWithRemoteAndDoesNotSaveTheDraft() {
        val repo = SettingsRepository(RuntimeEnvironment.getApplication())
        for ((language, expectedLabel) in listOf("ar" to "جرّب أفق بملء الشاشة", "en" to "Try Ufuq full screen")) {
            repo.save(repo.load().copy(language = language, greetingText = "Saved"))
            val before = repo.load()
            val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
            try {
                val activity = controller.get()
                val root = activity.window.decorView
                val preview = root.findViewWithTag<TextView>("full_screen_preview")
                val tab = root.findViewWithTag<View>("section_0")
                assertEquals(expectedLabel, preview.text.toString())
                assertTrue(preview.isFocusable)
                assertTrue(tab.hasFocus())
                assertEquals(preview.id, tab.nextFocusUpId)
                assertEquals(tab.id, preview.nextFocusDownId)
                assertSame(preview, tab.focusSearch(View.FOCUS_UP))
                assertTrue(preview.requestFocus())
                activity.draft.update(before.copy(greetingText = "Unsaved"))
                preview.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
                preview.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
                shadowOf(activity.mainLooper).idle()
                val launched = shadowOf(activity).nextStartedActivity
                assertEquals(PreviewActivity::class.java.name, launched.component?.className)
                assertNull(launched.extras)
                assertEquals(before, repo.load())
                assertTrue(activity.draft.dirty)
                assertEquals("Unsaved", activity.draft.current.greetingText)
            } finally {
                controller.pause().stop().destroy()
            }
        }
    }
}
