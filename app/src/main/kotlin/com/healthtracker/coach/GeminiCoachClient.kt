package com.healthtracker.coach

import android.content.Context
import android.util.Log
import com.healthtracker.data.repository.DailySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight free-tier Gemini API client using stdlib HttpURLConnection + org.json (0 extra deps).
 * Runs ONLY while the app is open (never in background). API key is stored locally on-device.
 */
class GeminiCoachClient(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiKey(): String = prefs.getString(KEY_API_KEY, "")?.trim().orEmpty()

    fun hasApiKey(): Boolean = getApiKey().isNotBlank()

    fun saveApiKey(key: String) {
        prefs.edit().putString(KEY_API_KEY, key.trim()).apply()
    }

    fun lastGeneratedAtMs(): Long = prefs.getLong(KEY_LAST_GEN, 0L)

    suspend fun generateReminders(
        snapshot: DailySnapshot,
        pendingMeds: List<String>,
        lowStockMeds: List<String>,
        importantTasks: List<String>,
        screenMinutes: Long,
        peakPeriod: String?,
        lastWakeTime: String?,
        hourOfDay: Int
    ): Result<List<CoachReminder>> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No Gemini API key set"))
        }

        val prompt = buildString {
            appendLine("You are a sharp, friendly personal habit coach. Give practical daily remediations and reminders only — NO medical advice.")
            appendLine("Generate 4 to 5 fresh, varied, specific, non-repetitive action items for right now (current hour: $hourOfDay:00).")
            appendLine("Output STRICTLY one item per line in this exact format (no markdown, no intro, no numbering):")
            appendLine("CATEGORY | SHORT TITLE | ONE CONCISE ACTION SENTENCE")
            appendLine("Allowed CATEGORY values: MEDS, REFILL, FOOD, WATER, ACTIVITY, SLEEP, SCREEN, TASKS.")
            appendLine("Today's data:")
            appendLine("- Water: ${snapshot.waterMl}/${snapshot.waterGoalMl} ml (remaining: ${(snapshot.waterGoalMl - snapshot.waterMl).coerceAtLeast(0)} ml)")
            appendLine("- Calories intake: ${snapshot.calories}/${snapshot.calorieGoal} kcal")
            appendLine("- Fat: ${snapshot.fatG.toInt()}/${snapshot.fatGoalG}g, Sodium: ${snapshot.sodiumMg}/${snapshot.sodiumGoalMg}mg")
            if (snapshot.proteinIsCap) {
                appendLine("- Protein (STRICT DAILY UPPER LIMIT — do NOT suggest eating more protein): ${snapshot.proteinG.toInt()}/${snapshot.proteinGoalG}g (mode: ${com.healthtracker.data.model.BodyMetrics.modeLabel(snapshot.proteinMode)})")
            } else {
                appendLine("- Protein: ${snapshot.proteinG.toInt()}/${snapshot.proteinGoalG}g (mode: ${com.healthtracker.data.model.BodyMetrics.modeLabel(snapshot.proteinMode)})")
            }
            val bmiVal = com.healthtracker.data.model.BodyMetrics.bmi(snapshot.heightCm, snapshot.weightKg)
            if (bmiVal != null) {
                val bmiText = String.format(java.util.Locale.US, "%.1f", bmiVal)
                appendLine("- Body: ${snapshot.heightCm.toInt()} cm, ${snapshot.weightKg} kg, BMI $bmiText (${com.healthtracker.data.model.BodyMetrics.bmiCategory(bmiVal)})")
            }
            appendLine("- Sleep today: ${snapshot.sleepDurationMs / 60_000L} min, Last wake: ${lastWakeTime ?: "unknown"}")
            appendLine("- Steps: ${snapshot.steps}, Screen time: ${screenMinutes} min")
            val vitalsText = if (snapshot.latestSystolic != null) {
                val pulsePart = snapshot.latestPulseBpm?.let { ", pulse $it bpm" } ?: ""
                "${snapshot.latestSystolic}/${snapshot.latestDiastolic} mmHg$pulsePart"
            } else "none"
            appendLine("- Latest Vitals: $vitalsText")
            appendLine("- Pending meds: ${if (pendingMeds.isEmpty()) "none" else pendingMeds.joinToString(", ")}")
            appendLine("- Low stock meds: ${if (lowStockMeds.isEmpty()) "none" else lowStockMeds.joinToString(", ")}")
            appendLine("- Important open tasks: ${if (importantTasks.isEmpty()) "none" else importantTasks.joinToString(", ")}")
            appendLine("- Most active time window: ${peakPeriod ?: "morning and afternoon"}")
            if (!snapshot.yesterdaySummaryLine.isNullOrBlank()) {
                appendLine("- Yesterday summary: ${snapshot.yesterdaySummaryLine}")
            }
        }

        runCatching {
            val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }

            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 450)
                })
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                Log.e(TAG, "Gemini HTTP $code: $body")
                val apiMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                error(if (apiMsg.isNotBlank()) "Gemini ($code): ${apiMsg.take(120)}" else "Gemini API error ($code)")
            }

            val parts = JSONObject(body)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            val text = buildString {
                for (i in 0 until parts.length()) {
                    val p = parts.getJSONObject(i)
                    if (!p.optBoolean("thought", false) && p.has("text")) {
                        append(p.getString("text"))
                    }
                }
            }

            val parsed = parseOutput(text)
            if (parsed.isNotEmpty()) {
                prefs.edit().putLong(KEY_LAST_GEN, System.currentTimeMillis()).apply()
            }
            parsed
        }
    }

    private fun parseOutput(raw: String): List<CoachReminder> {
        return raw.lineSequence()
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .filter { it.contains("|") }
            .mapIndexedNotNull { idx, line ->
                val parts = line.split("|").map { it.trim() }
                if (parts.size < 3) return@mapIndexedNotNull null
                val cat = when (parts[0].uppercase()) {
                    "MEDS" -> ReminderCategory.MEDS
                    "REFILL" -> ReminderCategory.REFILL
                    "FOOD" -> ReminderCategory.FOOD
                    "WATER" -> ReminderCategory.WATER
                    "ACTIVITY" -> ReminderCategory.ACTIVITY
                    "SLEEP" -> ReminderCategory.SLEEP
                    "SCREEN" -> ReminderCategory.SCREEN
                    "TASKS" -> ReminderCategory.TASKS
                    else -> ReminderCategory.HOME_FALLBACK
                }
                val target = when (cat) {
                    ReminderCategory.MEDS, ReminderCategory.REFILL -> ReminderTarget.MEDS
                    ReminderCategory.FOOD -> ReminderTarget.FOOD
                    ReminderCategory.ACTIVITY, ReminderCategory.SLEEP, ReminderCategory.SCREEN -> ReminderTarget.ACTIVE
                    ReminderCategory.TASKS -> ReminderTarget.TASKS
                    else -> ReminderTarget.HOME
                }
                CoachReminder(
                    id = "gemini_$idx",
                    category = if (cat == ReminderCategory.HOME_FALLBACK) ReminderCategory.TASKS else cat,
                    title = parts[1].take(52),
                    detail = parts[2].take(180),
                    target = target,
                    priority = 96 - idx,
                    isUrgent = cat == ReminderCategory.REFILL || cat == ReminderCategory.MEDS
                )
            }
            .take(5)
            .toList()
    }

    companion object {
        private const val TAG = "GeminiCoach"
        private const val PREFS_NAME = "gemini_coach_prefs"
        private const val KEY_API_KEY = "gemini_api_key"
        private const val KEY_LAST_GEN = "last_generated_ms"
    }
}
