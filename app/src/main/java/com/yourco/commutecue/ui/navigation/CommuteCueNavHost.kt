package com.yourco.commutecue.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yourco.commutecue.ui.addcue.AddCueScreen
import com.yourco.commutecue.ui.home.HomeScreen

private object CommuteCueDestinations {
    const val HOME = "home"
    const val ADD_CUE = "add_cue"
}

@Composable
fun CommuteCueNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = CommuteCueDestinations.HOME) {
        composable(CommuteCueDestinations.HOME) {
            HomeScreen(onAddCue = { navController.navigate(CommuteCueDestinations.ADD_CUE) })
        }
        composable(CommuteCueDestinations.ADD_CUE) {
            AddCueScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
