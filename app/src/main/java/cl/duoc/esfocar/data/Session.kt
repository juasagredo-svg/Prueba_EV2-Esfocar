package cl.duoc.esfocar.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object Session {
    private lateinit var prefs: SharedPreferences
    private val _userId = MutableStateFlow<Long?>(null)
    private val _userName = MutableStateFlow("")
    private val _role = MutableStateFlow("")
    val userId: StateFlow<Long?> = _userId.asStateFlow()
    val userName: StateFlow<String> = _userName.asStateFlow()
    val role: StateFlow<String> = _role.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)
        val id = prefs.getLong("uid", -1L)
        val savedRole = prefs.getString("role", "") ?: ""
        if (id >= 0 && savedRole.isNotEmpty()) {
            _role.value = savedRole
            _userName.value = prefs.getString("name", "") ?: ""
            _userId.value = id
        } else {
            prefs.edit().clear().apply()
        }
    }

    fun login(id: Long, name: String, role: String) {
        prefs.edit().putLong("uid", id).putString("name", name).putString("role", role).apply()
        _userName.value = name
        _role.value = role
        _userId.value = id
    }

    fun logout() {
        prefs.edit().clear().apply()
        _userId.value = null
        _userName.value = ""
        _role.value = ""
    }
}
