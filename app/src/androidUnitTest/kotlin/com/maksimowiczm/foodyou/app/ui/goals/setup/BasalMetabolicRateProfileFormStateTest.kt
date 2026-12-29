package com.maksimowiczm.foodyou.app.ui.goals.setup

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maksimowiczm.foodyou.goals.domain.entity.BasalMetabolicRateProfile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.Robolectric
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class BasalMetabolicRateProfileFormStateTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var activity: ActivityController<ComponentActivity>
    private lateinit var form: BasalMetabolicRateProfileFormState
    private val profile = mutableStateOf(BasalMetabolicRateProfile.Empty.copy(weightKg = 109.0))

    @After
    fun tearDown() {
        if (::activity.isInitialized) activity.close()
        stopKoin()
    }

    private fun show() {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity.get().setContent {
            form = rememberBasalMetabolicRateProfileFormState(profile.value)
        }
        compose.waitForIdle()
    }

    private fun syncWeight(weightKg: Double) {
        compose.runOnIdle { profile.value = profile.value.copy(weightKg = weightKg) }
        compose.waitForIdle()
    }

    @Test
    fun untouchedWeightFollowsASyncWhileTheFormIsOpen() {
        show()

        syncWeight(113.0)

        assertEquals("113", form.weightKg.textFieldState.text.toString())
        assertEquals(113.0, form.intoProfile().weightKg!!, 0.0)
        assertFalse(form.isModified)
    }

    @Test
    fun editedWeightIsKeptWhenASyncFinishes() {
        show()
        compose.runOnIdle { form.weightKg.textFieldState.setTextAndPlaceCursorAtEnd("111") }
        compose.waitForIdle()

        syncWeight(113.0)

        assertEquals(111.0, form.intoProfile().weightKg!!, 0.0)
        assertTrue(form.isModified)
    }
}
