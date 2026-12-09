package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLevel
import com.example.data.AiParseState
import com.example.data.Gender
import com.example.data.GoalStyle
import com.example.data.InsightState
import com.example.data.MealEntry
import com.example.data.MealSource
import com.example.data.MealType
import com.example.data.NutritionRepository
import com.example.data.QuickStaple
import com.example.data.SmartNutritionAiService
import com.example.data.SmartParsedMeal
import com.example.data.UiState
import com.example.data.UserGoals
import com.example.data.WaterLog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayChip(
    val dateKey: String,
    val dayLabel: String,
    val dayNumber: String,
    val isToday: Boolean
)

data class DailyNutritionSummary(
    val dateKey: String,
    val totalCalories: Long,
    val totalProteinG: Long,
    val totalCarbsG: Long,
    val totalFatG: Long,
    val waterMl: Long,
    val meals: List<MealEntry>
)

object DateKeyUtils {
    private val keyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val dayLabelFormat = ThreadLocal.withInitial {
        SimpleDateFormat("EEE", Locale.US)
    }
    private val dayNumFormat = ThreadLocal.withInitial {
        SimpleDateFormat("d", Locale.US)
    }
    private val friendlyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("EEEE, MMM d", Locale.US)
    }

    fun todayKey(): String = keyFormat.get()!!.format(Calendar.getInstance().time)

    fun recentDays(count: Int = 7): List<DayChip> {
        val today = todayKey()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(count - 1))
        return (0 until count).map {
            val date = cal.time
            val key = keyFormat.get()!!.format(date)
            val chip = DayChip(
                dateKey = key,
                dayLabel = dayLabelFormat.get()!!.format(date),
                dayNumber = dayNumFormat.get()!!.format(date),
                isToday = key == today
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            chip
        }
    }

    fun friendlyLabel(dateKey: String): String {
        val today = todayKey()
        if (dateKey == today) return "Today"
        val parsed = runCatching { keyFormat.get()!!.parse(dateKey) }.getOrNull() ?: return dateKey
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        if (keyFormat.get()!!.format(yesterdayCal.time) == dateKey) return "Yesterday"
        return friendlyFormat.get()!!.format(parsed)
    }
}

val DefaultQuickStaples = listOf(
    QuickStaple("Greek Yogurt & Berries", 240, 20, 26, 6, "1 cup", MealType.BREAKFAST),
    QuickStaple("2 Scrambled Eggs & Toast", 340, 19, 24, 18, "2 eggs, 1 slice", MealType.BREAKFAST),
    QuickStaple("Oat Latte", 130, 3, 16, 5, "12 oz", MealType.SNACK),
    QuickStaple("Grilled Chicken Salad", 460, 42, 22, 22, "1 large bowl", MealType.LUNCH),
    QuickStaple("Banana & Peanut Butter", 260, 7, 31, 13, "1 medium + 1 tbsp", MealType.SNACK),
    QuickStaple("Salmon, Rice & Greens", 590, 40, 52, 24, "1 plate", MealType.DINNER)
)

class NutritionViewModel(
    private val repository: NutritionRepository,
    private val aiService: SmartNutritionAiService,
    private val currentUserId: String
) : ViewModel() {

    val goalsState: StateFlow<UiState<UserGoals>> = repository.observeGoals(currentUserId)
        .map<UserGoals?, UiState<UserGoals>> { loaded ->
            UiState.Success(loaded ?: UserGoals(userId = currentUserId))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user goals", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your goals."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val mealsState: StateFlow<UiState<List<MealEntry>>> = repository.observeMeals(currentUserId)
        .map<List<MealEntry>, UiState<List<MealEntry>>> { list ->
            val sorted = list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing meals", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your meals."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val waterLogsState: StateFlow<UiState<Map<String, WaterLog>>> =
        repository.observeWaterLogs(currentUserId)
            .map<List<WaterLog>, UiState<Map<String, WaterLog>>> { logs ->
                UiState.Success(logs.associateBy { it.dateKey.ifBlank { it.id } })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing water logs", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load hydration logs."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _selectedDateKey = MutableStateFlow(DateKeyUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _aiParseState = MutableStateFlow<AiParseState>(AiParseState.Idle)
    val aiParseState: StateFlow<AiParseState> = _aiParseState.asStateFlow()

    private val _insightState = MutableStateFlow<InsightState>(InsightState.Idle)
    val insightState: StateFlow<InsightState> = _insightState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var insightJob: Job? = null

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        _insightState.value = InsightState.Idle
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearAiParseState() {
        _aiParseState.value = AiParseState.Idle
    }

    fun parseMealWithAi(description: String, preferredMealType: MealType) {
        viewModelScope.launch {
            _aiParseState.value = AiParseState.Loading
            val result = aiService.parseMealDescription(description, preferredMealType)
            result.fold(
                onSuccess = { (items, summaryNote) ->
                    _aiParseState.value = AiParseState.Success(items, summaryNote)
                },
                onFailure = { error ->
                    _aiParseState.value = AiParseState.Error(
                        error.localizedMessage ?: "Couldn't estimate that meal right now."
                    )
                }
            )
        }
    }

    fun saveParsedMeals(items: List<SmartParsedMeal>, dateKey: String = _selectedDateKey.value) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            var failures = 0
            items.forEach { item ->
                val result = repository.addMeal(
                    userId = currentUserId,
                    name = item.name,
                    mealType = item.mealType,
                    dateKey = dateKey,
                    calories = item.calories.toLong(),
                    proteinG = item.proteinG.toLong(),
                    carbsG = item.carbsG.toLong(),
                    fatG = item.fatG.toLong(),
                    servingNote = item.servingNote,
                    source = MealSource.SMART_AI
                )
                if (result.isFailure) failures++
            }
            if (failures == 0) {
                _aiParseState.value = AiParseState.Idle
                _statusBanner.value = if (items.size == 1) {
                    "Added ${items.first().name}"
                } else {
                    "Added ${items.size} items to your day"
                }
            } else {
                _statusBanner.value = "Some items couldn't be saved. Please try again."
            }
        }
    }

    fun addManualMeal(
        name: String,
        mealType: MealType,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        servingNote: String?,
        source: MealSource = MealSource.QUICK_ADD,
        dateKey: String = _selectedDateKey.value,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addMeal(
                userId = currentUserId,
                name = name,
                mealType = mealType,
                dateKey = dateKey,
                calories = calories,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                servingNote = servingNote,
                source = source
            )
            result.fold(
                onSuccess = {
                    _statusBanner.value = "Logged ${name.trim()}"
                    onComplete(true)
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Couldn't save meal."
                    onComplete(false)
                }
            )
        }
    }

    fun updateExistingMeal(
        meal: MealEntry,
        name: String,
        mealType: MealType,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        servingNote: String?,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateMeal(
                userId = currentUserId,
                existingMeal = meal,
                name = name,
                mealType = mealType,
                dateKey = meal.dateKey.ifBlank { _selectedDateKey.value },
                calories = calories,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                servingNote = servingNote,
                favorite = meal.favorite
            )
            result.fold(
                onSuccess = {
                    _statusBanner.value = "Updated ${name.trim()}"
                    onComplete(true)
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Couldn't update meal."
                    onComplete(false)
                }
            )
        }
    }

    fun toggleFavorite(meal: MealEntry) {
        viewModelScope.launch {
            val next = !meal.favorite
            val result = repository.toggleFavorite(currentUserId, meal.id, next)
            if (result.isFailure) {
                _statusBanner.value = "Couldn't update favorite right now."
            }
        }
    }

    fun relogFavorite(meal: MealEntry, mealType: MealType = meal.resolvedMealType) {
        addManualMeal(
            name = meal.name,
            mealType = mealType,
            calories = meal.calories,
            proteinG = meal.proteinG,
            carbsG = meal.carbsG,
            fatG = meal.fatG,
            servingNote = meal.servingNote,
            source = MealSource.FAVORITE,
            dateKey = _selectedDateKey.value
        )
    }

    fun deleteMeal(meal: MealEntry) {
        viewModelScope.launch {
            val result = repository.deleteMeal(currentUserId, meal.id)
            result.fold(
                onSuccess = { _statusBanner.value = "Removed ${meal.name}" },
                onFailure = { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't remove meal." }
            )
        }
    }

    fun adjustWater(deltaMl: Long) {
        val dateKey = _selectedDateKey.value
        val currentMap = (waterLogsState.value as? UiState.Success)?.data ?: emptyMap()
        val currentMl = currentMap[dateKey]?.amountMl ?: 0L
        val nextMl = (currentMl + deltaMl).coerceIn(0L, 15000L)
        viewModelScope.launch {
            val result = repository.setWaterAmount(currentUserId, dateKey, nextMl)
            if (result.isFailure) {
                _statusBanner.value = "Couldn't update hydration right now."
            }
        }
    }

    fun saveGoals(
        age: Long,
        gender: Gender,
        weightKg: Double,
        heightCm: Long,
        activityLevel: ActivityLevel,
        calorieTarget: Long,
        proteinTargetG: Long,
        carbsTargetG: Long,
        fatTargetG: Long,
        waterTargetMl: Long,
        goalStyle: GoalStyle,
        profileCompleted: Boolean = true
    ) {
        viewModelScope.launch {
            val result = repository.saveGoals(
                userId = currentUserId,
                age = age,
                gender = gender,
                weightKg = weightKg,
                heightCm = heightCm,
                activityLevel = activityLevel,
                calorieTarget = calorieTarget,
                proteinTargetG = proteinTargetG,
                carbsTargetG = carbsTargetG,
                fatTargetG = fatTargetG,
                waterTargetMl = waterTargetMl,
                goalStyle = goalStyle,
                profileCompleted = profileCompleted
            )
            result.fold(
                onSuccess = { _statusBanner.value = "Profile & daily goals saved" },
                onFailure = { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't save goals." }
            )
        }
    }

    fun refreshDailyInsight(mealsForDay: List<MealEntry>, goals: UserGoals, waterMl: Long) {
        insightJob?.cancel()
        insightJob = viewModelScope.launch {
            aiService.streamDailyInsight(mealsForDay, goals, waterMl)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.e(TAG, "Daily insight failed", error)
                    emit(InsightState.Error(error.localizedMessage ?: "Unable to generate reflection right now."))
                }
                .collect { state ->
                    _insightState.value = state
                }
        }
    }

    private companion object {
        const val TAG = "NutritionVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
