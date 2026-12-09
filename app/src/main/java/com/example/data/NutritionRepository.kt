package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

class NutritionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before saving nutrition data.")
        check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user write." }
        return uid
    }

    fun observeGoals(userId: String): Flow<UserGoals?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserGoals::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMeals(userId: String): Flow<List<MealEntry>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("meals")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeWaterLogs(userId: String): Flow<List<WaterLog>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("waterLogs")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WaterLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveGoals(
        userId: String,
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
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeAge = age.coerceIn(13L, 120L)
            val safeWeight = weightKg.coerceIn(30.0, 300.0)
            val safeHeight = heightCm.coerceIn(100L, 250L)
            val cal = calorieTarget.coerceIn(800L, 6000L)
            val pro = proteinTargetG.coerceIn(10L, 500L)
            val carb = carbsTargetG.coerceIn(10L, 800L)
            val fat = fatTargetG.coerceIn(10L, 400L)
            val water = waterTargetMl.coerceIn(500L, 6000L)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "age" to safeAge,
                        "gender" to gender.name,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "activityLevel" to activityLevel.name,
                        "calorieTarget" to cal,
                        "proteinTargetG" to pro,
                        "carbsTargetG" to carb,
                        "fatTargetG" to fat,
                        "waterTargetMl" to water,
                        "goalStyle" to goalStyle.name,
                        "profileCompleted" to profileCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "age" to safeAge,
                        "gender" to gender.name,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "activityLevel" to activityLevel.name,
                        "calorieTarget" to cal,
                        "proteinTargetG" to pro,
                        "carbsTargetG" to carb,
                        "fatTargetG" to fat,
                        "waterTargetMl" to water,
                        "goalStyle" to goalStyle.name,
                        "profileCompleted" to profileCompleted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMeal(
        userId: String,
        name: String,
        mealType: MealType,
        dateKey: String,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        servingNote: String?,
        source: MealSource,
        favorite: Boolean = false
    ): Result<Unit> {
        var docPath = "users/$userId/meals"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Meal name cannot be empty." }
            require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid date key format." }

            val cleanNote = servingNote?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val docRef = db.collection("users").document(uid).collection("meals").document()
            docPath = docRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "mealType" to mealType.name,
                "dateKey" to dateKey,
                "calories" to calories.coerceIn(0L, 10000L),
                "proteinG" to proteinG.coerceIn(0L, 1000L),
                "carbsG" to carbsG.coerceIn(0L, 1000L),
                "fatG" to fatG.coerceIn(0L, 1000L),
                "servingNote" to cleanNote,
                "source" to source.name,
                "favorite" to favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeal(
        userId: String,
        existingMeal: MealEntry,
        name: String,
        mealType: MealType,
        dateKey: String,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        servingNote: String?,
        favorite: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/meals/${existingMeal.id}"
        return try {
            val uid = requireUserId(userId)
            require(existingMeal.id.isNotBlank()) { "Meal ID must not be blank." }
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Meal name cannot be empty." }
            require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid date key format." }

            val docRef = db.collection("users").document(uid)
                .collection("meals").document(existingMeal.id)
            docPath = docRef.path

            val cleanNote = servingNote?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val updates = linkedMapOf<String, Any>(
                "name" to cleanName,
                "mealType" to mealType.name,
                "dateKey" to dateKey,
                "calories" to calories.coerceIn(0L, 10000L),
                "proteinG" to proteinG.coerceIn(0L, 1000L),
                "carbsG" to carbsG.coerceIn(0L, 1000L),
                "fatG" to fatG.coerceIn(0L, 1000L),
                "favorite" to favorite,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote != null) {
                updates["servingNote"] = cleanNote
            } else if (existingMeal.servingNote != null) {
                updates["servingNote"] = FieldValue.delete()
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(userId: String, mealId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> {
        var docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setWaterAmount(userId: String, dateKey: String, amountMl: Long): Result<Unit> {
        var docPath = "users/$userId/waterLogs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid date key format." }
            val clamped = amountMl.coerceIn(0L, 15000L)
            val docRef = db.collection("users").document(uid).collection("waterLogs").document(dateKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "amountMl" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "amountMl" to clamped,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
