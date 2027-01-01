package com.maksimowiczm.foodyou.app.ui.food.diary

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.maksimowiczm.foodyou.app.ui.food.diary.component.MealSelectionField
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class PreferredMealTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { content() } }
    }
    companion object { var content: @Composable () -> Unit = {} }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-rDE-w390dp-h844dp-mdpi", application = Application::class)
class PreferredMealScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var activity: ActivityController<PreferredMealTestActivity>
    private val meals = listOf(1L to "Frühstück", 2L to "Mittagessen", 4L to "Snacks")

    @After fun tearDown() {
        if (::activity.isInitialized) activity.close()
        PreferredMealTestActivity.content = {}
    }

    private fun show(content: @Composable () -> Unit) {
        PreferredMealTestActivity.content = content
        activity = Robolectric.buildActivity(PreferredMealTestActivity::class.java).setup()
        compose.waitForIdle()
    }

    @Test fun editorAllowsAutomaticAndSnackPreference() {
        show {
            var selected by rememberSaveable { mutableStateOf<Long?>(null) }
            MealSelectionField(meals, selected, { selected = it }, allowAutomatic = true)
        }
        compose.onNodeWithText("Standardmahlzeit: Automatisch").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNode(isPopup()).captureRoboImage("PreferredMealScreenshotTest.editor-menu.png")
        compose.onNodeWithText("Snacks").performClick()
        compose.onNodeWithText("Standardmahlzeit: Snacks").assertExists()
        compose.onRoot().captureRoboImage("PreferredMealScreenshotTest.editor-snacks.png")
        activity.recreate()
        compose.waitForIdle()
        compose.onNodeWithText("Standardmahlzeit: Snacks").performClick()
        compose.onNodeWithText("Automatisch").performClick()
        compose.onNodeWithText("Standardmahlzeit: Automatisch").assertExists()
    }
}
