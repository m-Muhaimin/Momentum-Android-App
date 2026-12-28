package com.momentum.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.momentum.app.data.local.AppDatabase
import com.momentum.app.data.model.HabitLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MomentumGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.getDatabase(context)
        val activeHabits = db.habitDao().getActiveHabitsSync()
        val today = LocalDate.now()
        val todayLogs = db.habitLogDao().getLogsForDateSync(today)
        val logMap = todayLogs.associateBy { it.habitId }

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(
                            ColorProvider(
                                day = Color(0xFFFAFBEF),
                                night = Color(0xFF11160D)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Momentum · Today's Habits",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = ColorProvider(
                                day = Color(0xFF1C2114),
                                night = Color(0xFFF2F3E9)
                            )
                        )
                    )
                    Spacer(GlanceModifier.height(8.dp))

                    if (activeHabits.isEmpty()) {
                        Text(
                            text = "No active habits",
                            style = TextStyle(
                                fontSize = 13.sp,
                                color = ColorProvider(
                                    day = Color(0xFF59604A),
                                    night = Color(0xFFB4B9A4)
                                )
                            )
                        )
                    } else {
                        activeHabits.take(5).forEach { habit ->
                            val isCompleted = logMap[habit.id]?.completed == true
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Vertical.CenterVertically
                            ) {
                                CheckBox(
                                    checked = isCompleted,
                                    onCheckedChange = actionRunCallback<ToggleHabitGlanceAction>(
                                        actionParametersOf(HabitIdKey to habit.id)
                                    ),
                                    text = habit.name
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

val HabitIdKey = ActionParameters.Key<Long>("habit_id")

class ToggleHabitGlanceAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        withContext(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(context)
            val today = LocalDate.now()
            val logs = db.habitLogDao().getLogsForDateSync(today)
            val existing = logs.find { it.habitId == habitId }
            val now = System.currentTimeMillis()

            if (existing != null) {
                val newStatus = !existing.completed
                db.habitLogDao().upsertHabitLog(
                    existing.copy(
                        completed = newStatus,
                        completedAt = if (newStatus) now else null,
                        exactTimestamp = now
                    )
                )
            } else {
                db.habitLogDao().upsertHabitLog(
                    HabitLog(
                        habitId = habitId,
                        date = today,
                        completed = true,
                        completedAt = now,
                        exactTimestamp = now
                    )
                )
            }
        }
        MomentumGlanceWidget().update(context, glanceId)
    }
}

class MomentumGlanceReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentumGlanceWidget()
}
