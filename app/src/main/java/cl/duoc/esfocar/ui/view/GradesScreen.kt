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
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.esfocar.data.Session
import cl.duoc.esfocar.domain.Formatters
import cl.duoc.esfocar.domain.QuizScorer
import cl.duoc.esfocar.domain.Roles

@Composable
fun GradesScreen(vm: GradesViewModel) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val role by Session.role.collectAsStateWithLifecycle()
    val isProfessor = role == Roles.PROFESOR
    val average = QuizScorer.average(rows.map { it.grade })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Notas", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (isProfessor) "Resultados de las trivias de tus alumnos." else "Resultados de las trivias que has resuelto.",
                    style = MaterialTheme.typography.bodyLarge
                )
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Promedio general", style = MaterialTheme.typography.labelLarge)
                        Text(
                            if (rows.isEmpty()) "-" else "%.1f".format(average),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (rows.isNotEmpty()) Text(QuizScorer.describe(average), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedButton(onClick = { vm.sync() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sincronizar con el servidor")
                }
                AnimatedVisibility(visible = rows.isEmpty()) {
                    Text("Aún no hay notas registradas.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        items(rows, key = { it.id }) { r ->
            ElevatedCard(Modifier.fillMaxWidth().animateItem().animateContentSize()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (isProfessor) Text(r.studentName, style = MaterialTheme.typography.titleMedium)
                    Text(r.quizTitle, style = if (isProfessor) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${r.percent}%", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Nota ${"%.1f".format(r.grade)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (QuizScorer.isPassing(r.grade)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    Text(Formatters.date(r.createdAt), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
