package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.GoalStyle
import com.example.data.NutritionCalculator
import com.example.data.UserGoals

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(
    userDisplayName: String?,
    userEmail: String?,
    goals: UserGoals,
    onSaveGoals: (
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
        goalStyle: GoalStyle
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGender by remember(goals) { mutableStateOf(goals.resolvedGender) }
    var ageText by remember(goals) { mutableStateOf(goals.age.toString()) }
    var weightText by remember(goals) { mutableStateOf(goals.weightKg.toString()) }
    var heightText by remember(goals) { mutableStateOf(goals.heightCm.toString()) }
    var selectedActivity by remember(goals) { mutableStateOf(goals.resolvedActivity) }
    var selectedStyle by remember(goals) { mutableStateOf(goals.resolvedStyle) }

    var caloriesText by remember(goals) { mutableStateOf(goals.calorieTarget.toString()) }
    var proteinText by remember(goals) { mutableStateOf(goals.proteinTargetG.toString()) }
    var carbsText by remember(goals) { mutableStateOf(goals.carbsTargetG.toString()) }
    var fatText by remember(goals) { mutableStateOf(goals.fatTargetG.toString()) }
    var waterText by remember(goals) { mutableStateOf(goals.waterTargetMl.toString()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "goals_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.goals_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.goals_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "body_profile_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Your Body Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.profile_gender_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Gender.entries.forEach { gender ->
                                FilterChip(
                                    selected = selectedGender == gender,
                                    onClick = { selectedGender = gender },
                                    label = { Text(gender.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("goals_gender_${gender.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text(stringResource(R.string.profile_age_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_age_input")
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = {
                                weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5)
                            },
                            label = { Text(stringResource(R.string.profile_weight_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_weight_input")
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text(stringResource(R.string.profile_height_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_height_input")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.profile_activity_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ActivityLevel.entries.forEach { level ->
                                FilterChip(
                                    selected = selectedActivity == level,
                                    onClick = { selectedActivity = level },
                                    label = { Text(level.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("goals_activity_${level.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Goal Focus",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GoalStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = selectedStyle == style,
                                    onClick = { selectedStyle = style },
                                    label = { Text(style.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("goals_style_${style.name.lowercase()}")
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            val age = (ageText.toLongOrNull() ?: goals.age).coerceIn(13L, 120L)
                            val weight = (weightText.toDoubleOrNull() ?: goals.weightKg).coerceIn(30.0, 300.0)
                            val height = (heightText.toLongOrNull() ?: goals.heightCm).coerceIn(100L, 250L)
                            val calc = NutritionCalculator.calculateTargets(
                                age = age,
                                gender = selectedGender,
                                weightKg = weight,
                                heightCm = height,
                                activityLevel = selectedActivity,
                                goalStyle = selectedStyle
                            )
                            caloriesText = calc.calories.toString()
                            proteinText = calc.proteinG.toString()
                            carbsText = calc.carbsG.toString()
                            fatText = calc.fatG.toString()
                            waterText = calc.waterMl.toString()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("recalculate_targets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.profile_recalculate))
                    }
                }
            }
        }

        item(key = "daily_targets_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Daily Targets",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Calories (kcal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_calories_input")
                        )
                        OutlinedTextField(
                            value = waterText,
                            onValueChange = { waterText = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Water (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_water_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Protein (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_protein_input")
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Carbs (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_carbs_input")
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Fat (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goals_fat_input")
                        )
                    }

                    Button(
                        onClick = {
                            onSaveGoals(
                                (ageText.toLongOrNull() ?: goals.age).coerceIn(13L, 120L),
                                selectedGender,
                                (weightText.toDoubleOrNull() ?: goals.weightKg).coerceIn(30.0, 300.0),
                                (heightText.toLongOrNull() ?: goals.heightCm).coerceIn(100L, 250L),
                                selectedActivity,
                                (caloriesText.toLongOrNull() ?: goals.calorieTarget).coerceIn(800L, 6000L),
                                (proteinText.toLongOrNull() ?: goals.proteinTargetG).coerceIn(10L, 500L),
                                (carbsText.toLongOrNull() ?: goals.carbsTargetG).coerceIn(10L, 800L),
                                (fatText.toLongOrNull() ?: goals.fatTargetG).coerceIn(10L, 400L),
                                (waterText.toLongOrNull() ?: goals.waterTargetMl).coerceIn(500L, 6000L),
                                selectedStyle
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_goals_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.goals_save_button))
                    }
                }
            }
        }

        item(key = "account_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }

        item(key = "goals_bottom_spacer") {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}
