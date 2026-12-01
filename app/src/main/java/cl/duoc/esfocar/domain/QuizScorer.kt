package cl.duoc.esfocar.domain

import kotlin.math.roundToInt

object QuizScorer {
    fun percent(correct: Int, total: Int): Int =
        if (total <= 0) 0 else (correct * 100.0 / total).roundToInt()

    fun toGrade(percent: Int): Double {
        val p = percent.coerceIn(0, 100)
        val grade = if (p >= 60) 4.0 + 3.0 * (p - 60) / 40.0 else 1.0 + 3.0 * p / 60.0
        return (grade * 10).roundToInt() / 10.0
    }

    fun isPassing(grade: Double): Boolean = grade >= 4.0

    fun average(grades: List<Double>): Double =
        if (grades.isEmpty()) 0.0 else ((grades.sum() / grades.size) * 10).roundToInt() / 10.0

    fun describe(grade: Double): String = when {
        grade >= 6.0 -> "Sobresaliente"
        grade >= 5.0 -> "Muy bueno"
        grade >= 4.0 -> "Aprobado"
        else -> "Reprobado"
    }
}
