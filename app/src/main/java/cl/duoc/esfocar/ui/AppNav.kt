package cl.duoc.esfocar.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.esfocar.data.Session
import cl.duoc.esfocar.domain.AccountRules
import cl.duoc.esfocar.domain.Tabs

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val UPLOAD = "upload"
    const val QUIZZES = "quizzes"
    const val QUIZ_PLAY = "quiz/{id}"
    const val QUESTION_NEW = "question/{quizId}"
    const val STUDENTS = "students"
    const val GRADES = "grades"
    const val ACCOUNT = "account"

    fun play(id: Long) = "quiz/$id"
    fun question(id: Long) = "question/$id"

    fun forTab(key: String) = when (key) {
        Tabs.DOCS -> UPLOAD
        Tabs.QUIZZES -> QUIZZES
        Tabs.STUDENTS -> STUDENTS
        Tabs.GRADES -> GRADES
        else -> ACCOUNT
    }

    fun tabOf(route: String?): String? = when (route) {
        UPLOAD -> Tabs.DOCS
        QUIZZES, QUIZ_PLAY, QUESTION_NEW -> Tabs.QUIZZES
        STUDENTS -> Tabs.STUDENTS
        GRADES -> Tabs.GRADES
        ACCOUNT -> Tabs.ACCOUNT
        else -> null
    }
}

private data class TabItem(val label: String, val icon: ImageVector)

private val tabItems = mapOf(
    Tabs.DOCS to TabItem("Documentos", Icons.Default.Home),
    Tabs.QUIZZES to TabItem("Trivias", Icons.Default.Edit),
    Tabs.STUDENTS to TabItem("Alumnos", Icons.Default.Person),
    Tabs.GRADES to TabItem("Notas", Icons.Default.Star),
    Tabs.ACCOUNT to TabItem("Cuenta", Icons.Default.AccountCircle)
)

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val authVm: AuthViewModel = viewModel()
    val docsVm: DocumentsViewModel = viewModel()
    val quizVm: QuizViewModel = viewModel()
    val studentsVm: StudentsViewModel = viewModel()
    val gradesVm: GradesViewModel = viewModel()

    val userId by Session.userId.collectAsStateWithLifecycle()
    val role by Session.role.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val start = remember { if (Session.userId.value != null) Routes.UPLOAD else Routes.REGISTER }

    val tabKeys = AccountRules.tabsFor(role)
    val selected = Routes.tabOf(route)
    val showBar = userId != null && selected != null

    LaunchedEffect(userId) {
        val current = nav.currentDestination?.route
        if (userId != null && (current == Routes.LOGIN || current == Routes.REGISTER)) {
            nav.navigate(Routes.UPLOAD) { popUpTo(0) { inclusive = true } }
        } else if (userId == null && current != Routes.LOGIN && current != Routes.REGISTER) {
            nav.navigate(Routes.REGISTER) { popUpTo(0) { inclusive = true } }
        }
    }

    val msg by Snack.message.collectAsStateWithLifecycle()
    LaunchedEffect(msg) {
        msg?.let { snackbar.showSnackbar(it); Snack.clear() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            AnimatedVisibility(
                visible = showBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    tabKeys.forEach { key ->
                        val item = tabItems.getValue(key)
                        NavigationBarItem(
                            selected = selected == key,
                            onClick = {
                                nav.navigate(Routes.forTab(key)) {
                                    popUpTo(Routes.UPLOAD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondary,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondary,
                                unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                                unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = start,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() + slideInHorizontally { it / 10 } },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() }
        ) {
            composable(Routes.REGISTER) {
                RegisterScreen(
                    vm = authVm,
                    onBack = { nav.navigate(Routes.LOGIN) { popUpTo(Routes.REGISTER) { inclusive = true } } }
                )
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    vm = authVm,
                    onRegister = { nav.navigate(Routes.REGISTER) { popUpTo(Routes.LOGIN) { inclusive = true } } }
                )
            }
            composable(Routes.UPLOAD) { UploadScreen(docsVm) { } }
            composable(Routes.QUIZZES) {
                QuizListScreen(
                    quizVm,
                    onPlay = { nav.navigate(Routes.play(it)) },
                    onAddQuestion = { nav.navigate(Routes.question(it)) }
                )
            }
            composable(Routes.QUIZ_PLAY, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                QuizPlayScreen(it.arguments!!.getLong("id"), quizVm) { nav.popBackStack() }
            }
            composable(Routes.QUESTION_NEW, arguments = listOf(navArgument("quizId") { type = NavType.LongType })) {
                QuestionFormScreen(it.arguments!!.getLong("quizId"), quizVm) { nav.popBackStack() }
            }
            composable(Routes.STUDENTS) { StudentsScreen(studentsVm) }
            composable(Routes.GRADES) { GradesScreen(gradesVm) }
            composable(Routes.ACCOUNT) { AccountScreen(authVm) }
        }
    }
}
