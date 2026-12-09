package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
fun ProfileSetupScreen(
    initialGoals: UserGoals,
    onSaveProfile: (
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
    ) -> Unit
) {
    var selectedGender by remember { mutableStateOf(initialGoals.resolvedGender) }
    var ageText by remember { mutableStateOf(initialGoals.age.toString()) }
    var weightText by remember { mutableStateOf(initialGoals.weightKg.toInt().toString()) }
    var heightText by remember { mutableStateOf(initialGoals.heightCm.toString()) }
    var selectedActivity by remember { mutableStateOf(initialGoals.resolvedActivity) }
    var selectedStyle by remember { mutableStateOf(initialGoals.resolvedStyle) }

    val parsedAge = (ageText.toLongOrNull() ?: initialGoals.age).coerceIn(13L, 120L)
    val parsedWeight = (weightText.toDoubleOrNull() ?: initialGoals.weightKg).coerceIn(30.0, 300.0)
    val parsedHeight = (heightText.toLongOrNull() ?: initialGoals.heightCm).coerceIn(100L, 250L)

    val calculated = remember(
        parsedAge,
        selectedGender,
        parsedWeight,
        parsedHeight,
        selectedActivity,
        selectedStyle
    ) {
        NutritionCalculator.calculateTargets(
            age = parsedAge,
            gender = selectedGender,
            weightKg = parsedWeight,
            heightCm = parsedHeight,
            activityLevel = selectedActivity,
            goalStyle = selectedStyle
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.profile_setup_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.profile_setup_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.profile_gender_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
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
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("setup_gender_${gender.name.lowercase()}")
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
                            onValueChange = { input ->
                                ageText = input.filter { it.isDigit() }.take(3)
                            },
                            label = { Text(stringResource(R.string.profile_age_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_age_input")
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { input ->
                                weightText = input.filter { it.isDigit() || it == '.' }.take(5)
                            },
                            label = { Text(stringResource(R.string.profile_weight_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_weight_input")
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { input ->
                                heightText = input.filter { it.isDigit() }.take(3)
                            },
                            label = { Text(stringResource(R.string.profile_height_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_height_input")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.profile_activity_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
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
                                        .testTag("setup_activity_${level.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Your focus",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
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
                                        .testTag("setup_style_${style.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Suggested everyday baseline",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${calculated.calories} kcal / day",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PreviewStat("Protein", "${calculated.proteinG}g")
                        PreviewStat("Carbs", "${calculated.carbsG}g")
                        PreviewStat("Fat", "${calculated.fatG}g")
                        PreviewStat("Water", "${calculated.waterMl} ml")
                    }
                }
            }

            val validInputs = ageText.toLongOrNull() in 13L..120L &&
                (weightText.toDoubleOrNull() ?: 0.0) in 30.0..300.0 &&
                heightText.toLongOrNull() in 100L..250L

            Button(
                onClick = {
                    onSaveProfile(
                        parsedAge,
                        selectedGender,
                        parsedWeight,
                        parsedHeight,
                        selectedActivity,
                        calculated.calories,
                        calculated.proteinG,
                        calculated.carbsG,
                        calculated.fatG,
                        calculated.waterMl,
                        selectedStyle
                    )
                },
                enabled = validInputs,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("setup_save_button")
            ) {
                Text(
                    text = stringResource(R.string.profile_save_start),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PreviewStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
