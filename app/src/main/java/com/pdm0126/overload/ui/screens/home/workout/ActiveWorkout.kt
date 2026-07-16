package com.pdm0126.overload.ui.screens.home.workout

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

    val activeDay = uiState.activeDay
    val exercisesCount = activeDay?.dayExercises?.size ?: 0
    val pagerState = rememberPagerState(pageCount = { exercisesCount })

    // --- ESTADO ELEVADO PARA LA SERIE ACTIVA ---
    var weightInput by rememberSaveable { mutableStateOf("") }
    var repsInput by rememberSaveable { mutableStateOf("") }
    var rirInput by rememberSaveable { mutableStateOf<Int?>(null) }

    // Auto-copiado de peso al cambiar de página (ejercicio)
    LaunchedEffect(pagerState.currentPage, uiState.sessionSets) {
        if (activeDay != null && exercisesCount > 0) {
            val currentExercise = activeDay.dayExercises[pagerState.currentPage]
            val completedSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }

            if (weightInput.isEmpty() && completedSets.isNotEmpty()) {
                weightInput = completedSets.last().weightKg.toString().removeSuffix(".0")
            }
        }
    }

    // Usamos TU componente nativo OverloadScaffold
    OverloadScaffold(
        title = activeDay?.focus ?: "Entrenamiento",
        showBackButton = true,
        onBackClick = { showCancelDialog = true },
        actions = {
            // Placeholder del temporizador
            IconButton(onClick = { /* TODO: Mostrar Timer */ }) {
                Icon(Icons.Default.Timer, contentDescription = "Descanso", tint = MaterialTheme.colorScheme.primary)
            }
        }
    ) { paddingValues ->

        // Columna principal que ocupará todo el espacio interno del Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // --- 1. EL CARRUSEL DE EJERCICIOS (Sección Superior) ---
            if (activeDay != null && exercisesCount > 0) {
                SecondaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    divider = {},
                    indicator = {}
                ) /*{ }
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    divider = {},
                    indicator = {}
                )*/ {
                    activeDay.dayExercises.forEachIndexed { index, exercise ->
                        val isSelected = pagerState.currentPage == index
                        val setsDone = uiState.sessionSets.count { it.dayExerciseId == exercise.dayExerciseId }

                        Tab(
                            selected = isSelected,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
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
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }

            // --- 2. ZONA CENTRAL: EL PAGER (Se estira para empujar la barra al fondo) ---
            if (uiState.isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (activeDay != null && exercisesCount > 0) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f) // Esto hace que el Pager ocupe todo el espacio sobrante
                ) { page ->
                    val currentExercise = activeDay.dayExercises[page]
                    val exerciseSets = uiState.sessionSets.filter { it.dayExerciseId == currentExercise.dayExerciseId }
                    val nextSetNumber = exerciseSets.size + 1

                    val lastSets = uiState.lastSets[currentExercise.exercise.id] ?: emptyList()
                    val refSet = lastSets.find { it.setNumber == nextSetNumber } ?: lastSets.lastOrNull()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        // HISTORIAL A SUPERAR
                        if (refSet != null) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val rirText = if (refSet.isRirEnabled && refSet.rir != null) "RIR ${refSet.rir}" else ""
                                    Text(
                                        text = "Objetivo a superar: ${refSet.weightKg}kg × ${refSet.reps} reps · $rirText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }

                        // CABECERAS DE LA TABLA
                        item {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                                /*Text("SET", modifier = Modifier.weight(0.15f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)*/
                                Text("PESO", modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("REPS", modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("RIR", modifier = Modifier.weight(0.30f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // SERIES COMPLETADAS
                        itemsIndexed(exerciseSets) { index, set ->
                            CompletedSetRow(
                                set = set,
                                onDelete = {
                                    setToDelete = set.setId
                                    showDeleteDialog = true
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // LA SERIE ACTIVA (INPUTS)
                        item {
                            ActiveInputSetRow(
                                setNumber = nextSetNumber,
                                weight = weightInput,
                                reps = repsInput,
                                rir = rirInput,
                                onWeightChange = { weightInput = it },
                                onRepsChange = { repsInput = it },
                                onRirChange = { rirInput = it }
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // --- 3. BARRA INFERIOR DE ACCIONES FIJA AL FONDO ---
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp, // Esto dibuja una sombra superior, dando la ilusión nativa de BottomBar
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .navigationBarsPadding() // Respeta los botones táctiles de Android
                        .imePadding() // CRÍTICO: Si el teclado se abre, eleva este botón en lugar de ocultarlo
                ) {
                    val isValid = weightInput.isNotBlank() && weightInput.toFloatOrNull() != null &&
                            repsInput.isNotBlank() && repsInput.toIntOrNull() != null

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
                                    reps = repsInput.toInt(),
                                    rir = rirInput,
                                    isRirEnabled = true
                                )

                                repsInput = ""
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

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { viewModel.endWorkout() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Finalizar Entrenamiento", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    // --- DIÁLOGOS DE CONFIRMACIÓN ---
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

// ... (Las funciones CompletedSetRow, ActiveInputSetRow y SmallAdjustButton se mantienen EXACTAMENTE IGUAL)

// --- COMPONENTES VISUALES ---

@Composable
fun CompletedSetRow(set: WorkoutSet, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable { /* Futuro: Abrir diálogo para editar serie */ }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        /*Box(
            modifier = Modifier.weight(0.15f).aspectRatio(1f).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("${set.setNumber}", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
        }*/
        Text("${set.weightKg} kg", modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
        Text("${set.reps}", modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
        Text(if (set.isRirEnabled && set.rir != null) "${set.rir}" else "-", modifier = Modifier.weight(0.20f), textAlign = TextAlign.Center)

        IconButton(onClick = onDelete, modifier = Modifier.weight(0.1f)) {
            Icon(Icons.Default.Close, contentDescription = "Borrar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ActiveInputSetRow(
    setNumber: Int,
    weight: String,
    reps: String,
    rir: Int?,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onRirChange: (Int?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicador de Set Activo
        /*Box(
            modifier = Modifier.weight(0.15f).aspectRatio(1f).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("$setNumber", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
        }*/

        // BLOQUE PESO: [-5] [Input] [+5]
        Row(modifier = Modifier.weight(0.35f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            SmallAdjustButton("-") {
                val current = weight.toFloatOrNull() ?: 0f
                if (current >= 5f) onWeightChange((current - 5f).toString().removeSuffix(".0"))
            }
            OutlinedTextField(
                value = weight,
                onValueChange = onWeightChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.width(60.dp).padding(horizontal = 4.dp),
                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    unfocusedContainerColor = Color.Transparent
                )
            )
            SmallAdjustButton("+") {
                val current = weight.toFloatOrNull() ?: 0f
                onWeightChange((current + 5f).toString().removeSuffix(".0"))
            }
        }

        // BLOQUE REPS: [-1] [Input] [+1]
        Row(modifier = Modifier.weight(0.35f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            SmallAdjustButton("-") {
                val current = reps.toIntOrNull() ?: 0
                if (current > 0) onRepsChange((current - 1).toString())
            }
            OutlinedTextField(
                value = reps,
                onValueChange = onRepsChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.width(60.dp).padding(horizontal = 4.dp),
                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    unfocusedContainerColor = Color.Transparent
                )
            )
            SmallAdjustButton("+") {
                val current = reps.toIntOrNull() ?: 0
                onRepsChange((current + 1).toString())
            }
        }

        // BLOQUE RIR: Mini Segmented (0, 1, 2, 3)
        Box(modifier = Modifier.weight(0.30f), contentAlignment = Alignment.Center) {
            Text(
                text = rir?.toString() ?: "-",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        // Rotación simple rápida: 0 -> 1 -> 2 -> 3 -> null
                        val next = when(rir) {
                            null -> 0; 0 -> 1; 1 -> 2; 2 -> 3; else -> null
                        }
                        onRirChange(next)
                    }
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun SmallAdjustButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}