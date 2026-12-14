package cl.duoc.esfocar.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val role: String,
    val createdBy: Long? = null,
    val synced: Boolean = false
)

@Entity(tableName = "documents", indices = [Index("userId")])
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val fileName: String,
    val path: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long,
    val synced: Boolean = false
)

@Entity(tableName = "quizzes", indices = [Index("createdBy"), Index("curso")])
data class QuizEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdBy: Long,
    val createdAt: Long,
    val curso: String = "", // "1A", "1B"
    val categoriaId: Long = 0, // id de categoría (Geografía, Tecnología, etc.)
    val synced: Boolean = false
)

@Entity(tableName = "questions", indices = [Index("quizId")])
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quizId: Long,
    val text: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val feedback: String,
    val feedbackCorrecto: String? = null, // mensaje del profesor si acierta
    val feedbackIncorrecto: String? = null // mensaje del profesor si falla
)

@Entity(tableName = "grades", indices = [Index("studentId"), Index("quizId")])
data class GradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val quizId: Long,
    val correct: Int,
    val total: Int,
    val percent: Int,
    val grade: Double,
    val createdAt: Long,
    val synced: Boolean = false
)

data class QuizWithCount(val id: Long, val title: String, val questionCount: Int)

data class GradeRow(
    val id: Long,
    val studentName: String,
    val quizTitle: String,
    val percent: Int,
    val grade: Double,
    val createdAt: Long
)

data class GradeSyncRow(
    val id: Long,
    val studentEmail: String,
    val quizTitle: String,
    val percent: Int,
    val grade: Double,
    val createdAt: Long
)
