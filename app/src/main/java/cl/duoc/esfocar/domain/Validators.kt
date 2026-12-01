package cl.duoc.esfocar.domain

object Validators {
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun name(v: String): String? = if (v.trim().length < 3) "Mínimo 3 caracteres" else null

    fun email(v: String): String? = if (!emailRegex.matches(v.trim())) "Correo no válido" else null

    fun password(v: String): String? = when {
        v.length < 6 -> "Mínimo 6 caracteres"
        v.none { it.isLetter() } -> "Debe incluir una letra"
        v.none { it.isDigit() } -> "Debe incluir un número"
        else -> null
    }

    fun confirm(p: String, c: String): String? = if (p != c) "Las contraseñas no coinciden" else null

    fun title(v: String): String? = when {
        v.trim().length < 3 -> "Mínimo 3 caracteres"
        v.trim().length > 60 -> "Máximo 60 caracteres"
        else -> null
    }

    fun required(v: String, label: String): String? =
        if (v.trim().isEmpty()) "$label es obligatoria" else null
}
