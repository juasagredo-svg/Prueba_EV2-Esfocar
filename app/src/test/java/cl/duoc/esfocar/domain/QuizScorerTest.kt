package cl.duoc.esfocar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizScorerTest {
    @Test
    fun percent_calculaElPorcentajeDeAciertos() {
        assertEquals(75, QuizScorer.percent(3, 4))
        assertEquals(33, QuizScorer.percent(1, 3))
        assertEquals(0, QuizScorer.percent(0, 0))
    }

    @Test
    fun toGrade_usaEscalaChilenaConSesentaPorCientoDeExigencia() {
        assertEquals(1.0, QuizScorer.toGrade(0), 0.001)
        assertEquals(3.5, QuizScorer.toGrade(50), 0.001)
        assertEquals(4.0, QuizScorer.toGrade(60), 0.001)
        assertEquals(5.5, QuizScorer.toGrade(80), 0.001)
        assertEquals(7.0, QuizScorer.toGrade(100), 0.001)
        assertEquals(7.0, QuizScorer.toGrade(150), 0.001)
    }

    @Test
    fun isPassing_aprobadoDesdeCuatro() {
        assertTrue(QuizScorer.isPassing(4.0))
        assertFalse(QuizScorer.isPassing(3.9))
    }

    @Test
    fun average_promediaConUnDecimal() {
        assertEquals(5.0, QuizScorer.average(listOf(4.0, 5.0, 6.0)), 0.001)
        assertEquals(4.5, QuizScorer.average(listOf(4.0, 5.0)), 0.001)
        assertEquals(0.0, QuizScorer.average(emptyList()), 0.001)
    }

    @Test
    fun describe_clasificaLaNota() {
        assertEquals("Sobresaliente", QuizScorer.describe(6.5))
        assertEquals("Muy bueno", QuizScorer.describe(5.5))
        assertEquals("Aprobado", QuizScorer.describe(4.0))
        assertEquals("Reprobado", QuizScorer.describe(3.9))
    }
}
