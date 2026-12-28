package com.momentum.app.data.analysis

import com.momentum.app.data.local.HabitLogDao
import com.momentum.app.data.model.Habit
import com.momentum.app.data.model.HabitImpact
import java.time.LocalDate

object CorrelationEngine {

    /**
     * Calculates habit impact by querying Room DAO `observeCorrelationRows` (or synchronous getCorrelationRowsSync),
     * grouping mood scores on days the habit was completed vs days it was not, and calculating average mood score differences.
     */
    suspend fun calculateHabitImpacts(
        habitLogDao: HabitLogDao,
        habits: List<Habit>,
        days: Int = 30
    ): List<HabitImpact> {
        val today = LocalDate.now()
        val from = today.minusDays((days - 1).toLong())

        return habits.map { habit ->
            val rows = habitLogDao.getCorrelationRowsSync(habit.id, from, today)

            val withScores = mutableListOf<Int>()
            val withoutScores = mutableListOf<Int>()

            for (row in rows) {
                val score = row.score ?: continue
                val completed = row.completed == true
                if (completed) {
                    withScores.add(score)
                } else {
                    withoutScores.add(score)
                }
            }

            val avgWith = if (withScores.isNotEmpty()) withScores.average() else 0.0
            val avgWithout = if (withoutScores.isNotEmpty()) withoutScores.average() else 0.0
            val correlationScore = if (withScores.isNotEmpty() && withoutScores.isNotEmpty()) {
                avgWith - avgWithout
            } else {
                0.0
            }

            HabitImpact(
                habit = habit,
                correlationScore = correlationScore,
                avgMoodWith = avgWith,
                avgMoodWithout = avgWithout,
                totalLoggedDays = withScores.size + withoutScores.size,
                daysWithBoth = withScores.size
            )
        }.sortedByDescending { it.correlationScore }
    }
}
