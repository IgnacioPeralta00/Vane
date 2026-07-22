package com.pdm0126.overload.ui.screens.home.workout

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.overload.domain.model.WorkoutSet
import com.pdm0126.overload.ui.components.OverloadConfirmDialog
import com.pdm0126.overload.ui.components.OverloadScaffold
import kotlinx.coroutines.launch

sealed class InputSheetState {
    object Hidden : InputSheetState()
    data class NewSet(val nextSetNumber: Int) : InputSheetState()
    data class EditSet(val setToEdit: WorkoutSet) : InputSheetState()
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    viewModel: ActiveWorkoutViewModel = viewModel(factory = ActiveWorkoutViewModel.Factory),
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isFinished by viewModel.isWorkoutFinished.collectAsStateWithLifecycle()

    var showCancelDialog by remember { mutableStateOf(false) }
    var showEndWorkoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var setToDelete by remember { mutableStateOf<Long?>(null) }

    // Estado del Bottom Sheet de Entrada
    var inputSheetState by remember { mutableStateOf<InputSheetState>(InputSheetState.Hidden) }

    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isFinished) {
        if (isFinished) {
            viewModel.resetNavigation()
            onBack()
        }
    }

    val activeSession = uiState.activeSession
    val activeDay = uiState.activeDay
    val exercisesCount = activeDay?.dayExercises?.size ?: 0
    val pagerState = rememberPagerState(pageCount = { exercisesCount })

    OverloadScaffold(
        title = activeDay?.focus ?: "Cargando sesión...",
        showBackButton = true,
        onBackClick = { showCancelDialog = true },
        actions = {
            if (activeSession != null) {
                IconButton(onClick = { /* TODO: Mostrar Timer */ }) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Descanso",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { showEndWorkoutDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = "Finalizar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { showCancelDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Cancelar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        floatingActionButton = {
            if (activeDay != null && exercisesCount > 0) {
                val currentExercise = activeDay.dayExercises[pagerState.currentPage]
                val completedSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }

                ExtendedFloatingActionButton(
                    onClick = {
                        inputSheetState = InputSheetState.NewSet(nextSetNumber = completedSets.size + 1)
                    },
                    icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                    text = { Text(text = "Registrar Serie", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Carrusel de ejercicios - Zona superior
            if (activeDay != null && exercisesCount > 0) {
                ExerciseStepper(
                    currentExerciseIndex = pagerState.currentPage,
                    totalExercises = exercisesCount,
                    exerciseName = activeDay.dayExercises[pagerState.currentPage].exercise.name,
                    onPreviousClick = { coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    onNextClick = { coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }
                )
                /*SecondaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    divider = {},
                    indicator = {}
                ) {
                    activeDay.dayExercises.forEachIndexed { index, exercise ->
                        val isSelected = pagerState.currentPage == index
                        val setsDone = uiState.sessionSets.count { it.dayExerciseId == exercise.dayExerciseId }

                        Tab(
                            selected = isSelected,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${exercise.exercise.name} ($setsDone/${exercise.targetSets})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }*/
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }

            // Lectura de series realizadas - Zona central
            if (uiState.isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (activeDay != null && exercisesCount > 0) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    val currentExercise = activeDay.dayExercises[page]
                    val exerciseSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }

                    if (exerciseSets.isEmpty()) {
                        // Estado vacío
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No hay series registradas aún.\nUsa el botón '+' para comenzar.",
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp) // Padding inferior para el FAB
                        ) {
                            // Headders de la tabla
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(modifier = Modifier.width(28.dp))
                                    Text(
                                        text = "PESO",
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "REPS",
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "RIR",
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(40.dp))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            // Series completadas
                            itemsIndexed(exerciseSets) { _, set ->
                                CompletedSetCard(
                                    set = set,
                                    onClick = { inputSheetState = InputSheetState.EditSet(set) },
                                    onDelete = {
                                        setToDelete = set.setId
                                        showDeleteDialog = true
                                    }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Input BottomSheet
    if (inputSheetState !is InputSheetState.Hidden && activeDay != null) {
        val currentExercise = activeDay.dayExercises[pagerState.currentPage]
        val exerciseSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }
        val historicalSets = uiState.lastSets[currentExercise.exercise.id] ?: emptyList()

        val setNumber = when (val state = inputSheetState) {
            is InputSheetState.NewSet -> state.nextSetNumber
            is InputSheetState.EditSet -> state.setToEdit.setNumber
            else -> 1
        }

        val refSet = historicalSets.find { it.setNumber == setNumber } ?: historicalSets.lastOrNull()
        val previousSet = exerciseSets.lastOrNull() // Para el botón de "Copiar anterior"

        WorkoutInputBottomSheet(
            setNumber = setNumber,
            historicalReference = refSet,
            previousSet = previousSet,
            initialState = inputSheetState,
            onDismiss = { inputSheetState = InputSheetState.Hidden },
            onSave = { weight, reps, rir, isRirEnabled ->
                when (val state = inputSheetState) {
                    is InputSheetState.NewSet -> {
                        viewModel.logSet(
                            dayExerciseId = currentExercise.dayExerciseId,
                            exerciseId = currentExercise.exercise.id,
                            setNumber = state.nextSetNumber,
                            weightKg = weight,
                            reps = reps,
                            rir = rir,
                            isRirEnabled = isRirEnabled
                        )
                    }
                    is InputSheetState.EditSet -> {
                        // TODO: Implementar viewModel.updateSet(state.setToEdit.setId, weight, reps, rir, isRirEnabled)
                    }
                    else -> {}
                }
                inputSheetState = InputSheetState.Hidden
                focusManager.clearFocus()
            }
        )
    }
    if (showEndWorkoutDialog) {
        OverloadConfirmDialog(
            title = "Finalizar Sesión",
            text = "Los datos registrados se guardarán en tu historial",
            confirmText = "Finalizar",
            icon = Icons.Default.DoneAll,
            onConfirm = {
                viewModel.endWorkout()
                showEndWorkoutDialog = false
            },
            onDismiss = { showEndWorkoutDialog = false }
        )
    }

    if (showCancelDialog) {
        OverloadConfirmDialog(
            title = "Cancelar Entrenamiento",
            text = "Si cancelas ahora, no se guardará el historial de este entrenamiento. ¿Estás seguro?",
            confirmText = "Sí, cancelar",
            dismissText = "Seguir entrenando",
            isDestructive = true,
            onConfirm = {
                showCancelDialog = false
                viewModel.cancelWorkout()
            },
            onDismiss = { showCancelDialog = false }
        )
    }

    if (showDeleteDialog && setToDelete != null) {
        OverloadConfirmDialog(
            title = "Eliminar Serie",
            text = "¿Seguro que quieres eliminar esta serie?",
            confirmText = "Eliminar",
            dismissText = "Cancelar",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteSet(setToDelete!!)
                setToDelete = null
                showDeleteDialog = false
            },
            onDismiss = {
                setToDelete = null
                showDeleteDialog = false
            }
        )
    }
}


@Composable
fun CompletedSetCard(set: WorkoutSet, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${set.setNumber}",
                modifier = Modifier.width(28.dp), // Mismo ancho que el Spacer del header
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start
            )

            Text(
                text = "${set.weightKg} kg",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${set.reps}",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text =  if (set.isRirEnabled && set.rir != null) "${set.rir}" else "-",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )

            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Eliminar",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutInputBottomSheet(
    setNumber: Int,
    historicalReference: WorkoutSet?,
    previousSet: WorkoutSet?,
    initialState: InputSheetState,
    onDismiss: () -> Unit,
    onSave: (weight: Float, reps: Int, rir: Int?, isRirEnabled: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Inicialización de valores según si es Nuevo o Edición
    var weightInput by rememberSaveable {
        mutableStateOf(
            when (initialState) {
                is InputSheetState.EditSet -> initialState.setToEdit.weightKg.toString().removeSuffix(".0")
                // Si es nuevo y hay un set anterior, precargamos el peso para agilizar
                is InputSheetState.NewSet -> previousSet?.weightKg?.toString()?.removeSuffix(".0") ?: ""
                else -> ""
            }
        )
    }
    var repsInput by rememberSaveable {
        mutableStateOf(
            when (initialState) {
                is InputSheetState.EditSet -> initialState.setToEdit.reps.toString()
                else -> ""
            }
        )
    }

    var isRirEnabled by rememberSaveable {
        mutableStateOf(
            when (initialState) {
                is InputSheetState.EditSet -> initialState.setToEdit.isRirEnabled
                else -> true
            }
        )
    }
    // El slider de Material 3 usa Float
    var rirSliderValue by rememberSaveable {
        mutableFloatStateOf(
            when (initialState) {
                is InputSheetState.EditSet -> initialState.setToEdit.rir?.toFloat() ?: 2f
                else -> 2f
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // CABECERA Y BOTÓN COPIAR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (initialState is InputSheetState.EditSet) "Editar Serie $setNumber" else "Registrar Serie $setNumber",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (initialState is InputSheetState.NewSet && previousSet != null) {
                    IconButton(
                        onClick = {
                            weightInput = previousSet.weightKg.toString().removeSuffix(".0")
                            repsInput = previousSet.reps.toString()
                            isRirEnabled = previousSet.isRirEnabled
                            if (previousSet.rir != null) rirSliderValue = previousSet.rir.toFloat()
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = "Copiar Anterior",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Objetivo a superar (si hay)
            if (historicalReference != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val rirText = if (historicalReference.isRirEnabled) "RIR ${historicalReference.rir}" else "Fijo"
                    Text(
                        text = "Objetivo a superar: ${historicalReference.weightKg}kg × ${historicalReference.reps} reps · $rirText",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Input de peso (Con botones y espaciado generoso)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Peso (kg)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                LargeAdjustButton("-") {
                    val current = weightInput.toFloatOrNull() ?: 0f
                    if (current >= 2.5f) weightInput = (current - 2.5f).toString().removeSuffix(".0")
                }
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { newValue ->
                        if (newValue.isEmpty()) {
                            weightInput = newValue
                        } else if (newValue.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            val numericValue = newValue.toFloatOrNull() ?: 0f
                            if (numericValue <= 999.99f) {
                                weightInput = newValue
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.width(120.dp).padding(horizontal = 12.dp),
                    textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    shape = RoundedCornerShape(8.dp)
                )
                LargeAdjustButton("+") {
                    val current = weightInput.toFloatOrNull() ?: 0f
                    val nextValue = (current + 2.5f).coerceAtMost(999.99f)
                    weightInput = nextValue.toString().removeSuffix(".0")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Input de reps (Con botones y espaciado generoso)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Repeticiones",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                LargeAdjustButton("-") {
                    val current = repsInput.toIntOrNull() ?: 0
                    if (current > 0) repsInput = (current - 1).toString()
                }
                OutlinedTextField(
                    value = repsInput,
                    onValueChange = { newValue ->
                        if (newValue.isEmpty() || (newValue.matches(Regex("^\\d+$")) && newValue.length <= 2)) {
                            repsInput = newValue
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(120.dp).padding(horizontal = 12.dp),
                    textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    shape = RoundedCornerShape(8.dp)
                )
                LargeAdjustButton("+") {
                    val current = repsInput.toIntOrNull() ?: 0
                    val nextValue = (current + 1).coerceAtMost(99)
                    repsInput = nextValue.toString()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(16.dp))

            // Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("RIR (Reserva)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Activar", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = isRirEnabled, onCheckedChange = { isRirEnabled = it })
                }
            }

            if (isRirEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${rirSliderValue.toInt()}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
                // Slider de 0 a 5. steps = 4 genera los puntos intermedios (1,2,3,4)
                Slider(
                    value = rirSliderValue,
                    onValueChange = { rirSliderValue = it },
                    valueRange = 0f..5f,
                    steps = 4,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp), contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Serie sin RIR",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Botón de Guardar
            val weightValue = weightInput.toFloatOrNull() ?: 0f
            val repsValue = repsInput.toIntOrNull() ?: 0
            val isFormValid = weightValue > 0f && repsValue > 0

            Button(
                onClick = {
                    onSave(weightInput.toFloat(), repsInput.toInt(), if (isRirEnabled) rirSliderValue.toInt() else null, isRirEnabled)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = isFormValid
            ) {
                Text(
                    text = if (initialState is InputSheetState.EditSet) "Actualizar Serie" else "Guardar Serie",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LargeAdjustButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ExerciseStepper(
    currentExerciseIndex: Int,
    totalExercises: Int,
    exerciseName: String,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Flecha Atrás
        IconButton(
            onClick = onPreviousClick,
            enabled = currentExerciseIndex > 0,
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Anterior"
            )
        }

        // Título Central
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        ) {
            Text(
                text = "EJERCICIO ${currentExerciseIndex + 1} DE $totalExercises",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier.heightIn(min = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Flecha Siguiente
        IconButton(
            onClick = onNextClick,
            enabled = currentExerciseIndex < totalExercises - 1,
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Siguiente"
            )
        }
    }
}