package com.maksimowiczm.foodyou.app.ui.home.meals.card

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.maksimowiczm.foodyou.app.ui.home.meals.settings.EatingOutKcalDialog
import com.maksimowiczm.foodyou.common.compose.utility.AndroidDateFormatter
import com.maksimowiczm.foodyou.common.compose.utility.DateFormatterProvider
import com.maksimowiczm.foodyou.common.domain.food.FoodSource
import com.maksimowiczm.foodyou.common.domain.food.NutrientValue
import com.maksimowiczm.foodyou.common.domain.food.NutritionFacts
import com.maksimowiczm.foodyou.common.domain.measurement.Measurement
import com.maksimowiczm.foodyou.food.domain.entity.FoodId
import com.maksimowiczm.foodyou.food.domain.entity.Product
import com.maksimowiczm.foodyou.fooddiary.domain.entity.EatingOutPortion
import com.maksimowiczm.foodyou.fooddiary.domain.entity.FoodDiaryEntryId
import com.maksimowiczm.foodyou.fooddiary.domain.entity.ManualDiaryEntryId
import java.util.Locale
import kotlinx.datetime.LocalDate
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
    fun nothingLoggedYet() {
        var toggled: Pair<String, Double>? = null
        var amount: Measurement? = null
        showSheet(
            onAmountChange = { amount = it },
            onPortionToggle = { name, kcal -> toggled = name to kcal },
        )
        compose.onRoot().captureRoboImage("QuickCaptureSheetScreenshotTest.portions.png")

        compose.onNodeWithText("30 kcal").assertExists()
        compose.onNodeWithText("88 kcal").assertExists()
        compose.onNodeWithContentDescription("Mehr Öl").performClick()
        compose.onNodeWithText("1700 kcal").performClick()

        compose.runOnIdle {
            assertEquals(Measurement.Gram(15.0), amount)
            assertEquals("Auswärts gegessen: Viel" to 1700.0, toggled)
        }
    }

    @Test
    fun loggedEntriesAreMarked() {
        showSheet(
            state =
                QuickCaptureState(
                    amounts = mapOf(FoodId.Product(1) to Measurement.Serving(2.0)),
                    loggedProducts =
                        mapOf(
                            FoodId.Product(1) to
                                QuickCaptureState.LoggedProduct(
                                    FoodDiaryEntryId(1),
                                    Measurement.Serving(2.0),
                                )
                        ),
                    loggedPortion =
                        QuickCaptureState.LoggedPortion(
                            EatingOutPortion.Large,
                            ManualDiaryEntryId(1),
                        ),
                )
        )
        compose.onRoot().captureRoboImage("QuickCaptureSheetScreenshotTest.logged.png")

        compose.onNodeWithText("2 Portionen").assertExists()
        compose.onNodeWithText("60 kcal").assertExists()
        compose.onNodeWithText("Eingetragen").assertExists()
    }

    @Test
    fun contentFitsWithALargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        showSheet()
        compose.onRoot().captureRoboImage("QuickCaptureSheetScreenshotTest.large-font.png")
    }

    @Test
    fun portionsStayVisibleBelowManyProducts() {
        showSheet(products = List(12) { product(it + 1L, "Produkt ${it + 1}", null, 100.0) })
        compose.onRoot().captureRoboImage("QuickCaptureSheetScreenshotTest.many-products.png")

        compose.onNodeWithText("2000 kcal").assertIsDisplayed()
    }

    @Test
    fun exactAmountCanBeEntered() {
        var saved: Measurement? = null
        show {
            QuickCaptureAmountDialog(
                product = oil,
                measurement = Measurement.Gram(10.0),
                onDismissRequest = {},
                onSave = { saved = it },
            )
        }
        compose.onNode(hasSetTextAction()).performTextReplacement("37")
        compose.onNodeWithText("Übernehmen").performClick()

        compose.runOnIdle { assertEquals(Measurement.Gram(37.0), saved) }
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

    private fun showSheet(
        products: List<QuickCaptureProductModel> = listOf(vitamins, oil),
        state: QuickCaptureState = QuickCaptureState(),
        onAmountChange: (Measurement) -> Unit = {},
        onPortionToggle: (String, Double) -> Unit = { _, _ -> },
    ) {
        show {
            QuickCaptureSheetContent(
                mealName = "Mittagessen",
                date = LocalDate(2027, 1, 1),
                products = products,
                state = state,
                eatingOutKcal = EatingOutPortion.defaultKcal + (EatingOutPortion.Large to 1700.0),
                onClose = {},
                onAmountChange = { _, amount -> onAmountChange(amount) },
                onAmountClick = {},
                onProductToggle = {},
                onPortionToggle = { _, name, kcal -> onPortionToggle(name, kcal) },
                today = LocalDate(2027, 1, 1),
            )
        }
    }

    private fun show(content: @Composable () -> Unit) {
        activity =
            Robolectric.buildActivity(ComponentActivity::class.java).setup().also {
                val formatter = AndroidDateFormatter(it.get()) { Locale.GERMANY }
                it.get().setContent {
                    DateFormatterProvider(formatter) {
                        MaterialTheme { Surface { content() } }
                    }
                }
            }
        compose.waitForIdle()
    }

    private val vitamins = product(1, "Biogena ONE, Apfel & Kiwi", servingWeight = 10.0, kcal = 300.0)
    private val oil = product(2, "Öl", servingWeight = null, kcal = 884.0)

    private fun product(
        id: Long,
        name: String,
        servingWeight: Double?,
        kcal: Double,
    ): QuickCaptureProductModel {
        val product =
            Product(
                id = FoodId.Product(id),
                name = name,
                brand = null,
                barcode = null,
                note = null,
                isLiquid = false,
                packageWeight = null,
                servingWeight = servingWeight,
                source = FoodSource(FoodSource.Type.User),
                nutritionFacts = NutritionFacts(energy = NutrientValue.Complete(kcal)),
            )
        return QuickCaptureProductModel(
            id = product.id,
            name = name,
            brand = null,
            isLiquid = false,
            totalWeight = null,
            servingWeight = servingWeight,
            product = product,
            measurement =
                if (servingWeight != null) Measurement.Serving(1.0) else Measurement.Gram(10.0),
        )
    }
}
