package cl.duoc.esfocar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.esfocar.data.SyncService
import cl.duoc.esfocar.domain.AccountRules
import cl.duoc.esfocar.domain.Roles
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext

@Composable
fun AccountScreen(vm: AuthViewModel) {
    val user by vm.currentUser.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    var apiStatus by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.AccountCircle, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
        Text("Detalle de cuenta", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        user?.let { u ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nombre", style = MaterialTheme.typography.labelLarge)
                    Text(u.name, style = MaterialTheme.typography.titleMedium)
                    Text("Correo", style = MaterialTheme.typography.labelLarge)
                    Text(u.email, style = MaterialTheme.typography.titleMedium)
                    Text("Tipo de cuenta", style = MaterialTheme.typography.labelLarge)
                    Text(AccountRules.roleLabel(u.role), style = MaterialTheme.typography.titleMedium)
                    if (u.role == Roles.ALUMNO) {
                        Text("Esta cuenta fue creada por tu profesor.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Conexión con la API", style = MaterialTheme.typography.titleMedium)
                Text("La app sincroniza usuarios, quizzes y notas con el microservicio Spring Boot.",
                    style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        scope.launch { apiStatus = SyncService.fetchFromApi(context) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Probar conexión con la API") }
                if (apiStatus.isNotEmpty()) {
                    Text(apiStatus, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Cerrar sesión") },
        text = { Text("¿Quieres salir de tu cuenta?") },
        confirmButton = { TextButton(onClick = { confirm = false; vm.logout() }) { Text("Salir") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } }
    )
}
