package com.maksimowiczm.foodyou.app.ui.home.meals.card

import com.maksimowiczm.foodyou.common.domain.measurement.Measurement
import com.maksimowiczm.foodyou.common.domain.measurement.from
import com.maksimowiczm.foodyou.common.domain.measurement.rawValue
import com.maksimowiczm.foodyou.common.domain.measurement.type
import com.maksimowiczm.foodyou.food.domain.entity.FoodId
import com.maksimowiczm.foodyou.fooddiary.domain.entity.EatingOutPortion
import com.maksimowiczm.foodyou.fooddiary.domain.entity.FoodDiaryEntryId
import com.maksimowiczm.foodyou.fooddiary.domain.entity.ManualDiaryEntryId
import kotlin.math.ceil
import kotlin.math.floor

/**
 * What was set and logged while the quick-capture sheet is open. The sheet stays open after logging,
 * so it has to know its entries to take one back or to follow a changed amount.
 *
 * @param amounts Amounts the user changed; every other product uses its own suggestion.
 */
internal data class QuickCaptureState(
    val amounts: Map<FoodId.Product, Measurement> = emptyMap(),
    val loggedProducts: Map<FoodId.Product, LoggedProduct> = emptyMap(),
    val loggedPortion: LoggedPortion? = null,
) {
    /** @param suggested The amount last remembered as the suggestion for the next entry. */
    data class LoggedProduct(val entryId: FoodDiaryEntryId, val suggested: Measurement)

    data class LoggedPortion(val portion: EatingOutPortion, val entryId: ManualDiaryEntryId)

    fun amount(product: QuickCaptureProductModel): Measurement =
        amounts[product.id] ?: product.measurement
}

/** The next round amount above this one, e.g. 40 g after 37 g. */
internal fun Measurement.stepUp(): Measurement {
    val value = rawValue
    val next =
        if (isWeighed) {
            val step = if (value < WEIGHED_COARSE_FROM - EPSILON) 5.0 else 10.0
            (floor(value / step + EPSILON) + 1) * step
        } else if (value < 0.5 - EPSILON) {
            0.5
        } else {
            floor(value + EPSILON) + 1
        }
    return Measurement.from(type, next)
}

/** The next round amount below this one, or null when there is none left above zero. */
internal fun Measurement.stepDown(): Measurement? {
    val value = rawValue
    val next =
        if (isWeighed) {
            val step = if (value <= WEIGHED_COARSE_FROM + EPSILON) 5.0 else 10.0
            (ceil(value / step - EPSILON) - 1) * step
        } else if (value > 1 + EPSILON) {
            ceil(value - EPSILON) - 1
        } else if (value > 0.5 + EPSILON) {
            0.5
        } else {
            0.0
        }
    return next.takeIf { it > EPSILON }?.let { Measurement.from(type, it) }
}

private val Measurement.isWeighed: Boolean
    get() = this is Measurement.Gram || this is Measurement.Milliliter

private const val WEIGHED_COARSE_FROM = 50.0
private const val EPSILON = 1e-6
