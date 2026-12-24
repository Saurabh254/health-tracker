package com.healthtracker.coach

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.healthtracker.data.repository.DailySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

enum class LocalAiStatus {
    NO_MODEL,
    UNLOADED,
    LOADING,
    READY,
    GENERATING,
    ERROR
}

/**
 * Genuine on-device LLM coach backed by MediaPipe LLM Inference (`tasks-genai`).
 *
 * Lifecycle guarantee:
 * - Never runs in the background.
 * - Loaded only while the user is actively inside the app.
 * - Immediately closed in `onStop()` / `onDestroy()` to free all RAM.
 */
class LocalAiCoach(private val context: Context) {

    private val mutex = Mutex()
    private var llm: LlmInference? = null
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    var status: LocalAiStatus = if (getSavedModelPath() != null) LocalAiStatus.UNLOADED else LocalAiStatus.NO_MODEL
        private set

    @Volatile
    var lastError: String? = null
        private set

    fun getSavedModelPath(): String? {
        val path = prefs.getString(KEY_MODEL_PATH, null) ?: return null
        return if (File(path).exists()) path else null
    }

    fun getModelDisplayName(): String? {
        val path = getSavedModelPath() ?: return null
        return File(path).name
    }

    suspend fun importModelFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "models").apply { mkdirs() }
            val dest = File(dir, "coach_model.task")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: error("Cannot open selected file")
            prefs.edit().putString(KEY_MODEL_PATH, dest.absolutePath).apply()
            status = LocalAiStatus.UNLOADED
            lastError = null
            dest.absolutePath
        }.onFailure {
            status = LocalAiStatus.ERROR
            lastError = it.message
        }
    }

    suspend fun loadIfConfigured(): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (llm != null) {
                status = LocalAiStatus.READY
                return@withContext true
            }
            val path = getSavedModelPath()
            if (path == null) {
                status = LocalAiStatus.NO_MODEL
                return@withContext false
            }
            status = LocalAiStatus.LOADING
            lastError = null
            runCatching {
                val options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(path)
                    .setMaxTokens(220)
                    .setMaxTopK(40)
                    .build()
                llm = LlmInference.createFromOptions(context, options)
                status = LocalAiStatus.READY
                true
            }.getOrElse { err ->
                Log.e(TAG, "Failed to load local LLM", err)
                status = LocalAiStatus.ERROR
                lastError = err.message
                false
            }
        }
    }

    suspend fun generateReminders(
        snapshot: DailySnapshot,
        pendingMeds: List<String>,
        lowStockMeds: List<String>,
        importantTasks: List<String>,
        screenMinutes: Long,
        peakPeriod: String?,
        lastWakeTime: String?
    ): List<CoachReminder> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val engine = llm ?: return@withContext emptyList()
            status = LocalAiStatus.GENERATING
            val prompt = buildString {
                appendLine("You are a concise personal habit reminder assistant. Do NOT give medical advice.")
                appendLine("Given today's data, output exactly 4 short, fresh, practical bullet reminders (one per line, no intro, format: CATEGORY | TITLE | ONE SHORT SENTENCE).")
                appendLine("Categories allowed: MEDS, REFILL, FOOD, WATER, ACTIVITY, SLEEP, SCREEN, TASKS.")
                appendLine("Data:")
                appendLine("- Water: ${snapshot.waterMl}/${snapshot.waterGoalMl} ml")
                appendLine("- Calories: ${snapshot.calories}/${snapshot.calorieGoal} kcal, Fat: ${snapshot.fatG.toInt()}/${snapshot.fatGoalG}g, Sodium: ${snapshot.sodiumMg}/${snapshot.sodiumGoalMg} mg, Protein: ${snapshot.proteinG.toInt()}g")
                appendLine("- Sleep today: ${snapshot.sleepDurationMs / 60_000L} min, Last wake: ${lastWakeTime ?: "unknown"}")
                appendLine("- Steps: ${snapshot.steps}, Screen time: ${screenMinutes} min")
                appendLine("- Pending meds: ${if (pendingMeds.isEmpty()) "none" else pendingMeds.joinToString(", ")}")
                appendLine("- Low stock meds: ${if (lowStockMeds.isEmpty()) "none" else lowStockMeds.joinToString(", ")}")
                appendLine("- Important open tasks: ${if (importantTasks.isEmpty()) "none" else importantTasks.joinToString(", ")}, Peak active window: ${peakPeriod ?: "unknown"}")
            }

            runCatching {
                val raw = engine.generateResponse(prompt).orEmpty()
                status = LocalAiStatus.READY
                parseAiOutput(raw)
            }.getOrElse { err ->
                Log.e(TAG, "Local LLM generation failed", err)
                status = LocalAiStatus.ERROR
                lastError = err.message
                emptyList()
            }
        }
    }

    fun close() {
        runCatching { llm?.close() }
        llm = null
        status = if (getSavedModelPath() != null) LocalAiStatus.UNLOADED else LocalAiStatus.NO_MODEL
    }

    private fun parseAiOutput(raw: String): List<CoachReminder> {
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
                    id = "ai_$idx",
                    category = if (cat == ReminderCategory.HOME_FALLBACK) ReminderCategory.TASKS else cat,
                    title = parts[1].take(48),
                    detail = parts[2].take(160),
                    target = target,
                    priority = 95 - idx,
                    isUrgent = cat == ReminderCategory.REFILL || cat == ReminderCategory.MEDS
                )
            }
            .take(5)
            .toList()
    }

    companion object {
        private const val TAG = "LocalAiCoach"
        private const val PREFS_NAME = "local_ai_prefs"
        private const val KEY_MODEL_PATH = "model_path"
    }
}
