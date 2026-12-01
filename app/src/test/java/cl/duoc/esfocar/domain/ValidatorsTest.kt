package cl.duoc.esfocar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {
    @Test
    fun name_exigeMinimoTresCaracteres() {
        assertNotNull(Validators.name("Al"))
        assertNotNull(Validators.name("  a "))
        assertNull(Validators.name("Ana"))
    }

    @Test
    fun email_aceptaSoloCorreosValidos() {
        assertNull(Validators.email("profe@esfocar.cl"))
        assertNotNull(Validators.email("profe"))
        assertNotNull(Validators.email("profe@esfocar"))
    }

    @Test
    fun password_exigeLargoLetraYNumero() {
        assertEquals("Mínimo 6 caracteres", Validators.password("ab1"))
        assertEquals("Debe incluir un número", Validators.password("abcdef"))
        assertEquals("Debe incluir una letra", Validators.password("123456"))
        assertNull(Validators.password("abc123"))
    }

    @Test
    fun confirm_comparaAmbasContrasenas() {
        assertNull(Validators.confirm("abc123", "abc123"))
        assertEquals("Las contraseñas no coinciden", Validators.confirm("abc123", "abc124"))
    }

    @Test
    fun title_entreTresYSesentaCaracteres() {
        assertNotNull(Validators.title("ab"))
        assertNotNull(Validators.title("a".repeat(61)))
        assertNull(Validators.title("Normativa básica"))
    }

    @Test
    fun required_rechazaTextoVacio() {
        assertEquals("La pregunta es obligatoria", Validators.required("   ", "La pregunta"))
        assertNull(Validators.required("algo", "La pregunta"))
    }
}
