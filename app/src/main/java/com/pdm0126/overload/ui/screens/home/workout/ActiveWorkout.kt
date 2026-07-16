package com.pdm0126.overload.ui.screens.home.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.overload.domain.model.DayExercise
import com.pdm0126.overload.domain.model.WorkoutSet
import com.pdm0126.overload.ui.components.OverloadConfirmDialog
import com.pdm0126.overload.ui.components.OverloadScaffold

@Composable
fun ActiveWorkoutScreen(
    viewModel: ActiveWorkoutViewModel = viewModel(factory = ActiveWorkoutViewModel.Factory),
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isWorkoutFinished by viewModel.isWorkoutFinished.collectAsStateWithLifecycle()

    val activeSession = uiState.activeSession
    val activeDay = uiState.activeDay
    val sessionSets = uiState.sessionSets
    val lastSetsMap = uiState.lastSets

    var showEndWorkoutDialog by rememberSaveable { mutableStateOf(false) }
    var showCancelWorkoutDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isWorkoutFinished) {
        if (isWorkoutFinished) {
            viewModel.resetNavigation()
            onBack()
        }
    }

    OverloadScaffold(
        title = if (activeSession != null && activeDay != null) "Entrenando: ${activeDay.focus}" else "Cargando sesión...",
        showBackButton = false,
        actions = {
            if (activeSession != null) {
                IconButton(
                    onClick = { showEndWorkoutDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = "Finalizar Entrenamiento",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showCancelWorkoutDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Cancelar Entrenamiento",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading || activeDay == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(activeDay.dayExercises, key = { _, slot -> slot.dayExerciseId }) { index, slot ->

                        val slotSets = sessionSets.filter { it.dayExerciseId == slot.dayExerciseId }
                        val historicalSets = lastSetsMap[slot.exercise.id] ?: emptyList()

                        ExerciseLogCard(
                            index = index + 1,
                            dayExercise = slot,
                            loggedSets = slotSets,
                            lastSets = historicalSets,
                            onLogSet = viewModel::logSet,
                            onDeleteSet = viewModel::deleteSet
                        )
                    }

                    item {
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showEndWorkoutDialog = true },
                                modifier = Modifier.padding(top = 24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Finalizar Entrenamiento",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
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
        if (showCancelWorkoutDialog) {
            OverloadConfirmDialog(
                title = "Cancelar Sesión",
                text = "Se perderán todas las series registradas en este momento y nada se guardará en tu historial",
                confirmText = "Cancelar",
                dismissText = "Volver",
                isDestructive = true,
                icon = Icons.Default.DeleteOutline,
                onConfirm = {
                    viewModel.cancelWorkout()
                    showCancelWorkoutDialog = false
                },
                onDismiss = { showCancelWorkoutDialog = false }
            )
        }
    }
}
@Composable
fun ExerciseLogCard(
    index: Int,
    dayExercise: DayExercise,
    loggedSets: List<WorkoutSet>,
    lastSets: List<WorkoutSet>,
    onLogSet: (Long, String, Int, Float, Int, Int?, Boolean) -> Unit,
    onDeleteSet: (Long) -> Unit
) {
    var weightInput by rememberSaveable { mutableStateOf("") }
    var repsInput by rememberSaveable { mutableIntStateOf(dayExercise.targetReps ?: 8) }

    var isRirEnabled by rememberSaveable { mutableStateOf(true) }
    var rirInput by rememberSaveable { mutableIntStateOf(2) }
    var showRirMenu by remember { mutableStateOf(false) }
    var showRepsMenu by remember { mutableStateOf(false) }

    val nextSetNumber = (loggedSets.maxOfOrNull { it.setNumber } ?: 0) + 1
    val isCompleted = loggedSets.size >= dayExercise.targetSets

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "$index",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(28.dp)
            )

            Column(modifier = Modifier.weight(1f)) {

                Text(
                    text = dayExercise.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Objetivo: ${dayExercise.targetSets} Series" + if (dayExercise.targetReps != null) " de ${dayExercise.targetReps} reps" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (lastSets.isNotEmpty() && !isCompleted) {
                    val refSet = lastSets.find { it.setNumber == nextSetNumber } ?: lastSets.lastOrNull()
                    if (refSet != null) {
                        val rirText = if (refSet.isRirEnabled) "RIR ${refSet.rir}" else "Fijo"
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Objetivo a superar: ${refSet.weightKg}kg × ${refSet.reps} reps · $rirText",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (loggedSets.isNotEmpty()) {
                    loggedSets.forEach { set ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${set.setNumber}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = "${set.weightKg} kg",
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${set.reps} reps",
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (set.isRirEnabled) "RIR ${set.rir}" else "-",
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { onDeleteSet(set.setId) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Borrar Serie",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (isCompleted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ejercicio Completado",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { newValue ->
                                if (newValue.isEmpty() || newValue.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    if (newValue.length <= 5) {
                                        weightInput = newValue
                                    }
                                }
                            },
                            label = { Text("Kg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showRepsMenu = true },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "$repsInput Reps",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            DropdownMenu(
                                expanded = showRepsMenu,
                                onDismissRequest = { showRepsMenu = false },
                                modifier = Modifier.heightIn(max = 250.dp)
                            ) {
                                (1..20).forEach { repVal ->
                                    DropdownMenuItem(
                                        text = { Text("$repVal Reps") },
                                        onClick = {
                                            repsInput = repVal
                                            showRepsMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showRirMenu = true },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (isRirEnabled) "RIR $rirInput" else "Fijo",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            DropdownMenu(
                                expanded = showRirMenu,
                                onDismissRequest = { showRirMenu = false },
                                modifier = Modifier.heightIn(max = 250.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Fijo (Sin RIR)") },
                                    onClick = { isRirEnabled = false; showRirMenu = false }
                                )
                                (0..5).forEach { rirVal ->
                                    DropdownMenuItem(
                                        text = { Text("RIR $rirVal") },
                                        onClick = { isRirEnabled = true; rirInput = rirVal; showRirMenu = false }
                                    )
                                }
                            }
                        }
                        val weight = weightInput.toFloatOrNull()
                        val isValidWeight = weight != null && weight in 0.0f..999.9f
                        IconButton(
                            onClick = {
                                if (weight != null) {
                                    val finalRir = if (isRirEnabled) rirInput else null
                                    onLogSet(
                                        dayExercise.dayExerciseId,
                                        dayExercise.exercise.id,
                                        nextSetNumber,
                                        weight,
                                        repsInput,
                                        finalRir,
                                        isRirEnabled
                                    )
                                }
                            },
                            modifier = Modifier
                                .background(
                                    color = if (isValidWeight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Guardar",
                                tint = if (isValidWeight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
fun WorkoutInputSection(
    setNumber: Int,
    historicalReference: WorkoutSet?, // La referencia de la última vez
    onSaveSet: (weight: Float, reps: Int, rir: Int?) -> Unit
) {
    // Estados locales para la serie actual
    var weightInput by remember { mutableStateOf("") }
    var selectedReps by remember { mutableIntStateOf(10) } // Valor por defecto común
    var selectedRir by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        // 1. EL OBJETIVO HISTÓRICO (Regla estricta)
        if (historicalReference != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.History, contentDescription = "Historial", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                val rirText = if (historicalReference.isRirEnabled && historicalReference.rir != null) " @ RIR ${historicalReference.rir}" else ""
                Text(
                    text = "Última vez (Serie $setNumber): ${historicalReference.weightKg}kg × ${historicalReference.reps}$rirText",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 2. PESO (Input directo)
        Text("PESO (KG)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = weightInput,
            onValueChange = { weightInput = it },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
            shape = RoundedCornerShape(12.dp)
        )

        // 3. REPS (Selector rápido horizontal)
        Text("REPETICIONES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(30) { index -> // Genera botones del 1 al 30
                val repValue = index + 1
                FilterChip(
                    selected = selectedReps == repValue,
                    onClick = { selectedReps = repValue },
                    label = { Text("$repValue", fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(50)
                )
            }
        }

        // 4. RIR (Selector rápido horizontal)
        Text("RIR (Reserva)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(6) { rirValue -> // Genera botones del 0 al 5
                FilterChip(
                    selected = selectedRir == rirValue,
                    onClick = { selectedRir = rirValue },
                    label = { Text("$rirValue", fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(50)
                )
            }
        }

        // BOTÓN GUARDAR SERIE
        Button(
            onClick = {
                val weight = weightInput.toFloatOrNull()
                if (weight != null) {
                    onSaveSet(weight, selectedReps, selectedRir)
                    weightInput = "" // Limpiamos para la siguiente
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled = weightInput.isNotBlank()
        ) {
            Text("Registrar Serie $setNumber", fontSize = 16.sp)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ActiveWorkoutScreenPreview() {
    WorkoutInputSection(
        setNumber = 1,
        historicalReference = null,
        onSaveSet = { _, _, _ -> },
    )
}
