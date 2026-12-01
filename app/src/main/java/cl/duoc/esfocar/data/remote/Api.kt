package cl.duoc.esfocar.data.remote

import cl.duoc.esfocar.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class UsuarioDto(val nombre: String, val email: String, val rol: String, val creadoPorEmail: String?)
data class PreguntaDto(val texto: String, val opciones: List<String>, val correcta: Int, val retroalimentacion: String)
data class QuizDto(val titulo: String, val profesorEmail: String, val preguntas: List<PreguntaDto>)
data class NotaDto(val alumnoEmail: String, val quizTitulo: String, val porcentaje: Int, val nota: Double, val fecha: Long)

/** DTOs de respuesta de la API (coinciden con los records de Spring Boot). */
data class UsuarioResp(val id: Long, val nombre: String, val email: String, val rol: String)
data class QuizResp(val id: Long, val titulo: String, val profesorEmail: String, val preguntas: List<PreguntaDto> = emptyList())
data class NotaResp(val id: Long, val alumnoEmail: String, val quizTitulo: String, val porcentaje: Int, val nota: Double, val fecha: Long)

interface EsfocarApi {
    // ---- Escritura (sincronización desde la app) ----
    @POST("api/usuarios")
    suspend fun crearUsuario(@Body usuario: UsuarioDto): Response<Unit>

    @POST("api/quizzes")
    suspend fun crearQuiz(@Body quiz: QuizDto): Response<Unit>

    @POST("api/notas")
    suspend fun registrarNota(@Body nota: NotaDto): Response<Unit>

    // ---- Lectura (consumo de API externa) ----
    @GET("api/usuarios")
    suspend fun listarUsuarios(@Query("rol") rol: String? = null): Response<List<UsuarioResp>>

    @GET("api/quizzes")
    suspend fun listarQuizzes(@Query("profesor") profesor: String): Response<List<QuizResp>>

    @GET("api/notas")
    suspend fun listarNotas(@Query("alumno") alumno: String): Response<List<NotaResp>>

    @GET("api/notas/promedio")
    suspend fun promedio(@Query("alumno") alumno: String): Response<Double>
}

object ApiClient {
    /** URL configurable desde app/build.gradle.kts (buildConfigField API_BASE_URL). */
    val BASE_URL: String = BuildConfig.API_BASE_URL

    val api: EsfocarApi by lazy {
        val http = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EsfocarApi::class.java)
    }
}
