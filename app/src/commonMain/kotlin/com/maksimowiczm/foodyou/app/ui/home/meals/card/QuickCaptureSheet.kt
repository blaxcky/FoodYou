package com.maksimowiczm.foodyou.app.ui.home.meals.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maksimowiczm.foodyou.app.ui.common.utility.LocalEnergyFormatter
import com.maksimowiczm.foodyou.app.ui.common.utility.stringResource
import com.maksimowiczm.foodyou.app.ui.food.component.MeasurementPicker
import com.maksimowiczm.foodyou.app.ui.food.component.rememberMeasurementPickerState
import com.maksimowiczm.foodyou.common.compose.utility.LocalDateFormatter
import com.maksimowiczm.foodyou.common.compose.utility.formatLocalized
import com.maksimowiczm.foodyou.common.domain.measurement.Measurement
import com.maksimowiczm.foodyou.common.domain.measurement.rawValue
import com.maksimowiczm.foodyou.common.domain.measurement.type
import com.maksimowiczm.foodyou.common.extension.now
import com.maksimowiczm.foodyou.fooddiary.domain.entity.EatingOutPortion
import foodyou.app.generated.resources.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QuickCaptureSheet(
    mealName: String,
    date: LocalDate,
    products: List<QuickCaptureProductModel>,
    state: QuickCaptureState,
    eatingOutKcal: Map<EatingOutPortion, Double>,
    onDismissRequest: () -> Unit,
    onAmountChange: (QuickCaptureProductModel, Measurement) -> Unit,
    onProductToggle: (QuickCaptureProductModel) -> Unit,
    onPortionToggle: (EatingOutPortion, name: String, energyKcal: Double) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var editedProductId by rememberSaveable { mutableStateOf<Long?>(null) }

    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        QuickCaptureSheetContent(
            mealName = mealName,
            date = date,
            products = products,
            state = state,
            eatingOutKcal = eatingOutKcal,
            onClose = {
                coroutineScope.launch {
                    sheetState.hide()
                    onDismissRequest()
                }
            },
            onAmountChange = onAmountChange,
            onAmountClick = { editedProductId = it.id.id },
            onProductToggle = onProductToggle,
            onPortionToggle = onPortionToggle,
        )
    }

    products
        .firstOrNull { it.id.id == editedProductId }
        ?.let { product ->
            QuickCaptureAmountDialog(
                product = product,
                measurement = state.amount(product),
                onDismissRequest = { editedProductId = null },
                onSave = {
                    onAmountChange(product, it)
                    editedProductId = null
                },
            )
        }
}

@Composable
internal fun QuickCaptureSheetContent(
    mealName: String,
    date: LocalDate,
    products: List<QuickCaptureProductModel>,
    state: QuickCaptureState,
    eatingOutKcal: Map<EatingOutPortion, Double>,
    onClose: () -> Unit,
    onAmountChange: (QuickCaptureProductModel, Measurement) -> Unit,
    onAmountClick: (QuickCaptureProductModel) -> Unit,
    onProductToggle: (QuickCaptureProductModel) -> Unit,
    onPortionToggle: (EatingOutPortion, name: String, energyKcal: Double) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(mealName = mealName, date = date, isToday = date == today, onClose = onClose)

        if (products.isEmpty()) {
            Text(
                text = stringResource(Res.string.description_quick_capture_empty),
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            // Only the products scroll, so a long list never hides the portions below it.
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = products, key = { it.id.id }) { product ->
                    ProductCard(
                        product = product,
                        amount = state.amount(product),
                        logged = product.id in state.loggedProducts,
                        onAmountChange = { onAmountChange(product, it) },
                        onAmountClick = { onAmountClick(product) },
                        onToggle = { onProductToggle(product) },
                    )
                }
            }
        }

        EatingOutPortions(
            eatingOutKcal = eatingOutKcal,
            logged = state.loggedPortion?.portion,
            onToggle = onPortionToggle,
        )
    }
}

@Composable
private fun Header(mealName: String, date: LocalDate, isToday: Boolean, onClose: () -> Unit) {
    val dayMonth = LocalDateFormatter.current.formatDayMonth(date)

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mealName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    if (isToday) stringResource(Res.string.headline_today, dayMonth) else dayMonth,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(Res.string.action_close),
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: QuickCaptureProductModel,
    amount: Measurement,
    logged: Boolean,
    onAmountChange: (Measurement) -> Unit,
    onAmountClick: () -> Unit,
    onToggle: () -> Unit,
) {
    // The amount and the button do not fit next to each other with a large font.
    val stacked = LocalDensity.current.fontScale >= 1.3f
    val button: @Composable (Modifier) -> Unit = { modifier ->
        Button(
            onClick = onToggle,
            modifier = modifier.heightIn(min = 48.dp),
            colors =
                if (logged) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Text(
                text =
                    stringResource(
                        if (logged) Res.string.quick_capture_logged
                        else Res.string.action_quick_capture_log
                    ),
                maxLines = 1,
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = product.name,
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                product.energyKcal(amount)?.let { energy ->
                    Text(
                        text = LocalEnergyFormatter.current.formatEnergy(energy.roundToInt()),
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lower = amount.stepDown()
                StepButton(
                    icon = Icons.Filled.Remove,
                    contentDescription =
                        stringResource(Res.string.action_quick_capture_less, product.name),
                    enabled = lower != null,
                    onClick = { lower?.let(onAmountChange) },
                )
                Text(
                    text = amount.quickCaptureLabel(),
                    modifier =
                        Modifier.weight(1f)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(
                                onClickLabel =
                                    stringResource(Res.string.action_quick_capture_edit_amount),
                                role = Role.Button,
                                onClick = onAmountClick,
                            )
                            .heightIn(min = 48.dp)
                            .padding(vertical = 4.dp)
                            .wrapContentHeight(Alignment.CenterVertically),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                StepButton(
                    icon = Icons.Filled.Add,
                    contentDescription =
                        stringResource(Res.string.action_quick_capture_more, product.name),
                    enabled = true,
                    onClick = { onAmountChange(amount.stepUp()) },
                )
                if (!stacked) button(Modifier.widthIn(min = 108.dp))
            }
            if (stacked) button(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        enabled = enabled,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

/** The amount as it is spoken, e.g. "10 g" or "2 servings", instead of "2 × serving". */
@Composable
private fun Measurement.quickCaptureLabel(): String {
    val value = rawValue.formatLocalized(2)
    val count = if (rawValue == 1.0) 1 else 2
    return when (this) {
        is Measurement.Serving ->
            pluralStringResource(Res.plurals.quick_capture_servings, count, value)
        is Measurement.Package ->
            pluralStringResource(Res.plurals.quick_capture_packages, count, value)
        else -> "$value ${type.stringResource()}"
    }
}

/** For an exact amount or another unit; the steps in the sheet cover everything else. */
@Composable
internal fun QuickCaptureAmountDialog(
    product: QuickCaptureProductModel,
    measurement: Measurement,
    onDismissRequest: () -> Unit,
    onSave: (Measurement) -> Unit,
) {
    val pickerState =
        rememberMeasurementPickerState(
            suggestions = emptyList(),
            totalWeight = product.totalWeight,
            servingWeight = product.servingWeight,
            isLiquid = product.isLiquid,
            possibleTypes = product.possibleMeasurementTypes,
            selectedMeasurement = measurement,
        )

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                onClick = { onSave(pickerState.measurement) },
                enabled = pickerState.inputField.error == null,
            ) {
                Text(stringResource(Res.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
        title = { Text(product.headline) },
        text = { MeasurementPicker(state = pickerState, modifier = Modifier.fillMaxWidth()) },
    )
}

/** One tap logs the portion, so each shows the energy it will add before it is picked. */
@Composable
private fun EatingOutPortions(
    eatingOutKcal: Map<EatingOutPortion, Double>,
    logged: EatingOutPortion?,
    onToggle: (EatingOutPortion, name: String, energyKcal: Double) -> Unit,
) {
    val energyFormatter = LocalEnergyFormatter.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.headline_eating_out),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EatingOutPortion.entries.forEach { portion ->
                val kcal = eatingOutKcal[portion] ?: portion.defaultKcal
                val label = stringResource(portion.labelResource)
                val entryName = stringResource(Res.string.eating_out_entry_name, label)
                val selected = portion == logged
                Surface(
                    selected = selected,
                    onClick = { onToggle(portion, entryName, kcal) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border =
                        if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                        else null,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        EatingOutPicture(portion)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = energyFormatter.formatEnergy(kcal.roundToInt()),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** A plate, then a piece of cake, then a drink: what the portion stands for at a glance. */
@Composable
private fun EatingOutPicture(portion: EatingOutPortion, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.primary
    val background = MaterialTheme.colorScheme.surfaceContainerLowest
    val filling = outline.copy(alpha = 0.5f)
    val description = stringResource(portion.descriptionResource)
    // The shapes below are laid out on a 44 units high drawing.
    val drawingWidth =
        when (portion) {
            EatingOutPortion.Normal -> 44
            EatingOutPortion.Large -> 76
            EatingOutPortion.VeryLarge -> 102
        }

    Canvas(
        modifier
            .size(width = (drawingWidth * 28f / 44f).dp, height = 28.dp)
            .semantics { contentDescription = description }
    ) {
        scale(scale = size.height / 44f, pivot = Offset.Zero) {
            val stroke = Stroke(width = 2.6f, join = StrokeJoin.Round)
            fun shape(vararg points: Pair<Float, Float>) =
                Path().apply {
                    points.forEachIndexed { index, (x, y) ->
                        if (index == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }

            val plate = Offset(22f, 22f)
            drawCircle(background, radius = 19f, center = plate)
            drawCircle(filling, radius = 11f, center = plate)
            drawCircle(outline, radius = 19f, center = plate, style = stroke)

            if (portion != EatingOutPortion.Normal) {
                val cake = shape(50f to 38f, 50f to 23f, 74f to 14f, 74f to 38f)
                drawPath(cake, background)
                drawLine(filling, Offset(51f, 30f), Offset(73f, 30f), strokeWidth = 4.5f)
                drawPath(cake, outline, style = stroke)
            }
            if (portion == EatingOutPortion.VeryLarge) {
                val glass = shape(83f to 11f, 100f to 11f, 96.5f to 38f, 86.5f to 38f)
                drawPath(glass, background)
                drawPath(shape(85f to 22f, 98f to 22f, 96f to 37f, 87f to 37f), filling)
                drawPath(glass, outline, style = stroke)
            }
        }
    }
}

internal val EatingOutPortion.labelResource: StringResource
    get() =
        when (this) {
            EatingOutPortion.Normal -> Res.string.eating_out_normal
            EatingOutPortion.Large -> Res.string.eating_out_large
            EatingOutPortion.VeryLarge -> Res.string.eating_out_very_large
        }

internal val EatingOutPortion.descriptionResource: StringResource
    get() =
        when (this) {
            EatingOutPortion.Normal -> Res.string.eating_out_normal_description
            EatingOutPortion.Large -> Res.string.eating_out_large_description
            EatingOutPortion.VeryLarge -> Res.string.eating_out_very_large_description
        }
