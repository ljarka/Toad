package com.github.ljarka.toad

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.github.ljarka.toad.data.supabase.AuthSessionState
import com.github.ljarka.toad.ui.ambience.ForestAmbienceScreen
import com.github.ljarka.toad.ui.auth.AuthViewModel
import com.github.ljarka.toad.ui.auth.LoginScreen
import com.github.ljarka.toad.ui.auth.ProfileScreen
import com.github.ljarka.toad.ui.auth.ProfileViewModel
import com.github.ljarka.toad.ui.auth.RegisterScreen
import com.github.ljarka.toad.ui.feed.FeedScreen
import com.github.ljarka.toad.ui.map.MapScreen
import com.github.ljarka.toad.ui.photo.PhotoUploadScreen
import com.github.ljarka.toad.ui.species.SpeciesDetailScreen
import com.github.ljarka.toad.ui.species.SpeciesListScreen
import com.github.ljarka.toad.ui.theme.ToadColors
import com.github.ljarka.toad.ui.theme.ToadTheme
import com.github.ljarka.toad.ui.trip.TripDetailScreen
import com.github.ljarka.toad.ui.trip.TripHistoryDetailScreen
import com.github.ljarka.toad.ui.trip.TripListScreen
import com.github.ljarka.toad.ui.trip.TripPlanScreen
import com.github.ljarka.toad.ui.trip.TripScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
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

    val rootHazeState = rememberHazeState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ToadColors.ForestCanvas),
    ) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = rootHazeState),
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
                    onOpenForestAmbience = { sceneId ->
                        navController.navigate("ambience?sceneId=$sceneId") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = "ambience?sceneId={sceneId}",
                arguments = listOf(
                    navArgument("sceneId") { defaultValue = "" },
                ),
            ) { backStackEntry ->
                val sceneId = backStackEntry.arguments?.getString("sceneId").orEmpty().ifBlank { null }
                ForestAmbienceScreen(
                    initialSceneId = sceneId,
                    onClose = { navController.popBackStack() },
                    onStartTrip = {
                        navController.popBackStack()
                        requireLogin("trip")
                    },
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
                    onPlanTrip = { requireLogin("tripPlan") },
                )
            }
            composable("trip") {
                LaunchedEffect(sessionState) {
                    if (sessionState !is AuthSessionState.Authenticated) {
                        navController.popBackStack("home", inclusive = false)
                    }
                }
                TripScreen(
                    onTripEnded = { tripId, planId ->
                        navController.navigate("tripDetail/$tripId?planId=${planId.orEmpty()}") {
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
                    onPlanRoute = { navController.navigate("tripPlan") { launchSingleTop = true } },
                )
            }
            composable("tripPlan") {
                LaunchedEffect(sessionState) {
                    if (sessionState !is AuthSessionState.Authenticated) {
                        navController.popBackStack("home", inclusive = false)
                    }
                }
                TripPlanScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = "tripDetail/{tripId}?planId={planId}",
                arguments = listOf(navArgument("planId") { defaultValue = "" }),
            ) {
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

        if (showBottomBar) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = ToadColors.SoftWhite,
                selectedTextColor = ToadColors.SoftWhite,
                unselectedIconColor = ToadColors.SageSubtle,
                unselectedTextColor = ToadColors.SageSubtle,
                indicatorColor = Color.Transparent,
            )
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .hazeEffect(
                        state = rootHazeState,
                        style = HazeStyle(
                            backgroundColor = ToadColors.ForestDeep,
                            tint = HazeTint(Color(0x9E0B1C12)),
                            blurRadius = 26.dp,
                            noiseFactor = 0.03f,
                        ),
                    ),
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Las") },
                    label = { Text("Las") },
                    selected = currentRoute == "home",
                    colors = itemColors,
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
                    colors = itemColors,
                    onClick = {
                        navController.navigate("map") {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.List, contentDescription = "Atlas") },
                    label = { Text("Atlas") },
                    selected = currentRoute == "speciesList",
                    colors = itemColors,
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
    }
}
