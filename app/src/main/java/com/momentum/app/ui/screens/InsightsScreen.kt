package com.momentum.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.R
import com.momentum.app.data.model.Habit
import com.momentum.app.data.model.HabitImpact
import com.momentum.app.data.model.HabitLog
import com.momentum.app.data.model.LagWindow
import com.momentum.app.data.model.MoodLog
import com.momentum.app.data.model.TimeLaggedImpact
import com.momentum.app.ui.components.HighImpactHabitOption
import com.momentum.app.ui.components.MoodCompletionChartCard
import com.momentum.app.ui.components.buildHighImpactOptions
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    habitImpacts: List<HabitImpact>,
    timeLaggedImpacts: List<TimeLaggedImpact> = emptyList(),
    selectedLagWindow: LagWindow = LagWindow.T1_PREVIOUS_DAY,
    onSelectLagWindow: (LagWindow) -> Unit = {},
    moodLogs: List<MoodLog>,
    activeHabits: List<Habit> = emptyList(),
    recentLogs: List<HabitLog> = emptyList(),
    modifier: Modifier = Modifier
) {
    var highlightedHabitId by remember { mutableStateOf<Long?>(null) }

    val impactOptions = remember(timeLaggedImpacts, habitImpacts) {
        buildHighImpactOptions(timeLaggedImpacts, habitImpacts)
    }

    val topLaggedInsight = remember(timeLaggedImpacts) {
        timeLaggedImpacts.firstOrNull { it.isEnoughData && it.correlationScore > 0.25 }
            ?: timeLaggedImpacts.firstOrNull()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Learn what seems to shape your days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = "Insights overview",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Lag Window Selector Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val lags = listOf(
                        LagWindow.T0_SAME_DAY to "T-0",
                        LagWindow.T1_PREVIOUS_DAY to "T-1",
                        LagWindow.T2_TWO_DAYS_PRIOR to "T-2",
                        LagWindow.TIME_OF_DAY to "By time"
                    )
                    items(lags, key = { it.first.name }) { (lag, label) ->
                        FilterChip(
                            selected = selectedLagWindow == lag,
                            onClick = { onSelectLagWindow(lag) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lag_chip_${lag.name}")
                        )
                    }
                }
                Text(
                    text = when (selectedLagWindow) {
                        LagWindow.T1_PREVIOUS_DAY -> "T-1 compares yesterday's habit completion with how you felt today."
                        LagWindow.T0_SAME_DAY -> "T-0 compares habit completion and mood on the same day."
                        LagWindow.T2_TWO_DAYS_PRIOR -> "T-2 observes residual effects from two days ago."
                        LagWindow.TIME_OF_DAY -> "Compares morning, afternoon, and evening completion."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp
                )
            }
        }

        // Dual-Line Native Compose Canvas Chart: Daily Mood vs. Habit Completion Rate
        item {
            MoodCompletionChartCard(
                moodLogs = moodLogs,
                recentLogs = recentLogs,
                activeHabits = activeHabits,
                selectedLagWindow = selectedLagWindow,
                timeLaggedImpacts = timeLaggedImpacts,
                habitImpacts = habitImpacts,
                highlightedHabitId = highlightedHabitId,
                onSelectHighlightedHabit = { habitId -> highlightedHabitId = habitId }
            )
        }

        // High-Impact Habits Breakdown Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.insights_high_impact_header),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap to highlight on chart",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }

        if (impactOptions.isEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.insights_high_impact_empty),
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(impactOptions, key = { it.habit.id }) { option ->
                val isHighlighted = highlightedHabitId == option.habit.id
                HighImpactHabitCard(
                    option = option,
                    lagLabel = when (selectedLagWindow) {
                        LagWindow.T0_SAME_DAY -> "T-0"
                        LagWindow.T1_PREVIOUS_DAY -> "T-1"
                        LagWindow.T2_TWO_DAYS_PRIOR -> "T-2"
                        LagWindow.TIME_OF_DAY -> "AM"
                    },
                    isHighlighted = isHighlighted,
                    onClick = {
                        highlightedHabitId = if (isHighlighted) null else option.habit.id
                    }
                )
            }
        }

        // Context Insight Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "CONTEXT INSIGHT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = topLaggedInsight?.naturalLanguageInsight
                                ?: "Keep logging habits and daily mood to surface which routines most reliably lift your day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Data Sufficiency Card
        item {
            val loggedDaysCount = moodLogs.size
            val remainingForBaseline = (5 - loggedDaysCount).coerceAtLeast(0)
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "DATA SUFFICIENCY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (remainingForBaseline > 0) {
                            "$remainingForBaseline more mood-logged days will sharpen these patterns. Reliable correlations require 5+ dual-observation days."
                        } else {
                            "Tracking $loggedDaysCount mood-logged days across ${activeHabits.size} active habits. Correlations reflect association, not causation."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HighImpactHabitCard(
    option: HighImpactHabitOption,
    lagLabel: String,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val delta = option.deltaScore
    val formattedDelta = String.format(Locale.getDefault(), "%.1f", abs(delta))
    val impactSummary = when {
        option.matchedDays < 2 -> "Needs more paired mood & habit days (${option.matchedDays} logged)"
        delta >= 0.15 -> "Associated with +$formattedDelta mood points"
        delta <= -0.15 -> "Associated with -$formattedDelta mood points"
        else -> "Neutral mood difference across logged days"
    }
    val barFraction = (abs(delta) / 2.5).toFloat().coerceIn(0.08f, 1f)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("impact_habit_card_${option.habit.id}"),
        color = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (isHighlighted) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        shadowElevation = 2.dp,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (option.isHighImpact) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "High impact habit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${option.habit.name} → Mood",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (option.isHighImpact) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = if (option.isHighImpact) "$lagLabel · High Impact" else lagLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (option.isHighImpact) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = impactSummary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (delta >= 0.15) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.5.sp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (delta >= 0.15) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${option.matchedDays} matched days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp
                )
                Text(
                    text = if (isHighlighted) "Highlighted on chart" else "Association, not proof",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}
