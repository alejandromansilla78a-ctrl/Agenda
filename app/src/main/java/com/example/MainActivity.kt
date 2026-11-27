package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.AgendaRepository
import com.example.data.WidgetDataCache
import com.example.model.AgendaTask
import com.example.model.ScheduleBlock
import com.example.model.Subject
import com.example.model.UiState
import com.example.ui.AgendaViewModel
import com.example.ui.components.AccountWidgetsDialog
import com.example.ui.components.ScheduleEditorDialog
import com.example.ui.components.SubjectEditorDialog
import com.example.ui.components.TaskEditorDialog
import com.example.ui.screens.CalendarTasksScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AgendaPlusTheme
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            AgendaPlusTheme {
                AppContent()
            }
        }
    }
}

enum class AgendaTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.nav_today, Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
    SCHEDULE(R.string.nav_schedule, Icons.Rounded.Schedule, Icons.Outlined.Schedule, "nav_schedule"),
    CALENDAR(R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    SUBJECTS(R.string.nav_subjects, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_subjects")
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AgendaAppShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgendaAppShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AgendaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AgendaViewModel(
                    repository = AgendaRepository(db),
                    currentUserId = currentUserId,
                    onSchedulesSynced = { WidgetDataCache.saveSchedules(app, it) },
                    onTasksSynced = { WidgetDataCache.saveTasks(app, it) }
                )
            }
        }
    )

    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val schedulesState by viewModel.schedulesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val subjects = (subjectsState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableStateOf(AgendaTab.TODAY) }
    var selectedScheduleDay by remember { mutableIntStateOf(DateUtils.todayIsoDayOfWeek()) }
    var selectedCalendarDate by remember { mutableStateOf<String?>(null) }

    var showAccountDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var showSubjectDialog by remember { mutableStateOf(false) }

    var editingSchedule by remember { mutableStateOf<ScheduleBlock?>(null) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    var editingTask by remember { mutableStateOf<AgendaTask?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != AgendaTab.TODAY) {
        selectedTab = AgendaTab.TODAY
    }

    if (showSubjectDialog) {
        SubjectEditorDialog(
            initial = editingSubject,
            onDismiss = { showSubjectDialog = false },
            onSave = { subject ->
                viewModel.saveSubject(subject) { showSubjectDialog = false }
            }
        )
    }

    if (showScheduleDialog) {
        ScheduleEditorDialog(
            initial = editingSchedule,
            defaultDayOfWeek = selectedScheduleDay,
            subjects = subjects,
            onDismiss = { showScheduleDialog = false },
            onSave = { block ->
                viewModel.saveScheduleBlock(block) { showScheduleDialog = false }
            }
        )
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initial = editingTask,
            defaultDueDate = selectedCalendarDate ?: DateUtils.todayIsoDate(),
            subjects = subjects,
            onDismiss = { showTaskDialog = false },
            onSave = { task ->
                viewModel.saveTask(task) { showTaskDialog = false }
            }
        )
    }

    if (showAccountDialog) {
        AccountWidgetsDialog(
            displayName = userDisplayName,
            email = userEmail,
            onDismiss = { showAccountDialog = false },
            onSignOut = {
                showAccountDialog = false
                signOut(context, credentialManager, scope)
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = VoidBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VoidBlack,
                        titleContentColor = Color.White
                    ),
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = stringResource(R.string.cd_account_menu),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AgendaTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = CrimsonGlow,
                                    indicatorColor = CrimsonPrimary,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            AgendaTab.TODAY, AgendaTab.CALENDAR -> {
                                editingTask = null
                                showTaskDialog = true
                            }
                            AgendaTab.SCHEDULE -> {
                                editingSchedule = null
                                showScheduleDialog = true
                            }
                            AgendaTab.SUBJECTS -> {
                                editingSubject = null
                                showSubjectDialog = true
                            }
                        }
                    },
                    containerColor = CrimsonPrimary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("main_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_item)
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        AgendaTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = CrimsonGlow,
                                    indicatorColor = CrimsonSoft,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AgendaTab.TODAY -> TodayScreen(
                                    studentName = userDisplayName,
                                    schedulesState = schedulesState,
                                    tasksState = tasksState,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onAddClassClick = {
                                        editingSchedule = null
                                        showScheduleDialog = true
                                    },
                                    onAddTaskClick = {
                                        editingTask = null
                                        showTaskDialog = true
                                    },
                                    onSeeAllSchedule = { selectedTab = AgendaTab.SCHEDULE },
                                    onSeeAllTasks = { selectedTab = AgendaTab.CALENDAR }
                                )
                                AgendaTab.SCHEDULE -> ScheduleScreen(
                                    selectedDay = selectedScheduleDay,
                                    onSelectDay = { selectedScheduleDay = it },
                                    schedulesState = schedulesState,
                                    onEditBlock = {
                                        editingSchedule = it
                                        showScheduleDialog = true
                                    },
                                    onDeleteBlock = { viewModel.deleteScheduleBlock(it.id) },
                                    onAddClassClick = {
                                        editingSchedule = null
                                        showScheduleDialog = true
                                    }
                                )
                                AgendaTab.CALENDAR -> CalendarTasksScreen(
                                    selectedDateIso = selectedCalendarDate,
                                    onSelectDateIso = { selectedCalendarDate = it },
                                    tasksState = tasksState,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onEditTask = {
                                        editingTask = it
                                        showTaskDialog = true
                                    },
                                    onDeleteTask = { viewModel.deleteTask(it.id) },
                                    onAddTaskClick = {
                                        editingTask = null
                                        showTaskDialog = true
                                    }
                                )
                                AgendaTab.SUBJECTS -> SubjectsScreen(
                                    subjectsState = subjectsState,
                                    schedulesState = schedulesState,
                                    tasksState = tasksState,
                                    onEditSubject = {
                                        editingSubject = it
                                        showSubjectDialog = true
                                    },
                                    onDeleteSubject = { viewModel.deleteSubject(it.id) },
                                    onAddSubjectClick = {
                                        editingSubject = null
                                        showSubjectDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
