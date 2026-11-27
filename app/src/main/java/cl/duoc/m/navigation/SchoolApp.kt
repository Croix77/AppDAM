package cl.duoc.m.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import cl.duoc.m.model.Role
import cl.duoc.m.mvvm.viewmodel.MpazViewModel
import cl.duoc.m.ui.HomeScreen
import cl.duoc.m.ui.SubjectUnitsScreen
import cl.duoc.m.ui.components.*
import cl.duoc.m.ui.screens.*
import cl.duoc.m.ui.theme.MPAZPRO_GrupoTheme
import cl.duoc.m.viewmodel.SchoolViewModel

private fun iconFor(label: String): ImageVector = when (label) {
    "Inicio", "Cursos", "Gestión" -> Icons.Filled.Home
    "Trabajos" -> Icons.Filled.List
    "Curso" -> Icons.Filled.MenuBook
    "Unidades" -> Icons.Filled.Edit
    "Historial" -> Icons.Filled.History
    "Perfil" -> Icons.Filled.Person
    else -> Icons.Filled.School
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolApp(columns: Int, vm: SchoolViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    val context = LocalContext.current
    val factory = remember(context) { MpazViewModel.factory(context) }
    val mpaz: MpazViewModel = viewModel(factory = factory)
    val m by mpaz.state.collectAsState()

    MPAZPRO_GrupoTheme(largeText = s.largeText) {
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(s.message) {
            s.message?.let {
                snackbar.showSnackbar(it)
                vm.dismissMessage()
            }
        }
        LaunchedEffect(m.message) {
            m.message?.let {
                snackbar.showSnackbar(it)
                mpaz.clearMessage()
            }
        }
        LaunchedEffect(m.permissionMessage) {
            m.permissionMessage?.let {
                snackbar.showSnackbar(it)
                mpaz.clearPermissionMessage()
            }
        }

        key(s.user?.id) {
            val nav = rememberNavController()
            val entry by nav.currentBackStackEntryAsState()
            val route = entry?.destination?.route
            val user = s.user
            val tabs = user?.let { mpaz.tabsFor(it.role) }.orEmpty()

            Scaffold(
                topBar = {
                    if (user != null) {
                        var menu by remember { mutableStateOf(false) }
                        TopAppBar(
                            title = {
                                Text(
                                    if (route != null && route != "home") "Explora" else "Explora Marcela Paz",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            navigationIcon = {
                                if (route != null && route != "home") {
                                    FilledTonalButton(
                                        onClick = { nav.popBackStack() },
                                        enabled = !s.busy,
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .heightIn(min = 48.dp)
                                            .semantics { contentDescription = "Volver a la pantalla anterior" },
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Text("←")
                                        Spacer(Modifier.width(6.dp))
                                        Text("Volver")
                                    }
                                }
                            },
                            actions = {
                                Box {
                                    TextButton(onClick = { menu = true }, enabled = !s.busy) { Text("Más") }
                                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Recursos externos") },
                                            onClick = {
                                                menu = false
                                                nav.navigate("resources") { launchSingleTop = true }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Trabajos en la nube") },
                                            onClick = {
                                                menu = false
                                                nav.navigate("remote-works") { launchSingleTop = true }
                                            }
                                        )
                                    }
                                }
                                if (route != "profile") {
                                    TextButton(onClick = vm::toggleText, enabled = !s.busy) {
                                        Text(if (s.largeText) "A−" else "A+")
                                    }
                                    TextButton(onClick = vm::logout, enabled = !s.busy) { Text("Salir") }
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (user != null) {
                        NavigationBar {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = route == tab.route,
                                    onClick = {
                                        val target = if (tab.route == "course" && s.selectedCourse.isBlank()) "home" else tab.route
                                        nav.navigate(target) {
                                            launchSingleTop = true
                                            popUpTo("home") { saveState = true }
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(iconFor(tab.label), contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (user == null) {
                        LoginScreen(s, vm::login, vm::toggleText)
                    } else {
                        NavHost(
                            nav,
                            "home",
                            Modifier.weight(1f),
                            enterTransition = { fadeIn(tween(220)) },
                            exitTransition = { fadeOut(tween(180)) },
                            popEnterTransition = { fadeIn(tween(220)) },
                            popExitTransition = { fadeOut(tween(180)) }
                        ) {
                            composable("home") {
                                if (user.role == Role.ESTUDIANTE) {
                                    HomeScreen(
                                        user,
                                        s.lessons,
                                        columns,
                                        { vm.selectLesson(it); nav.navigate("lesson") },
                                        { vm.selectSubject(it); nav.navigate("subject") },
                                        s.lessonProgress,
                                        s.busy,
                                        { nav.navigate("profile") },
                                        s.largeText,
                                        { nav.navigate("works") }
                                    )
                                } else {
                                    StaffHome(
                                        s,
                                        { vm.selectStudent(it); nav.navigate("student") },
                                        { vm.selectLesson(it); nav.navigate("editor") },
                                        { vm.newLesson(); nav.navigate("editor") },
                                        { vm.loadAudit(); nav.navigate("audit") },
                                        { vm.selectCourse(it); nav.navigate("course") }
                                    )
                                }
                            }
                            composable("course") {
                                if (user.role == Role.DOCENTE) CourseScreen(
                                    s,
                                    { vm.selectStudent(it); nav.navigate("student") },
                                    { vm.selectWork(it); nav.navigate("work") },
                                    { vm.newWork(); nav.navigate("work/new") }
                                )
                            }
                            composable("works") {
                                if (user.role == Role.ESTUDIANTE) WorkListScreen(s) { vm.selectWork(it); nav.navigate("work") }
                            }
                            composable("work/new") {
                                if (user.role == Role.DOCENTE) WorkEditor(s, vm) {
                                    nav.navigate("work") { popUpTo("work/new") { inclusive = true } }
                                }
                            }
                            composable("work") {
                                if (user.role in listOf(Role.DOCENTE, Role.ESTUDIANTE)) WorkDetailScreen(s, vm) {
                                    vm.selectWorkStudent(it); nav.navigate("work/review")
                                }
                            }
                            composable("work/review") { if (user.role == Role.DOCENTE) WorkReviewScreen(s, vm) }
                            composable("profile") {
                                AccountProfileScreen(s, vm::toggleText, vm::logout, { nav.popBackStack("home", inclusive = false) })
                            }
                            composable("subject") {
                                if (user.role == Role.ESTUDIANTE) {
                                    SubjectUnitsScreen(s.selectedSubject, s.lessons, s.lessonProgress, s.busy) {
                                        vm.selectLesson(it); nav.navigate("lesson")
                                    }
                                }
                            }
                            composable("lesson") {
                                if (user.role == Role.ESTUDIANTE) s.lesson?.let {
                                    LessonScreen(
                                        s,
                                        { nav.navigate("practice") },
                                        { vm.startTest(); nav.navigate("test") },
                                        { vm.showTestResult(); nav.navigate("test") }
                                    )
                                }
                            }
                            composable("practice") {
                                if (user.role == Role.ESTUDIANTE) PracticeScreen(s, vm::answerPractice, vm::submitActivity, { nav.popBackStack() })
                            }
                            composable("test") {
                                if (user.role == Role.ESTUDIANTE) TestScreen(s, vm::choose, vm::submitTest, { nav.popBackStack() }, vm::startTest)
                            }
                            composable("student") {
                                if (user.role == Role.DOCENTE) StudentManagement(
                                    s,
                                    vm,
                                    { student, lesson -> vm.loadReport(student, lesson); nav.navigate("report") },
                                    { nav.navigate("photo") }
                                )
                            }
                            composable("report") { if (user.role == Role.DOCENTE) ReportScreen(s, vm, vm::exportReport) }
                            composable("editor") { if (user.role == Role.UTP) LessonEditor(s, vm) }
                            composable("audit") {
                                if (user.role == Role.UTP) Page("Historial UTP", "Últimos 100 cambios locales") {
                                    s.audit.forEach { Text("${it.date} · ${it.actor}\n${it.action}") }
                                }
                            }
                            composable("photo") { if (user.role == Role.DOCENTE) PhotoScreen(s, vm, mpaz) }
                            composable("resources") { ExternalPostsScreen(m, mpaz::onEvent) }
                            composable("remote-works") { RemoteWorksScreen(m, mpaz::onEvent) }
                        }
                    }
                }
            }
        }
    }
}
