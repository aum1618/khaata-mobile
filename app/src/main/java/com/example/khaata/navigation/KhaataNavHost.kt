package com.example.khaata.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import com.example.khaata.ui.components.AppIcons
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.khaata.data.AppRepository
import com.example.khaata.data.Role
import com.example.khaata.data.me
import com.example.khaata.ui.components.KhaataScaffold
import com.example.khaata.ui.components.KhaataTopBar
import com.example.khaata.ui.screens.admin.AdminLabScreen
import com.example.khaata.ui.screens.auth.LoginScreen
import com.example.khaata.ui.screens.auth.SignUpScreen
import com.example.khaata.ui.screens.bill.BillEditorScreen
import com.example.khaata.ui.screens.denied.AccessDeniedScreen
import com.example.khaata.ui.screens.friend.FriendDetailsScreen
import com.example.khaata.ui.screens.hub.HubScreen
import com.example.khaata.ui.screens.main.MainScaffold
import com.example.khaata.ui.screens.settings.SettingsScreen
import com.example.khaata.ui.screens.squad.SquadScreen
import com.example.khaata.ui.theme.KhaataColors

@Composable
fun KhaataNavHost() {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }

    // Repository confirmations ("Bill created", "Password updated", ...) surface as snackbars app-wide.
    LaunchedEffect(Unit) {
        AppRepository.messages.collect { snackbar.showSnackbar(it) }
    }

    Box(Modifier.fillMaxSize()) {
        // No in-app splash: the system splash (icon) covers launch, then we land directly on Hub or Login.
        val startDestination = remember { if (AppRepository.state.value.currentUserId != null) Routes.Hub else Routes.Login }
        NavHost(navController = navController, startDestination = startDestination) {
            authGraph(navController)
            tabsGraph(navController)
            detailGraph(navController)
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp, start = 16.dp, end = 16.dp),
        ) { data ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(KhaataColors.SurfaceHigh)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Check, null, tint = KhaataColors.Positive, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(data.visuals.message, style = MaterialTheme.typography.bodyLarge, color = KhaataColors.OnBackground)
            }
        }
    }
}

private fun NavController.toTab(route: String) = navigate(route) {
    popUpTo(Routes.Hub) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun NavController.toAuth(route: String) = navigate(route) {
    popUpTo(graph.id) { inclusive = true }
    launchSingleTop = true
}

private fun NavGraphBuilder.authGraph(nav: NavController) {
    composable(Routes.Login) {
        LoginScreen(
            onLoggedIn = { nav.navigate(Routes.Hub) { popUpTo(Routes.Login) { inclusive = true } } },
            onSignUp = { nav.navigate(Routes.SignUp) { launchSingleTop = true } },
        )
    }
    composable(Routes.SignUp) {
        SignUpScreen(
            onSignedUp = { nav.navigate(Routes.Hub) { popUpTo(Routes.Login) { inclusive = true } } },
            onLogIn = { nav.popBackStack() },
        )
    }
}

private fun NavGraphBuilder.tabsGraph(nav: NavController) {
    composable(Routes.Hub) {
        MainTab(Routes.Hub, nav) {
            HubScreen(
                onOpenFriend = { nav.navigate(Routes.friend(it)) },
                onOpenBill = { nav.navigate(Routes.bill(billId = it)) },
                onOpenSquad = { nav.toTab(Routes.Squad) },
                onOpenProfile = { nav.toTab(Routes.Settings) },
            )
        }
    }
    composable(Routes.Squad) {
        MainTab(Routes.Squad, nav) { SquadScreen(onOpenFriend = { nav.navigate(Routes.friend(it)) }) }
    }
    composable(Routes.Settings) {
        MainTab(Routes.Settings, nav, showAddBill = false) {
            SettingsScreen(
                onSignedOut = { nav.toAuth(Routes.Login) },
                onOpenAdmin = { nav.navigate(Routes.Admin) },
            )
        }
    }
}

private fun NavGraphBuilder.detailGraph(nav: NavController) {
    composable(Routes.Admin) {
        // Reached from Settings, but guard the route itself so a non-admin never sees the tools.
        val isAdmin = AppRepository.state.collectAsStateWithLifecycle().value.me?.role == Role.ADMIN
        KhaataScaffold(topBar = { KhaataTopBar("Admin lab", onBack = { nav.popBackStack() }) }) {
            if (isAdmin) AdminLabScreen() else AccessDeniedScreen(onBackToHub = { nav.toTab(Routes.Hub) })
        }
    }
    composable(
        Routes.Friend,
        arguments = listOf(navArgument(Routes.ArgFriendId) { type = NavType.StringType }),
    ) {
        FriendDetailsScreen(
            onBack = { nav.popBackStack() },
            onOpenBill = { nav.navigate(Routes.bill(billId = it)) },
            onAddBill = { nav.navigate(Routes.bill(friendId = it)) },
        )
    }
    composable(
        Routes.Bill,
        arguments = listOf(
            navArgument(Routes.ArgBillId) { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument(Routes.ArgFriendId) { type = NavType.StringType; nullable = true; defaultValue = null },
        ),
    ) {
        BillEditorScreen(
            onClose = { nav.popBackStack() },
            onFinished = { nav.popBackStack() },
            onAddFriends = { nav.toTab(Routes.Squad) },
        )
    }
}

/** Wraps a tab destination in the shared scaffold. */
@Composable
private fun MainTab(
    route: String,
    nav: NavController,
    showAddBill: Boolean = true,
    content: @Composable () -> Unit,
) {
    MainScaffold(
        currentRoute = route,
        onTabSelected = nav::toTab,
        onAddBill = if (showAddBill) ({ nav.navigate(Routes.bill()) }) else null,
        content = content,
    )
}
