package cl.duoc.esfocar.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.esfocar.domain.Validators

@Composable
fun StudentsScreen(vm: StudentsViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    val students by vm.students.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val nameErr = if (name.isNotEmpty()) Validators.name(name) else null
    val emailErr = if (email.isNotEmpty()) Validators.email(email) else null
    val passErr = if (pass.isNotEmpty()) Validators.password(pass) else null
    val valid = Validators.name(name) == null && Validators.email(email) == null && Validators.password(pass) == null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Alumnos", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text("Crea las cuentas de tus alumnos. Ellos solo pueden iniciar sesión.", style = MaterialTheme.typography.bodyLarge)
                FormField(name, { name = it }, "Nombre del alumno", nameErr, Icons.Default.Person)
                FormField(email, { email = it; vm.clearError() }, "Correo del alumno", emailErr, Icons.Default.Email, keyboard = KeyboardType.Email)
                FormField(pass, { pass = it }, "Contraseña inicial", passErr, Icons.Default.Lock, password = true, imeAction = ImeAction.Done)
                ErrorBanner(error)
                Button(
                    onClick = { vm.create(name, email, pass, null) { name = ""; email = ""; pass = "" } },
                    enabled = valid && !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Crear cuenta de alumno") }

                Text("Mis alumnos", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
                AnimatedVisibility(visible = students.isEmpty()) {
                    Text("Aún no has creado cuentas de alumno.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        items(students, key = { it.id }) { s ->
            ElevatedCard(Modifier.fillMaxWidth().animateItem().animateContentSize()) {
                Column(Modifier.padding(12.dp)) {
                    Text(s.name, style = MaterialTheme.typography.titleMedium)
                    Text(s.email, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
