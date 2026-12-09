package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SmartNutritionAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class SmartNutritionAiService {

    private val mealParseSchema = Schema.obj(
        properties = mapOf(
            "summaryNote" to Schema.string(
                description = "A warm, brief 1-sentence note explaining the portion assumptions used."
            ),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Clean, friendly food name"),
                        "calories" to Schema.integer(description = "Estimated kcal (non-negative integer)"),
                        "proteinG" to Schema.integer(description = "Estimated protein in grams"),
                        "carbsG" to Schema.integer(description = "Estimated carbohydrates in grams"),
                        "fatG" to Schema.integer(description = "Estimated fat in grams"),
                        "servingNote" to Schema.string(description = "Portion size e.g. '1 medium bowl'"),
                        "mealType" to Schema.enumeration(
                            values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK"),
                            description = "Best matching meal slot"
                        )
                    )
                ),
                description = "List of 1 to 6 parsed food items from the user's description"
            )
        )
    )

    private val parseInstruction = content {
        text(
            "You are nnourish, a calm, practical everyday nutrition assistant. " +
                "Given a user's casual food description, split it into 1 to 6 realistic food items " +
                "with grounded calorie and macro estimates (proteinG, carbsG, fatG). " +
                "Use standard real-life restaurant or home portions when quantities aren't stated. " +
                "Keep names concise and appetizing, and keep summaryNote friendly and non-judgmental."
        )
    }

    private fun buildParseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealParseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = parseInstruction
        )

    private val primaryParseModel by lazy {
        buildParseModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackParseModel by lazy {
        buildParseModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val insightSystemInstruction = content {
        text(
            "You are nnourish, an encouraging, anti-diet nutrition companion. " +
                "Give a brief 2-sentence reflection on the user's day so far. " +
                "Focus on nourishment, gentle balance, and practical next meal ideas without guilt or strict rules."
        )
    }

    private val primaryInsightModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = insightSystemInstruction
        )
    }

    private val fallbackInsightModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = insightSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun parseMealDescription(
        description: String,
        preferredMealType: MealType
    ): Result<Pair<List<SmartParsedMeal>, String>> {
        val cleanInput = description.trim()
        if (cleanInput.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please describe what you ate first."))
        }
        return try {
            val prompt = "User's meal description (default slot if unclear: ${preferredMealType.name}): \"$cleanInput\""
            val jsonString = runWithFallback(primaryParseModel, fallbackParseModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response. Please try again."))
            }

            val root = JSONObject(jsonString)
            val summaryNote = root.optString("summaryNote", "Estimated using standard everyday portions.")
            val itemsArray = root.getJSONArray("items")
            val parsed = (0 until itemsArray.length()).mapNotNull { idx ->
                val obj = itemsArray.optJSONObject(idx) ?: return@mapNotNull null
                val name = obj.optString("name").trim().take(120)
                if (name.isEmpty()) return@mapNotNull null
                SmartParsedMeal(
                    name = name,
                    calories = obj.optInt("calories", 0).coerceIn(0, 10000),
                    proteinG = obj.optInt("proteinG", 0).coerceIn(0, 1000),
                    carbsG = obj.optInt("carbsG", 0).coerceIn(0, 1000),
                    fatG = obj.optInt("fatG", 0).coerceIn(0, 1000),
                    servingNote = obj.optString("servingNote", "1 serving").trim().take(80),
                    mealType = MealType.fromRaw(obj.optString("mealType", preferredMealType.name))
                )
            }
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("Could not identify food items. Try adding a bit more detail."))
            } else {
                Result.success(parsed to summaryNote)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Smart meal parsing timed out after fallback", e)
            Result.failure(IllegalStateException("Smart food lookup timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart meal parsing failed", e)
            Result.failure(e)
        }
    }

    fun streamDailyInsight(
        mealsToday: List<MealEntry>,
        goals: UserGoals,
        waterMl: Long
    ): Flow<InsightState> = flow {
        emit(InsightState.Loading)
        val totalCals = mealsToday.sumOf { it.calories }
        val totalPro = mealsToday.sumOf { it.proteinG }
        val totalCarbs = mealsToday.sumOf { it.carbsG }
        val totalFat = mealsToday.sumOf { it.fatG }
        val mealSummary = if (mealsToday.isEmpty()) {
            "No meals logged yet today."
        } else {
            mealsToday.joinToString("; ") { "${it.name} (${it.calories} kcal, ${it.proteinG}g P)" }
        }
        val prompt = buildString {
            appendLine("Profile: ${goals.age}y, ${goals.resolvedGender.label}, ${goals.weightKg}kg, ${goals.heightCm}cm, ${goals.resolvedActivity.label}.")
            appendLine("Goal style: ${goals.resolvedStyle.label}.")
            appendLine("Daily targets: ${goals.calorieTarget} kcal, ${goals.proteinTargetG}g protein, ${goals.carbsTargetG}g carbs, ${goals.fatTargetG}g fat, ${goals.waterTargetMl}ml water.")
            appendLine("Logged so far: $totalCals kcal, ${totalPro}g protein, ${totalCarbs}g carbs, ${totalFat}g fat, ${waterMl}ml water.")
            appendLine("Meals: $mealSummary")
            append("Give a warm, practical 2-sentence reflection and gentle suggestion.")
        }

        val finalText = runWithFallback(primaryInsightModel, fallbackInsightModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(InsightState.Streaming(accumulated.toString()))
                }
            }
            accumulated.toString()
        }

        if (finalText.isNotBlank()) {
            emit(InsightState.Success(finalText.trim()))
        } else {
            emit(InsightState.Error("Could not generate reflection right now. Please try again."))
        }
    }
}
