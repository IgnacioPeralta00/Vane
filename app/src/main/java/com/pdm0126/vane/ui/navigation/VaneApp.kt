package com.pdm0126.vane.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.pdm0126.vane.ui.routes.Routes
import com.pdm0126.vane.ui.components.VaneScaffold
import com.pdm0126.vane.ui.screens.analysis.AnalysisScreen
import com.pdm0126.vane.ui.screens.analysis.AnalysisViewModel
import com.pdm0126.vane.ui.screens.home.HomeScreen
import com.pdm0126.vane.ui.screens.home.workout.ActiveWorkoutScreen
import com.pdm0126.vane.ui.screens.detail.DetailScreen
import com.pdm0126.vane.ui.screens.library.LibraryMode
import com.pdm0126.vane.ui.screens.library.LibraryScreen
import com.pdm0126.vane.ui.screens.routines.SplitBlueprintSelector
import com.pdm0126.vane.ui.screens.routines.RoutinesScreen
import com.pdm0126.vane.ui.screens.routines.editor.day.DayEditorScreen
import com.pdm0126.vane.ui.screens.routines.editor.day.DayEditorViewModel
import com.pdm0126.vane.ui.screens.routines.editor.routine.RoutineEditorScreen
import kotlin.collections.emptySet

@Composable
fun VaneApp() {
    val backStack = rememberNavBackStack(Routes.Home)
    val currentDestination = backStack.lastOrNull()

    // Scaffold global que solo maneja la barra inferior
    Scaffold(
        bottomBar = {
            VaneBottomBar(
                currentDestination = currentDestination,
                onNavigate = { route ->
                    if (currentDestination != route) {
                        backStack.clear()
                        if (route != Routes.Home) {
                            backStack.add(Routes.Home)
                        }
                        backStack.add(route)
                    }
                }
            )
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier
                .padding(bottom = innerPadding.calculateBottomPadding())
                .consumeWindowInsets(PaddingValues(bottom = innerPadding.calculateBottomPadding())),
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<Routes.Home> {
                    HomeScreen(
                        onNavigateToActiveWorkout = { backStack.add(Routes.ActiveWorkout) }
                    )
                }
                entry<Routes.ActiveWorkout> {
                    ActiveWorkoutScreen(
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                entry<Routes.Routines> {
                    RoutinesScreen(
                        onNavigateToCreateRoutine = { backStack.add(Routes.BlueprintSelection) },
                        onNavigateToRoutineEditor = { microcycleId -> backStack.add(Routes.RoutineEditor(microcycleId)) }
                    )
                }

                entry<Routes.RoutineEditor> { entry ->
                    RoutineEditorScreen(
                        routineId = entry.microcycleId,
                        onBackClick = { backStack.removeLastOrNull() },
                        onNavigateToDayEditor = { dayId -> backStack.add(Routes.DayEditor(dayId)) }
                    )
                }

                entry<Routes.BlueprintSelection> {
                    SplitBlueprintSelector(
                        onBackClick = { backStack.removeLastOrNull() },
                        onRoutineCreated = { backStack.removeLastOrNull() }
                    )
                }
                entry<Routes.Library> {
                    LibraryScreen(
                        onExerciseClick = { exerciseId -> backStack.add(Routes.Detail(exerciseId)) }
                    )
                }
                entry<Routes.Detail> { entry ->
                    DetailScreen(
                        exerciseId = entry.exerciseId,
                        onBackClick = { backStack.removeLastOrNull() }
                    )
                }
                entry<Routes.DayEditor> { entry ->
                    DayEditorScreen(
                        dayId = entry.dayId,
                        onBackClick = { backStack.removeLastOrNull() },
                        onNavigateToLibrarySelection = {
                            backStack.add(Routes.LibrarySelection(entry.dayId))
                        },
                        onNavigateToExerciseDetail = { exerciseId ->
                            backStack.add(Routes.Detail(exerciseId))
                        }
                    )
                }

                entry<Routes.LibrarySelection> { entry ->
                    val dayEditorViewModel: DayEditorViewModel = viewModel(
                        factory = DayEditorViewModel.provideFactory(entry.dayId),
                        key = entry.dayId.toString()
                    )

                    val dayState by dayEditorViewModel.uiState.collectAsStateWithLifecycle()
                    val existingExerciseIds = dayState.day?.dayExercises?.map { it.exercise.id }?.toSet() ?: emptySet()

                    LibraryScreen(
                        mode = LibraryMode.Selection(
                            excludedExerciseIds = existingExerciseIds,
                            onConfirmSelection = { exercises ->
                                dayEditorViewModel.addExercises(exercises)
                                backStack.removeLastOrNull()
                            }
                        ),
                        onBackClick = { backStack.removeLastOrNull() },
                        onExerciseClick = { exerciseId -> backStack.add(Routes.Detail(exerciseId)) }
                    )
                }
                entry<Routes.Analysis> {
                    AnalysisScreen(
                        onNavigateToLibrary = { backStack.add(Routes.LibraryAnalysisSelection) }
                    )
                }
                entry<Routes.LibraryAnalysisSelection> {
                    val analysisViewModel: AnalysisViewModel = viewModel(factory = AnalysisViewModel.Factory)
                    LibraryScreen(
                        mode = LibraryMode.Analysis(
                            onExerciseSelected = { exercise ->
                                analysisViewModel.selectExercise(exercise.id)
                                backStack.removeLastOrNull()
                            }
                        ),
                        onBackClick = { backStack.removeLastOrNull() },
                        onExerciseClick = { exerciseId -> backStack.add(Routes.Detail(exerciseId)) }
                    )
                }
            },
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            }
        )
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    VaneScaffold(
        title = title,
        showBackButton = false
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Contenido de $title")
        }
    }
}

