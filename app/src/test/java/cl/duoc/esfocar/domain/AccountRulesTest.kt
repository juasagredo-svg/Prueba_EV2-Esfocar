package cl.duoc.esfocar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRulesTest {
    @Test
    fun canSelfRegister_soloProfesor() {
        assertTrue(AccountRules.canSelfRegister(Roles.PROFESOR))
        assertFalse(AccountRules.canSelfRegister(Roles.ALUMNO))
    }

    @Test
    fun selfRegisterError_avisaSiEsAlumno() {
        assertNull(AccountRules.selfRegisterError(Roles.PROFESOR))
        assertNotNull(AccountRules.selfRegisterError(Roles.ALUMNO))
    }

    @Test
    fun canCreateStudents_soloProfesor() {
        assertTrue(AccountRules.canCreateStudents(Roles.PROFESOR))
        assertFalse(AccountRules.canCreateStudents(Roles.ALUMNO))
    }

    @Test
    fun canCreateQuiz_soloProfesor() {
        assertTrue(AccountRules.canCreateQuiz(Roles.PROFESOR))
        assertFalse(AccountRules.canCreateQuiz(Roles.ALUMNO))
    }

    @Test
    fun canPlayQuiz_soloAlumno() {
        assertTrue(AccountRules.canPlayQuiz(Roles.ALUMNO))
        assertFalse(AccountRules.canPlayQuiz(Roles.PROFESOR))
    }

    @Test
    fun tabsFor_profesorTieneAlumnosYAlumnoNo() {
        val profesor = AccountRules.tabsFor(Roles.PROFESOR)
        val alumno = AccountRules.tabsFor(Roles.ALUMNO)
        assertEquals(5, profesor.size)
        assertTrue(Tabs.STUDENTS in profesor)
        assertEquals(4, alumno.size)
        assertFalse(Tabs.STUDENTS in alumno)
        assertEquals(Tabs.ACCOUNT, alumno.last())
    }

    @Test
    fun roleLabel_devuelveTextoLegible() {
        assertEquals("Profesor", AccountRules.roleLabel(Roles.PROFESOR))
        assertEquals("Alumno", AccountRules.roleLabel(Roles.ALUMNO))
    }
}
