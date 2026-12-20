package com.example

import com.example.domain.UnitCategory

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.applets.AppletCategory
import com.example.ui.applets.AppletMeta
import com.example.ui.applets.AppletRegistry
import com.example.ui.calculators.CalculatorStandardScreen
import com.example.ui.calculators.DateAgeScreen
import com.example.ui.calculators.FuelElectricityScreen
import com.example.ui.calculators.LoanInterestScreen
import com.example.ui.calculators.PercentageDiscountScreen
import com.example.ui.calculators.TipSplitScreen
import com.example.ui.calculators.UnitConverterScreen
import com.example.ui.home.CategoryDetailScreen
import com.example.ui.home.ExploreScreen
import com.example.ui.home.FavoritesScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.home.SettingsScreen
import com.example.ui.household.GroceryRecipeScreen
import com.example.ui.household.HomeMeasureCalcScreen
import com.example.ui.islamic.DuaNamesScreen
import com.example.ui.islamic.HijriCalendarScreen
import com.example.ui.islamic.PrayerTimesScreen
import com.example.ui.islamic.QiblaScreen
import com.example.ui.islamic.TasbeehScreen
import com.example.ui.islamic.ZakatScreen
import com.example.ui.money.MoneyScreen
import com.example.ui.money.MoneyViewModel
import com.example.ui.navigation.CompassScreen
import com.example.ui.navigation.GpsSpeedScreen
import com.example.ui.navigation.ProtractorScreen
import com.example.ui.navigation.RulerScreen
import com.example.ui.navigation.SpiritLevelScreen
import com.example.ui.navigation.SunWorldClockScreen
import com.example.ui.productivity.CalendarAgendaScreen
import com.example.ui.productivity.HabitsScreen
import com.example.ui.productivity.ImportantDatesScreen
import com.example.ui.productivity.LifeRemindersScreen
import com.example.ui.productivity.NotesScreen
import com.example.ui.productivity.PomodoroScreen
import com.example.ui.productivity.ProductivityViewModel
import com.example.ui.productivity.RemindersScreen
import com.example.ui.productivity.ShoppingScreen
import com.example.ui.productivity.TodoScreen
import com.example.ui.search.GlobalSearchScreen
import com.example.ui.theme.EverydayTheme
import com.example.ui.utilities.ColorFileCodeScreen
import com.example.ui.utilities.FlashlightMagnifierScreen
import com.example.ui.utilities.PasswordRandomScreen
import com.example.ui.utilities.QrGeneratorScreen
import com.example.ui.utilities.QrScannerScreen
import com.example.ui.utilities.SpeedTestScreen
import com.example.ui.utilities.TextToolsScreen
import com.example.ui.utilities.TimersStopwatchScreen
import com.example.ui.weeklyreview.WeeklyReviewScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val homeVm: HomeViewModel = viewModel()
            val prefs by homeVm.preferences.collectAsStateWithLifecycle()

            EverydayTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor
            ) {
                EverydayRoot(homeVm)
            }
        }
    }
}

private enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("tab/home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("tab/explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    FAVORITES("tab/favorites", "Favorites", Icons.Rounded.Star, Icons.Outlined.StarOutline),
    SETTINGS("tab/settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
private fun EverydayRoot(homeVm: HomeViewModel) {
    val navController = rememberNavController()
    val prefs by homeVm.preferences.collectAsStateWithLifecycle()
    val overview by homeVm.dailyOverview.collectAsStateWithLifecycle()
    val backupStatus by homeVm.backupStatus.collectAsStateWithLifecycle()
    val backupInProgress by homeVm.backupInProgress.collectAsStateWithLifecycle()
    val backupError by homeVm.backupError.collectAsStateWithLifecycle()

    val productivityVm: ProductivityViewModel = viewModel()
    val moneyVm: MoneyViewModel = viewModel()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TopTab.HOME.route
    val isTopLevel = TopTab.entries.any { it.route == currentRoute }

    fun openApplet(applet: AppletMeta) {
        homeVm.recordRecent(applet.id)
        // Screens that support a focus filter are routed with an explicit (empty) focus argument.
        val route = AppletRegistry.routeWithFocus(applet.route, null)
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun openCategory(cat: AppletCategory) {
        navController.navigate("category/${cat.id}")
    }

    fun openSearch() {
        navController.navigate("search") { launchSingleTop = true }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel && !useRail) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 10.dp,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 0.8.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TopTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(24.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                navController.navigate(tab.route) {
                                                    popUpTo(TopTab.HOME.route) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        val indicatorColor by animateColorAsState(
                                            targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent,
                                            label = "navIndicator"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(indicatorColor)
                                                .padding(horizontal = 14.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(TopTab.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    NavHost(
                        navController = navController,
                        startDestination = TopTab.HOME.route,
                        enterTransition = {
                            val targetRoute = targetState.destination.route.orEmpty()
                            if (TopTab.entries.any { it.route == targetRoute }) {
                                fadeIn(animationSpec = tween(180))
                            } else {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(240)
                                ) + fadeIn(animationSpec = tween(200))
                            }
                        },
                        exitTransition = {
                            val targetRoute = targetState.destination.route.orEmpty()
                            if (TopTab.entries.any { it.route == targetRoute }) {
                                fadeOut(animationSpec = tween(150))
                            } else {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(220),
                                    targetOffset = { it / 4 }
                                ) + fadeOut(animationSpec = tween(180))
                            }
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(220),
                                initialOffset = { it / 4 }
                            ) + fadeIn(animationSpec = tween(200))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(240)
                            ) + fadeOut(animationSpec = tween(180))
                        }
                    ) {
                        // Top-level tabs
                        composable(TopTab.HOME.route) {
                            HomeScreen(
                                prefs = prefs,
                                overview = overview,
                                onOpenApplet = ::openApplet,
                                onOpenCategory = ::openCategory,
                                onOpenSearch = ::openSearch
                            )
                        }
                        composable(TopTab.EXPLORE.route) {
                            ExploreScreen(
                                prefs = prefs,
                                onOpenApplet = ::openApplet,
                                onToggleFavorite = homeVm::toggleFavorite,
                                onOpenSearch = ::openSearch
                            )
                        }
                        composable(TopTab.FAVORITES.route) {
                            FavoritesScreen(
                                prefs = prefs,
                                onOpenApplet = ::openApplet,
                                onToggleFavorite = homeVm::toggleFavorite,
                                onOpenSearch = ::openSearch
                            )
                        }
                        composable(TopTab.SETTINGS.route) {
                            SettingsScreen(
                                prefs = prefs,
                                viewModel = homeVm,
                                backupStatus = backupStatus,
                                backupInProgress = backupInProgress,
                                backupError = backupError
                            )
                        }

                        // Global search across saved data and tools
                        composable("search") {
                            GlobalSearchScreen(
                                onBack = { navController.popBackStack() },
                                onOpenRoute = { route ->
                                    navController.navigate(route) { launchSingleTop = true }
                                }
                            )
                        }

                        // Category detail
                        composable(
                            route = "category/{catId}",
                            arguments = listOf(navArgument("catId") { type = NavType.StringType })
                        ) { entry ->
                            val catId = entry.arguments?.getString("catId")
                            val cat = AppletCategory.entries.firstOrNull { it.id == catId } ?: AppletCategory.PRODUCTIVITY
                            CategoryDetailScreen(
                                category = cat,
                                prefs = prefs,
                                onBack = { navController.popBackStack() },
                                onOpenApplet = ::openApplet,
                                onToggleFavorite = homeVm::toggleFavorite
                            )
                        }

                        // A. Productivity
                        composable(
                            route = "applet/todo?focus={focus}",
                            arguments = listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            TodoScreen(
                                productivityVm,
                                "todo" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("todo") },
                                initialQuery = entry.arguments?.getString("focus")
                            ) { navController.popBackStack() }
                        }
                        composable(
                            route = "applet/notes?focus={focus}",
                            arguments = listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            NotesScreen(
                                productivityVm,
                                "notes" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("notes") },
                                initialQuery = entry.arguments?.getString("focus")
                            ) { navController.popBackStack() }
                        }
                        composable(
                            route = "applet/shopping?focus={focus}",
                            arguments = listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            ShoppingScreen(
                                productivityVm,
                                prefs.currencySymbol,
                                "shopping" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("shopping") },
                                initialQuery = entry.arguments?.getString("focus")
                            ) { navController.popBackStack() }
                        }
                        composable(
                            route = "applet/reminders?focus={focus}",
                            arguments = listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            RemindersScreen(
                                productivityVm,
                                "reminders" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("reminders") },
                                initialQuery = entry.arguments?.getString("focus")
                            ) { navController.popBackStack() }
                        }
                        composable(
                            route = "applet/important_dates?focus={focus}",
                            arguments = listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            ImportantDatesScreen(
                                productivityVm,
                                "important_dates" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("important_dates") },
                                initialQuery = entry.arguments?.getString("focus")
                            ) { navController.popBackStack() }
                        }
                        composable("applet/calendar_agenda") {
                            CalendarAgendaScreen(productivityVm, "calendar_agenda" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calendar_agenda") }) { navController.popBackStack() }
                        }
                        composable("applet/habits") {
                            HabitsScreen(productivityVm, "habits" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("habits") }) { navController.popBackStack() }
                        }
                        composable("applet/pomodoro") {
                            PomodoroScreen(productivityVm, "pomodoro" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("pomodoro") }) { navController.popBackStack() }
                        }
                        composable("applet/weekly_review") {
                            WeeklyReviewScreen(
                                isFavorite = "weekly_review" in prefs.favoriteAppletIds,
                                onToggleFavorite = { homeVm.toggleFavorite("weekly_review") },
                                onOpenRoute = { route -> navController.navigate(route) { launchSingleTop = true } },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // B. Calculators & Converters
                        composable("applet/calc_standard") {
                            CalculatorStandardScreen("calc_standard" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calc_standard") }) { navController.popBackStack() }
                        }
                        composable("applet/calc_percentage") {
                            PercentageDiscountScreen(prefs.currencySymbol, "calc_percentage" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calc_percentage") }) { navController.popBackStack() }
                        }
                        composable("applet/calc_tip") {
                            TipSplitScreen(prefs.currencySymbol, "calc_tip" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calc_tip") }) { navController.popBackStack() }
                        }
                        composable("applet/calc_date_age") {
                            DateAgeScreen("calc_date_age" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calc_date_age") }) { navController.popBackStack() }
                        }
                        composable("applet/calc_finance") {
                            LoanInterestScreen(prefs.currencySymbol, "calc_finance" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calc_finance") }) { navController.popBackStack() }
                        }
                        composable("applet/unit_converter") {
                            UnitConverterScreen("unit_converter" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("unit_converter") }) { navController.popBackStack() }
                        }
                        composable("applet/calc_energy") {
                            FuelElectricityScreen(prefs.currencySymbol, "calc_energy" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("calc_energy") }) { navController.popBackStack() }
                        }

                        // C. Money & Finance
                        composable("applet/expense_tracker") {
                            MoneyScreen(moneyVm, prefs.currencySymbol, "expense_tracker" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("expense_tracker") }) { navController.popBackStack() }
                        }

                        // D. Navigation & Measurement
                        composable("applet/compass") {
                            CompassScreen("compass" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("compass") }) { navController.popBackStack() }
                        }
                        composable("applet/spirit_level") {
                            SpiritLevelScreen("spirit_level" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("spirit_level") }) { navController.popBackStack() }
                        }
                        composable("applet/ruler") {
                            RulerScreen(prefs.rulerScaleFactor, "ruler" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("ruler") }) { navController.popBackStack() }
                        }
                        composable("applet/protractor") {
                            ProtractorScreen("protractor" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("protractor") }) { navController.popBackStack() }
                        }
                        composable("applet/gps_speed") {
                            GpsSpeedScreen("gps_speed" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("gps_speed") }) { navController.popBackStack() }
                        }
                        composable("applet/sun_world_clock") {
                            SunWorldClockScreen(prefs.worldClockZoneIds, "sun_world_clock" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("sun_world_clock") }) { navController.popBackStack() }
                        }

                        // E. Islamic Utilities
                        composable("applet/prayer_times") {
                            PrayerTimesScreen(prefs, "prayer_times" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("prayer_times") }) { navController.popBackStack() }
                        }
                        composable("applet/qibla") {
                            QiblaScreen(prefs, "qibla" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("qibla") }) { navController.popBackStack() }
                        }
                        composable("applet/hijri_calendar") {
                            HijriCalendarScreen("hijri_calendar" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("hijri_calendar") }) { navController.popBackStack() }
                        }
                        composable("applet/tasbeeh") {
                            TasbeehScreen(prefs, "tasbeeh" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("tasbeeh") }) { navController.popBackStack() }
                        }
                        composable("applet/dua_names") {
                            DuaNamesScreen("dua_names" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("dua_names") }) { navController.popBackStack() }
                        }
                        composable("applet/zakat") {
                            ZakatScreen(prefs.currencySymbol, "zakat" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("zakat") }) { navController.popBackStack() }
                        }

                        // F. General Everyday Utilities
                        composable("applet/qr_scanner") {
                            QrScannerScreen("qr_scanner" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("qr_scanner") }) { navController.popBackStack() }
                        }
                        composable("applet/qr_generator") {
                            QrGeneratorScreen("qr_generator" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("qr_generator") }) { navController.popBackStack() }
                        }
                        composable("applet/password_random") {
                            PasswordRandomScreen("password_random" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("password_random") }) { navController.popBackStack() }
                        }
                        composable("applet/timers_stopwatch") {
                            TimersStopwatchScreen("timers_stopwatch" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("timers_stopwatch") }) { navController.popBackStack() }
                        }
                        composable("applet/flashlight_magnifier") {
                            FlashlightMagnifierScreen("flashlight_magnifier" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("flashlight_magnifier") }) { navController.popBackStack() }
                        }
                        composable("applet/text_tools") {
                            TextToolsScreen("text_tools" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("text_tools") }) { navController.popBackStack() }
                        }
                        composable("applet/color_file_code") {
                            ColorFileCodeScreen("color_file_code" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("color_file_code") }) { navController.popBackStack() }
                        }
                        composable("applet/speed_test") {
                            SpeedTestScreen("speed_test" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("speed_test") }) { navController.popBackStack() }
                        }

                        // G. Small Household Utilities
                        composable("applet/home_measure_calc") {
                            HomeMeasureCalcScreen("home_measure_calc" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("home_measure_calc") }) { navController.popBackStack() }
                        }
                        composable("applet/grocery_recipe_calc") {
                            GroceryRecipeScreen(prefs.currencySymbol, "grocery_recipe_calc" in prefs.favoriteAppletIds, { homeVm.toggleFavorite("grocery_recipe_calc") }) { navController.popBackStack() }
                        }

                        // Alternate entry points retain their own favorite and open the relevant mode.
                        composable("applet/calc_energy/appliance") {
                            FuelElectricityScreen(prefs.currencySymbol, "household_appliance" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("household_appliance") }, initialTab = 1) { navController.popBackStack() }
                        }
                        composable("applet/unit_converter/kitchen") {
                            UnitConverterScreen("household_temp_units" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("household_temp_units") }, initialCategory = UnitCategory.COOKING) { navController.popBackStack() }
                        }
                        composable("applet/zakat/money") {
                            ZakatScreen(prefs.currencySymbol, "zakat_money" in prefs.favoriteAppletIds,
                                { homeVm.toggleFavorite("zakat_money") }) { navController.popBackStack() }
                        }

                        // H. Simple Personal Reminders
                        composable(
                            route = "applet/life_reminders/{tab}",
                            arguments = listOf(navArgument("tab") { type = NavType.StringType })
                        ) { entry ->
                            val tabKey = entry.arguments?.getString("tab") ?: "MEDICATION"
                            LifeRemindersScreen(
                                initialTabKey = tabKey,
                                vm = productivityVm,
                                favoriteAppletIds = prefs.favoriteAppletIds,
                                onToggleFavorite = homeVm::toggleFavorite,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
