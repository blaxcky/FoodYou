package com.maksimowiczm.foodyou.app.widget.gauge

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maksimowiczm.foodyou.app.ui.home.goals.GoalZoneLabelTextSize
import kotlin.math.sqrt

/** Layout parameters derived from the widget's actual size so the ring fills the cell. */
internal data class CalorieGaugeLayoutSpec(
    val verticalPadding: Dp,
    val horizontalPadding: Dp,
    val showHeader: Boolean,
    /** Diameter of the ring's center line. */
    val diameter: Dp,
    val stroke: Dp,
    val markerRadius: Dp,
    val markerDotRadius: Dp,
    /**
     * The Diet goal's label in the ring's opening, or null when its value has no place there. The
     * renderer shrinks it to the opening's width.
     */
    val openingLabelScale: Float? = null,
    /** Room below the ring's end markers for brackets around its caps or the opening's label. */
    val capOverhang: Dp = 0.dp,
    /** The normal goal's remaining energy in the ring's center, and the word under it. */
    val centerValueTextSize: TextUnit,
    val centerLabelTextSize: TextUnit,
    /**
     * The row of goal values under the ring: a dot in the goal's color and the number, with a plus
     * sign before the excess of an exceeded goal.
     */
    val showLegend: Boolean,
    val legendTextSize: TextUnit,
    val legendDotSize: Dp,
    val legendGap: Dp,
    val legendItemGap: Dp,
    val metricValueTextSize: TextUnit,
    val metricLabelTextSize: TextUnit,
    /** Height of the row that holds eaten energy, the ring and burned energy. */
    val rowHeight: Dp,
    /**
     * Tap area of the action icon under eaten and under burned energy. The icons sit at the
     * widget's bottom edge, but a side column keeps their room so its value stays lifted.
     */
    val actionButtonSize: Dp,
    val actionIconSize: Dp,
    /** Gap between a side value's label and the room kept for its action button. */
    val actionGap: Dp,
    /**
     * Room above a side value, kept as well below the room for its button: the side column is
     * centered in the row, so this lifts the value without crowding the ring's ends.
     */
    val actionDrop: Dp,
    /** The system font scale; the ring's values are drawn into its bitmap and scale with it. */
    val fontScale: Float,
) {
    /** Room around the ring's center line for the stroke and the markers on it. */
    val inset: Dp
        get() = maxOf(stroke / 2, markerRadius)

    val gaugeWidth: Dp
        get() = diameter + inset * 2

    /** The room between the markers on the ring's end caps. */
    val openingWidth: Dp
        get() = diameter * (sqrt(2f) / 2f) - markerRadius * 2

    /** From the top of the ring down to its ends, whose markers also carry goals off the ring. */
    val gaugeHeight: Dp
        get() = inset + diameter * RingBottomFactor + inset + capOverhang

    /** The legend row with the room above it, or nothing without supplemental goals. */
    val legendHeight: Dp
        get() = legendHeight(showLegend, legendGap, legendTextSize, fontScale)

    /** Full height of a side column: value, label, its button's room and the room around them. */
    val sideMetricHeight: Dp
        get() = sideMetricBlockHeight(metricValueTextSize, metricLabelTextSize, fontScale) +
            actionGap + actionButtonSize + actionDrop * 2
}

/** Value and label as Glance lays them out; its text views add font padding to each line. */
private fun sideMetricBlockHeight(value: TextUnit, label: TextUnit, fontScale: Float): Dp =
    ((value.value + label.value) * SideTextLineHeightFactor * fontScale).dp

/** Height of the label in the ring's opening, centered between the ring's end caps. */
internal fun openingLabelHeight(textSizeDp: Float, scale: Float): Dp =
    (textSizeDp * OpeningLabelLineHeightFactor).dp + OpeningLabelVerticalPadding * 2 * scale

private const val OpeningLabelLineHeightFactor = 1.36f
private val OpeningLabelVerticalPadding = 2.dp

private const val SideTextLineHeightFactor = 1.45f

private fun legendHeight(show: Boolean, gap: Dp, textSize: TextUnit, fontScale: Float): Dp =
    if (show) gap + (textSize.value * SideTextLineHeightFactor * fontScale).dp else 0.dp

internal object CalorieGaugeWidgetSizes {
    val MinSize = DpSize(250.dp, 130.dp)
    val HeaderMinHeight = 150.dp
    val HeaderHeight = 20.dp
    val HeaderSpacing = 2.dp

    /** Room kept free under the ring so it sits a little higher below the header. */
    val GaugeLift = 4.dp

    /** Extra room between eaten or burned energy and the ring, on the ring's side. */
    val MetricGaugeGap = 12.dp

    /** Below this row height the action buttons shrink so they stay inside the widget. */
    val CompactActionMaxRowHeight = 96.dp
    val HeaderDateTextSize = 12.sp
    val HeaderStepsTextSize = 14.sp
    val LargeGaugeMinHeight = 110.dp
    val MaxDiameter = 200.dp
    val MinDiameter = 48.dp
}

internal const val LineHeightFactor = 1.25f

/** The ring's ends sit this share of its diameter below its top: half plus sin 45° of a radius. */
private val RingBottomFactor = 0.5f + sqrt(2f) / 4f

/** Share of the content width the ring may take; the rest is for eaten and burned energy. */
private const val GaugeWidthShare = 0.6f

/**
 * The layout for a widget of [size]. With [showLegend] the goal values take a row under the ring,
 * which makes the ring smaller. [capBrackets] brackets closing around one of the ring's caps (see
 * `GoalGaugeCapMarkerStyle.Bracket`) reach below its end markers and need room there too, as does
 * the Diet goal's label in the ring's opening, sized by [openingLabelScale].
 */
internal fun calorieGaugeLayoutSpec(
    size: DpSize,
    fontScale: Float = 1f,
    showLegend: Boolean = false,
    capBrackets: Int = 0,
    openingLabelScale: Float? = null,
): CalorieGaugeLayoutSpec {
    val verticalPadding = 12.dp
    val horizontalPadding = 16.dp
    val showHeader = size.height >= CalorieGaugeWidgetSizes.HeaderMinHeight
    val header =
        if (showHeader) {
            CalorieGaugeWidgetSizes.HeaderHeight +
                CalorieGaugeWidgetSizes.HeaderSpacing +
                CalorieGaugeWidgetSizes.GaugeLift
        } else {
            0.dp
        }
    val legendTextSize = 13.sp
    val legendGap = 4.dp
    val contentHeight = size.height - verticalPadding * 2 - header
    val rowHeight =
        contentHeight - legendHeight(showLegend, legendGap, legendTextSize, fontScale)
    // Whether the legend shows does not change the ring's line and text sizes for one widget size.
    val large = contentHeight >= CalorieGaugeWidgetSizes.LargeGaugeMinHeight
    val stroke = if (large) 10.dp else 8.dp
    val markerRadius = if (large) 6.5.dp else 5.5.dp
    val inset = maxOf(stroke / 2, markerRadius)
    // The outermost bracket's outer edge, as drawn by drawGaugeCapMarker, past the ring's inset.
    val bracketOverhang =
        if (capBrackets > 0) {
            stroke / 2 + 3.dp + 1.2.dp + 3.5.dp * (capBrackets - 1) - inset
        } else {
            0.dp
        }
    val labelOverhang =
        openingLabelScale?.let {
            openingLabelHeight(GoalZoneLabelTextSize.value * it * fontScale, it) / 2 - inset
        } ?: 0.dp
    val capOverhang = maxOf(bracketOverhang, labelOverhang, 0.dp)
    val byHeight = (rowHeight - inset * 2 - capOverhang) / RingBottomFactor
    val byWidth = (size.width - horizontalPadding * 2) * GaugeWidthShare - inset * 2
    val diameter =
        minOf(byHeight, byWidth, CalorieGaugeWidgetSizes.MaxDiameter)
            .coerceAtLeast(CalorieGaugeWidgetSizes.MinDiameter)
    val metricValueTextSize = if (large) 18.sp else 16.sp
    val metricLabelTextSize = if (large) 11.sp else 10.sp
    val compact = rowHeight < CalorieGaugeWidgetSizes.CompactActionMaxRowHeight
    val actionButtonSize =
        when {
            large -> 36.dp
            compact -> 28.dp
            else -> 32.dp
        }
    val actionGap =
        when {
            large -> 10.dp
            compact -> 6.dp
            else -> 8.dp
        }
    val sideBlock =
        sideMetricBlockHeight(metricValueTextSize, metricLabelTextSize, fontScale) +
            actionGap +
            actionButtonSize
    val actionDrop =
        minOf(if (large) 16.dp else 12.dp, (rowHeight - sideBlock) / 2).coerceAtLeast(0.dp)
    return CalorieGaugeLayoutSpec(
        verticalPadding = verticalPadding,
        horizontalPadding = horizontalPadding,
        showHeader = showHeader,
        diameter = diameter,
        stroke = stroke,
        markerRadius = markerRadius,
        markerDotRadius = if (large) 3.5.dp else 3.dp,
        openingLabelScale = openingLabelScale,
        capOverhang = capOverhang,
        centerValueTextSize = if (large) 22.sp else 18.sp,
        centerLabelTextSize = if (large) 11.sp else 10.sp,
        showLegend = showLegend,
        legendTextSize = legendTextSize,
        legendDotSize = 7.dp,
        legendGap = legendGap,
        legendItemGap = 16.dp,
        metricValueTextSize = metricValueTextSize,
        metricLabelTextSize = metricLabelTextSize,
        rowHeight = rowHeight,
        actionButtonSize = actionButtonSize,
        actionIconSize =
            when {
                large -> 20.dp
                compact -> 16.dp
                else -> 18.dp
            },
        actionGap = actionGap,
        actionDrop = actionDrop,
        fontScale = fontScale,
    )
}
