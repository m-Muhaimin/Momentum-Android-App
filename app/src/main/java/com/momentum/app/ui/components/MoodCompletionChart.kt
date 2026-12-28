package com.momentum.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.R
import com.momentum.app.data.model.Habit
import com.momentum.app.data.model.HabitImpact
import com.momentum.app.data.model.HabitLog
import com.momentum.app.data.model.LagWindow
import com.momentum.app.data.model.MoodLog
import com.momentum.app.data.model.TimeLaggedImpact
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class DailyMoodCompletionPoint(
    val date: LocalDate,
    val habitDate: LocalDate,
    val moodScore: Float?,
    val energyScore: Float?,
    val completionRate: Float,
    val completedCount: Int,
    val totalHabits: Int,
    val highlightedHabitCompleted: Boolean
)

data class HighImpactHabitOption(
    val habit: Habit,
    val deltaScore: Double,
    val matchedDays: Int,
    val isHighImpact: Boolean
)

fun buildDailyMoodCompletionSeries(
    moodLogs: List<MoodLog>,
    habitLogs: List<HabitLog>,
    activeHabits: List<Habit>,
    daysCount: Int,
    lagWindow: LagWindow,
    highlightedHabitId: Long?,
    today: LocalDate = LocalDate.now()
): List<DailyMoodCompletionPoint> {
    val moodByDate = moodLogs.associateBy { it.date }
    val logsByDate = habitLogs.groupBy { it.date }
    val activeHabitIds = activeHabits.map { it.id }.toSet()
    val lagDays = lagWindow.daysLag.toLong()
    val totalHabitsCount = activeHabits.size

    return (daysCount - 1 downTo 0).map { daysAgo ->
        val moodDate = today.minusDays(daysAgo.toLong())
        val habitDate = moodDate.minusDays(lagDays)
        val moodLog = moodByDate[moodDate]
        val dayHabitLogs = logsByDate[habitDate].orEmpty()

        val completedCount = if (activeHabitIds.isNotEmpty()) {
            dayHabitLogs.count { it.completed && it.habitId in activeHabitIds }
        } else {
            dayHabitLogs.count { it.completed }
        }
        val effectiveTotal = if (totalHabitsCount > 0) {
            totalHabitsCount
        } else {
            dayHabitLogs.distinctBy { it.habitId }.size
        }
        val completionRate = if (effectiveTotal > 0) {
            (completedCount.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val highlightedCompleted = highlightedHabitId != null &&
            dayHabitLogs.any { it.habitId == highlightedHabitId && it.completed }

        DailyMoodCompletionPoint(
            date = moodDate,
            habitDate = habitDate,
            moodScore = moodLog?.score?.toFloat(),
            energyScore = moodLog?.energyScore?.toFloat(),
            completionRate = completionRate,
            completedCount = completedCount,
            totalHabits = effectiveTotal,
            highlightedHabitCompleted = highlightedCompleted
        )
    }
}

fun buildHighImpactOptions(
    timeLaggedImpacts: List<TimeLaggedImpact>,
    habitImpacts: List<HabitImpact>
): List<HighImpactHabitOption> {
    return if (timeLaggedImpacts.isNotEmpty()) {
        timeLaggedImpacts
            .sortedByDescending { it.correlationScore }
            .map { impact ->
                HighImpactHabitOption(
                    habit = impact.habit,
                    deltaScore = impact.correlationScore,
                    matchedDays = impact.sampleCountWith,
                    isHighImpact = impact.correlationScore >= 0.25
                )
            }
    } else {
        habitImpacts
            .sortedByDescending { it.correlationScore }
            .map { impact ->
                HighImpactHabitOption(
                    habit = impact.habit,
                    deltaScore = impact.correlationScore,
                    matchedDays = impact.daysWithBoth,
                    isHighImpact = impact.correlationScore >= 0.25
                )
            }
    }
}

@Composable
fun MoodCompletionChartCard(
    moodLogs: List<MoodLog>,
    recentLogs: List<HabitLog>,
    activeHabits: List<Habit>,
    selectedLagWindow: LagWindow,
    timeLaggedImpacts: List<TimeLaggedImpact>,
    habitImpacts: List<HabitImpact>,
    highlightedHabitId: Long?,
    onSelectHighlightedHabit: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRangeDays by remember { mutableIntStateOf(14) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val impactOptions = remember(timeLaggedImpacts, habitImpacts) {
        buildHighImpactOptions(timeLaggedImpacts, habitImpacts)
    }

    val points = remember(
        moodLogs,
        recentLogs,
        activeHabits,
        selectedRangeDays,
        selectedLagWindow,
        highlightedHabitId
    ) {
        buildDailyMoodCompletionSeries(
            moodLogs = moodLogs,
            habitLogs = recentLogs,
            activeHabits = activeHabits,
            daysCount = selectedRangeDays,
            lagWindow = selectedLagWindow,
            highlightedHabitId = highlightedHabitId
        )
    }

    // Default inspection to the latest logged mood day when available, or clear if out of bounds
    LaunchedEffect(points) {
        val lastLoggedIdx = points.indexOfLast { it.moodScore != null || it.completedCount > 0 }
        selectedPointIndex = when {
            selectedPointIndex != null && selectedPointIndex!! in points.indices -> selectedPointIndex
            lastLoggedIdx >= 0 -> lastLoggedIdx
            else -> null
        }
    }

    val loggedMoodPoints = remember(points) { points.mapNotNull { it.moodScore } }
    val loggedMoodDaysCount = loggedMoodPoints.size
    val hasChartData = remember(points) {
        points.count { it.moodScore != null || it.completedCount > 0 } >= 2
    }

    val highlightedHabit = remember(highlightedHabitId, activeHabits, impactOptions) {
        activeHabits.find { it.id == highlightedHabitId }
            ?: impactOptions.find { it.habit.id == highlightedHabitId }?.habit
    }

    val trendSummaryLabel = remember(loggedMoodPoints) {
        if (loggedMoodPoints.size >= 4) {
            val mid = loggedMoodPoints.size / 2
            val firstAvg = loggedMoodPoints.take(mid).average()
            val secondAvg = loggedMoodPoints.drop(mid).average()
            if (firstAvg > 0.0) {
                val pct = (((secondAvg - firstAvg) / firstAvg) * 100.0).roundToInt()
                when {
                    pct > 0 -> "↑ +$pct%"
                    pct < 0 -> "↓ $pct%"
                    else -> "Steady"
                }
            } else {
                "Steady"
            }
        } else if (loggedMoodPoints.isNotEmpty()) {
            val avg = loggedMoodPoints.average()
            "Avg ${String.format(Locale.getDefault(), "%.1f", avg)}/10"
        } else {
            "No logs yet"
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("insights_mood_completion_card"),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header + Range Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.insights_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.insights_chart_subtitle_range,
                            selectedRangeDays,
                            loggedMoodDaysCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.5.sp
                    )
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = trendSummaryLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Legend + 14D / 30D Range Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendItem(
                        label = stringResource(R.string.insights_legend_mood),
                        color = MaterialTheme.colorScheme.primary,
                        isDashed = false
                    )
                    ChartLegendItem(
                        label = stringResource(R.string.insights_legend_completion),
                        color = MaterialTheme.colorScheme.secondary,
                        isDashed = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(14, 30).forEach { days ->
                        val isSelected = selectedRangeDays == days
                        Surface(
                            onClick = { selectedRangeDays = days },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.testTag("chart_range_${days}d")
                        ) {
                            Text(
                                text = "${days}D",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // High-Impact Habit Filter Strip
            if (impactOptions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.testTag("high_impact_filter_row")
                ) {
                    item(key = "all") {
                        FilterChip(
                            selected = highlightedHabitId == null,
                            onClick = { onSelectHighlightedHabit(null) },
                            label = {
                                Text(
                                    text = stringResource(R.string.insights_filter_all_habits),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("highlight_habit_all")
                        )
                    }
                    items(impactOptions, key = { it.habit.id }) { option ->
                        val isSelected = highlightedHabitId == option.habit.id
                        val deltaText = if (option.deltaScore >= 0.05) {
                            " +${String.format(Locale.getDefault(), "%.1f", option.deltaScore)}"
                        } else {
                            ""
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSelectHighlightedHabit(if (isSelected) null else option.habit.id)
                            },
                            leadingIcon = if (option.isHighImpact) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            label = {
                                Text(
                                    text = "${option.habit.name}$deltaText",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("highlight_habit_${option.habit.id}")
                        )
                    }
                }
            }

            if (!hasChartData) {
                EmptyChartState()
            } else {
                // Dual-line Native Compose Canvas
                MoodCompletionDualLineCanvas(
                    points = points,
                    selectedIndex = selectedPointIndex,
                    hasHighlightedHabit = highlightedHabitId != null,
                    onSelectIndex = { idx -> selectedPointIndex = idx }
                )

                // X-axis date ticks
                val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
                val tickIndices = remember(points) {
                    if (points.size >= 4) {
                        listOf(0, points.size / 3, (points.size * 2) / 3, points.lastIndex)
                    } else {
                        points.indices.toList()
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    tickIndices.forEach { idx ->
                        Text(
                            text = points[idx].date.format(dateFmt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.5.sp
                        )
                    }
                }

                // Interactive Day Inspection Banner
                val inspectedPoint = selectedPointIndex?.let { points.getOrNull(it) }
                DayInspectionCallout(
                    point = inspectedPoint,
                    lagWindow = selectedLagWindow,
                    highlightedHabit = highlightedHabit
                )
            }
        }
    }
}

@Composable
private fun ChartLegendItem(
    label: String,
    color: Color,
    isDashed: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isDashed) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun MoodCompletionDualLineCanvas(
    points: List<DailyMoodCompletionPoint>,
    selectedIndex: Int?,
    hasHighlightedHabit: Boolean,
    onSelectIndex: (Int) -> Unit
) {
    val moodColor = MaterialTheme.colorScheme.primary
    val completionColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val crosshairColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(188.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Y-Axis: Mood (10 -> 1)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            listOf("10", "5", "1").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = moodColor,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(Modifier.width(6.dp))

        // Interactive Canvas Plot
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics {
                    contentDescription = "Dual-line chart of daily mood and habit completion rate"
                }
                .testTag("insights_dual_line_canvas")
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = mapXToIndex(offset.x, size.width.toFloat(), points.size)
                            onSelectIndex(idx)
                        }
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = mapXToIndex(change.position.x, size.width.toFloat(), points.size)
                            onSelectIndex(idx)
                        }
                    }
                }
        ) {
            if (points.size < 2) return@Canvas

            val topPad = 12.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val sidePad = 6.dp.toPx()
            val chartWidth = (size.width - sidePad * 2f).coerceAtLeast(1f)
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val stepX = chartWidth / (points.size - 1).toFloat()

            fun xFor(index: Int): Float = sidePad + index * stepX
            fun yForRate(rate: Float): Float = topPad + chartHeight * (1f - rate.coerceIn(0f, 1f))
            fun yForMood(score: Float): Float {
                val norm = ((score - 1f) / 9f).coerceIn(0f, 1f)
                return topPad + chartHeight * (1f - norm)
            }

            // 1. Horizontal reference gridlines (100%, 50%, 0%)
            listOf(0f, 0.5f, 1f).forEachIndexed { idx, level ->
                val y = topPad + chartHeight * level
                drawLine(
                    color = gridColor,
                    start = Offset(sidePad, y),
                    end = Offset(size.width - sidePad, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (idx == 1) {
                        PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    } else {
                        null
                    }
                )
            }

            // 2. Vertical highlight bands for days where the selected high-impact habit was completed
            if (hasHighlightedHabit) {
                val bandWidth = (stepX * 0.62f).coerceIn(6.dp.toPx(), 18.dp.toPx())
                points.forEachIndexed { index, pt ->
                    if (pt.highlightedHabitCompleted) {
                        val x = xFor(index)
                        drawRoundRect(
                            color = moodColor.copy(alpha = 0.14f),
                            topLeft = Offset(x - bandWidth / 2f, topPad),
                            size = Size(bandWidth, chartHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            // 3. Completion Rate curve (secondary, smooth dashed stroke)
            val completionOffsets = points.mapIndexed { idx, pt ->
                Offset(xFor(idx), yForRate(pt.completionRate))
            }
            val completionPath = buildSmoothCubicPath(completionOffsets)
            drawPath(
                path = completionPath,
                color = completionColor.copy(alpha = 0.9f),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )

            // Subtle hollow nodes on completion curve
            completionOffsets.forEachIndexed { idx, pt ->
                if (idx == 0 || idx == completionOffsets.lastIndex || idx % 3 == 0 || idx == selectedIndex) {
                    drawCircle(
                        color = surfaceColor,
                        radius = 3.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = completionColor,
                        radius = 3.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }

            // 4. Daily Mood curve (primary, smooth solid stroke + subtle gradient wash)
            val moodOffsets = points.mapIndexedNotNull { idx, pt ->
                pt.moodScore?.let { score -> idx to Offset(xFor(idx), yForMood(score)) }
            }

            if (moodOffsets.size >= 2) {
                val rawMoodPoints = moodOffsets.map { it.second }
                val moodLinePath = buildSmoothCubicPath(rawMoodPoints)
                val areaPath = Path().apply {
                    addPath(moodLinePath)
                    lineTo(rawMoodPoints.last().x, topPad + chartHeight)
                    lineTo(rawMoodPoints.first().x, topPad + chartHeight)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            moodColor.copy(alpha = 0.22f),
                            moodColor.copy(alpha = 0.02f)
                        ),
                        startY = topPad,
                        endY = topPad + chartHeight
                    )
                )
                drawPath(
                    path = moodLinePath,
                    color = moodColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Draw mood vertex dots (emphasized if highlighted habit completed that day)
            moodOffsets.forEach { (idx, offset) ->
                val isHighlightedDay = hasHighlightedHabit && points[idx].highlightedHabitCompleted
                if (isHighlightedDay) {
                    drawCircle(
                        color = moodColor.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = offset
                    )
                }
                drawCircle(
                    color = moodColor,
                    radius = if (isHighlightedDay) 4.2.dp.toPx() else 3.2.dp.toPx(),
                    center = offset
                )
            }

            // 5. Interactive Selection Crosshair & Active Node Halos
            selectedIndex?.let { selIdx ->
                if (selIdx in points.indices) {
                    val selX = xFor(selIdx)
                    drawLine(
                        color = crosshairColor,
                        start = Offset(selX, topPad),
                        end = Offset(selX, topPad + chartHeight),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    val compPt = completionOffsets[selIdx]
                    drawCircle(
                        color = completionColor.copy(alpha = 0.25f),
                        radius = 8.dp.toPx(),
                        center = compPt
                    )
                    drawCircle(
                        color = completionColor,
                        radius = 4.5.dp.toPx(),
                        center = compPt
                    )

                    points[selIdx].moodScore?.let { score ->
                        val moodPt = Offset(selX, yForMood(score))
                        drawCircle(
                            color = moodColor.copy(alpha = 0.30f),
                            radius = 9.dp.toPx(),
                            center = moodPt
                        )
                        drawCircle(
                            color = moodColor,
                            radius = 5.dp.toPx(),
                            center = moodPt
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(6.dp))

        // Right Y-Axis: Completion Rate (100% -> 0%)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            listOf("100%", "50%", "0%").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = completionColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun DayInspectionCallout(
    point: DailyMoodCompletionPoint?,
    lagWindow: LagWindow,
    highlightedHabit: Habit?
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("insights_day_inspection_callout")
    ) {
        AnimatedContent(
            targetState = point,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "day_inspection_callout"
        ) { selected ->
            if (selected == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.insights_chart_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selected.date.format(dateFmt),
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (lagWindow.daysLag > 0) {
                                Text(
                                    text = "Paired with habits on ${selected.habitDate.format(dateFmt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (highlightedHabit != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected.highlightedHabitCompleted) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = if (selected.highlightedHabitCompleted) {
                                        "✓ ${highlightedHabit.name}"
                                    } else {
                                        "Missed ${highlightedHabit.name}"
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected.highlightedHabitCompleted) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val moodLabel = selected.moodScore?.let {
                            "${it.roundToInt()}/10"
                        } ?: "Not logged"
                        val completionPct = (selected.completionRate * 100f).roundToInt()
                        val habitRatio = if (selected.totalHabits > 0) {
                            "${selected.completedCount}/${selected.totalHabits}"
                        } else {
                            "—"
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MOOD",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = moodLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "COMPLETION",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$completionPct% ($habitRatio)",
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChartState() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("insights_chart_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Insights,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = stringResource(R.string.insights_chart_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.insights_chart_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun mapXToIndex(touchX: Float, totalWidth: Float, itemCount: Int): Int {
    if (itemCount <= 1 || totalWidth <= 0f) return 0
    val clamped = (touchX / totalWidth).coerceIn(0f, 1f)
    return (clamped * (itemCount - 1)).roundToInt().coerceIn(0, itemCount - 1)
}

private fun buildSmoothCubicPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.lastIndex) {
        val current = points[i]
        val next = points[i + 1]
        val controlX = (current.x + next.x) / 2f
        path.cubicTo(
            controlX, current.y,
            controlX, next.y,
            next.x, next.y
        )
    }
    return path
}
