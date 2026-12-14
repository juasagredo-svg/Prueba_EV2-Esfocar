package cl.duoc.esfocar.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.esfocar.data.AppDatabase
import cl.duoc.esfocar.data.GradeEntity
import cl.duoc.esfocar.data.QuestionEntity
import cl.duoc.esfocar.data.QuizEntity
import cl.duoc.esfocar.data.QuizWithCount
import cl.duoc.esfocar.data.Session
import cl.duoc.esfocar.data.SyncService
import cl.duoc.esfocar.data.remote.ApiClient
import cl.duoc.esfocar.data.remote.RespuestaEnviarDto
import cl.duoc.esfocar.domain.AccountRules
import cl.duoc.esfocar.domain.QuizScorer
import cl.duoc.esfocar.domain.Roles
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)

    val quizzes: StateFlow<List<QuizWithCount>> = Session.userId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else flow { emit(ownerOf(id)) }.flatMapLatest { owner -> db.quizDao().observeQuizzes(owner) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attemptedQuizIds: StateFlow<Set<Long>> = Session.userId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptySet())
            else db.gradeDao().observeAttemptedQuizIds(id).map { it.toSet() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _questions = MutableStateFlow<List<QuestionEntity>>(emptyList())
    val questions: StateFlow<List<QuestionEntity>> = _questions.asStateFlow()

    private val _categorias = MutableStateFlow<List<cl.duoc.esfocar.data.remote.CategoriaResp>>(emptyList())
    val categorias: StateFlow<List<cl.duoc.esfocar.data.remote.CategoriaResp>> = _categorias.asStateFlow()

    init {
        fetchCategorias()
    }

    // Estado de respuesta (feedback del profesor)
    private val _respuesta = MutableStateFlow<cl.duoc.esfocar.data.remote.RespuestaDto?>(null)
    val respuesta: StateFlow<cl.duoc.esfocar.data.remote.RespuestaDto?> = _respuesta.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun clearError() { _error.value = null }
    fun clearRespuesta() { _respuesta.value = null }

    private suspend fun ownerOf(id: Long): Long {
        val user = db.userDao().findById(id) ?: return -1L
        return if (user.role == Roles.PROFESOR) user.id else user.createdBy ?: -1L
    }

    fun load(quizId: Long) {
        _questions.value = emptyList()
        viewModelScope.launch { _questions.value = db.quizDao().questionsFor(quizId) }
    }

    fun createQuiz(title: String, curso: String = "", categoriaId: Long = 1L, onDone: () -> Unit) {
        val uid = Session.userId.value ?: return
        if (!AccountRules.canCreateQuiz(Session.role.value)) return
        viewModelScope.launch {
            db.quizDao().insertQuiz(
                QuizEntity(
                    title = title.trim(),
                    createdBy = uid,
                    createdAt = System.currentTimeMillis(),
                    curso = curso.trim().toUpperCase(),
                    categoriaId = categoriaId
                )
            )
            Snack.show("Trivia creada")
            onDone()
            launch { SyncService.syncAll(getApplication()) }
        }
    }

    fun addQuestion(
        quizId: Long, text: String, a: String, b: String, c: String, d: String,
        correctIndex: Int, feedback: String, feedbackCorrecto: String?, feedbackIncorrecto: String?,
        onDone: () -> Unit
    ) {
        if (!AccountRules.canCreateQuiz(Session.role.value)) return
        viewModelScope.launch {
            db.quizDao().insertQuestion(
                QuestionEntity(
                    quizId = quizId, text = text.trim(), optionA = a.trim(), optionB = b.trim(),
                    optionC = c.trim(), optionD = d.trim(), correctIndex = correctIndex,
                    feedback = feedback.trim(), feedbackCorrecto = feedbackCorrecto,
                    feedbackIncorrecto = feedbackIncorrecto
                )
            )
            db.quizDao().markUnsynced(quizId)
            Snack.show("Pregunta guardada")
            onDone()
            launch { SyncService.syncAll(getApplication()) }
        }
    }

    fun saveResult(quizId: Long, correct: Int, total: Int) {
        val uid = Session.userId.value ?: return
        if (!AccountRules.canPlayQuiz(Session.role.value)) return
        viewModelScope.launch {
            val percent = QuizScorer.percent(correct, total)
            db.gradeDao().insert(
                GradeEntity(
                    studentId = uid, quizId = quizId, correct = correct, total = total,
                    percent = percent, grade = QuizScorer.toGrade(percent), createdAt = System.currentTimeMillis()
                )
            )
            launch { SyncService.syncAll(getApplication()) }
        }
    }

    // Responder una pregunta y recibir feedback del profesor (llama a la API remota)
    fun responder(preguntaId: Long, alumnoId: Long, respuestaTexto: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val dto = RespuestaEnviarDto(preguntaId, alumnoId, respuestaTexto)
                val res = ApiClient.api.responder(dto)
                if (res.isSuccessful) {
                    _respuesta.value = res.body()
                } else {
                    _error.value = "Error al responder: ${res.code()}"
                }
            } catch (e: Exception) {
                _error.value = "No se pudo responder: ${e.message}"
            } finally {
                _busy.value = false
            }
        }
    }

    // Obtener categorías desde la API remota
    fun fetchCategorias() {
        viewModelScope.launch {
            try {
                val res = ApiClient.api.listarCategorias()
                if (res.isSuccessful && res.body() != null) {
                    _categorias.value = res.body()!!
                    _error.value = null
                } else {
                    _error.value = "No se pudieron cargar categorías: ${res.code()}"
                }
            } catch (e: Exception) {
                _error.value = "Error cargando categorías: ${e.message}"
            }
        }
    }

    // Obtener quizzes filtrados por curso desde la API remota
    fun fetchQuizzesPorCurso(curso: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = ApiClient.api.listarQuizzes(profesor = null, curso = curso)
                if (res.isSuccessful) {
                    _error.value = null
                    // Nota: aquí podrías guardar en Room o mostrar directamente
                    Snack.show("${res.body()?.size ?: 0} trivias encontradas para $curso")
                } else {
                    _error.value = "No se pudieron cargar trivias: ${res.code()}"
                }
            } catch (e: Exception) {
                _error.value = "Error cargando trivias: ${e.message}"
            } finally {
                _busy.value = false
            }
        }
    }
}
