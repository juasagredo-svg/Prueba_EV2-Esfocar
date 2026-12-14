package cl.duoc.esfocar.data.remote

import android.util.Log
import cl.duoc.esfocar.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

private const val TAG = "EsfocarApi"

// ==================== DTOs ====================

data class UsuarioDto(
    val nombre: String,
    val email: String,
    val rol: String,
    val cursoAsignado: String?,
    val createdBy: String?
)

data class PreguntaDto(
    val texto: String,
    val opciones: List<String>,
    val correcta: Int,
    val feedbackCorrecto: String?,
    val feedbackIncorrecto: String?
)

data class QuizDto(
    val titulo: String,
    val profesorEmail: String,
    val curso: String,
    val categoriaId: Long,
    val preguntas: List<PreguntaDto>
)

data class NotaDto(
    val alumnoEmail: String,
    val quizTitulo: String,
    val porcentaje: Int,
    val nota: Double,
    val fecha: Long
)

data class RespuestaEnviarDto(
    val preguntaId: Long,
    val alumnoId: Long,
    val respuesta: String
)

data class DocumentoDto(
    val usuarioEmail: String,
    val titulo: String,
    val nombreArchivo: String,
    val mimeType: String,
    val sizeBytes: Long,
    val fecha: Long
)

data class UsuarioResp(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,
    val cursoAsignado: String?,
    val createdBy: String?
)

data class QuizResp(
    val id: Long,
    val titulo: String,
    val profesorEmail: String,
    val curso: String,
    val categoriaId: Long,
    val preguntas: List<PreguntaDto> = emptyList()
)

data class NotaResp(
    val id: Long,
    val alumnoEmail: String,
    val quizTitulo: String,
    val porcentaje: Int,
    val nota: Double,
    val fecha: Long
)

data class CategoriaResp(
    val id: Long,
    val nombre: String
)

data class RespuestaDto(
    val correcta: Boolean,
    val feedback: String
)

// ==================== INTERFAZ ====================

interface EsfocarApi {
    @POST("api/usuarios")
    suspend fun crearUsuario(@Body usuario: UsuarioDto): Response<Unit>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body usuario: UsuarioDto): Response<Unit>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): Response<Unit>

    @POST("api/quizzes")
    suspend fun crearQuiz(@Body quiz: QuizDto): Response<Unit>

    @PUT("api/quizzes/{id}")
    suspend fun actualizarQuiz(@Path("id") id: Long, @Body quiz: QuizDto): Response<Unit>

    @DELETE("api/quizzes/{id}")
    suspend fun eliminarQuiz(@Path("id") id: Long): Response<Unit>

    @POST("api/quizzes/{quizId}/preguntas")
    suspend fun agregarPregunta(@Path("quizId") quizId: Long, @Body pregunta: PreguntaDto): Response<Unit>

    @DELETE("api/quizzes/preguntas/{id}")
    suspend fun eliminarPregunta(@Path("id") id: Long): Response<Unit>

    @POST("api/quizzes/responder")
    suspend fun responder(@Body respuesta: RespuestaEnviarDto): Response<RespuestaDto>

    @POST("api/notas")
    suspend fun registrarNota(@Body nota: NotaDto): Response<Unit>

    @POST("api/documentos")
    suspend fun registrarDocumento(@Body documento: DocumentoDto): Response<Unit>

    @DELETE("api/documentos/{id}")
    suspend fun eliminarDocumento(@Path("id") id: Long): Response<Unit>

    @POST("api/categorias")
    suspend fun crearCategoria(@Body nombre: String): Response<Unit>

    @DELETE("api/categorias/{id}")
    suspend fun eliminarCategoria(@Path("id") id: Long): Response<Unit>

    @GET("api/usuarios")
    suspend fun listarUsuarios(@Query("rol") rol: String? = null): Response<List<UsuarioResp>>

    @GET("api/quizzes")
    suspend fun listarQuizzes(
        @Query("profesor") profesor: String? = null,
        @Query("curso") curso: String? = null
    ): Response<List<QuizResp>>

    @GET("api/quizzes/{id}")
    suspend fun obtenerQuiz(@Path("id") id: Long): Response<QuizResp>

    @GET("api/notas")
    suspend fun listarNotas(@Query("alumno") alumno: String): Response<List<NotaResp>>

    @GET("api/notas/promedio")
    suspend fun promedio(@Query("alumno") alumno: String): Response<Double>

    @GET("api/categorias")
    suspend fun listarCategorias(): Response<List<CategoriaResp>>
}

/** Utilidad para loguear cualquier error HTTP con su body (clave para diagnosticar 403). */
fun <T> Response<T>.logErrorSiFalla( etiqueta: String) {
    if (!isSuccessful) {
        val body = errorBody()?.string() ?: "(sin body)"
        Log.e(TAG, "$etiqueta -> HTTP ${code()} | $body")
    }
}

object ApiClient {
    val BASE_URL: String = BuildConfig.API_BASE_URL

    val api: EsfocarApi by lazy {
        val logging = HttpLoggingInterceptor { mensaje -> Log.d(TAG, mensaje) }
        logging.level = HttpLoggingInterceptor.Level.BODY

        val http = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EsfocarApi::class.java)
    }
}
