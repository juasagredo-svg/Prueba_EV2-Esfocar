package cl.duoc.esfocar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoTest {
    @Test
    fun newSalt_generaValoresDistintos() {
        val a = Crypto.newSalt()
        val b = Crypto.newSalt()
        assertTrue(a.isNotBlank())
        assertNotEquals(a, b)
    }

    @Test
    fun hash_esDeterministaYDependeDelSalt() {
        val h1 = Crypto.hash("abc123", "sal1")
        assertEquals(64, h1.length)
        assertEquals(h1, Crypto.hash("abc123", "sal1"))
        assertNotEquals(h1, Crypto.hash("abc123", "sal2"))
        assertNotEquals(h1, Crypto.hash("abc124", "sal1"))
    }

    @Test
    fun verify_aceptaSoloLaContrasenaCorrecta() {
        val h = Crypto.hash("abc123", "sal1")
        assertTrue(Crypto.verify("abc123", "sal1", h))
        assertFalse(Crypto.verify("otra123", "sal1", h))
        assertFalse(Crypto.verify("abc123", "sal2", h))
    }
}
