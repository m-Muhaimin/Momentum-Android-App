package com.momentum.app

import com.momentum.app.data.model.Habit
import com.momentum.app.data.model.HabitImpact
import com.momentum.app.data.model.HabitLog
import com.momentum.app.data.model.LagWindow
import com.momentum.app.data.model.MoodLog
import com.momentum.app.data.model.TimeLaggedImpact
import com.momentum.app.ui.components.buildDailyMoodCompletionSeries
import com.momentum.app.ui.components.buildHighImpactOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoodCompletionChartTest {

    private val today = LocalDate.of(2026, 11, 24)
    private val habits = listOf(
        Habit(id = 1L, name = "Move 20 min", iconKey = "move", colorHex = "#3A2F1B"),
        Habit(id = 2L, name = "Drink water", iconKey = "water", colorHex = "#1B2B3A")
    )

    @Test
    fun `buildDailyMoodCompletionSeries aligns same-day mood and completion rate for T0`() {
        val yesterday = today.minusDays(1)
        val moodLogs = listOf(
            MoodLog(date = yesterday, score = 6),
            MoodLog(date = today, score = 9)
        )
        val habitLogs = listOf(
            HabitLog(habitId = 1L, date = yesterday, completed = true),
            HabitLog(habitId = 1L, date = today, completed = true),
            HabitLog(habitId = 2L, date = today, completed = true)
        )

        val series = buildDailyMoodCompletionSeries(
            moodLogs = moodLogs,
            habitLogs = habitLogs,
            activeHabits = habits,
            daysCount = 3,
            lagWindow = LagWindow.T0_SAME_DAY,
            highlightedHabitId = 1L,
            today = today
        )

        assertEquals(3, series.size)
        // Day -2: no mood, 0% completion
        assertNull(series[0].moodScore)
        assertEquals(0f, series[0].completionRate, 0.001f)
        assertFalse(series[0].highlightedHabitCompleted)

        // Yesterday: mood 6, 50% completion, habit 1 completed
        assertEquals(6f, series[1].moodScore!!, 0.001f)
        assertEquals(0.5f, series[1].completionRate, 0.001f)
        assertTrue(series[1].highlightedHabitCompleted)

        // Today: mood 9, 100% completion, habit 1 completed
        assertEquals(9f, series[2].moodScore!!, 0.001f)
        assertEquals(1f, series[2].completionRate, 0.001f)
        assertTrue(series[2].highlightedHabitCompleted)
    }

    @Test
    fun `buildDailyMoodCompletionSeries shifts habit completion by 1 day for T1`() {
        val yesterday = today.minusDays(1)
        val moodLogs = listOf(MoodLog(date = today, score = 8))
        val habitLogs = listOf(
            HabitLog(habitId = 1L, date = yesterday, completed = true),
            HabitLog(habitId = 2L, date = yesterday, completed = true)
        )

        val series = buildDailyMoodCompletionSeries(
            moodLogs = moodLogs,
            habitLogs = habitLogs,
            activeHabits = habits,
            daysCount = 2,
            lagWindow = LagWindow.T1_PREVIOUS_DAY,
            highlightedHabitId = 1L,
            today = today
        )

        // Today's mood (8) pairs with yesterday's habit completion (100%)
        val todayPoint = series.last()
        assertEquals(today, todayPoint.date)
        assertEquals(yesterday, todayPoint.habitDate)
        assertEquals(8f, todayPoint.moodScore!!, 0.001f)
        assertEquals(1f, todayPoint.completionRate, 0.001f)
        assertTrue(todayPoint.highlightedHabitCompleted)
    }

    @Test
    fun `buildHighImpactOptions ranks habits and flags positive high-impact habits`() {
        val timeLagged = listOf(
            TimeLaggedImpact(
                habit = habits[1],
                lagWindow = LagWindow.T1_PREVIOUS_DAY,
                correlationScore = 0.1,
                avgMoodWith = 6.1,
                avgMoodWithout = 6.0,
                sampleCountWith = 5,
                sampleCountWithout = 5,
                isEnoughData = true,
                naturalLanguageInsight = "Minimal variance"
            ),
            TimeLaggedImpact(
                habit = habits[0],
                lagWindow = LagWindow.T1_PREVIOUS_DAY,
                correlationScore = 1.2,
                avgMoodWith = 8.2,
                avgMoodWithout = 7.0,
                sampleCountWith = 6,
                sampleCountWithout = 5,
                isEnoughData = true,
                naturalLanguageInsight = "Strong positive lift"
            )
        )

        val options = buildHighImpactOptions(timeLagged, emptyList<HabitImpact>())

        assertEquals(2, options.size)
        assertEquals("Move 20 min", options[0].habit.name)
        assertTrue(options[0].isHighImpact)
        assertEquals("Drink water", options[1].habit.name)
        assertFalse(options[1].isHighImpact)
    }
}
