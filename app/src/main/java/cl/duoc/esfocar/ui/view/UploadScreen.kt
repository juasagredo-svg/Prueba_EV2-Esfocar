package cl.duoc.esfocar.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.esfocar.data.DocumentEntity
import cl.duoc.esfocar.domain.Formatters
import cl.duoc.esfocar.domain.Validators

private val MIME_TYPES = arrayOf("application/pdf", "image/*", "text/plain")

@Composable
fun UploadScreen(vm: DocumentsViewModel, onDone: () -> Unit) {
    val ctx = LocalContext.current
    var title by rememberSaveable { mutableStateOf("") }
    var uri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var fileName by rememberSaveable { mutableStateOf("") }
    var fileSize by rememberSaveable { mutableStateOf(0L) }
    var toDelete by remember { mutableStateOf<DocumentEntity?>(null) }
    var showRationale by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val docs by vm.docs.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            val (n, s) = ctx.contentResolver.fileInfo(picked)
            uri = picked; fileName = n; fileSize = s
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permissionDenied = !ok
        if (ok) picker.launch(MIME_TYPES)
    }

    val titleErr = if (title.isNotEmpty()) Validators.title(title) else null
    val fileErr = if (uri != null && fileSize > MAX_FILE_BYTES) "El archivo supera 20 MB" else null
    val valid = Validators.title(title) == null && uri != null && fileErr == null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Documentos", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text("Agrega apuntes, manuales o material de estudio.", style = MaterialTheme.typography.bodyLarge)
                FormField(title, { title = it }, "Título del documento", titleErr, Icons.Default.Add, imeAction = ImeAction.Done)

                OutlinedButton(
                    onClick = {
                        if (Permissions.granted(ctx)) picker.launch(MIME_TYPES) else showRationale = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (uri == null) "Seleccionar archivo (PDF, imagen o texto)" else "Cambiar archivo") }

                AnimatedVisibility(visible = permissionDenied) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Sin el permiso de almacenamiento no se pueden elegir archivos.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = { Permissions.openSettings(ctx) }) { Text("Abrir ajustes de la app") }
                    }
                }

                AnimatedVisibility(visible = uri != null) {
                    Text("Archivo: $fileName (${Formatters.size(fileSize)})", style = MaterialTheme.typography.bodyMedium)
                }
                ErrorBanner(fileErr)

                Button(
                    onClick = {
                        uri?.let {
                            vm.upload(it, title) {
                                title = ""; uri = null; fileName = ""; fileSize = 0; onDone()
                            }
                        }
                    },
                    enabled = valid && !saving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Guardar documento")
                }

                Text("Mis documentos cargados", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 16.dp))
                AnimatedVisibility(visible = docs.isEmpty()) {
                    Text("Aún no has cargado documentos.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        items(docs, key = { it.id }) { doc ->
            ElevatedCard(Modifier.fillMaxWidth().animateItem().animateContentSize()) {
                Column(Modifier.padding(12.dp)) {
                    Text(doc.title, style = MaterialTheme.typography.titleMedium)
                    Text("${doc.fileName} · ${Formatters.size(doc.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text(Formatters.date(doc.createdAt), style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { openDocument(ctx, doc) }) { Text("Abrir") }
                        TextButton(onClick = { toDelete = doc }) {
                            Text("Eliminar", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { d -> DeleteDocumentDialog(d, vm) { toDelete = null } }

    if (showRationale) AlertDialog(
        onDismissRequest = { showRationale = false },
        title = { Text("Permiso de almacenamiento") },
        text = { Text("La app necesita acceder a los archivos del teléfono para que puedas elegir el documento que quieres cargar.") },
        confirmButton = {
            TextButton(onClick = {
                showRationale = false
                permissionLauncher.launch(Permissions.storage())
            }) { Text("Permitir") }
        },
        dismissButton = { TextButton(onClick = { showRationale = false }) { Text("Ahora no") } }
    )
}
