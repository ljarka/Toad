package com.github.ljarka.toad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.github.ljarka.toad.data.supabase.AuthSessionState
import com.github.ljarka.toad.ui.auth.AuthViewModel
import com.github.ljarka.toad.ui.auth.LoginScreen
import com.github.ljarka.toad.ui.auth.ProfileScreen
import com.github.ljarka.toad.ui.auth.ProfileViewModel
import com.github.ljarka.toad.ui.auth.RegisterScreen
import com.github.ljarka.toad.ui.feed.FeedScreen
import com.github.ljarka.toad.ui.feed.HomeScreen
import com.github.ljarka.toad.ui.map.MapScreen
import com.github.ljarka.toad.ui.photo.PhotoUploadScreen
import com.github.ljarka.toad.ui.species.SpeciesDetailScreen
import com.github.ljarka.toad.ui.species.SpeciesListScreen
import com.github.ljarka.toad.ui.theme.ToadTheme
import com.github.ljarka.toad.ui.trip.TripDetailScreen
import com.github.ljarka.toad.ui.trip.TripHistoryDetailScreen
import com.github.ljarka.toad.ui.trip.TripListScreen
import com.github.ljarka.toad.ui.trip.TripScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ToadTheme {
                ToadRoot()
            }
        }
    }
}

@Composable
private fun ToadRoot(
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val sessionState by authViewModel.sessionState.collectAsState()
    // Browse-first (ADR-0008): always open the app graph at "home"; login is a regular route
    // opened from the top bar or by requireLogin(...) when a guest triggers a write action.
    AppNavGraph(sessionState = sessionState, authViewModel = authViewModel)
}

@Composable
private fun AppNavGraph(
    sessionState: AuthSessionState,
    authViewModel: AuthViewModel,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isAuthenticated = sessionState is AuthSessionState.Authenticated

    val showBottomBar = currentRoute == "home" || currentRoute == "map" || currentRoute == "speciesList"

    fun requireLogin(route: String) {
        if (isAuthenticated) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        } else {
            navController.navigate("login?returnRoute=$route") {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Dom") },
                        label = { Text("Dom") },
                        selected = currentRoute == "home",
                        onClick = {
                            navController.navigate("home") {
                                popUpTo("home") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Place, contentDescription = "Mapa") },
                        label = { Text("Mapa") },
                        selected = currentRoute == "map",
                        onClick = {
                            navController.navigate("map") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.List, contentDescription = "Grzyby") },
                        label = { Text("Grzyby") },
                        selected = currentRoute == "speciesList",
                        onClick = {
                            navController.navigate("speciesList") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("home") {
                FeedScreen(
                    isAuthenticated = isAuthenticated,
                    currentUserId = (sessionState as? AuthSessionState.Authenticated)?.userId,
                    onSignIn = {
                        navController.navigate("login?returnRoute=home") {
                            launchSingleTop = true
                        }
                    },
                    onOpenProfile = { requireLogin("profile") },
                    onNavigateToSpeciesDetail = { speciesId ->
                        navController.navigate("speciesDetail/$speciesId")
                    },
                    onAddPhoto = { requireLogin("photoUpload") },
                )
            }
            composable(
                route = "login?returnRoute={returnRoute}",
                arguments = listOf(
                    navArgument("returnRoute") { defaultValue = "home" },
                ),
            ) { backStackEntry ->
                val returnRoute = backStackEntry.arguments?.getString("returnRoute") ?: "home"
                val loginState by authViewModel.loginState.collectAsState()
                // After successful sign-in, return to the action that triggered login.
                LaunchedEffect(sessionState) {
                    if (sessionState is AuthSessionState.Authenticated) {
                        navController.navigate(returnRoute) {
                            popUpTo("home")
                            launchSingleTop = true
                        }
                    }
                }
                LoginScreen(
                    state = loginState,
                    onEmailChange = authViewModel::onLoginEmailChange,
                    onPasswordChange = authViewModel::onLoginPasswordChange,
                    onSignInClick = authViewModel::signIn,
                    onNavigateToRegister = {
                        navController.navigate("register?returnRoute=$returnRoute") {
                            launchSingleTop = true
                        }
                    },
                    onSnackbarShown = authViewModel::onLoginSnackbarShown,
                )
            }
            composable(
                route = "register?returnRoute={returnRoute}",
                arguments = listOf(
                    navArgument("returnRoute") { defaultValue = "home" },
                ),
            ) { backStackEntry ->
                val returnRoute = backStackEntry.arguments?.getString("returnRoute") ?: "home"
                val registerState by authViewModel.registerState.collectAsState()
                // Sign-up without e-mail confirmation signs the user in immediately.
                LaunchedEffect(sessionState) {
                    if (sessionState is AuthSessionState.Authenticated) {
                        navController.navigate(returnRoute) {
                            popUpTo("home")
                            launchSingleTop = true
                        }
                    }
                }
                RegisterScreen(
                    state = registerState,
                    onUsernameChange = authViewModel::onRegisterUsernameChange,
                    onEmailChange = authViewModel::onRegisterEmailChange,
                    onPasswordChange = authViewModel::onRegisterPasswordChange,
                    onRegisterClick = authViewModel::register,
                    onNavigateToLogin = {
                        navController.popBackStack()
                    },
                    onSnackbarShown = authViewModel::onRegisterSnackbarShown,
                )
            }
            composable("map") {
                MapScreen(
                    onStartTrip = { requireLogin("trip") },
                )
            }
            composable("trip") {
                LaunchedEffect(sessionState) {
                    if (sessionState !is AuthSessionState.Authenticated) {
                        navController.popBackStack("home", inclusive = false)
                    }
                }
                TripScreen(
                    onTripEnded = { tripId ->
                        navController.navigate("tripDetail/$tripId") {
                            popUpTo("home")
                            launchSingleTop = true
                        }
                    },
                    onBack = { navController.popBackStack() },
                    onAddPhoto = { tripId ->
                        navController.navigate("photoUpload?tripId=$tripId") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("tripDetail/{tripId}") {
                TripDetailScreen(
                    onBack = { navController.popBackStack("home", inclusive = false) },
                )
            }
            composable(
                route = "photoUpload?tripId={tripId}",
                arguments = listOf(
                    navArgument("tripId") { defaultValue = "" },
                ),
            ) {
                LaunchedEffect(sessionState) {
                    if (sessionState !is AuthSessionState.Authenticated) {
                        navController.popBackStack("home", inclusive = false)
                    }
                }
                PhotoUploadScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable("profile") {
                // Sign-out (or session expiry) returns to the feed, never to the login screen.
                LaunchedEffect(sessionState) {
                    if (sessionState !is AuthSessionState.Authenticated) {
                        navController.popBackStack("home", inclusive = false)
                    }
                }
                val profileViewModel: ProfileViewModel = hiltViewModel()
                val profile by profileViewModel.profile.collectAsState()
                ProfileScreen(
                    profile = profile,
                    onSignOutClick = profileViewModel::signOut,
                    onBackClick = { navController.popBackStack() },
                    onViewTrips = { navController.navigate("tripList") { launchSingleTop = true } },
                )
            }
            composable("tripList") {
                LaunchedEffect(sessionState) {
                    if (sessionState !is AuthSessionState.Authenticated) {
                        navController.popBackStack("home", inclusive = false)
                    }
                }
                TripListScreen(
                    onBack = { navController.popBackStack() },
                    onTripClick = { tripId ->
                        navController.navigate("historyTripDetail/$tripId") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("historyTripDetail/{tripId}") {
                TripHistoryDetailScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable("speciesList") {
                SpeciesListScreen(
                    onNavigateToDetail = { speciesId ->
                        navController.navigate("speciesDetail/$speciesId")
                    },
                )
            }
            composable("speciesDetail/{speciesId}") { backStackEntry ->
                val speciesId = backStackEntry.arguments?.getString("speciesId")?.toIntOrNull()
                if (speciesId != null) {
                    SpeciesDetailScreen(
                        speciesId = speciesId,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
