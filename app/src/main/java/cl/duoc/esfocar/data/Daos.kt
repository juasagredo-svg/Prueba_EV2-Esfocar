package cl.duoc.esfocar.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE role = 'ALUMNO' AND createdBy = :professorId ORDER BY name")
    fun observeStudents(professorId: Long): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE synced = 0")
    suspend fun unsynced(): List<UserEntity>

    @Query("UPDATE users SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: Long): Flow<List<DocumentEntity>>

    @Insert
    suspend fun insert(doc: DocumentEntity): Long

    @Delete
    suspend fun delete(doc: DocumentEntity)

    @Query("SELECT * FROM documents WHERE synced = 0")
    suspend fun unsynced(): List<DocumentEntity>

    @Query("UPDATE documents SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)
}

@Dao
interface QuizDao {
    @Insert
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Insert
    suspend fun insertQuestion(question: QuestionEntity): Long

    @Query(
        "SELECT q.id AS id, q.title AS title, " +
            "(SELECT COUNT(*) FROM questions WHERE quizId = q.id) AS questionCount " +
            "FROM quizzes q WHERE q.createdBy = :ownerId ORDER BY q.createdAt DESC"
    )
    fun observeQuizzes(ownerId: Long): Flow<List<QuizWithCount>>

    @Query("SELECT * FROM questions WHERE quizId = :quizId ORDER BY id")
    suspend fun questionsFor(quizId: Long): List<QuestionEntity>

    @Query("SELECT * FROM quizzes WHERE synced = 0")
    suspend fun unsyncedQuizzes(): List<QuizEntity>

    @Query("UPDATE quizzes SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Query("UPDATE quizzes SET synced = 0 WHERE id = :id")
    suspend fun markUnsynced(id: Long)
}

@Dao
interface GradeDao {
    @Insert
    suspend fun insert(grade: GradeEntity): Long

    @Query("SELECT quizId FROM grades WHERE studentId = :studentId")
    fun observeAttemptedQuizIds(studentId: Long): Flow<List<Long>>

    @Query(
        "SELECT g.id AS id, u.name AS studentName, q.title AS quizTitle, g.percent AS percent, " +
            "g.grade AS grade, g.createdAt AS createdAt FROM grades g " +
            "JOIN users u ON u.id = g.studentId JOIN quizzes q ON q.id = g.quizId " +
            "WHERE g.studentId = :studentId ORDER BY g.createdAt DESC"
    )
    fun observeForStudent(studentId: Long): Flow<List<GradeRow>>

    @Query(
        "SELECT g.id AS id, u.name AS studentName, q.title AS quizTitle, g.percent AS percent, " +
            "g.grade AS grade, g.createdAt AS createdAt FROM grades g " +
            "JOIN users u ON u.id = g.studentId JOIN quizzes q ON q.id = g.quizId " +
            "WHERE u.createdBy = :professorId ORDER BY g.createdAt DESC"
    )
    fun observeForProfessor(professorId: Long): Flow<List<GradeRow>>

    @Query(
        "SELECT g.id AS id, u.email AS studentEmail, q.title AS quizTitle, g.percent AS percent, " +
            "g.grade AS grade, g.createdAt AS createdAt FROM grades g " +
            "JOIN users u ON u.id = g.studentId JOIN quizzes q ON q.id = g.quizId " +
            "WHERE g.synced = 0"
    )
    suspend fun unsynced(): List<GradeSyncRow>

    @Query("UPDATE grades SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)
}
