package com.reelguard

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reelguard.billing.BillingRepository
import com.reelguard.data.datastore.Settings
import com.reelguard.data.datastore.SettingsRepository
import com.reelguard.data.datastore.ThemeMode
import com.reelguard.ui.common.FloatingNavBar
import com.reelguard.ui.common.NavItem
import com.reelguard.ui.common.NavKind
import com.reelguard.ui.dashboard.DashboardScreen
import com.reelguard.ui.debug.DebugScreen
import com.reelguard.ui.guide.AccessibilityGuideActivity
import com.reelguard.ui.health.HealthScreen
import com.reelguard.ui.history.HistoryScreen
import com.reelguard.ui.onboarding.OnboardingScreen
import com.reelguard.ui.permission.MissingPermissionScreen
import com.reelguard.ui.pro.ProScreen
import com.reelguard.ui.settings.SettingsScreen
import com.reelguard.ui.theme.ReelGuardTheme
import com.reelguard.work.isServiceEnabled
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel
    @Inject
    constructor(settings: SettingsRepository) : ViewModel() {
        val settings: StateFlow<Settings?> = settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    }

object Routes {
    const val ONBOARDING = "onboarding"
    const val TODAY = "today"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val HEALTH = "health"
    const val DEBUG = "debug"
    const val PRO = "pro"
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var billing: BillingRepository

    companion object {
        const val EXTRA_OPEN_PRO = "open_pro"
    }

    override fun onResume() {
        super.onResume()
        billing.refresh()
        // The user is back in the app, so the floating setup guide has nothing left to point at.
        AccessibilityGuideActivity.dismiss()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Set by the "limit reached" notification. Not repeated when the screen is rebuilt, for example on rotation.
        val openPro = savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_PRO, false)
        setContent {
            val vm: MainViewModel = hiltViewModel()
            val s by vm.settings.collectAsStateWithLifecycle()
            val mode = s?.theme ?: ThemeMode.SYSTEM
            val dark =
                when (mode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            // System bar icons follow the app theme (which the user can set differently from the phone's).
            DisposableEffect(dark) {
                val style =
                    if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            ReelGuardTheme(mode) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    s?.let { AppNav(startOnboarding = !it.onboardingDone, openPro = openPro) }
                }
            }
        }
    }
}

@Composable
fun AppNav(
    startOnboarding: Boolean,
    openPro: Boolean = false,
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination
    val items =
        listOf(
            NavItem(Routes.TODAY, stringResource(R.string.nav_today), NavKind.TODAY),
            NavItem(Routes.HISTORY, stringResource(R.string.nav_history), NavKind.HISTORY),
            NavItem(Routes.SETTINGS, stringResource(R.string.nav_settings), NavKind.SETTINGS),
        )
    val selected = items.firstOrNull { item -> current?.hierarchy?.any { it.route == item.route } == true }?.route
    var offerPro by rememberSaveable { mutableStateOf(openPro) }
    val context = LocalContext.current
    // Opening a set-up app with the service off goes to the permission screen; it also appears if the service stopped meanwhile.
    var serviceWasOn by rememberSaveable { mutableStateOf(isServiceEnabled(context)) }
    var askPermission by rememberSaveable { mutableStateOf(!startOnboarding && !serviceWasOn) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val on = isServiceEnabled(context)
        if (on) askPermission = false
        if (!on && serviceWasOn && !startOnboarding) askPermission = true
        serviceWasOn = on
    }
    Box(Modifier.fillMaxSize()) {
        NavHost(
            nav,
            startDestination = if (startOnboarding) Routes.ONBOARDING else Routes.TODAY,
            modifier = Modifier.statusBarsPadding(),
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onDone = {
                        nav.navigate(Routes.TODAY) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                        offerPro = true
                    },
                )
            }
            composable(Routes.TODAY) {
                DashboardScreen(
                    onOpenHealth = { nav.navigate(Routes.HEALTH) },
                    onOpenPro = { nav.navigate(Routes.PRO) },
                    onFixService = { askPermission = true },
                )
            }
            composable(Routes.HISTORY) { HistoryScreen() }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onOpenHealth = { nav.navigate(Routes.HEALTH) },
                    onOpenDebug = { nav.navigate(Routes.DEBUG) },
                    onOpenPro = { nav.navigate(Routes.PRO) },
                )
            }
            composable(Routes.HEALTH) { HealthScreen() }
            composable(Routes.PRO) { ProScreen(onClose = { nav.popBackStack() }) }
            composable(Routes.DEBUG) { DebugScreen() }
        }
        // Offered once after setup, or from the notification, with a plain "Not now". It has to wait until setup is saved:
        // that changes the start destination, which rebuilds the graph and would drop a screen opened before it.
        LaunchedEffect(offerPro, startOnboarding) {
            if (offerPro && !startOnboarding) {
                offerPro = false
                nav.navigate(Routes.PRO)
            }
        }
        if (selected != null) {
            FloatingNavBar(
                items = items,
                selectedRoute = selected,
                onSelect = { route ->
                    nav.navigate(route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp),
            )
        }
        if (askPermission) MissingPermissionScreen(onClose = { askPermission = false })
    }
}
