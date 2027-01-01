package com.maksimowiczm.foodyou.fooddiary.domain.entity

/**
 * How much was eaten at a meal nobody can look up, e.g. at a restaurant or with the family. The user
 * picks a portion by what was on the table instead of having to come up with an energy value.
 *
 * @param defaultKcal A rather cautious estimate, used until the user sets a value of their own.
 */
enum class EatingOutPortion(val defaultKcal: Double) {
    Normal(1000.0),
    Large(1500.0),
    VeryLarge(2000.0);

    companion object {
        val defaultKcal: Map<EatingOutPortion, Double>
            get() = entries.associateWith { it.defaultKcal }
    }
}
