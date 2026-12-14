package cl.duoc.esfocar.data

import android.content.Context
import android.util.Log
import cl.duoc.esfocar.data.remote.ApiClient
import cl.duoc.esfocar.data.remote.DocumentoDto
import cl.duoc.esfocar.data.remote.NotaDto
import cl.duoc.esfocar.data.remote.PreguntaDto
import cl.duoc.esfocar.data.remote.QuizDto
import cl.duoc.esfocar.data.remote.UsuarioDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Puente entre Room (offline-first) y el microservicio Spring Boot.
 * Envía lo pendiente (syncAll) y también consume datos remotos (fetchFromApi).
 */
object SyncService {
    private const val TAG = "SyncService"

    /** Devuelve la cantidad de registros enviados, o -1 si la API no está disponible. */
    suspend fun syncAll(context: Context): Int = withContext(Dispatchers.IO) {
        val db = AppDatabase.get(context)
        val api = ApiClient.api
        var sent = 0
        var failed = 0
        try {
            for (u in db.userDao().unsynced()) {
                try {
                    val creator = u.createdBy?.let { db.userDao().findById(it) }
                    val res = api.crearUsuario(UsuarioDto(
                        u.name, u.email, u.role, null, creator?.email
                    ))
                    if (res.isSuccessful) {
                        db.userDao().markSynced(u.id)
                        sent++
                    } else failed++
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo sincronizar usuario ${u.email}: ${e.message}")
                    failed++
                }
            }
            for (q in db.quizDao().unsyncedQuizzes()) {
                try {
                    val profesor = db.userDao().findById(q.createdBy) ?: continue
                    val preguntas = db.quizDao().questionsFor(q.id).map {
                        PreguntaDto(
                            it.text,
                            listOf(it.optionA, it.optionB, it.optionC, it.optionD),
                            it.correctIndex,
                            it.feedbackCorrecto ?: it.feedback,
                            it.feedbackIncorrecto ?: it.feedback
                        )
                    }
                    val res = api.crearQuiz(QuizDto(q.title, profesor.email, q.curso, q.categoriaId, preguntas))
                    if (res.isSuccessful) {
                        db.quizDao().markSynced(q.id)
                        sent++
                    } else failed++
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo sincronizar quiz ${q.title}: ${e.message}")
                    failed++
                }
            }
            for (g in db.gradeDao().unsynced()) {
                try {
                    val res = api.registrarNota(
                        NotaDto(g.studentEmail, g.quizTitle, g.percent, g.grade, g.createdAt)
                    )
                    if (res.isSuccessful) {
                        db.gradeDao().markSynced(g.id)
                        sent++
                    } else failed++
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo sincronizar nota ${g.id}: ${e.message}")
                    failed++
                }
            }
            for (doc in db.documentDao().unsynced()) {
                try {
                    val user = db.userDao().findById(doc.userId) ?: continue
                    val res = api.registrarDocumento(
                        DocumentoDto(user.email, doc.title, doc.fileName, doc.mimeType, doc.sizeBytes, doc.createdAt)
                    )
                    if (res.isSuccessful) {
                        db.documentDao().markSynced(doc.id)
                        sent++
                    } else failed++
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo sincronizar documento ${doc.title}: ${e.message}")
                    failed++
                }
            }
            Log.i(TAG, "Sync completado: $sent enviados, $failed fallidos")
            sent
        } catch (e: Exception) {
            Log.e(TAG, "Sync fallido: ${e.message}")
            -1
        }
    }

    /**
     * Consume la API: obtiene usuarios, quizzes y notas del servidor.
     * Devuelve un resumen legible para mostrar en la UI.
     */
    suspend fun fetchFromApi(context: Context): String = withContext(Dispatchers.IO) {
        val api = ApiClient.api
        try {
            val usuarios = api.listarUsuarios()
            val profesores = api.listarUsuarios("PROFESOR")
            val alumnos = api.listarUsuarios("ALUMNO")
            val quizzes = api.listarQuizzes("", "")
            val conDatos = if (quizzes.isSuccessful) quizzes.body()?.size ?: 0 else 0
            val totalUsuarios = if (usuarios.isSuccessful) usuarios.body()?.size ?: 0 else 0
            val nProf = if (profesores.isSuccessful) profesores.body()?.size ?: 0 else 0
            val nAlu = if (alumnos.isSuccessful) alumnos.body()?.size ?: 0 else 0
            "API conectada · usuarios: $totalUsuarios (prof: $nProf, alumnos: $nAlu) · quizzes: $conDatos"
        } catch (e: Exception) {
            "API no disponible: ${e.message}"
        }
    }
}
