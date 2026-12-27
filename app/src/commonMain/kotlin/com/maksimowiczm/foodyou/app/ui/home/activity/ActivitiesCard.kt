package com.maksimowiczm.foodyou.app.ui.home.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maksimowiczm.foodyou.activity.domain.usecase.StepGoalProgress
import com.maksimowiczm.foodyou.app.ui.common.utility.LocalEnergyFormatter
import com.maksimowiczm.foodyou.app.ui.home.shared.FoodYouHomeCard
import com.maksimowiczm.foodyou.app.ui.home.shared.HomeState
import com.maksimowiczm.foodyou.training.ImportedActivity
import foodyou.app.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import com.maksimowiczm.foodyou.app.ui.workout.minuteLabel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ActivitiesCard(
    homeState: HomeState,
    onAdd: (epochDay: Long) -> Unit,
    onEdit: (id: Long) -> Unit,
    onEditImported: (id: Long) -> Unit,
    onStepExclusions: (epochDay: Long) -> Unit,
    onTraining: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTrainingDay: (epochDay: Long) -> Unit = {},
    viewModel: ActivitiesCardViewModel = koinViewModel(),
) {
    LaunchedEffect(homeState.selectedDate) { viewModel.setDate(homeState.selectedDate) }
    val model = viewModel.model.collectAsStateWithLifecycle().value
    ActivitiesCardContent(
        model = model,
        onAdd = { onAdd(homeState.selectedDate.toEpochDays()) },
        onEdit = onEdit,
        onEditImported = onEditImported,
        onStepExclusions = { onStepExclusions(homeState.selectedDate.toEpochDays()) },
        onTraining = onTraining,
        onLongClick = onLongClick,
        onTrainingDay = { onTrainingDay(homeState.selectedDate.toEpochDays()) },
        modifier = modifier,
    )
}

@Composable
internal fun ActivitiesCardContent(
    model: ActivitiesCardModel?,
    onAdd: () -> Unit,
    onEdit: (id: Long) -> Unit,
    onEditImported: (id: Long) -> Unit,
    onStepExclusions: () -> Unit,
    onTraining: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTrainingDay: () -> Unit = {},
) {
    val energyFormatter = LocalEnergyFormatter.current
    FoodYouHomeCard(
        modifier = modifier,
        color = Color.White,
        onClick = onAdd,
        onLongClick = onLongClick,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.headline_activities),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                val cardModel = model
                if (cardModel != null) {
                    Text(
                        text = energyFormatter.formatEnergy(-cardModel.totalEnergyKcal),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            HorizontalDivider(Modifier.padding(horizontal = 16.dp))

            val cardModel = model
            if (cardModel == null) {
                Text(
                    text = stringResource(Res.string.neutral_loading_activity),
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                ActivitySectionHeader(stringResource(Res.string.headline_activity_section_steps))
                ActivityRow(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    label =
                        stringResource(
                            Res.string.neutral_x_steps,
                            cardModel.countedSteps.toString().groupDigits(),
                        ),
                    supportingText =
                        if (cardModel.healthConnectStepsEnabled) {
                            stringResource(
                                Res.string.neutral_x_excluded_steps_short,
                                cardModel.excludedSteps.toString().groupDigits(),
                            )
                        } else {
                            null
                        },
                    energy = energyFormatter.formatEnergy(-cardModel.stepEnergyKcal),
                    onClick = if (cardModel.healthConnectStepsEnabled) onStepExclusions else null,
                )

                val stepGoal = cardModel.stepGoal
                if (stepGoal != null && cardModel.stepGoalDay != StepGoalDay.Future) {
                    StepGoalProgressRow(progress = stepGoal, day = cardModel.stepGoalDay)
                }

                if (cardModel.importedEntries.isNotEmpty()) {
                    SectionDivider()
                    ActivitySectionHeader(
                        text = stringResource(Res.string.headline_activity_section_training_app),
                        icon = Icons.Filled.Sync,
                    )
                    cardModel.importedEntries.forEach { entry ->
                        ActivityRow(
                            leadingIcon = {
                                Icon(
                                    imageVector = entry.icon(),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            label = entry.name,
                            energy = energyFormatter.formatEnergy(-entry.energyKcal.toDouble()),
                            onClick = { onEditImported(entry.id.value) },
                        )
                    }
                }

                if (cardModel.workoutRows.isNotEmpty()) {
                    SectionDivider()
                    ActivitySectionHeader(
                        text = stringResource(Res.string.workout_card_section),
                        icon = Icons.Filled.FitnessCenter,
                    )
                    cardModel.workoutRows.forEach { row ->
                        ActivityRow(
                            leadingIcon = {
                                Icon(
                                    imageVector =
                                        if (row.isStrengthSummary) Icons.Filled.FitnessCenter
                                        else Icons.Filled.MonitorHeart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            label = row.name ?: stringResource(Res.string.workout_card_strength),
                            supportingText = workoutRowDetail(row),
                            energy = energyFormatter.formatEnergy(-row.energyKcal),
                            onClick = onTrainingDay,
                        )
                    }
                }

                if (cardModel.manualEntries.isNotEmpty()) {
                    SectionDivider()
                    ActivitySectionHeader(stringResource(Res.string.headline_activity_section_manual))
                    cardModel.manualEntries.forEach { entry ->
                        ActivityRow(
                            label = entry.name,
                            energy = energyFormatter.formatEnergy(-entry.energyKcal.toInt()),
                            onClick = { onEdit(entry.id.value) },
                        )
                    }
                }
            }

            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FooterAction(
                    icon = Icons.Filled.Add,
                    text = stringResource(Res.string.action_add_activity_short),
                    onClickLabel = stringResource(Res.string.action_add_activity),
                    onClick = onAdd,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(Modifier.height(32.dp))
                FooterAction(
                    icon = Icons.Filled.FitnessCenter,
                    text = stringResource(Res.string.workout_title),
                    onClickLabel = stringResource(Res.string.workout_open),
                    onClick = onTraining,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** One half of the card footer. Both halves look the same, so neither action outranks the other. */
@Composable
private fun FooterAction(
    icon: ImageVector,
    text: String,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActivitySectionHeader(text: String, icon: ImageVector? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepGoalProgressRow(progress: StepGoalProgress, day: StepGoalDay) {
    val energyFormatter = LocalEnergyFormatter.current
    val remainingSteps = progress.remainingSteps.toString().groupDigits()
    val remainingEnergyKcal = progress.remainingEnergyKcal
    val text =
        when {
            progress.reached -> stringResource(Res.string.neutral_step_goal_reached)
            day == StepGoalDay.Past ->
                stringResource(
                    Res.string.neutral_step_goal_x_of_y,
                    progress.steps.toString().groupDigits(),
                    progress.goalSteps.toString().groupDigits(),
                )
            remainingEnergyKcal != null ->
                stringResource(
                    Res.string.neutral_step_goal_remaining_energy,
                    remainingSteps,
                    energyFormatter.formatEnergy(roundedActivityEnergyKcal(remainingEnergyKcal)),
                )
            else -> stringResource(Res.string.neutral_step_goal_remaining, remainingSteps)
        }

    // Starts below the step label: 16 dp padding + 24 dp icon + 16 dp spacing.
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LinearProgressIndicator(
            progress = { progress.fraction },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color =
                if (progress.reached) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            fontWeight = if (progress.reached) FontWeight.SemiBold else null,
        )
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun ActivityRow(
    label: String,
    energy: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        } else {
            Spacer(Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (energy != null) Text(text = energy, style = MaterialTheme.typography.labelLarge)
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun ImportedActivity.icon(): ImageVector =
    when (importId.substringAfterLast(':')) {
        "cardio" -> Icons.Filled.MonitorHeart
        "strength" -> Icons.Filled.FitnessCenter
        else -> Icons.AutoMirrored.Filled.DirectionsRun
    }

private fun String.groupDigits(): String {
    val sign = if (startsWith("-")) "-" else ""
    val digits = if (sign.isEmpty()) this else drop(1)

    if (digits.length <= 3 || digits.any { !it.isDigit() }) return this

    return sign + digits.reversed().chunked(3).joinToString(" ").reversed()
}

@Composable
private fun workoutRowDetail(row: WorkoutCardRow): String {
    if (row.isStrengthSummary) {
        val time =
            if (row.firstMinute == row.lastMinute) minuteLabel(row.firstMinute)
            else minuteLabel(row.firstMinute) + "–" + minuteLabel(row.lastMinute)
        return pluralStringResource(Res.plurals.workout_exercises, row.exerciseCount, row.exerciseCount) +
            " · " + pluralStringResource(Res.plurals.workout_sets, row.setCount, row.setCount) + " · " + time
    }
    val parts = mutableListOf<String>()
    row.durationMinutes?.let { parts += stringResource(Res.string.workout_value_minutes, it) }
    row.deviceKcal?.takeIf { it != row.energyKcal }?.let {
        val formatter = LocalEnergyFormatter.current
        parts += stringResource(Res.string.workout_device_line) + " " + formatter.formatEnergy(it, withSuffix = false) + " → " +
            formatter.formatEnergy(row.energyKcal)
    }
    return parts.joinToString(" · ")
}
