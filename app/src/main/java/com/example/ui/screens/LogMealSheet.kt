package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.AiParseState
import com.example.data.MealEntry
import com.example.data.MealSource
import com.example.data.MealType
import com.example.data.SmartParsedMeal
import com.example.ui.DefaultQuickStaples

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogMealSheet(
    editingMeal: MealEntry?,
    initialPrompt: String,
    initialTab: Int,
    aiParseState: AiParseState,
    favoriteMeals: List<MealEntry>,
    onDismiss: () -> Unit,
    onEstimateWithAi: (description: String, mealType: MealType) -> Unit,
    onSaveParsedMeals: (List<SmartParsedMeal>) -> Unit,
    onSaveManualMeal: (
        name: String,
        mealType: MealType,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        servingNote: String?
    ) -> Unit,
    onUpdateMeal: (
        meal: MealEntry,
        name: String,
        mealType: MealType,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        servingNote: String?
    ) -> Unit,
    onRelogFavorite: (MealEntry) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingMeal != null
    var selectedTab by remember(editingMeal, initialTab) {
        mutableIntStateOf(if (isEditing) 1 else initialTab)
    }

    var smartDescription by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    var preferredMealType by remember(editingMeal) {
        mutableStateOf(editingMeal?.resolvedMealType ?: MealType.LUNCH)
    }

    var nameText by remember(editingMeal) { mutableStateOf(editingMeal?.name.orEmpty()) }
    var caloriesText by remember(editingMeal) {
        mutableStateOf(editingMeal?.calories?.toString().orEmpty())
    }
    var proteinText by remember(editingMeal) {
        mutableStateOf(editingMeal?.proteinG?.toString().orEmpty())
    }
    var carbsText by remember(editingMeal) {
        mutableStateOf(editingMeal?.carbsG?.toString().orEmpty())
    }
    var fatText by remember(editingMeal) {
        mutableStateOf(editingMeal?.fatG?.toString().orEmpty())
    }
    var servingNoteText by remember(editingMeal) {
        mutableStateOf(editingMeal?.servingNote.orEmpty())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) {
                        stringResource(R.string.sheet_edit_meal_title)
                    } else {
                        stringResource(R.string.sheet_log_meal_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_meal_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close"
                    )
                }
            }

            if (!isEditing) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.tab_smart_estimate)) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("tab_smart_estimate")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.tab_quick_manual)) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("tab_quick_entry")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Meal time",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealType.entries.forEach { slot ->
                        FilterChip(
                            selected = preferredMealType == slot,
                            onClick = { preferredMealType = slot },
                            label = { Text(slot.label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("meal_slot_${slot.name.lowercase()}")
                        )
                    }
                }
            }

            if (selectedTab == 0 && !isEditing) {
                OutlinedTextField(
                    value = smartDescription,
                    onValueChange = { smartDescription = it },
                    label = { Text("Describe what you ate") },
                    placeholder = { Text(stringResource(R.string.smart_input_hint)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_meal_description_input")
                )

                Button(
                    onClick = { onEstimateWithAi(smartDescription, preferredMealType) },
                    enabled = smartDescription.isNotBlank() && aiParseState !is AiParseState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("estimate_meal_button")
                ) {
                    if (aiParseState is AiParseState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Estimating nutrition...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.smart_estimate_action))
                    }
                }

                when (aiParseState) {
                    is AiParseState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiParseState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    is AiParseState.Success -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(20.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = aiParseState.summaryNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                aiParseState.items.forEach { parsed ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = parsed.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${parsed.servingNote} • ${parsed.proteinG}g P · ${parsed.carbsG}g C · ${parsed.fatG}g F",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${parsed.calories} kcal",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }

                                val totalCals = aiParseState.items.sumOf { it.calories }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total: $totalCals kcal",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Button(
                                        onClick = {
                                            onSaveParsedMeals(aiParseState.items)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("save_parsed_meals_button")
                                    ) {
                                        Text(stringResource(R.string.smart_save_all))
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }

                if (favoriteMeals.isNotEmpty() || DefaultQuickStaples.isNotEmpty()) {
                    Text(
                        text = if (favoriteMeals.isNotEmpty()) "Quick re-log & everyday staples" else "Everyday staples (1-tap)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        favoriteMeals.take(4).forEach { fav ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onRelogFavorite(fav)
                                    onDismiss()
                                },
                                label = { Text("${fav.name} (${fav.calories})") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        DefaultQuickStaples.take(4).forEach { staple ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onSaveManualMeal(
                                        staple.name,
                                        staple.defaultMealType,
                                        staple.calories,
                                        staple.proteinG,
                                        staple.carbsG,
                                        staple.fatG,
                                        staple.servingNote
                                    )
                                    onDismiss()
                                },
                                label = { Text("${staple.name} (${staple.calories})") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it.take(120) },
                    label = { Text("Food or meal name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_meal_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Calories (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_meal_calories_input")
                    )
                    OutlinedTextField(
                        value = servingNoteText,
                        onValueChange = { servingNoteText = it.take(80) },
                        label = { Text("Portion (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_meal_serving_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_meal_protein_input")
                    )
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Carbs (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_meal_carbs_input")
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Fat (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_meal_fat_input")
                    )
                }

                val canSaveManual = nameText.isNotBlank() && (caloriesText.toLongOrNull() ?: -1L) >= 0L
                Button(
                    onClick = {
                        val cals = (caloriesText.toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
                        val pro = (proteinText.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
                        val carbs = (carbsText.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
                        val fat = (fatText.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
                        if (editingMeal != null) {
                            onUpdateMeal(
                                editingMeal,
                                nameText,
                                preferredMealType,
                                cals,
                                pro,
                                carbs,
                                fat,
                                servingNoteText
                            )
                        } else {
                            onSaveManualMeal(
                                nameText,
                                preferredMealType,
                                cals,
                                pro,
                                carbs,
                                fat,
                                servingNoteText
                            )
                        }
                        onDismiss()
                    },
                    enabled = canSaveManual,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("save_manual_meal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEditing) "Update Meal" else "Save to Log")
                }

                if (!isEditing && selectedTab == 1) {
                    TextButton(
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Or try Smart AI Estimation instead")
                    }
                }
            }
        }
    }
}
