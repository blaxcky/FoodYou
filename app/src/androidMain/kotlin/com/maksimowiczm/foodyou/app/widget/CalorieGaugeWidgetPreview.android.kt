package com.maksimowiczm.foodyou.app.widget

import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.maksimowiczm.foodyou.R
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalsCardColor
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalsErrorColor
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalsMutedTextColor
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalsProgressColor
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalsTextColor
import com.maksimowiczm.foodyou.app.widget.gauge.CalorieGauge
import com.maksimowiczm.foodyou.app.widget.gauge.CalorieGaugeLayoutSpec
import com.maksimowiczm.foodyou.app.widget.gauge.CalorieGaugeRenderer
import com.maksimowiczm.foodyou.app.widget.gauge.CalorieGaugeWidgetSizes
import com.maksimowiczm.foodyou.app.widget.gauge.calorieGauge
import com.maksimowiczm.foodyou.app.widget.gauge.calorieGaugeLayoutSpec
import com.maksimowiczm.foodyou.app.widget.gauge.color
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import org.koin.core.context.GlobalContext

/** The size of a four by two cell widget on a phone. */
private val PreviewSize = DpSize(320.dp, 180.dp)

/**
 * Glance content cannot be composed inside the app, so this lays the widget out again from the
 * widget's own [CalorieGaugeLayoutSpec]. The ring, with everything the settings change, is the
 * widget's own bitmap. The preview is only looked at, so it has no actions and is not read out.
 */
@Composable
internal actual fun CalorieGaugeWidgetPreview(model: CalorieWidgetModel, modifier: Modifier) {
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val gauge = remember(model) { calorieGauge(model) }
    val spec =
        remember(model, gauge, fontScale) {
            calorieGaugeLayoutSpec(model, gauge, PreviewSize, fontScale)
        }
    val ring =
        remember(context, spec, gauge) {
            CalorieGaugeRenderer.render(context, spec, gauge).asImageBitmap()
        }

    Box(
        modifier =
            modifier
                .size(PreviewSize)
                .background(GoalsCardColor, RoundedCornerShape(28.dp))
                .padding(horizontal = spec.horizontalPadding, vertical = spec.verticalPadding)
                .clearAndSetSemantics {}
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (spec.showHeader) {
                Header(model)
                Spacer(Modifier.height(CalorieGaugeWidgetSizes.HeaderSpacing))
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SideMetric(
                    spec = spec,
                    value = context.formatWidgetNumber(model.eatenKcal),
                    label = context.getString(R.string.widget_calorie_gauge_eaten),
                    modifier =
                        Modifier.weight(1f).padding(end = CalorieGaugeWidgetSizes.MetricGaugeGap),
                )
                Image(
                    bitmap = ring,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.size(spec.gaugeWidth, spec.gaugeHeight),
                )
                SideMetric(
                    spec = spec,
                    value = context.formatWidgetNumber(model.burnedKcal),
                    label = context.getString(R.string.widget_calorie_gauge_burned),
                    modifier =
                        Modifier.weight(1f).padding(start = CalorieGaugeWidgetSizes.MetricGaugeGap),
                )
            }
            if (spec.showLegend) {
                Spacer(Modifier.height(spec.legendGap))
                Legend(gauge, spec)
            }
            if (spec.showHeader) Spacer(Modifier.height(CalorieGaugeWidgetSizes.GaugeLift))
        }
        Row(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            ActionIcon(
                spec = spec,
                icon = R.drawable.ic_widget_barcode_scanner,
                modifier = Modifier.weight(1f).padding(end = CalorieGaugeWidgetSizes.MetricGaugeGap),
            )
            Spacer(Modifier.width(spec.gaugeWidth))
            ActionIcon(
                spec = spec,
                icon = R.drawable.ic_widget_add_a_photo,
                modifier =
                    Modifier.weight(1f).padding(start = CalorieGaugeWidgetSizes.MetricGaugeGap),
            )
        }
    }
}

@Composable
private fun Header(model: CalorieWidgetModel) {
    val context = LocalContext.current
    val iconSize = CalorieGaugeWidgetSizes.HeaderHeight - 4.dp
    Row(
        modifier = Modifier.fillMaxWidth().height(CalorieGaugeWidgetSizes.HeaderHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetIcon(R.drawable.ic_widget_calendar, iconSize, GoalsMutedTextColor)
        Spacer(Modifier.width(6.dp))
        WidgetText(
            text = context.formatWidgetDate(model.date),
            size = CalorieGaugeWidgetSizes.HeaderDateTextSize,
            color = GoalsMutedTextColor,
            weight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        WidgetIcon(R.drawable.ic_widget_walk, iconSize, GoalsProgressColor)
        Spacer(Modifier.width(4.dp))
        WidgetText(
            text = context.formatWidgetNumber(model.countedSteps),
            size = CalorieGaugeWidgetSizes.HeaderStepsTextSize,
            weight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SideMetric(
    spec: CalorieGaugeLayoutSpec,
    value: String,
    label: String,
    modifier: Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(spec.actionDrop))
        WidgetText(value, spec.metricValueTextSize, weight = FontWeight.Medium)
        WidgetText(label, spec.metricLabelTextSize, color = GoalsMutedTextColor)
        Spacer(Modifier.height(spec.actionGap + spec.actionDrop + spec.actionButtonSize))
    }
}

@Composable
private fun Legend(gauge: CalorieGauge, spec: CalorieGaugeLayoutSpec) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            Arrangement.spacedBy(spec.legendItemGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        gauge.zones.forEach { zone ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(spec.legendDotSize).background(zone.kind.color(), CircleShape))
                val value = context.formatWidgetNumber(abs(zone.remainingKcal))
                WidgetText(
                    text = if (zone.exceeded) "+$value" else value,
                    size = spec.legendTextSize,
                    color = if (zone.exceeded) GoalsErrorColor else GoalsTextColor,
                    weight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ActionIcon(
    spec: CalorieGaugeLayoutSpec,
    @DrawableRes icon: Int,
    modifier: Modifier,
) {
    Box(modifier = modifier.height(spec.actionButtonSize), contentAlignment = Alignment.Center) {
        WidgetIcon(icon, spec.actionIconSize, GoalsMutedTextColor)
    }
}

@Composable
private fun WidgetIcon(@DrawableRes icon: Int, size: Dp, tint: Color) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size),
    )
}

/** Text as the launcher draws it: the system font with the line height of a plain text view. */
@Composable
private fun WidgetText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = GoalsTextColor,
    weight: FontWeight = FontWeight.Normal,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style =
            TextStyle(
                fontFamily = FontFamily.Default,
                fontSize = size,
                fontWeight = weight,
                lineHeight = 1.33.em,
            ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

internal actual suspend fun loadCalorieWidgetModel(): CalorieWidgetModel? =
    try {
        GlobalContext.get().get<CalorieWidgetUpdater>().loadModel()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("CalorieWidgetPreview", "Failed to load widget model", e)
        null
    }
