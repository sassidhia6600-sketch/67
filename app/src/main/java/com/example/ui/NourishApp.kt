package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.MealEntry
import com.example.data.MealSource
import com.example.data.NutritionRepository
import com.example.data.SmartNutritionAiService
import com.example.data.UiState
import com.example.data.UserGoals
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.LogMealSheet
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TodayScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class NourishTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY(R.string.nav_today, Icons.Rounded.Home, Icons.Outlined.Home),
    PROGRESS(R.string.nav_progress, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    GOALS(R.string.nav_goals, Icons.Rounded.Flag, Icons.Outlined.Flag)
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkedAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && !checkedAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    checkedAutoSignIn = true
                },
                onUnauthenticated = {
                    checkedAutoSignIn = true
                },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        if (!checkedAutoSignIn) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedNourishShell(
                currentUserId = uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedNourishShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val viewModel: NutritionViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NutritionViewModel(
                    repository = NutritionRepository(db),
                    aiService = SmartNutritionAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val goalsUiState by viewModel.goalsState.collectAsStateWithLifecycle()
    val mealsUiState by viewModel.mealsState.collectAsStateWithLifecycle()
    val waterUiState by viewModel.waterLogsState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val aiParseState by viewModel.aiParseState.collectAsStateWithLifecycle()
    val insightState by viewModel.insightState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val goals = when (val s = goalsUiState) {
        is UiState.Success -> s.data
        else -> UserGoals(userId = currentUserId)
    }

    if (goalsUiState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Require age, gender, weight, height onboarding before first use
    if (goalsUiState is UiState.Success && !goals.profileCompleted) {
        ProfileSetupScreen(
            initialGoals = goals,
            onSaveProfile = { age, gender, weightKg, heightCm, activity, cal, pro, carb, fat, water, style ->
                viewModel.saveGoals(
                    age = age,
                    gender = gender,
                    weightKg = weightKg,
                    heightCm = heightCm,
                    activityLevel = activity,
                    calorieTarget = cal,
                    proteinTargetG = pro,
                    carbsTargetG = carb,
                    fatTargetG = fat,
                    waterTargetMl = water,
                    goalStyle = style,
                    profileCompleted = true
                )
            }
        )
        return
    }

    val allMeals = when (val s = mealsUiState) {
        is UiState.Success -> s.data
        else -> emptyList()
    }
    val mealsForDay = remember(allMeals, selectedDateKey) {
        allMeals.filter { it.dateKey == selectedDateKey }
    }
    val favorites = remember(allMeals) {
        allMeals.filter { it.favorite }.distinctBy { it.name.lowercase() }
    }
    val waterMap = when (val s = waterUiState) {
        is UiState.Success -> s.data
        else -> emptyMap()
    }
    val waterMl = waterMap[selectedDateKey]?.amountMl ?: 0L
    val dayChips = remember { DateKeyUtils.recentDays(7) }

    var activeTab by remember { mutableStateOf(NourishTab.TODAY) }
    var showLogSheet by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealEntry?>(null) }
    var sheetInitialPrompt by remember { mutableStateOf("") }
    var sheetInitialTab by remember { mutableIntStateOf(0) }

    if (activeTab != NourishTab.TODAY) {
        BackHandler { activeTab = NourishTab.TODAY }
    }

    val firstName = remember(userDisplayName) {
        userDisplayName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
                if (activeTab != NourishTab.GOALS) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingMeal = null
                            sheetInitialPrompt = ""
                            sheetInitialTab = 0
                            viewModel.clearAiParseState()
                            showLogSheet = true
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.action_log_meal)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_log_meal")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        NourishTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        NourishTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize()
                    ) {
                        val activeError = (goalsUiState as? UiState.Error)?.message
                            ?: (mealsUiState as? UiState.Error)?.message
                            ?: (waterUiState as? UiState.Error)?.message
                        if (activeError != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = activeError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        when (activeTab) {
                            NourishTab.TODAY -> TodayScreen(
                                userFirstName = firstName,
                                selectedDateKey = selectedDateKey,
                                dayChips = dayChips,
                                goals = goals,
                                mealsForDay = mealsForDay,
                                waterMl = waterMl,
                                insightState = insightState,
                                onSelectDate = viewModel::selectDate,
                                onQuickSmartSubmit = { text ->
                                    editingMeal = null
                                    sheetInitialPrompt = text
                                    sheetInitialTab = 0
                                    showLogSheet = true
                                    viewModel.parseMealWithAi(text, com.example.data.MealType.LUNCH)
                                },
                                onOpenManualLog = {
                                    editingMeal = null
                                    sheetInitialPrompt = ""
                                    sheetInitialTab = 1
                                    viewModel.clearAiParseState()
                                    showLogSheet = true
                                },
                                onEditMeal = { meal ->
                                    editingMeal = meal
                                    sheetInitialPrompt = ""
                                    sheetInitialTab = 1
                                    showLogSheet = true
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeleteMeal = viewModel::deleteMeal,
                                onAdjustWater = viewModel::adjustWater,
                                onRequestInsight = {
                                    viewModel.refreshDailyInsight(mealsForDay, goals, waterMl)
                                }
                            )

                            NourishTab.PROGRESS -> ProgressScreen(
                                dayChips = dayChips,
                                allMeals = allMeals,
                                goals = goals,
                                onRelogFavorite = { fav ->
                                    viewModel.relogFavorite(fav)
                                    activeTab = NourishTab.TODAY
                                }
                            )

                            NourishTab.GOALS -> GoalsScreen(
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                goals = goals,
                                onSaveGoals = { age, gender, weightKg, heightCm, activity, cal, pro, carb, fat, water, style ->
                                    viewModel.saveGoals(
                                        age = age,
                                        gender = gender,
                                        weightKg = weightKg,
                                        heightCm = heightCm,
                                        activityLevel = activity,
                                        calorieTarget = cal,
                                        proteinTargetG = pro,
                                        carbsTargetG = carb,
                                        fatTargetG = fat,
                                        waterTargetMl = water,
                                        goalStyle = style,
                                        profileCompleted = true
                                    )
                                },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogSheet) {
        LogMealSheet(
            editingMeal = editingMeal,
            initialPrompt = sheetInitialPrompt,
            initialTab = sheetInitialTab,
            aiParseState = aiParseState,
            favoriteMeals = favorites,
            onDismiss = {
                showLogSheet = false
                editingMeal = null
            },
            onEstimateWithAi = viewModel::parseMealWithAi,
            onSaveParsedMeals = { items ->
                viewModel.saveParsedMeals(items, selectedDateKey)
            },
            onSaveManualMeal = { name, mealType, cal, pro, carbs, fat, note ->
                viewModel.addManualMeal(
                    name = name,
                    mealType = mealType,
                    calories = cal,
                    proteinG = pro,
                    carbsG = carbs,
                    fatG = fat,
                    servingNote = note,
                    source = MealSource.QUICK_ADD,
                    dateKey = selectedDateKey
                )
            },
            onUpdateMeal = { meal, name, mealType, cal, pro, carbs, fat, note ->
                viewModel.updateExistingMeal(
                    meal = meal,
                    name = name,
                    mealType = mealType,
                    calories = cal,
                    proteinG = pro,
                    carbsG = carbs,
                    fatG = fat,
                    servingNote = note
                )
            },
            onRelogFavorite = { fav ->
                viewModel.relogFavorite(fav)
            }
        )
    }
}
