package cl.duoc.esfocar.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.esfocar.data.AppDatabase
import cl.duoc.esfocar.data.Session
import cl.duoc.esfocar.data.SyncService
import cl.duoc.esfocar.data.UserEntity
import cl.duoc.esfocar.domain.AccountRules
import cl.duoc.esfocar.domain.Crypto
import cl.duoc.esfocar.domain.Roles
import cl.duoc.esfocar.data.remote.ApiClient
import cl.duoc.esfocar.data.remote.UsuarioDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudentsViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).userDao()

    val students: StateFlow<List<UserEntity>> = Session.userId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeStudents(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun clearError() { _error.value = null }

    /**
     * Crea una cuenta de alumno (solo profesor). El profesor puede asignar el curso (1A, 1B...).
     */
    fun create(
        name: String,
        email: String,
        password: String,
        cursoAsignado: String?,
        onDone: () -> Unit
    ) {
        val professorId = Session.userId.value ?: return
        if (!AccountRules.canCreateStudents(Session.role.value)) {
            _error.value = "Solo un profesor puede crear cuentas de alumno"
            return
        }
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val mail = email.trim().lowercase()
                if (dao.findByEmail(mail) != null) {
                    _error.value = "Ese correo ya está registrado"
                    return@launch
                }
                val salt = Crypto.newSalt()
                val profesor = dao.findById(professorId)
                dao.insert(
                    UserEntity(
                        name = name.trim(),
                        email = mail,
                        passwordHash = Crypto.hash(password, salt),
                        salt = salt,
                        role = Roles.ALUMNO,
                        createdBy = professorId,
                        synced = false
                    )
                )
                _error.value = null
                Snack.show("Cuenta de alumno creada")
                onDone()
                // Sincronizar con backend (Render)
                val profesorEmail = profesor?.email
                val dto = UsuarioDto(
                    nombre = name.trim(),
                    email = mail,
                    rol = Roles.ALUMNO,
                    cursoAsignado = cursoAsignado,
                    createdBy = profesorEmail
                )
                try {
                    ApiClient.api.crearUsuario(dto)
                } catch (e: Exception) {
                    // Se sincroniza después si falla la red
                }
                launch { SyncService.syncAll(getApplication()) }
            } catch (e: Exception) {
                _error.value = "No se pudo crear la cuenta"
            } finally {
                _busy.value = false
            }
        }
    }
}
