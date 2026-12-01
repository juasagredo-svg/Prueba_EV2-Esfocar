package cl.duoc.esfocar.domain

object Roles {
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
    fun canSelfRegister(role: String): Boolean = role == Roles.PROFESOR

    fun selfRegisterError(role: String): String? =
        if (canSelfRegister(role)) null
        else "Las cuentas de alumno las crea un profesor. Pídele que te cree la tuya e inicia sesión."

    fun canCreateStudents(role: String): Boolean = role == Roles.PROFESOR

    fun canCreateQuiz(role: String): Boolean = role == Roles.PROFESOR

    fun canPlayQuiz(role: String): Boolean = role == Roles.ALUMNO

    fun tabsFor(role: String): List<String> =
        if (role == Roles.PROFESOR) listOf(Tabs.DOCS, Tabs.QUIZZES, Tabs.STUDENTS, Tabs.GRADES, Tabs.ACCOUNT)
        else listOf(Tabs.DOCS, Tabs.QUIZZES, Tabs.GRADES, Tabs.ACCOUNT)

    fun roleLabel(role: String): String = if (role == Roles.PROFESOR) "Profesor" else "Alumno"
}
