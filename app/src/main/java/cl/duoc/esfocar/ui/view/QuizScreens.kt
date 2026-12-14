package cl.duoc.esfocar.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.esfocar.data.Session
import cl.duoc.esfocar.domain.AccountRules
import cl.duoc.esfocar.domain.QuizScorer
import cl.duoc.esfocar.domain.Validators
import cl.duoc.esfocar.data.remote.RespuestaEnviarDto

@Composable
fun QuizListScreen(vm: QuizViewModel, onPlay: (Long) -> Unit, onAddQuestion: (Long) -> Unit) {
    val quizzes by vm.quizzes.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    val attemptedQuizIds by vm.attemptedQuizIds.collectAsStateWithLifecycle()
    val role by Session.role.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }
    var curso by rememberSaveable { mutableStateOf("") }
    var selectedCategoriaId by rememberSaveable { mutableStateOf(1L) }
    val titleErr = if (title.isNotEmpty()) Validators.title(title) else null
    val canCreate = AccountRules.canCreateQuiz(role)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Trivias", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                if (canCreate) {
                    Text("Crea una trivia, asigna curso y categoría.", style = MaterialTheme.typography.bodyLarge)
                    FormField(title, { title = it }, "Nombre de la trivia", titleErr, Icons.Default.Create)
                    FormField(curso, { curso = it }, "Curso asignado (ej. 1A)", null, Icons.Default.Create, imeAction = ImeAction.Done)

                    Text("Categoría:", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val cats = if (categorias.isEmpty()) listOf(cl.duoc.esfocar.data.remote.CategoriaResp(1L, "General")) else categorias
                        cats.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoriaId == cat.id,
                                onClick = { selectedCategoriaId = cat.id },
                                label = { Text(cat.nombre) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            vm.createQuiz(title, curso, selectedCategoriaId) {
                                title = ""
                                curso = ""
                            }
                        },
                        enabled = Validators.title(title) == null,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Crear trivia") }
                } else {
                    Text("Resuelve las trivias de tu profesor y recibe retroalimentación al instante.", style = MaterialTheme.typography.bodyLarge)
                }
                AnimatedVisibility(visible = quizzes.isEmpty()) {
                    Text("Aún no hay trivias disponibles.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        items(quizzes, key = { it.id }) { q ->
            ElevatedCard(Modifier.fillMaxWidth().animateItem().animateContentSize()) {
                Column(Modifier.padding(12.dp)) {
                    Text(q.title, style = MaterialTheme.typography.titleMedium)
                    Text("${q.questionCount} preguntas", style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (canCreate) {
                            OutlinedButton(onClick = { onAddQuestion(q.id) }) { Text("Agregar pregunta") }
                        } else {
                            val attempted = q.id in attemptedQuizIds
                            if (attempted) {
                                Text("Completado (1/1 intento)", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Button(onClick = { onPlay(q.id) }, enabled = q.questionCount > 0) { Text("Resolver (1 intento)") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizCategoriasScreen(vm: QuizViewModel, onCategoriaSeleccionada: (String, Long) -> Unit) {
    val error by vm.error.collectAsStateWithLifecycle()
    val err = error
    val busy by vm.busy.collectAsStateWithLifecycle()

    // Categorías por defecto si la API falla
    val categoriasDefault = listOf(
        "Geografía" to 1L,
        "Tecnología" to 2L,
        "Matemáticas" to 3L,
        "Historia" to 4L,
        "Ciencias" to 5L
    )

    LaunchedEffect(Unit) {
        vm.fetchCategorias()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Seleccionar categoría", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text("Elige el área de conocimiento de la trivia", style = MaterialTheme.typography.bodyLarge)
            }
        }
        items(categoriasDefault, key = { it.first }) { (nombre, id) ->
            ElevatedCard(
                onClick = { onCategoriaSeleccionada(nombre, id) },
                modifier = Modifier.fillMaxWidth().animateContentSize(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(nombre, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(id.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (err != null) {
            item {
                androidx.compose.material3.Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun QuizPlayScreen(quizId: Long, vm: QuizViewModel, onFinish: () -> Unit) {
    val questions by vm.questions.collectAsStateWithLifecycle()
    val respuesta by vm.respuesta.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    LaunchedEffect(quizId) { vm.load(quizId) }

    var index by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var answered by rememberSaveable { mutableStateOf(false) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }
    var finished by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (questions.isEmpty()) {
            Text("Esta trivia aún no tiene preguntas.", style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = onFinish) { Text("Volver") }
            return@Column
        }

        if (finished) {
            val percent = QuizScorer.percent(correctCount, questions.size)
            val grade = QuizScorer.toGrade(percent)
            Text("Resultado", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Correctas: $correctCount de ${questions.size}", style = MaterialTheme.typography.titleMedium)
                    Text("Logro: $percent%", style = MaterialTheme.typography.bodyLarge)
                    Text("Nota: ${"%.1f".format(grade)}", style = MaterialTheme.typography.headlineSmall)
                    Text(QuizScorer.describe(grade), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) { Text("Volver a las trivias") }
            return@Column
        }

        val q = questions[index]
        val options = listOf(q.optionA, q.optionB, q.optionC, q.optionD)

        Text("Pregunta ${index + 1} de ${questions.size}", style = MaterialTheme.typography.labelLarge)
        Text(q.text, style = MaterialTheme.typography.titleLarge)

        options.forEachIndexed { i, option ->
            val container = when {
                answered && i == q.correctIndex -> MaterialTheme.colorScheme.primaryContainer
                answered && i == selected -> MaterialTheme.colorScheme.errorContainer
                selected == i -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
            ElevatedCard(
                onClick = { if (!answered) selected = i },
                colors = CardDefaults.elevatedCardColors(containerColor = container),
                modifier = Modifier.fillMaxWidth().animateContentSize()
            ) {
                Text("${"ABCD"[i]}.  $option", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }

        AnimatedVisibility(visible = answered) {
            val isRight = selected == q.correctIndex
            val resp = respuesta
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isRight) "¡Correcto!" else "Incorrecto",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                // Mostrar feedback del profesor (viene de la base de datos)
                Text(
                    resp?.feedback ?: q.feedback,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (resp != null && !resp.correcta) {
                    Text(
                        "Tu respuesta: ${options[selected]}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (!answered) {
            Button(
                onClick = {
                    // Enviar respuesta al backend para obtener feedback del profesor
                    vm.responder(
                        preguntaId = q.id,
                        alumnoId = Session.userId.value ?: -1,
                        respuestaTexto = selected.toString()
                    )
                    answered = true
                    if (selected == q.correctIndex) correctCount++
                },
                enabled = selected >= 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Responder") }
        } else {
            val last = index == questions.size - 1
            Button(
                onClick = {
                    if (last) {
                        vm.saveResult(quizId, correctCount, questions.size)
                        finished = true
                    } else {
                        index++
                        selected = -1
                        answered = false
                        vm.clearRespuesta()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (last) "Finalizar" else "Siguiente") }
        }

        val err = error
        if (err != null) {
            androidx.compose.material3.Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun QuestionFormScreen(quizId: Long, vm: QuizViewModel, onDone: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var a by rememberSaveable { mutableStateOf("") }
    var b by rememberSaveable { mutableStateOf("") }
    var c by rememberSaveable { mutableStateOf("") }
    var d by rememberSaveable { mutableStateOf("") }
    var correctIndex by rememberSaveable { mutableIntStateOf(0) }
    var feedback by rememberSaveable { mutableStateOf("") }
    var feedbackCorrecto by rememberSaveable { mutableStateOf("") }
    var feedbackIncorrecto by rememberSaveable { mutableStateOf("") }

    val valid = text.isNotBlank() && a.isNotBlank() && b.isNotBlank() && c.isNotBlank() && d.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Agregar Pregunta", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                FormField(text, { text = it }, "Texto de la pregunta", null, Icons.Default.Create)
                FormField(a, { a = it }, "Opción A", null, Icons.Default.Create)
                FormField(b, { b = it }, "Opción B", null, Icons.Default.Create)
                FormField(c, { c = it }, "Opción C", null, Icons.Default.Create)
                FormField(d, { d = it }, "Opción D", null, Icons.Default.Create)

                Text("Opción correcta:", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "B", "C", "D").forEachIndexed { index, label ->
                        FilterChip(
                            selected = correctIndex == index,
                            onClick = { correctIndex = index },
                            label = { Text(label) }
                        )
                    }
                }

                FormField(feedback, { feedback = it }, "Retroalimentación general", null, Icons.Default.Create)
                FormField(feedbackCorrecto, { feedbackCorrecto = it }, "Feedback si acierta (opcional)", null, Icons.Default.Create)
                FormField(feedbackIncorrecto, { feedbackIncorrecto = it }, "Feedback si falla (opcional)", null, Icons.Default.Create, imeAction = ImeAction.Done)

                Button(
                    onClick = {
                        vm.addQuestion(
                            quizId = quizId,
                            text = text,
                            a = a,
                            b = b,
                            c = c,
                            d = d,
                            correctIndex = correctIndex,
                            feedback = feedback,
                            feedbackCorrecto = feedbackCorrecto.ifBlank { null },
                            feedbackIncorrecto = feedbackIncorrecto.ifBlank { null },
                            onDone = onDone
                        )
                    },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar pregunta") }
            }
        }
    }
}


