package cl.duoc.esfocar.domain

object Roles {
    const val ADMIN = "ADMIN"
    const val PROFESOR = "PROFESOR"
    const val ALUMNO = "ALUMNO"
}

object Tabs {
    const val DOCS = "docs"
    const val QUIZZES = "quizzes"
    const val STUDENTS = "students"
    const val GRADES = "grades"
    const val ACCOUNT = "account"
}

object AccountRules {
    fun canSelfRegister(role: String): Boolean = role == Roles.PROFESOR || role == Roles.ADMIN

    fun selfRegisterError(role: String): String? =
        if (canSelfRegister(role)) null
        else "Las cuentas de alumno las crea un profesor o administrador. Pídele que te cree la tuya e inicia sesión."

    fun canCreateStudents(role: String): Boolean = role == Roles.PROFESOR || role == Roles.ADMIN

    fun canCreateQuiz(role: String): Boolean = role == Roles.PROFESOR || role == Roles.ADMIN

    fun canPlayQuiz(role: String): Boolean = role == Roles.ALUMNO || role == Roles.ADMIN

    fun tabsFor(role: String): List<String> =
        if (role == Roles.PROFESOR || role == Roles.ADMIN) listOf(Tabs.DOCS, Tabs.QUIZZES, Tabs.STUDENTS, Tabs.GRADES, Tabs.ACCOUNT)
        else listOf(Tabs.DOCS, Tabs.QUIZZES, Tabs.GRADES, Tabs.ACCOUNT)

    fun roleLabel(role: String): String = when (role) {
        Roles.ADMIN -> "Administrador"
        Roles.PROFESOR -> "Profesor"
        else -> "Alumno"
    }
}
