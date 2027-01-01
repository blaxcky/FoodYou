package com.maksimowiczm.foodyou.app.ui.home.meals.card

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.maksimowiczm.foodyou.app.ui.home.meals.settings.EatingOutKcalDialog
import com.maksimowiczm.foodyou.common.domain.food.FoodSource
import com.maksimowiczm.foodyou.common.domain.food.NutritionFacts
import com.maksimowiczm.foodyou.food.domain.entity.FoodId
import com.maksimowiczm.foodyou.food.domain.entity.Product
import com.maksimowiczm.foodyou.fooddiary.domain.entity.EatingOutPortion
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-rDE-w360dp-h640dp-hdpi", application = Application::class)
class QuickCaptureSheetScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var activity: ActivityController<ComponentActivity>? = null

    @After
    fun tearDown() {
        activity?.close()
    }

    @Test
    fun portionsShowTheirEnergyBeforeTheyAreLogged() {
        var logged: Pair<String, Double>? = null
        showSheet(onEatingOutClick = { name, kcal -> logged = name to kcal })
        compose.onRoot().captureRoboImage("QuickCaptureSheetScreenshotTest.portions.png")

        compose.onNodeWithText("1000 kcal").assertExists()
        compose.onNodeWithText("2000 kcal").assertExists()
        compose.onNodeWithText("1700 kcal").performClick()

        compose.runOnIdle { assertEquals("Auswärts gegessen: Viel" to 1700.0, logged) }
    }

    @Test
    fun portionsFitWithALargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        showSheet()
        compose.onRoot().captureRoboImage("QuickCaptureSheetScreenshotTest.large-font.png")
    }

    @Test
    fun energyOfAPortionCanBeChangedButNotToZero() {
        var saved: Double? = null
        show {
            EatingOutKcalDialog(
                portion = EatingOutPortion.Large,
                kcal = 1500.0,
                onDismiss = {},
                onSave = { saved = it },
            )
        }
        compose.onNode(isDialog()).captureRoboImage("QuickCaptureSheetScreenshotTest.edit.png")

        compose.onNode(hasSetTextAction()).performTextReplacement("0")
        compose.onNodeWithText("Speichern").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement("1700")
        compose.onNodeWithText("Speichern").performClick()

        compose.runOnIdle { assertEquals(1700.0, saved) }
    }

    private fun showSheet(onEatingOutClick: (String, Double) -> Unit = { _, _ -> }) {
        show {
            QuickCaptureSheetContent(
                products = listOf(product(1, "Nüsse"), product(2, "Olivenöl")),
                eatingOutKcal = EatingOutPortion.defaultKcal + (EatingOutPortion.Large to 1700.0),
                onProductClick = {},
                onEatingOutClick = onEatingOutClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    private fun show(content: @Composable () -> Unit) {
        activity =
            Robolectric.buildActivity(ComponentActivity::class.java).setup().also {
                it.get().setContent { MaterialTheme { Surface { content() } } }
            }
        compose.waitForIdle()
    }

    private fun product(id: Long, name: String): QuickCaptureProductModel {
        val product =
            Product(
                id = FoodId.Product(id),
                name = name,
                brand = null,
                barcode = null,
                note = null,
                isLiquid = false,
                packageWeight = null,
                servingWeight = null,
                source = FoodSource(FoodSource.Type.User),
                nutritionFacts = NutritionFacts(),
            )
        return QuickCaptureProductModel(product.id, name, null, false, null, null, product)
    }
}
