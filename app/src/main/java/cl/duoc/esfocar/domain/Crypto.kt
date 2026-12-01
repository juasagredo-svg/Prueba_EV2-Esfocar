package cl.duoc.esfocar.domain

import java.security.MessageDigest
import java.util.UUID

object Crypto {
    fun newSalt(): String = UUID.randomUUID().toString()

    fun hash(password: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + password).toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun verify(password: String, salt: String, expectedHash: String): Boolean =
        MessageDigest.isEqual(hash(password, salt).toByteArray(), expectedHash.toByteArray())
}
