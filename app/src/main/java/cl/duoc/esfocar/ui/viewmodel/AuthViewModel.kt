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
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).userDao()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = Session.userId
        .flatMapLatest { id -> if (id == null) flowOf(null) else dao.observeById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun clearError() { _error.value = null }
    fun logout() = Session.logout()

    /**
     * Registro de alumno o profesor (autoregistro o por admin).
     * Si createdBy no es nulo, significa que un admin está creando esta cuenta.
     */
    fun register(
        name: String,
        email: String,
        password: String,
        role: String,
        cursoAsignado: String? = null,
        createdBy: String? = null
    ) {
        if (_busy.value) return
        val roleError = AccountRules.selfRegisterError(role)
        if (roleError != null) {
            _error.value = roleError
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                val mail = email.trim().lowercase()
                if (dao.findByEmail(mail) != null) {
                    _error.value = "Ese correo ya está registrado"
                    return@launch
                }
                val salt = Crypto.newSalt()
                val id = dao.insert(
                    UserEntity(
                        name = name.trim(),
                        email = mail,
                        passwordHash = Crypto.hash(password, salt),
                        salt = salt,
                        role = role,
                        createdBy = if (createdBy == null) null else dao.findByEmail(createdBy)?.id,
                        synced = false
                    )
                )
                _error.value = null
                Session.login(id, name.trim(), role)
                // Sincronizar con el backend (Render)
                val creator = if (createdBy != null) dao.findByEmail(createdBy)?.email else null
                val dto = UsuarioDto(
                    nombre = name.trim(),
                    email = mail,
                    rol = role,
                    cursoAsignado = cursoAsignado,
                    createdBy = creator
                )
                try {
                    ApiClient.api.crearUsuario(dto)
                } catch (e: Exception) {
                    // Si falla la red, se guarda local y se sincroniza después
                }
                launch { SyncService.syncAll(getApplication()) }
            } catch (e: Exception) {
                _error.value = "No se pudo crear la cuenta"
            } finally {
                _busy.value = false
            }
        }
    }

    fun login(email: String, password: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val user = dao.findByEmail(email.trim().lowercase())
                if (user == null || !Crypto.verify(password, user.salt, user.passwordHash)) {
                    _error.value = "Correo o contraseña incorrectos"
                } else {
                    _error.value = null
                    Session.login(user.id, user.name, user.role)
                }
            } finally {
                _busy.value = false
            }
        }
    }
}
