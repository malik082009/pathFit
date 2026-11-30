package com.grittech.pathfit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.data.LocaleHelper
import com.grittech.pathfit.data.SettingsStore
import com.grittech.pathfit.notify.LaunchActions
import com.grittech.pathfit.ui.AppViewModel
import com.grittech.pathfit.ui.screens.ExerciseScreen
import com.grittech.pathfit.ui.screens.HelpScreen
import com.grittech.pathfit.ui.screens.HistoryScreen
import com.grittech.pathfit.ui.screens.PaywallScreen
import com.grittech.pathfit.ui.screens.SettingsScreen
import com.grittech.pathfit.ui.screens.SleepScreen
import com.grittech.pathfit.ui.theme.resolveDark
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.grittech.pathfit.ui.NavCommand
import com.grittech.pathfit.ui.Routes
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.screens.AboutScreen
import com.grittech.pathfit.ui.screens.ActivityScreen
import com.grittech.pathfit.ui.screens.BiometricsScreen
import com.grittech.pathfit.ui.screens.BuildMealScreen
import com.grittech.pathfit.ui.screens.DietScreen
import com.grittech.pathfit.ui.screens.DishPickerScreen
import com.grittech.pathfit.ui.screens.HabitsLadderScreen
import com.grittech.pathfit.ui.screens.HomeScreen
import com.grittech.pathfit.ui.screens.IngredientScreen
import com.grittech.pathfit.ui.screens.PaceScreen
import com.grittech.pathfit.ui.screens.PreviewScreen
import com.grittech.pathfit.ui.screens.QuickLogScreen
import com.grittech.pathfit.ui.screens.RecipeScreen
import com.grittech.pathfit.ui.screens.SignInScreen
import com.grittech.pathfit.ui.screens.SplashScreen
import com.grittech.pathfit.ui.screens.WeightScreen
import com.grittech.pathfit.ui.screens.StaplesScreen
import com.grittech.pathfit.ui.screens.StatsScreen
import com.grittech.pathfit.ui.theme.FitPathTheme

class MainActivity : ComponentActivity() {
    private val appViewModel: AppViewModel by viewModels()

    /** Applies the language chosen in Settings to every string and layout direction. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        appViewModel.handleLaunchAction(intent.getStringExtra(LaunchActions.EXTRA))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            appViewModel.handleLaunchAction(intent?.getStringExtra(LaunchActions.EXTRA))
        }
        setContent {
            val settings by SettingsStore.get(this@MainActivity).flow.collectAsStateWithLifecycle()
            val dark = resolveDark(settings.themeMode)
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            FitPathTheme(settings.themeMode) {
                val vm = rememberFitViewModel()
                val nav = rememberNavController()
                // After a restart the stack is cleared and a mid-flow step is the only entry,
                // so Back must navigate to the previous step instead of popping nothing.
                val stepBack: (String) -> Unit = { previous ->
                    if (nav.previousBackStackEntry != null) {
                        nav.popBackStack()
                    } else {
                        nav.navigate(previous) { popUpTo(nav.graph.id) { inclusive = true } }
                    }
                }
                LaunchedEffect(vm) {
                    vm.nav.collect { command ->
                        when (command) {
                            is NavCommand.To -> nav.navigate(command.route) {
                                launchSingleTop = true
                                if (command.clear) {
                                    popUpTo(nav.graph.id) { inclusive = true }
                                }
                            }
                        }
                    }
                }
                NavHost(navController = nav, startDestination = Routes.Splash) {
                    composable(Routes.Splash) { SplashScreen() }
                    composable(Routes.SignIn) { SignInScreen() }
                    composable(Routes.About) { AboutScreen(onNext = { nav.navigate(Routes.Biometrics) }) }
                    composable(Routes.Biometrics) {
                        BiometricsScreen(
                            onNext = { nav.navigate(Routes.Activity) },
                            onBack = { stepBack(Routes.About) },
                        )
                    }
                    composable(Routes.Activity) {
                        ActivityScreen(
                            onNext = { nav.navigate(Routes.Weight) },
                            onBack = { stepBack(Routes.Biometrics) },
                        )
                    }
                    composable(Routes.Weight) {
                        WeightScreen(
                            onNext = { nav.navigate(Routes.Pace) },
                            onBack = { stepBack(Routes.Activity) },
                        )
                    }
                    composable(Routes.Pace) {
                        PaceScreen(
                            onNext = { nav.navigate(Routes.Diet) },
                            onBack = { stepBack(Routes.Weight) },
                        )
                    }
                    composable(Routes.Diet) { DietScreen(onBack = { stepBack(Routes.Pace) }) }
                    composable(Routes.Preview) { PreviewScreen(onBack = { stepBack(Routes.Diet) }) }
                    composable(Routes.Staples) { StaplesScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.BuildMeal) { BuildMealScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Dishes) { DishPickerScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Ingredients) { IngredientScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Recipe) { RecipeScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Home) {
                        HomeScreen(
                            onOpenStaples = { nav.navigate(Routes.Staples) },
                            onOpenQuickLog = { slot -> vm.openQuickLog(slot) },
                            onOpenStats = { vm.openStats() },
                            onOpenHabits = { vm.openHabits() },
                            onOpenBuildMeal = { nav.navigate(Routes.BuildMeal) },
                        )
                    }
                    composable(Routes.QuickLog) {
                        QuickLogScreen(
                            onBack = { nav.popBackStack() },
                            onBuildMeal = { nav.navigate(Routes.BuildMeal) },
                        )
                    }
                    composable(Routes.Stats) { StatsScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Settings) { SettingsScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Exercise) { ExerciseScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Sleep) { SleepScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.History) { HistoryScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Help) { HelpScreen(onBack = { nav.popBackStack() }) }
                    composable(Routes.Paywall) {
                        PaywallScreen(
                            // Once the trial has ended the paywall is the only way forward, so Back only works when there is a screen behind it.
                            onClose = { if (nav.previousBackStackEntry != null) nav.popBackStack() },
                            onContinue = { vm.useDashboard() },
                        )
                    }
                    composable(Routes.Habits) {
                        HabitsLadderScreen(
                            onBack = { nav.popBackStack() },
                            onLogMeal = {
                                nav.popBackStack()
                                vm.openQuickLog(vm.state.value.selectedSlot.ifBlank { "lunch" })
                            },
                        )
                    }
                }
            }
        }
    }
}
