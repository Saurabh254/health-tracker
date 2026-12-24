package com.healthtracker.coach

import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.data.model.TaskEntity
import com.healthtracker.data.repository.DailySnapshot
import com.healthtracker.data.repository.MedicationStatus
import com.healthtracker.data.repository.ProductivityTrends
import com.healthtracker.data.repository.TrendsData
import java.util.Calendar

enum class ReminderCategory(val label: String) {
    MEDS("Meds"),
    REFILL("Refill"),
    FOOD("Food"),
    WATER("Water"),
    ACTIVITY("Activity"),
    SLEEP("Sleep"),
    SCREEN("Screen"),
    TASKS("Tasks"),
    HOME_FALLBACK("Tip")
}

enum class ReminderTarget {
    HOME,
    FOOD,
    MEDS,
    ACTIVE,
    TASKS
}

data class CoachReminder(
    val id: String,
    val category: ReminderCategory,
    val title: String,
    val detail: String,
    val target: ReminderTarget,
    val priority: Int,
    val isUrgent: Boolean = false
)

/**
 * Pure local rule-based remediation & reminder engine (0 MB overhead, offline, instant).
 * Generates concise, actionable daily reminders only — never medical advice.
 */
object HealthCoachEngine {

    fun generate(
        snapshot: DailySnapshot,
        settings: SettingsEntity,
        meds: List<MedicationStatus>,
        tasksToday: List<TaskEntity>,
        screenTimeMinutes: Long,
        healthTrends: TrendsData,
        productivityTrends: ProductivityTrends,
        hourOfDay: Int,
        lastWakeEpochMs: Long? = null,
        peakActivePeriod: String? = null
    ): List<CoachReminder> {
        val list = mutableListOf<CoachReminder>()

        // 1. Low medication stock / refill reminders
        meds.forEach { status ->
            val days = status.medication.daysRemaining
            if (days != null && days <= 5) {
                list.add(
                    CoachReminder(
                        id = "refill_${status.medication.id}",
                        category = ReminderCategory.REFILL,
                        title = "Order ${status.medication.name} soon",
                        detail = "Only ${status.medication.stockCount} left (~${days}d remaining) — reorder before you run out.",
                        target = ReminderTarget.MEDS,
                        priority = if (days <= 2) 100 else 86,
                        isUrgent = days <= 2
                    )
                )
            }
        }

        // 2. Untaken meds / remaining doses today
        val pendingMeds = meds.filter { !it.taken }
        if (pendingMeds.isNotEmpty() && hourOfDay >= 8) {
            val pendingCount = pendingMeds.sumOf { it.pendingDoseIndices.size }
            val preview = pendingMeds.take(2).joinToString(", ") { status ->
                val doses = status.pendingDoseIndices
                if (status.totalDoses > 1 && doses.isNotEmpty()) {
                    val label = com.healthtracker.data.model.MedDoseLabels.labelFor(status.totalDoses, doses.first())
                    "${status.medication.name} ($label)"
                } else {
                    status.medication.name
                }
            }
            list.add(
                CoachReminder(
                    id = "meds_pending",
                    category = ReminderCategory.MEDS,
                    title = "Take your meds",
                    detail = "Pending today: $preview ($pendingCount ${if (pendingCount == 1) "dose" else "doses"} left).",
                    target = ReminderTarget.MEDS,
                    priority = if (hourOfDay >= 20) 95 else 88,
                    isUrgent = hourOfDay >= 20
                )
            )
        }

        // 3. Water remediation with exact remaining amount
        if (hourOfDay in 8..22 && settings.waterGoalMl > 0) {
            val remaining = (settings.waterGoalMl - snapshot.waterMl).coerceAtLeast(0)
            if (remaining > 0) {
                val expectedFraction = ((hourOfDay - 6) / 15f).coerceIn(0.15f, 1f)
                val expectedMl = (settings.waterGoalMl * expectedFraction).toInt()
                if (snapshot.waterMl < expectedMl) {
                    list.add(
                        CoachReminder(
                            id = "water_drink",
                            category = ReminderCategory.WATER,
                            title = "Drink more water",
                            detail = "You only drank ${snapshot.waterMl}ml water today — drink more to complete the remaining ${remaining}ml.",
                            target = ReminderTarget.HOME,
                            priority = if (snapshot.waterMl < expectedMl * 0.6f) 87 else 75,
                            isUrgent = snapshot.waterMl < expectedMl * 0.45f
                        )
                    )
                }
            }
        }

        // 4. Wake-up time & sleep remediation
        if (lastWakeEpochMs != null) {
            val wakeCal = Calendar.getInstance().apply { timeInMillis = lastWakeEpochMs }
            val wakeHour = wakeCal.get(Calendar.HOUR_OF_DAY)
            val wakeMinute = wakeCal.get(Calendar.MINUTE)
            val wakeStr = DateKeys.formatTime(lastWakeEpochMs)
            val earlyWake = wakeHour < 6 || (wakeHour == 6 && wakeMinute <= 15)
            val goalHours = settings.sleepGoalMinutes / 60f
            val sleptHours = snapshot.sleepDurationMs / 3_600_000f

            if (earlyWake || (sleptHours > 0f && sleptHours < goalHours - 0.75f)) {
                list.add(
                    CoachReminder(
                        id = "sleep_early_or_nap",
                        category = ReminderCategory.SLEEP,
                        title = "Rest early or nap",
                        detail = "You woke up at $wakeStr today, so sleep early tonight or take a 30 min nap in the afternoon.",
                        target = ReminderTarget.ACTIVE,
                        priority = 84
                    )
                )
            }
        } else {
            val sleepDays = healthTrends.days.map { it.sleepHours }.filter { it > 0f }
            val avgSleep = if (sleepDays.isNotEmpty()) sleepDays.average().toFloat() else null
            val goalHours = settings.sleepGoalMinutes / 60f
            if (avgSleep != null && avgSleep < goalHours - 0.75f) {
                list.add(
                    CoachReminder(
                        id = "sleep_trend",
                        category = ReminderCategory.SLEEP,
                        title = "Sleep earlier tonight",
                        detail = "Recent avg is ${"%.1f".format(avgSleep)}h vs ${"%.1f".format(goalHours)}h goal — sleep early or take a 30 min afternoon nap.",
                        target = ReminderTarget.ACTIVE,
                        priority = 70
                    )
                )
            }
        }

        if (hourOfDay >= 22 && !snapshot.isSleepActive) {
            list.add(
                CoachReminder(
                    id = "sleep_now",
                    category = ReminderCategory.SLEEP,
                    title = "Time to sleep",
                    detail = "Start Sleep Mode to wind down and hit your ${DateKeys.formatDurationMinutes(settings.sleepGoalMinutes.toLong())} target.",
                    target = ReminderTarget.ACTIVE,
                    priority = 92
                )
            )
        }

        // 5. Food remediations: Sodium & Fat & Calories & Protein
        val sodiumLimit = settings.sodiumGoalMg
        if (sodiumLimit > 0 && snapshot.sodiumMg >= (sodiumLimit * 0.7f).toInt()) {
            val over = snapshot.sodiumMg > sodiumLimit
            list.add(
                CoachReminder(
                    id = "food_sodium",
                    category = ReminderCategory.FOOD,
                    title = "Avoid excess sodium",
                    detail = if (over) {
                        "You exceeded sodium (${snapshot.sodiumMg}/${sodiumLimit}mg) — avoid salty items for the rest of today."
                    } else {
                        "Sodium is at ${snapshot.sodiumMg}/${sodiumLimit}mg — avoid excess sodium in your next meals."
                    },
                    target = ReminderTarget.FOOD,
                    priority = if (over) 93 else 77,
                    isUrgent = over
                )
            )
        }

        val fatLimit = settings.fatGoalG
        if (fatLimit > 0 && snapshot.fatG >= fatLimit * 0.7f) {
            val over = snapshot.fatG > fatLimit
            list.add(
                CoachReminder(
                    id = "food_fat",
                    category = ReminderCategory.FOOD,
                    title = "Eat low fat today",
                    detail = if (over) {
                        "Fat is over limit (${snapshot.fatG.toInt()}/${fatLimit}g) — skip fried or heavy foods today."
                    } else {
                        "Fat is at ${snapshot.fatG.toInt()}/${fatLimit}g — eat low fat options for the rest of today."
                    },
                    target = ReminderTarget.FOOD,
                    priority = if (over) 89 else 73,
                    isUrgent = over
                )
            )
        }

        val kcalLeft = settings.calorieGoal - snapshot.calories
        if (settings.calorieGoal > 0 && kcalLeft < 0) {
            list.add(
                CoachReminder(
                    id = "food_kcal_over",
                    category = ReminderCategory.FOOD,
                    title = "Keep meals very light",
                    detail = "You're ${-kcalLeft} kcal over your daily calorie limit.",
                    target = ReminderTarget.FOOD,
                    priority = 85,
                    isUrgent = true
                )
            )
        }
        if (settings.proteinIsCap && settings.proteinGoalG > 0 && snapshot.proteinG >= settings.proteinGoalG * 0.85f) {
            val over = snapshot.proteinG > settings.proteinGoalG
            list.add(
                CoachReminder(
                    id = "food_protein_cap",
                    category = ReminderCategory.FOOD,
                    title = if (over) "Protein limit exceeded" else "Near daily protein cap",
                    detail = if (over) {
                        "${snapshot.proteinG.toInt()}/${settings.proteinGoalG}g protein today — keep remaining meals low-protein."
                    } else {
                        "${snapshot.proteinG.toInt()}/${settings.proteinGoalG}g protein used — ${(settings.proteinGoalG - snapshot.proteinG.toInt()).coerceAtLeast(0)}g left today."
                    },
                    target = ReminderTarget.FOOD,
                    priority = if (over) 90 else 74,
                    isUrgent = over
                )
            )
        } else if (!settings.proteinIsCap && hourOfDay in 12..21 && settings.proteinGoalG > 0 && snapshot.proteinG < settings.proteinGoalG * 0.45f) {
            list.add(
                CoachReminder(
                    id = "food_protein",
                    category = ReminderCategory.FOOD,
                    title = "Add protein today",
                    detail = "Only ${snapshot.proteinG.toInt()}/${settings.proteinGoalG}g protein so far — pick a protein-rich meal.",
                    target = ReminderTarget.FOOD,
                    priority = 58
                )
            )
        }

        // 6. Task remediation referencing important tasks & peak active time of day
        val openTasks = tasksToday.filter { !it.isDone }
            .sortedWith(
                compareByDescending<TaskEntity> { it.isImportant }
                    .thenByDescending {
                        when (it.effort) {
                            com.healthtracker.data.model.TaskEffort.HIGH -> 3
                            com.healthtracker.data.model.TaskEffort.MEDIUM -> 2
                            else -> 1
                        }
                    }
            )
        if (openTasks.isNotEmpty() && hourOfDay in 7..21) {
            val top = openTasks.first()
            val windowText = peakActivePeriod ?: "morning and afternoon"
            val importanceLabel = if (top.isImportant) "important " else ""
            list.add(
                CoachReminder(
                    id = "task_focus_${top.id}",
                    category = ReminderCategory.TASKS,
                    title = if (top.isImportant) "★ ${top.title}" else "Start \"${top.title}\"",
                    detail = "You have an ${importanceLabel}task (${top.effort.lowercase()} effort, ${openTasks.size} open). Since you're mostly active in the $windowText, work on it as soon as possible.",
                    target = ReminderTarget.TASKS,
                    priority = if (top.isImportant) 91 else if (hourOfDay < 15) 83 else 68,
                    isUrgent = top.isImportant && hourOfDay >= 15
                )
            )
        } else if (tasksToday.isEmpty() && hourOfDay in 8..18) {
            list.add(
                CoachReminder(
                    id = "task_plan",
                    category = ReminderCategory.TASKS,
                    title = "Plan today's tasks",
                    detail = "Add your key tasks so you can track focus time during your peak hours.",
                    target = ReminderTarget.TASKS,
                    priority = 48
                )
            )
        }

        // 7. Screen time & Activity
        val screenLimit = settings.screenTimeLimitMinutes
        if (screenLimit > 0 && screenTimeMinutes >= (screenLimit * 0.8f).toLong()) {
            val over = screenTimeMinutes > screenLimit
            list.add(
                CoachReminder(
                    id = "screen_break",
                    category = ReminderCategory.SCREEN,
                    title = "Avoid using phone",
                    detail = "Screen time is ${DateKeys.formatDurationMinutes(screenTimeMinutes)} / ${DateKeys.formatDurationMinutes(screenLimit.toLong())} — take a screen break.",
                    target = ReminderTarget.ACTIVE,
                    priority = if (over) 86 else 69,
                    isUrgent = over
                )
            )
        }

        if (hourOfDay in 11..21 && snapshot.steps < 6000L) {
            list.add(
                CoachReminder(
                    id = "activity_walk",
                    category = ReminderCategory.ACTIVITY,
                    title = "Take a short walk",
                    detail = "Only ${snapshot.steps} steps so far — a 20 min walk will help boost today's activity.",
                    target = ReminderTarget.ACTIVE,
                    priority = if (hourOfDay >= 17) 79 else 61
                )
            )
        }

        return list.sortedByDescending { it.priority }
    }
}
