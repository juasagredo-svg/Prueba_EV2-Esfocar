package cl.duoc.esfocar.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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

@Composable
fun QuizListScreen(vm: QuizViewModel, onPlay: (Long) -> Unit, onAddQuestion: (Long) -> Unit) {
    val quizzes by vm.quizzes.collectAsStateWithLifecycle()
    val role by Session.role.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }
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
                    Text("Crea una trivia y agrégale preguntas de alternativas.", style = MaterialTheme.typography.bodyLarge)
                    FormField(title, { title = it }, "Nombre de la trivia", titleErr, Icons.Default.Create, imeAction = ImeAction.Done)
                    Button(
                        onClick = { vm.createQuiz(title) { title = "" } },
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
                            Button(onClick = { onPlay(q.id) }, enabled = q.questionCount > 0) { Text("Resolver") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestionFormScreen(quizId: Long, vm: QuizViewModel, onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var a by rememberSaveable { mutableStateOf("") }
    var b by rememberSaveable { mutableStateOf("") }
    var c by rememberSaveable { mutableStateOf("") }
    var d by rememberSaveable { mutableStateOf("") }
    var feedback by rememberSaveable { mutableStateOf("") }
    var correct by rememberSaveable { mutableIntStateOf(0) }

    val fields = listOf(text to "La pregunta", a to "La alternativa A", b to "La alternativa B", c to "La alternativa C", d to "La alternativa D", feedback to "La retroalimentación")
    val valid = fields.all { Validators.required(it.first, it.second) == null }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Nueva pregunta", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        FormField(text, { text = it }, "Pregunta", null, Icons.Default.Create)
        listOf("A" to a, "B" to b, "C" to c, "D" to d).forEachIndexed { index, (label, value) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = correct == index, onClick = { correct = index })
                Column(Modifier.weight(1f)) {
                    FormField(
                        value, {
                            when (index) { 0 -> { a = it }; 1 -> { b = it }; 2 -> { c = it }; else -> { d = it } }
                        },
                        "Alternativa $label", null, Icons.Default.Create
                    )
                }
            }
        }
        Text("Marca con el círculo cuál es la alternativa correcta.", style = MaterialTheme.typography.bodySmall)
        FormField(feedback, { feedback = it }, "Retroalimentación", null, Icons.Default.Create, imeAction = ImeAction.Done)
        Button(
            onClick = {
                vm.addQuestion(quizId, text, a, b, c, d, correct, feedback) {
                    text = ""; a = ""; b = ""; c = ""; d = ""; feedback = ""; correct = 0
                }
            },
            enabled = valid,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Guardar pregunta") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Volver a las trivias") }
    }
}

@Composable
fun QuizPlayScreen(quizId: Long, vm: QuizViewModel, onFinish: () -> Unit) {
    val questions by vm.questions.collectAsStateWithLifecycle()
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isRight) "¡Correcto!" else "Incorrecto",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Text(q.feedback, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (!answered) {
            Button(
                onClick = {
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
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (last) "Finalizar" else "Siguiente") }
        }
    }
}
