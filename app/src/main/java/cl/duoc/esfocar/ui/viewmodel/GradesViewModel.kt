package cl.duoc.esfocar.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.esfocar.data.AppDatabase
import cl.duoc.esfocar.data.GradeRow
import cl.duoc.esfocar.data.Session
import cl.duoc.esfocar.data.SyncService
import cl.duoc.esfocar.domain.Roles
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GradesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).gradeDao()

    val rows: StateFlow<List<GradeRow>> = Session.userId
        .flatMapLatest { id ->
            when {
                id == null -> flowOf(emptyList())
                Session.role.value == Roles.PROFESOR -> dao.observeForProfessor(id)
                else -> dao.observeForStudent(id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sync() {
        viewModelScope.launch {
            val sent = SyncService.syncAll(getApplication())
            Snack.show(
                if (sent < 0) "Sin conexión con el servidor. Se intentará de nuevo más tarde"
                else if (sent == 0) "Todo está sincronizado"
                else "Se sincronizaron $sent registros"
            )
        }
    }
}
