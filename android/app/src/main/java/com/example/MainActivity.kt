package com.example

import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import design0.platform.LocalD0
import design0.platform.d0Tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppDatabase
import com.example.data.TodoRepository
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.navigation.NavController
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.example.ui.DetailExitAction
import com.example.ui.HomeScreen
import com.example.ui.TaskDetailScreen
import com.example.ui.TodoViewModel
import com.example.ui.TodoViewModelFactory
import com.example.ui.theme.MyApplicationTheme

import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.StoredAppearance
import design0.platform.D0Theme
import design0.platform.resolve
import com.example.widget.AppLaunchRequest
import com.example.widget.WidgetLaunch
import com.example.widget.WidgetRefresher
import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    // A touch dismissal can leave Compose with no focused child. Let the top window and
    // focused controls consume Escape first, then handle only a registered transient mode.
    internal var unhandledEscape: (() -> Unit)? = null

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && !event.isCanceled) {
            unhandledEscape?.let { it(); return true }
        }
        return super.onKeyUp(keyCode, event)
    }

    // 桌面小卡片发来的打开请求（切换清单 / 打开详情），消费后清空
    private var launchRequest by mutableStateOf<AppLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WidgetRefresher.start(this)
        lifecycleScope.launch(Dispatchers.IO) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                com.example.reminders.PhoneRuntime.request()
            }
        }
        if (savedInstanceState == null) launchRequest = WidgetLaunch.parse(intent)

        val database = AppDatabase.getDatabase(this)
        val repository = TodoRepository(database.todoDao(), database)
        val sharedPrefs = getSharedPreferences("todo_prefs", Context.MODE_PRIVATE)
        val factory = TodoViewModelFactory(repository, sharedPrefs, StoredAppearance.get(this))

        setContent {
            TodoApp(
                factory = factory,
                launchRequest = launchRequest,
                onLaunchRequestHandled = { launchRequest = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        WidgetLaunch.parse(intent)?.let { launchRequest = it }
    }
}

@Composable
fun TodoApp(
    factory: TodoViewModelFactory,
    navController: NavHostController = rememberNavController(),
    launchRequest: AppLaunchRequest? = null,
    showReminders: Boolean = false,
    onRemindersClosed: () -> Unit = {},
    onLaunchRequestHandled: () -> Unit = {}
) {
    val viewModel: TodoViewModel = viewModel(factory = factory)
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val mode = appearance?.mode ?: return
    val isDarkTheme = mode.preference.resolve(isSystemInDarkTheme()) != D0Theme.Light
    val context = LocalContext.current
    DisposableEffect(isDarkTheme) {
        (context as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
        )
        onDispose { }
    }

    MyApplicationTheme(mode = mode) {
        val tokens = LocalD0.current
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            LaunchedEffect(launchRequest) {
                val request = launchRequest ?: return@LaunchedEffect
                handleLaunchRequest(navController, viewModel, request)
                onLaunchRequestHandled()
            }

            if (showReminders) {
                com.example.ui.ReminderListDialog(viewModel, onRemindersClosed) { taskId ->
                    onRemindersClosed()
                    val entry = navController.currentBackStackEntry
                    if (entry?.arguments?.getInt("taskId") != taskId) {
                        navController.navigate("detail/$taskId") { popUpTo("home") }
                    }
                }
            }
            NavHost(navController = navController, startDestination = "home") {
                composable(
                    route = "home",
                    exitTransition = { fadeOut(d0Tween(tokens.motionDurationNormalExit, tokens.motionEasingExit)) },
                    popEnterTransition = { fadeIn(d0Tween(tokens.motionDurationNormal, tokens.motionEasingEnter)) },
                    popExitTransition = null
                ) { homeEntry ->
                    HomeScreen(
                        viewModel = viewModel,
                        onTaskClick = { taskId ->
                            if (navController.currentBackStackEntry == homeEntry &&
                                homeEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                            ) {
                                navController.navigate("detail/$taskId")
                            }
                        }
                    )
                }
                composable(
                    route = "detail/{taskId}",
                    arguments = listOf(navArgument("taskId") { type = NavType.IntType }),
                    enterTransition = { fadeIn(d0Tween(tokens.motionDurationNormal, tokens.motionEasingEnter)) },
                    popEnterTransition = null,
                    popExitTransition = { fadeOut(d0Tween(tokens.motionDurationNormalExit, tokens.motionEasingExit)) }
                ) { backStackEntry ->
                    val taskIdArg = backStackEntry.arguments?.getInt("taskId") ?: -1
                    val taskId = if (taskIdArg == -1) null else taskIdArg

                    TaskDetailScreen(
                        taskId = taskId,
                        viewModel = viewModel,
                        backStackEntry = backStackEntry,
                        onExitRequest = { action ->
                            performDetailExit(
                                navController = navController,
                                callerEntry = backStackEntry,
                                viewModel = viewModel,
                                action = action
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * 卡片请求：切到对应清单；带任务时回到首页后打开该任务详情（已在该详情页则不重复打开）。
 */
fun handleLaunchRequest(
    navController: NavController,
    viewModel: TodoViewModel,
    request: AppLaunchRequest
) {
    viewModel.selectList(request.listId)
    val current = navController.currentBackStackEntry
    val isDetail = current?.destination?.route == "detail/{taskId}"
    if (isDetail && request.taskId != null && current?.arguments?.getInt("taskId") == request.taskId) {
        return
    }
    if (isDetail) {
        navController.popBackStack("home", inclusive = false)
    }
    if (request.taskId != null) {
        navController.navigate("detail/${request.taskId}")
    }
}

fun performDetailExit(
    navController: NavController,
    callerEntry: NavBackStackEntry,
    viewModel: TodoViewModel,
    action: DetailExitAction
) {
    if (navController.currentBackStackEntry != callerEntry) return
    if (!callerEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return

    when (action) {
        is DetailExitAction.Save -> {
            viewModel.updateTaskDetail(action.taskId, action.title, action.content, action.isFlagged, action.reminders)
        }
        is DetailExitAction.Delete -> {
            viewModel.deleteTask(action.taskId)
        }
        DetailExitAction.Cancel -> {}
    }

    val popped = navController.popBackStack("home", inclusive = false)
    if (!popped) {
        Log.w("TodoApp", "popBackStack to home failed for entry ${callerEntry.id}")
    }
}
