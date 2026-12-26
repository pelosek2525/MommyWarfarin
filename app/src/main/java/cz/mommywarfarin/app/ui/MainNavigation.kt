package cz.mommywarfarin.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cz.mommywarfarin.app.ui.screens.CoachScreen
import cz.mommywarfarin.app.ui.screens.EmergencyCardScreen
import cz.mommywarfarin.app.ui.screens.FoodCatalogScreen
import cz.mommywarfarin.app.ui.screens.HomeScreen
import cz.mommywarfarin.app.ui.screens.MealAnalyzerScreen
import cz.mommywarfarin.app.ui.screens.MoreScreen
import cz.mommywarfarin.app.ui.screens.SettingsScreen
import cz.mommywarfarin.app.ui.screens.SymptomsScreen
import cz.mommywarfarin.app.ui.screens.TrendsScreen
import cz.mommywarfarin.app.ui.theme.AppColors

private object Routes {
    const val HOME = "home"
    const val TRENDS = "trends"
    const val COACH = "coach"
    const val MORE = "more"
    const val ANALYZER = "analyzer"
    const val EMERGENCY = "emergency"
    const val SYMPTOMS = "symptoms"
    const val CATALOG = "catalog"
    const val SETTINGS = "settings"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainNavigation(
    viewModel: MainViewModel,
    uiState: AppUiState
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    val tabs = listOf(
        BottomTab(Routes.HOME, "Dnes", Icons.Filled.Home),
        BottomTab(Routes.TRENDS, "Trendy", Icons.Filled.Assessment),
        BottomTab(Routes.COACH, "AI Kouč", Icons.Filled.Chat),
        BottomTab(Routes.MORE, "Více", Icons.Filled.Menu)
    )

    val showBottomBar = currentRoute in tabs.map { it.route }

    Scaffold(
        containerColor = AppColors.Background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(28.dp)
                                )
                            },
                            label = {
                                Text(tab.label, style = MaterialTheme.typography.labelMedium)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AppColors.Primary,
                                selectedTextColor = AppColors.Primary,
                                indicatorColor = AppColors.PrimarySoft,
                                unselectedIconColor = AppColors.OnSurfaceMuted,
                                unselectedTextColor = AppColors.OnSurfaceMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    uiState = uiState,
                    onToggleWarfarin = { viewModel.toggleTodayWarfarin() },
                    onOpenCameraAnalyzer = {
                        viewModel.clearAnalyzer()
                        navController.navigate(Routes.ANALYZER)
                    },
                    onOpenTextAnalyzer = {
                        viewModel.clearAnalyzer()
                        navController.navigate(Routes.ANALYZER)
                    },
                    onOpenCatalog = { navController.navigate(Routes.CATALOG) },
                    onDeleteMeal = { viewModel.deleteMeal(it) }
                )
            }
            composable(Routes.TRENDS) {
                TrendsScreen(
                    uiState = uiState,
                    dailyTotalsProvider = { days -> viewModel.buildDailyTotals(days) },
                    onAddInr = { value, day, nextDay, note ->
                        viewModel.addInrRecord(value, day, nextDay, note)
                    },
                    onDeleteInr = { viewModel.deleteInrRecord(it) },
                    onSharePdf = { days -> viewModel.shareDoctorPdf(context, days) },
                    buildShareText = { days -> viewModel.buildShareText(days) }
                )
            }
            composable(Routes.COACH) {
                CoachScreen(
                    uiState = uiState,
                    onAskCoach = { viewModel.askCoach(it) },
                    onClearHistory = { viewModel.clearCoachHistory() },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.MORE) {
                MoreScreen(
                    onOpenEmergencyCard = { navController.navigate(Routes.EMERGENCY) },
                    onOpenSymptoms = { navController.navigate(Routes.SYMPTOMS) },
                    onOpenCatalog = { navController.navigate(Routes.CATALOG) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.ANALYZER) {
                MealAnalyzerScreen(
                    analyzerState = uiState.analyzer,
                    hasApiKey = uiState.settings.hasApiKey(),
                    onAnalyzePhoto = { uri, desc -> viewModel.analyzePhoto(uri, desc) },
                    onAnalyzeText = { desc -> viewModel.analyzeText(desc) },
                    onSaveMeal = { res, mealType, mult, path ->
                        viewModel.saveAnalyzedMeal(res, mealType, mult, path)
                    },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EMERGENCY) {
                EmergencyCardScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SYMPTOMS) {
                SymptomsScreen(
                    uiState = uiState,
                    onAddSymptom = { type, sev, note -> viewModel.addSymptom(type, sev, note) },
                    onDeleteSymptom = { viewModel.deleteSymptom(it) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.CATALOG) {
                FoodCatalogScreen(
                    onLogCatalogItem = { item, mealType -> viewModel.logCatalogItem(item, mealType) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    onSaveSettings = { viewModel.saveSettings(it) },
                    onTestConnection = { key, model -> viewModel.testGeminiConnection(key, model) },
                    onBack = {
                        viewModel.clearConnectionTestStatus()
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
