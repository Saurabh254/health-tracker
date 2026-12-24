package com.healthtracker

import android.app.usage.UsageEvents
import com.healthtracker.coach.HealthCoachEngine
import com.healthtracker.coach.ReminderCategory
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.MedicationEntity
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.data.repository.BpCategory
import com.healthtracker.data.repository.BpClassifier
import com.healthtracker.data.repository.DailySnapshot
import com.healthtracker.data.repository.LimitChecker
import com.healthtracker.data.repository.MedicationStatus
import com.healthtracker.data.repository.ProductivityTrends
import com.healthtracker.data.repository.TrendsData
import com.healthtracker.sleep.DeviceActivitySleepReader
import com.healthtracker.usage.ScreenTimeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MainTest {
    @Test
    fun formatDurationHandlesHoursAndMinutes() {
        assertEquals("7h 30m", DateKeys.formatDurationMinutes(450))
        assertEquals("8h", DateKeys.formatDurationMinutes(480))
        assertEquals("45m", DateKeys.formatDurationMinutes(45))
    }

    @Test
    fun longestOvernightGapFindsSleepWindow() {
        val hour = 3_600_000L
        val transitions = listOf(
            0L to true,
            (1 * hour) to false,
            (2 * hour) to true,
            (9 * hour + 1800_000L) to false,
            (10 * hour) to true,
            (13 * hour) to false
        )
        val result = DeviceActivitySleepReader.findLongestOvernightGap(transitions, minDurationMs = 2 * hour)
        assertEquals((2 * hour) to (9 * hour + 1800_000L), result)
    }

    @Test
    fun longestOvernightGapReturnsNullWhenTooShort() {
        val minute = 60_000L
        val transitions = listOf(
            0L to true,
            (45 * minute) to false
        )
        assertNull(DeviceActivitySleepReader.findLongestOvernightGap(transitions, minDurationMs = 120 * minute))
    }

    @Test
    fun shiftDaysMovesDateKeyAccurately() {
        assertEquals("2026-12-25", DateKeys.shiftDays("2026-12-24", 1))
        assertEquals("2026-12-23", DateKeys.shiftDays("2026-12-24", -1))
    }

    @Test
    fun limitCheckerFlagsExceededCaloriesFatSodiumAndScreenTime() {
        val alerts = LimitChecker.evaluate(
            calories = 2250,
            calorieGoal = 2000,
            fatG = 78f,
            fatGoalG = 65,
            sodiumMg = 2850,
            sodiumGoalMg = 2300,
            screenTimeMinutes = 275,
            screenTimeLimitMinutes = 240
        )
        assertEquals(4, alerts.size)
        assertEquals("Calories", alerts[0].metric)
        assertEquals("+250 kcal over", alerts[0].detail)
        assertEquals("Fat", alerts[1].metric)
        assertEquals("+13g over", alerts[1].detail)
        assertEquals("Sodium", alerts[2].metric)
        assertEquals("+550 mg over", alerts[2].detail)
        assertEquals("Screen", alerts[3].metric)
        assertEquals("+35m over", alerts[3].detail)
    }

    @Test
    fun limitCheckerReturnsEmptyWhenWithinLimits() {
        val alerts = LimitChecker.evaluate(
            calories = 1800,
            calorieGoal = 2000,
            fatG = 50f,
            fatGoalG = 65,
            sodiumMg = 1500,
            sodiumGoalMg = 2300,
            screenTimeMinutes = 120,
            screenTimeLimitMinutes = 240
        )
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun computePerAppDurationsTracksForegroundTime() {
        val min = 60_000L
        val events = listOf(
            Triple("com.app.a", 0L, UsageEvents.Event.ACTIVITY_RESUMED),
            Triple("com.app.a", 10 * min, UsageEvents.Event.ACTIVITY_PAUSED),
            Triple("com.app.b", 12 * min, UsageEvents.Event.ACTIVITY_RESUMED),
            Triple("com.app.b", 27 * min, UsageEvents.Event.SCREEN_NON_INTERACTIVE)
        )
        val result = ScreenTimeReader.computePerAppDurations(events, windowEndMs = 30 * min)
        assertEquals(10 * min, result["com.app.a"])
        assertEquals(15 * min, result["com.app.b"])
    }

    @Test
    fun bpClassifierHandlesAllCategories() {
        assertEquals(BpCategory.NORMAL, BpClassifier.classify(115.0, 75.0))
        assertEquals(BpCategory.ELEVATED, BpClassifier.classify(124.0, 76.0))
        assertEquals(BpCategory.HIGH_STAGE_1, BpClassifier.classify(132.0, 82.0))
        assertEquals(BpCategory.HIGH_STAGE_2, BpClassifier.classify(145.0, 92.0))
    }

    @Test
    fun medicationDaysRemainingComputesAccurately() {
        val med = MedicationEntity(name = "Amlodipine", stockCount = 10, dosesPerDay = 2)
        assertEquals(5, med.daysRemaining)
        val unset = MedicationEntity(name = "Vit D", stockCount = 0, dosesPerDay = 1)
        assertNull(unset.daysRemaining)
    }

    @Test
    fun coachEngineFlagsRefillMedsAndSodium() {
        val lowMed = MedicationEntity(name = "Telma", stockCount = 2, dosesPerDay = 1)
        val reminders = HealthCoachEngine.generate(
            snapshot = DailySnapshot(
                dateKey = "2026-12-24",
                sleepDurationMs = 5 * 3_600_000L,
                isSleepActive = false,
                waterMl = 300,
                waterGoalMl = 2500,
                sleepGoalMinutes = 480,
                medsTaken = 0,
                medsTotal = 1,
                calories = 1800,
                calorieGoal = 2000,
                proteinG = 40f,
                carbsG = 200f,
                fatG = 60f,
                fatGoalG = 65,
                sodiumMg = 2450,
                sodiumGoalMg = 2300,
                steps = 1200L
            ),
            settings = SettingsEntity(),
            meds = listOf(MedicationStatus(lowMed, takenDoses = emptyMap())),
            tasksToday = emptyList(),
            screenTimeMinutes = 260L,
            healthTrends = TrendsData(emptyList(), emptyList()),
            productivityTrends = ProductivityTrends(emptyList(), emptyMap()),
            hourOfDay = 18,
            lastWakeEpochMs = null,
            peakActivePeriod = "morning and afternoon"
        )
        assertTrue(reminders.any { it.category == ReminderCategory.REFILL })
        assertTrue(reminders.any { it.category == ReminderCategory.MEDS })
        assertTrue(reminders.any { it.category == ReminderCategory.FOOD && it.title.contains("sodium", ignoreCase = true) })
        assertTrue(reminders.any { it.category == ReminderCategory.SCREEN })
        assertTrue(reminders.any { it.category == ReminderCategory.ACTIVITY })
    }

    @org.junit.Test
    fun multiDoseMedicationTracksMorningAndEveningSeparately() {
        val med = com.healthtracker.data.model.MedicationEntity(
            name = "Telma",
            stockCount = 20,
            dosesPerDay = 2
        )
        val afterMorning = MedicationStatus(med, takenDoses = mapOf(0 to 1000L))
        org.junit.Assert.assertEquals(1, afterMorning.takenCount)
        org.junit.Assert.assertEquals(2, afterMorning.totalDoses)
        org.junit.Assert.assertFalse(afterMorning.taken)
        org.junit.Assert.assertEquals(listOf(1), afterMorning.pendingDoseIndices)

        val afterBoth = MedicationStatus(med, takenDoses = mapOf(0 to 1000L, 1 to 2000L))
        org.junit.Assert.assertEquals(2, afterBoth.takenCount)
        org.junit.Assert.assertTrue(afterBoth.taken)
        assertTrue(afterBoth.pendingDoseIndices.isEmpty())
    }

    @org.junit.Test
    fun bodyMetricsCalculatesBmiAndCkdCapEstimate() {
        val bmi = com.healthtracker.data.model.BodyMetrics.bmi(heightCm = 170f, weightKg = 78f)!!
        assertTrue(bmi in 26.9f..27.1f)
        org.junit.Assert.assertEquals("Overweight", com.healthtracker.data.model.BodyMetrics.bmiCategory(bmi))
        val ckdEst = com.healthtracker.data.model.BodyMetrics.estimateProteinGrams(
            heightCm = 170f,
            weightKg = 78f,
            mode = SettingsEntity.PROTEIN_MODE_LOW_CAP,
            customGPerKg = 0.7f,
            useAdjusted = true
        )!!
        assertTrue(ckdEst in 44..50)
    }
}
