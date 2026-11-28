package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EducationalFeedScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudyModeScreen
import com.example.ui.screens.SupportedAppsScreen
import com.example.ui.screens.WebsiteBlockerScreen
import com.example.ui.theme.ReelsBlockTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CloudSessionViewModel
import com.example.ui.viewmodel.ReelsBlockViewModel

object Routes {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val DASHBOARD = "dashboard"
    const val PROFILE = "profile"
    const val EDU_FEED = "edu_feed"
    const val WEBSITE_BLOCKER = "website_blocker"
    const val SETTINGS = "settings"
    const val STUDY_MODE = "study_mode"
    const val SUPPORTED_APPS = "supported_apps"
    const val PERMISSIONS = "permissions"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ReelsBlockViewModel = viewModel()
            val cloudViewModel: CloudSessionViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val isDarkEffective = when (uiState.preferences.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDarkEffective) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkEffective) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDarkEffective) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
                cloudViewModel.refreshDeviceUsageAndSync()
            }

            ReelsBlockTheme(themeMode = uiState.preferences.themeMode) {
                ReelsBlockNavHost(
                    viewModel = viewModel,
                    cloudViewModel = cloudViewModel
                )
            }
        }
    }
}

@Composable
private fun ReelsBlockNavHost(
    viewModel: ReelsBlockViewModel,
    cloudViewModel: CloudSessionViewModel
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by cloudViewModel.uiState.collectAsStateWithLifecycle()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route
    var splashAnimationDone by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStatus()
    }

    val requestNotificationsIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !uiState.permissionStatus.notificationsGranted
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(
        splashAnimationDone,
        cloudState.isAuthInitialized,
        cloudState.isAuthenticated
    ) {
        if (splashAnimationDone && cloudState.isAuthInitialized && currentRoute == Routes.SPLASH) {
            val target = if (cloudState.isAuthenticated) Routes.DASHBOARD else Routes.AUTH
            navController.navigate(target) {
                popUpTo(Routes.SPLASH) { inclusive = true }
            }
        }
    }

    LaunchedEffect(
        cloudState.isAuthInitialized,
        cloudState.isAuthenticated,
        currentRoute
    ) {
        if (!cloudState.isAuthInitialized || currentRoute == null || currentRoute == Routes.SPLASH) {
            return@LaunchedEffect
        }
        if (!cloudState.isAuthenticated && currentRoute != Routes.AUTH) {
            navController.navigate(Routes.AUTH) {
                popUpTo(0) { inclusive = true }
            }
        } else if (cloudState.isAuthenticated && currentRoute == Routes.AUTH) {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(Routes.AUTH) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        enterTransition = {
            slideInHorizontally(initialOffsetX = { it / 6 }, animationSpec = tween(240)) +
                fadeIn(animationSpec = tween(240))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(200))
        },
        popExitTransition = {
            slideOutHorizontally(targetOffsetX = { it / 6 }, animationSpec = tween(220)) +
                fadeOut(animationSpec = tween(220))
        }
    ) {
        composable(
            route = Routes.SPLASH,
            exitTransition = { fadeOut(animationSpec = tween(400)) }
        ) {
            SplashScreen(
                onFinished = { splashAnimationDone = true }
            )
        }

        composable(route = Routes.AUTH) {
            AuthScreen(
                uiState = cloudState,
                onGoogleSignIn = cloudViewModel::signInWithGoogle,
                onEmailLogin = cloudViewModel::signInWithEmail,
                onEmailRegister = cloudViewModel::registerWithEmail,
                onForgotPassword = cloudViewModel::sendPasswordReset,
                onToggleRememberLogin = cloudViewModel::setRememberLogin
            )
        }

        composable(route = Routes.DASHBOARD) {
            DashboardScreen(
                uiState = uiState,
                cloudState = cloudState,
                onToggleProtection = { enabled ->
                    if (enabled) requestNotificationsIfNeeded()
                    viewModel.toggleProtection(enabled)
                },
                onToggleStudyMode = viewModel::setStudyModeEnabled,
                onOpenStudyMode = { navController.navigate(Routes.STUDY_MODE) },
                onPreviewMotivational = viewModel::openInterruptionPreview,
                onLogStudyMinutes = viewModel::logStudyFocusSession,
                onDismissSetupPrompt = viewModel::dismissServiceSetupPrompt,
                onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                onOpenUsageAccessSettings = viewModel::openUsageAccessSettings,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenSupportedApps = { navController.navigate(Routes.SUPPORTED_APPS) },
                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                onToggleNotifications = { enabled ->
                    if (enabled) requestNotificationsIfNeeded()
                    viewModel.setNotificationsEnabled(enabled)
                },
                onCycleTheme = {
                    val next = when (uiState.preferences.themeMode) {
                        ThemeMode.DARK -> ThemeMode.LIGHT
                        ThemeMode.LIGHT -> ThemeMode.SYSTEM
                        ThemeMode.SYSTEM -> ThemeMode.DARK
                    }
                    viewModel.setThemeMode(next)
                },
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onOpenEduFeed = { navController.navigate(Routes.EDU_FEED) },
                onOpenWebsiteBlocker = { navController.navigate(Routes.WEBSITE_BLOCKER) },
                onSaveStudySchedule = cloudViewModel::savePersonalStudySchedule
            )
        }

        composable(route = Routes.PROFILE) {
            ProfileScreen(
                uiState = cloudState,
                onBack = { navController.popBackStack() },
                onSaveProfile = cloudViewModel::updateUserProfile,
                onSignOut = cloudViewModel::signOut
            )
        }

        composable(route = Routes.EDU_FEED) {
            EducationalFeedScreen(
                uiState = cloudState,
                onBack = { navController.popBackStack() },
                onToggleLike = cloudViewModel::toggleVideoLike,
                onToggleSave = cloudViewModel::toggleVideoSave
            )
        }

        composable(route = Routes.WEBSITE_BLOCKER) {
            WebsiteBlockerScreen(
                uiState = cloudState,
                onBack = { navController.popBackStack() },
                onToggleVpn = { enabled ->
                    if (enabled) requestNotificationsIfNeeded()
                    cloudViewModel.setVpnActive(enabled)
                }
            )
        }

        composable(route = Routes.SETTINGS) {
            SettingsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onToggleProtection = { enabled ->
                    if (enabled) requestNotificationsIfNeeded()
                    viewModel.toggleProtection(enabled)
                },
                onToggleStrictMode = viewModel::setStrictMode,
                onOpenStudyMode = { navController.navigate(Routes.STUDY_MODE) },
                onOpenSupportedApps = { navController.navigate(Routes.SUPPORTED_APPS) },
                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                onToggleNotifications = { enabled ->
                    if (enabled) requestNotificationsIfNeeded()
                    viewModel.setNotificationsEnabled(enabled)
                },
                onToggleOngoingNotification = viewModel::setOngoingStatusNotification,
                onToggleBlockAlertNotification = viewModel::setBlockAlertNotification,
                onSelectThemeMode = viewModel::setThemeMode,
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) }
            )
        }

        composable(route = Routes.STUDY_MODE) {
            StudyModeScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onToggleStudyMode = viewModel::setStudyModeEnabled,
                onToggleInterruptionScreen = viewModel::setInterruptionScreenEnabled,
                onToggleEducationalCategory = viewModel::toggleEducationalCategory,
                onSelectAllCategories = viewModel::selectAllEducationalCategories,
                onPreviewMotivationalScreen = viewModel::openInterruptionPreview
            )
        }

        composable(route = Routes.SUPPORTED_APPS) {
            SupportedAppsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onToggleApp = viewModel::toggleSupportedApp
            )
        }

        composable(route = Routes.PERMISSIONS) {
            PermissionsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                onOpenUsageAccessSettings = viewModel::openUsageAccessSettings,
                onOpenNotificationSettings = viewModel::openNotificationSettings,
                onOpenBatterySettings = viewModel::openBatterySettings,
                onRefreshPermissions = viewModel::refreshSystemStatus
            )
        }

        composable(route = Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        composable(route = Routes.PRIVACY) {
            PrivacyPolicyScreen(
                totalBlockedCount = uiState.totalBlockedCount,
                onBack = { navController.popBackStack() },
                onClearHistory = viewModel::clearBlockHistory
            )
        }
    }
}
