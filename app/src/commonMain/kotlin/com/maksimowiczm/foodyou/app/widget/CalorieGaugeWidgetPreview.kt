package com.maksimowiczm.foodyou.app.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The calorie gauge widget showing [model], drawn in the app at the size of a typical cell. */
@Composable
internal expect fun CalorieGaugeWidgetPreview(model: CalorieWidgetModel, modifier: Modifier = Modifier)

/** What the calorie widgets show right now, or null when it cannot be loaded. */
internal expect suspend fun loadCalorieWidgetModel(): CalorieWidgetModel?
