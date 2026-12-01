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

    private val _questions = MutableStateFlow<List<QuestionEntity>>(emptyList())
    val questions: StateFlow<List<QuestionEntity>> = _questions.asStateFlow()

    private suspend fun ownerOf(id: Long): Long {
        val user = db.userDao().findById(id) ?: return -1L
        return if (user.role == Roles.PROFESOR) user.id else user.createdBy ?: -1L
    }

    fun load(quizId: Long) {
        _questions.value = emptyList()
        viewModelScope.launch { _questions.value = db.quizDao().questionsFor(quizId) }
    }

    fun createQuiz(title: String, onDone: () -> Unit) {
        val uid = Session.userId.value ?: return
        if (!AccountRules.canCreateQuiz(Session.role.value)) return
        viewModelScope.launch {
            db.quizDao().insertQuiz(QuizEntity(title = title.trim(), createdBy = uid, createdAt = System.currentTimeMillis()))
            Snack.show("Trivia creada")
            onDone()
            launch { SyncService.syncAll(getApplication()) }
        }
    }

    fun addQuestion(
        quizId: Long, text: String, a: String, b: String, c: String, d: String,
        correctIndex: Int, feedback: String, onDone: () -> Unit
    ) {
        if (!AccountRules.canCreateQuiz(Session.role.value)) return
        viewModelScope.launch {
            db.quizDao().insertQuestion(
                QuestionEntity(
                    quizId = quizId, text = text.trim(), optionA = a.trim(), optionB = b.trim(),
                    optionC = c.trim(), optionD = d.trim(), correctIndex = correctIndex, feedback = feedback.trim()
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
}
