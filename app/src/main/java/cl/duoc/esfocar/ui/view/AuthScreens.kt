package cl.duoc.esfocar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.esfocar.domain.AccountRules
import cl.duoc.esfocar.domain.Roles
import cl.duoc.esfocar.domain.Validators

@Composable
fun LoginScreen(vm: AuthViewModel, onRegister: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    val error by vm.error.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.clearError() }

    val emailErr = if (email.isNotEmpty()) Validators.email(email) else null
    val valid = Validators.email(email) == null && pass.isNotEmpty()

    AuthLayout("Iniciar sesión", "Accede con la cuenta que te entregó tu profesor") {
        FormField(email, { email = it; vm.clearError() }, "Correo", emailErr, Icons.Default.Email, keyboard = KeyboardType.Email)
        FormField(pass, { pass = it; vm.clearError() }, "Contraseña", null, Icons.Default.Lock, password = true, imeAction = ImeAction.Done)
        ErrorBanner(error)
        Button(onClick = { vm.login(email, pass) }, enabled = valid && !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Ingresar")
        }
        TextButton(onClick = onRegister) { Text("¿Eres profesor y no tienes cuenta? Regístrate") }
    }
}

@Composable
fun RegisterScreen(
    vm: AuthViewModel,
    esAdmin: Boolean = false, // Si es true, el admin puede crear cuenta de profesor o alumno con curso
    adminEmail: String? = null,
    onBack: () -> Unit
) {
    var role by rememberSaveable { mutableStateOf(if (esAdmin) Roles.PROFESOR else Roles.PROFESOR) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var curso by rememberSaveable { mutableStateOf("") } // "1A", "1B", etc.
    val error by vm.error.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.clearError() }

    val roleErr = AccountRules.selfRegisterError(role)
    val nameErr = if (name.isNotEmpty()) Validators.name(name) else null
    val emailErr = if (email.isNotEmpty()) Validators.email(email) else null
    val passErr = if (pass.isNotEmpty()) Validators.password(pass) else null
    val confirmErr = if (confirm.isNotEmpty()) Validators.confirm(pass, confirm) else null
    val valid = roleErr == null && Validators.name(name) == null && Validators.email(email) == null &&
        Validators.password(pass) == null && Validators.confirm(pass, confirm) == null

    AuthLayout(
        title = if (esAdmin) "Crear cuenta (Admin)" else "Crear una cuenta",
        subtitle = if (esAdmin) "Asigna rol y curso al nuevo usuario" else "Tipo de cuenta"
    ) {
        if (esAdmin) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = role == Roles.ADMIN,
                    onClick = { role = Roles.ADMIN; vm.clearError() },
                    label = { Text("Admin") }
                )
                FilterChip(
                    selected = role == Roles.PROFESOR,
                    onClick = { role = Roles.PROFESOR; vm.clearError() },
                    label = { Text("Profesor") }
                )
                FilterChip(
                    selected = role == Roles.ALUMNO,
                    onClick = { role = Roles.ALUMNO; vm.clearError() },
                    label = { Text("Alumno") }
                )
            }
            // Campo de curso solo visible para profesor o alumno
            if (role != Roles.ADMIN) {
                FormField(
                    curso,
                    { curso = it },
                    "Curso asignado (ej. 1A, 1B)",
                    null,
                    Icons.Default.Person
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = role == Roles.ALUMNO,
                    onClick = { role = Roles.ALUMNO; vm.clearError() },
                    label = { Text("Alumno") }
                )
                FilterChip(
                    selected = role == Roles.PROFESOR,
                    onClick = { role = Roles.PROFESOR; vm.clearError() },
                    label = { Text("Profesor") }
                )
            }
        }

        ErrorBanner(roleErr ?: error)
        FormField(name, { name = it }, "Nombre", nameErr, Icons.Default.Person)
        FormField(email, { email = it; vm.clearError() }, "Correo", emailErr, Icons.Default.Email, keyboard = KeyboardType.Email)
        FormField(pass, { pass = it }, "Contraseña", passErr, Icons.Default.Lock, password = true)
        FormField(confirm, { confirm = it }, "Repetir contraseña", confirmErr, Icons.Default.Lock, password = true, imeAction = ImeAction.Done)
        Button(
            onClick = {
                vm.register(
                    name = name,
                    email = email,
                    password = pass,
                    role = role,
                    cursoAsignado = if (role != Roles.ADMIN) curso.trim().takeIf { it.isNotEmpty() } else null,
                    createdBy = adminEmail
                )
            },
            enabled = valid && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (esAdmin) "Crear usuario" else "Registrarme")
        }
        TextButton(onClick = onBack) { Text("Ya tengo cuenta") }
    }
}
