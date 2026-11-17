package tech.yasintake23.jarvis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import tech.yasintake23.jarvis.ui.screens.AccessibilityScreen
import tech.yasintake23.jarvis.ui.screens.AgentConfigScreen
import tech.yasintake23.jarvis.ui.screens.DashboardScreen
import tech.yasintake23.jarvis.ui.screens.LogsScreen
import tech.yasintake23.jarvis.ui.screens.MemoryManagerScreen
import tech.yasintake23.jarvis.ui.screens.ModelManagerScreen
import tech.yasintake23.jarvis.ui.screens.PerformanceMonitorScreen
import tech.yasintake23.jarvis.ui.screens.TaskMonitorScreen
import tech.yasintake23.jarvis.ui.screens.VoiceSettingsScreen
import tech.yasintake23.jarvis.ui.theme.DarkBackground
import tech.yasintake23.jarvis.ui.theme.DarkBorder
import tech.yasintake23.jarvis.ui.theme.DarkSurface
import tech.yasintake23.jarvis.ui.theme.JarvisCyan
import tech.yasintake23.jarvis.ui.theme.JarvisTheme
import tech.yasintake23.jarvis.ui.theme.TextPrimary
import tech.yasintake23.jarvis.ui.theme.TextSecondary

sealed class NavItem(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavItem("dashboard", "Dashboard", Icons.Default.Dashboard)
    object Models : NavItem("model_manager", "Models", Icons.Default.Memory)
    object Monitor : NavItem("task_monitor", "Monitor", Icons.Default.Analytics)
    object Memory : NavItem("memory_manager", "Memory", Icons.Default.Psychology)
    object Config : NavItem("agent_config", "Agents", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as JarvisApp

        setContent {
            JarvisTheme {
                val navController = rememberNavController()
                JarvisMainScaffold(app = app, navController = navController)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisMainScaffold(
    app: JarvisApp,
    navController: NavHostController
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"

    val bottomNavItems = listOf(
        NavItem.Dashboard,
        NavItem.Models,
        NavItem.Monitor,
        NavItem.Memory,
        NavItem.Config
    )

    val isTopLevelDestination = currentRoute in bottomNavItems.map { it.route }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentRoute) {
                            "dashboard" -> "JARVIS // HOME"
                            "model_manager" -> "MODEL MANAGER"
                            "agent_config" -> "AGENT CONFIG"
                            "task_monitor" -> "TASK MONITOR"
                            "memory_manager" -> "MEMORY SUBSYSTEM"
                            "voice_settings" -> "VOICE SETTINGS"
                            "accessibility" -> "ACCESSIBILITY"
                            "performance" -> "PERFORMANCE"
                            "logs" -> "SYSTEM LOGS"
                            else -> "JARVIS"
                        },
                        color = JarvisCyan,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                },
                navigationIcon = {
                    if (!isTopLevelDestination) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = JarvisCyan)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = DarkSurface,
                tonalElevation = 0.dp
            ) {
                bottomNavItems.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != item.route) {
                                navController.navigate(item.route) {
                                    popUpTo("dashboard") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = if (selected) JarvisCyan else TextSecondary
                            )
                        },
                        label = {
                            Text(
                                text = item.title,
                                color = if (selected) JarvisCyan else TextSecondary,
                                fontSize = 10.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color(0xFF003840)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreen(
                    orchestrator = app.orchestrator,
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
            composable("model_manager") {
                ModelManagerScreen(
                    modelImporter = app.safModelImporter,
                    sessionManager = app.modelSessionManager,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("agent_config") {
                AgentConfigScreen(
                    sessionManager = app.modelSessionManager,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("task_monitor") {
                TaskMonitorScreen(
                    orchestrator = app.orchestrator,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("memory_manager") {
                MemoryManagerScreen(
                    memoryRepository = app.memoryRepository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("voice_settings") {
                VoiceSettingsScreen(
                    voiceEngine = app.voiceAssistantEngine,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("accessibility") {
                AccessibilityScreen(
                    accessibilityEngine = app.accessibilityEngine,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("performance") {
                PerformanceMonitorScreen(
                    sessionManager = app.modelSessionManager,
                    orchestrator = app.orchestrator,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("logs") {
                LogsScreen(
                    orchestrator = app.orchestrator,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
