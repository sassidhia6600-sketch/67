package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class Gender(val label: String) {
    FEMALE("Female"),
    MALE("Male"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ActivityLevel(val label: String, val multiplier: Double, val summary: String) {
    SEDENTARY("Mostly Seated", 1.2, "Desk work, light daily movement"),
    LIGHT("Lightly Active", 1.375, "Walking or light exercise 1-3x/wk"),
    MODERATE("Moderately Active", 1.55, "Regular movement 3-5x/wk"),
    ACTIVE("Very Active", 1.725, "Daily workouts or active job");

    companion object {
        fun fromRaw(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack");

    companion object {
        fun fromRaw(raw: String?): MealType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SNACK
    }
}

enum class MealSource {
    QUICK_ADD,
    SMART_AI,
    FAVORITE;

    companion object {
        fun fromRaw(raw: String?): MealSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: QUICK_ADD
    }
}

enum class GoalStyle(
    val label: String,
    val tagline: String,
    val calorieOffset: Long,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int
) {
    BALANCED(
        label = "Balanced Everyday",
        tagline = "Steady energy with flexible macro balance",
        calorieOffset = 0L,
        proteinPct = 25,
        carbsPct = 45,
        fatPct = 30
    ),
    GENTLE_LOSS(
        label = "Gentle Deficit",
        tagline = "Sustainable pace with higher protein satiety",
        calorieOffset = -350L,
        proteinPct = 30,
        carbsPct = 40,
        fatPct = 30
    ),
    LEAN_GAIN(
        label = "Active Fuel",
        tagline = "Extra nourishment to support movement & recovery",
        calorieOffset = 250L,
        proteinPct = 28,
        carbsPct = 47,
        fatPct = 25
    ),
    MAINTENANCE(
        label = "Mindful Maintain",
        tagline = "Stay consistent without strict food rules",
        calorieOffset = 0L,
        proteinPct = 25,
        carbsPct = 45,
        fatPct = 30
    );

    companion object {
        fun fromRaw(raw: String?): GoalStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

data class CalculatedTargets(
    val calories: Long,
    val proteinG: Long,
    val carbsG: Long,
    val fatG: Long,
    val waterMl: Long
)

object NutritionCalculator {
    fun calculateTargets(
        age: Long,
        gender: Gender,
        weightKg: Double,
        heightCm: Long,
        activityLevel: ActivityLevel,
        goalStyle: GoalStyle
    ): CalculatedTargets {
        val safeAge = age.coerceIn(13L, 120L)
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeight = heightCm.coerceIn(100L, 250L)

        // Mifflin-St Jeor BMR formula
        val genderOffset = when (gender) {
            Gender.MALE -> 5.0
            Gender.FEMALE -> -161.0
            Gender.OTHER -> -78.0
        }
        val bmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + genderOffset
        val tdee = bmr * activityLevel.multiplier
        val targetCalories = ((tdee + goalStyle.calorieOffset) / 10.0).roundToLong() * 10L
        val clampedCalories = targetCalories.coerceIn(1200L, 5000L)

        val proteinG = ((clampedCalories * goalStyle.proteinPct / 100.0) / 4.0).roundToLong().coerceIn(40L, 400L)
        val carbsG = ((clampedCalories * goalStyle.carbsPct / 100.0) / 4.0).roundToLong().coerceIn(40L, 700L)
        val fatG = ((clampedCalories * goalStyle.fatPct / 100.0) / 9.0).roundToLong().coerceIn(25L, 300L)
        val waterMl = (((safeWeight * 33.0) / 100.0).roundToLong() * 100L).coerceIn(1500L, 4500L)

        return CalculatedTargets(
            calories = clampedCalories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterMl = waterMl
        )
    }
}

@Keep
@IgnoreExtraProperties
data class UserGoals(
    @DocumentId val id: String = "",
    val userId: String = "",
    val age: Long = 28L,
    val gender: String = Gender.FEMALE.name,
    val weightKg: Double = 65.0,
    val heightCm: Long = 168L,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val calorieTarget: Long = 2000L,
    val proteinTargetG: Long = 125L,
    val carbsTargetG: Long = 225L,
    val fatTargetG: Long = 67L,
    val waterTargetMl: Long = 2200L,
    val goalStyle: String = GoalStyle.BALANCED.name,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedGender: Gender
        get() = Gender.fromRaw(gender)

    val resolvedActivity: ActivityLevel
        get() = ActivityLevel.fromRaw(activityLevel)

    val resolvedStyle: GoalStyle
        get() = GoalStyle.fromRaw(goalStyle)
}

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mealType: String = MealType.SNACK.name,
    val dateKey: String = "",
    val calories: Long = 0L,
    val proteinG: Long = 0L,
    val carbsG: Long = 0L,
    val fatG: Long = 0L,
    val servingNote: String? = null,
    val source: String = MealSource.QUICK_ADD.name,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedMealType: MealType
        get() = MealType.fromRaw(mealType)

    val resolvedSource: MealSource
        get() = MealSource.fromRaw(source)
}

@Keep
@IgnoreExtraProperties
data class WaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val amountMl: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SmartParsedMeal(
    val name: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val servingNote: String,
    val mealType: MealType
)

data class QuickStaple(
    val name: String,
    val calories: Long,
    val proteinG: Long,
    val carbsG: Long,
    val fatG: Long,
    val servingNote: String,
    val defaultMealType: MealType
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiParseState {
    data object Idle : AiParseState
    data object Loading : AiParseState
    data class Success(val items: List<SmartParsedMeal>, val summaryNote: String) : AiParseState
    data class Error(val message: String) : AiParseState
}

sealed interface InsightState {
    data object Idle : InsightState
    data object Loading : InsightState
    data class Streaming(val text: String) : InsightState
    data class Success(val text: String) : InsightState
    data class Error(val message: String) : InsightState
}
