package cl.duoc.esfocar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRulesTest {
    @Test
    fun canSelfRegister_profesoryAdmin() {
        assertTrue(AccountRules.canSelfRegister(Roles.PROFESOR))
        assertTrue(AccountRules.canSelfRegister(Roles.ADMIN))
        assertFalse(AccountRules.canSelfRegister(Roles.ALUMNO))
    }

    @Test
    fun selfRegisterError_avisaSiEsAlumno() {
        assertNull(AccountRules.selfRegisterError(Roles.PROFESOR))
        assertNull(AccountRules.selfRegisterError(Roles.ADMIN))
        assertNotNull(AccountRules.selfRegisterError(Roles.ALUMNO))
    }

    @Test
    fun canCreateStudents_profesoryAdmin() {
        assertTrue(AccountRules.canCreateStudents(Roles.PROFESOR))
        assertTrue(AccountRules.canCreateStudents(Roles.ADMIN))
        assertFalse(AccountRules.canCreateStudents(Roles.ALUMNO))
    }

    @Test
    fun canCreateQuiz_profesoryAdmin() {
        assertTrue(AccountRules.canCreateQuiz(Roles.PROFESOR))
        assertTrue(AccountRules.canCreateQuiz(Roles.ADMIN))
        assertFalse(AccountRules.canCreateQuiz(Roles.ALUMNO))
    }

    @Test
    fun canPlayQuiz_alumnoyAdmin() {
        assertTrue(AccountRules.canPlayQuiz(Roles.ALUMNO))
        assertTrue(AccountRules.canPlayQuiz(Roles.ADMIN))
        assertFalse(AccountRules.canPlayQuiz(Roles.PROFESOR))
    }

    @Test
    fun tabsFor_adminYProfesorTienenAlumnosYAlumnoNo() {
        val admin = AccountRules.tabsFor(Roles.ADMIN)
        val profesor = AccountRules.tabsFor(Roles.PROFESOR)
        val alumno = AccountRules.tabsFor(Roles.ALUMNO)
        assertEquals(5, admin.size)
        assertTrue(Tabs.STUDENTS in admin)
        assertEquals(5, profesor.size)
        assertTrue(Tabs.STUDENTS in profesor)
        assertEquals(4, alumno.size)
        assertFalse(Tabs.STUDENTS in alumno)
        assertEquals(Tabs.ACCOUNT, alumno.last())
    }

    @Test
    fun roleLabel_devuelveTextoLegible() {
        assertEquals("Administrador", AccountRules.roleLabel(Roles.ADMIN))
        assertEquals("Profesor", AccountRules.roleLabel(Roles.PROFESOR))
        assertEquals("Alumno", AccountRules.roleLabel(Roles.ALUMNO))
    }
}
