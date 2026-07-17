package com.pdm0126.overload.ui.screens.home.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.overload.domain.model.DayExercise
import com.pdm0126.overload.domain.model.WorkoutSet
import com.pdm0126.overload.ui.components.OverloadConfirmDialog
import com.pdm0126.overload.ui.components.OverloadScaffold
import kotlinx.coroutines.launch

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

    // --- ESTADOS DE LA SERIE ACTIVA ---
    var weightInput by rememberSaveable { mutableStateOf("") }
    var repsInput by rememberSaveable { mutableStateOf<Int?>(null) }
    var rirInput by rememberSaveable { mutableStateOf<Int?>(null) }
    var isRirEnabled by rememberSaveable { mutableStateOf(true) }

    // Lógica inteligente de Autocompletado:
    // Si cambiamos de ejercicio (página), intentamos copiar el peso del último registro
    LaunchedEffect(pagerState.currentPage, uiState.sessionSets) {
        if (activeDay != null && exercisesCount > 0) {
            val currentExercise = activeDay.dayExercises[pagerState.currentPage]
            val completedSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }
            val historicalSets = uiState.lastSets[currentExercise.exercise.id] ?: emptyList()

            // Si el campo de peso está vacío, tomamos la referencia más cercana
            if (weightInput.isEmpty()) {
                val referenceSet = completedSets.lastOrNull() ?: historicalSets.lastOrNull()
                if (referenceSet != null) {
                    weightInput = referenceSet.weightKg.toString().removeSuffix(".0")
                }
            }
        }
    }

    OverloadScaffold(
        title = activeDay?.focus ?: "Cargando sesión...",
        showBackButton = true,
        onBackClick = { showCancelDialog = true },
        actions = {
            if (activeSession != null) {
                // 1. Temporizador de descanso (Placeholder)
                IconButton(onClick = { /* TODO: Mostrar Timer */ }) {
                    Icon(Icons.Default.Timer, contentDescription = "Descanso", tint = MaterialTheme.colorScheme.primary)
                }
                // 2. Regla estricta: Mantener los botones originales
                IconButton(onClick = { showEndWorkoutDialog = true }) {
                    Icon(Icons.Default.DoneAll, contentDescription = "Finalizar", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { showCancelDialog = true }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Cancelar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // --- ZONA SUPERIOR: CARRUSEL DE EJERCICIOS ---
            if (activeDay != null && exercisesCount > 0) {
                SecondaryScrollableTabRow(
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
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                // Al cambiar manualmente, limpiamos los inputs para tomar la referencia del nuevo ejercicio
                                weightInput = ""
                                repsInput = null
                                rirInput = null
                            },
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Miniatura del músculo/ejercicio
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
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }

            // --- ZONA CENTRAL: DETALLE DEL EJERCICIO (Pager) ---
            if (uiState.isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (activeDay != null && exercisesCount > 0) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f) // Ocupa el espacio restante empujando el BottomBar
                ) { page ->
                    val currentExercise = activeDay.dayExercises[page]
                    val exerciseSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }
                    val nextSetNumber = exerciseSets.size + 1

                    val historicalSets = uiState.lastSets[currentExercise.exercise.id] ?: emptyList()
                    val refSet = historicalSets.find { it.setNumber == nextSetNumber } ?: historicalSets.lastOrNull()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        // 1. OBJETIVO HISTÓRICO (Regla estricta)
                        if (refSet != null) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))

                                    val rirText = if (refSet.isRirEnabled) "RIR ${refSet.rir}" else "Fijo"
                                    Text(
                                        text = "Objetivo a superar: ${refSet.weightKg}kg × ${refSet.reps} reps · $rirText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 2. SERIES YA REGISTRADAS (Tarjetas atenuadas)
                        itemsIndexed(exerciseSets) { _, set ->
                            CompletedSetCard(
                                set = set,
                                onDelete = {
                                    setToDelete = set.setId
                                    showDeleteDialog = true
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // 3. LA SERIE ACTIVA (Tarjeta resaltada)
                        item {
                            ActiveSetCard(
                                setNumber = nextSetNumber,
                                weight = weightInput,
                                reps = repsInput,
                                rir = rirInput,
                                isRirEnabled = isRirEnabled,
                                onWeightChange = { weightInput = it },
                                onRepsChange = { repsInput = it },
                                onRirChange = { rir, enabled ->
                                    rirInput = rir
                                    isRirEnabled = enabled
                                },
                                onCopyPrevious = {
                                    val previous = exerciseSets.lastOrNull() ?: refSet
                                    if (previous != null) {
                                        weightInput = previous.weightKg.toString().removeSuffix(".0")
                                        repsInput = previous.reps
                                        rirInput = previous.rir
                                        isRirEnabled = previous.isRirEnabled
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // --- ZONA INFERIOR: BARRA DE ACCIONES FIJA ---
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .navigationBarsPadding()
                        .imePadding() // Eleva los botones si el teclado está abierto
                ) {
                    val isValid = weightInput.isNotBlank() && weightInput.toFloatOrNull() != null && repsInput != null

                    Button(
                        onClick = {
                            if (isValid && activeDay != null) {
                                val currentExercise = activeDay.dayExercises[pagerState.currentPage]
                                val completedSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }
                                val nextSetNumber = completedSets.size + 1

                                viewModel.logSet(
                                    dayExerciseId = currentExercise.dayExerciseId,
                                    exerciseId = currentExercise.exercise.id,
                                    setNumber = nextSetNumber,
                                    weightKg = weightInput.toFloat(),
                                    reps = repsInput!!,
                                    rir = rirInput,
                                    isRirEnabled = isRirEnabled
                                )

                                // Avance automático: Limpiamos reps y rir, pero conservamos el peso
                                repsInput = null
                                rirInput = null
                                focusManager.clearFocus()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        enabled = isValid
                    ) {
                        Text("Completar Serie", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // --- DIÁLOGOS DE CONFIRMACIÓN ---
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

// --- COMPONENTES VISUALES ---

@Composable
fun CompletedSetCard(set: WorkoutSet, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().clickable { /* TODO: Editar serie completada */ }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkmark de completado
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))

            // Datos de la serie
            Column(modifier = Modifier.weight(1f)) {
                Text("Serie ${set.setNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${set.weightKg} kg", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(" × ${set.reps} reps", color = MaterialTheme.colorScheme.onSurface)
                    val rirText = if (set.isRirEnabled) " (RIR ${set.rir})" else " (Fijo)"
                    Text(rirText, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ActiveSetCard(
    setNumber: Int,
    weight: String,
    reps: Int?,
    rir: Int?,
    isRirEnabled: Boolean,
    onWeightChange: (String) -> Unit,
    onRepsChange: (Int) -> Unit,
    onRirChange: (Int?, Boolean) -> Unit,
    onCopyPrevious: () -> Unit
) {
    var showRepsMenu by remember { mutableStateOf(false) }
    var showRirMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Cabecera: Número de serie y Copiar anterior
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Registrar Serie $setNumber",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onCopyPrevious, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Restore, contentDescription = "Copiar anterior", tint = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Fila de Controles (Un tercio cada uno)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. PESO (Input directo con botones +/-)
                Column(modifier = Modifier.weight(2f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmallAdjustButton("-") {
                            val current = weight.toFloatOrNull() ?: 0f
                            if (current >= 2.5f) onWeightChange((current - 2.5f).toString().removeSuffix(".0"))
                        }
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) onWeightChange(it) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                            /*contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)*/
                        )
                        SmallAdjustButton("+") {
                            val current = weight.toFloatOrNull() ?: 0f
                            onWeightChange((current + 2.5f).toString().removeSuffix(".0"))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("PESO (KG)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 2. REPS (Selector - Regla Estricta)
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showRepsMenu = true },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text(text = reps?.toString() ?: "-", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        DropdownMenu(expanded = showRepsMenu, onDismissRequest = { showRepsMenu = false }, modifier = Modifier.heightIn(max = 250.dp)) {
                            (1..30).forEach { repVal ->
                                DropdownMenuItem(
                                    text = { Text("$repVal") },
                                    onClick = { onRepsChange(repVal); showRepsMenu = false }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("REPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 3. RIR (Selector - Regla Estricta)
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showRirMenu = true },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text(text = if (isRirEnabled) rir?.toString() ?: "-" else "Fijo", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        DropdownMenu(expanded = showRirMenu, onDismissRequest = { showRirMenu = false }, modifier = Modifier.heightIn(max = 250.dp)) {
                            DropdownMenuItem(text = { Text("Fijo") }, onClick = { onRirChange(null, false); showRirMenu = false })
                            (0..5).forEach { rirVal ->
                                DropdownMenuItem(
                                    text = { Text("$rirVal") },
                                    onClick = { onRirChange(rirVal, true); showRirMenu = false }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("RIR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SmallAdjustButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}