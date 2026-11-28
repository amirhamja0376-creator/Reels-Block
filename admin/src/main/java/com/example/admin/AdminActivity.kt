package com.example.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.admin.ui.screens.AdminAuthScreen
import com.example.admin.ui.screens.AdminDashboardScreen
import com.example.admin.ui.screens.AdminSplashScreen
import com.example.admin.ui.theme.ReelsBlockAdminTheme
import com.example.admin.ui.viewmodel.AdminSessionViewModel

object AdminRoutes {
    const val SPLASH = "admin_splash"
    const val AUTH = "admin_auth"
    const val DASHBOARD = "admin_dashboard"
}

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val viewModel: AdminSessionViewModel = viewModel()
            ReelsBlockAdminTheme {
                AdminNavHost(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AdminNavHost(viewModel: AdminSessionViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route
    var splashDone by remember { mutableStateOf(false) }

    LaunchedEffect(
        splashDone,
        uiState.isAuthInitialized,
        uiState.isAuthenticated,
        uiState.isVerifiedAdmin
    ) {
        if (splashDone && uiState.isAuthInitialized && currentRoute == AdminRoutes.SPLASH) {
            val target = if (uiState.isAuthenticated && uiState.isVerifiedAdmin) {
                AdminRoutes.DASHBOARD
            } else {
                AdminRoutes.AUTH
            }
            navController.navigate(target) {
                popUpTo(AdminRoutes.SPLASH) { inclusive = true }
            }
        }
    }

    LaunchedEffect(
        uiState.isAuthInitialized,
        uiState.isAuthenticated,
        uiState.isVerifiedAdmin,
        currentRoute
    ) {
        if (!uiState.isAuthInitialized || currentRoute == null || currentRoute == AdminRoutes.SPLASH) {
            return@LaunchedEffect
        }
        val canAccessAdmin = uiState.isAuthenticated && uiState.isVerifiedAdmin
        if (!canAccessAdmin && currentRoute != AdminRoutes.AUTH) {
            navController.navigate(AdminRoutes.AUTH) {
                popUpTo(0) { inclusive = true }
            }
        } else if (canAccessAdmin && currentRoute == AdminRoutes.AUTH) {
            navController.navigate(AdminRoutes.DASHBOARD) {
                popUpTo(AdminRoutes.AUTH) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AdminRoutes.SPLASH,
        enterTransition = { fadeIn(tween(240)) },
        exitTransition = { fadeOut(tween(200)) }
    ) {
        composable(AdminRoutes.SPLASH) {
            AdminSplashScreen(onFinished = { splashDone = true })
        }

        composable(AdminRoutes.AUTH) {
            AdminAuthScreen(
                uiState = uiState,
                onGoogleSignIn = viewModel::signInWithGoogle,
                onEmailLogin = viewModel::signInWithEmail,
                onForgotPassword = viewModel::sendPasswordReset,
                onRefreshClaim = viewModel::refreshAdminClaim,
                onSignOut = viewModel::signOut
            )
        }

        composable(AdminRoutes.DASHBOARD) {
            if (uiState.isAuthenticated && uiState.isVerifiedAdmin) {
                AdminDashboardScreen(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}
