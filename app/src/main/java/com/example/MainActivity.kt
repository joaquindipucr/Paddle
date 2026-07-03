package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.MatchViewModel
import com.example.ui.screens.ScoreboardScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          val navController = rememberNavController()
          val viewModel: MatchViewModel = viewModel()

          NavHost(
            navController = navController,
            startDestination = "setup"
          ) {
            composable("setup") {
              SetupScreen(
                viewModel = viewModel,
                onStartMatch = {
                  navController.navigate("scoreboard")
                }
              )
            }
            composable("scoreboard") {
              ScoreboardScreen(
                viewModel = viewModel,
                onNavigateBack = {
                  navController.popBackStack()
                }
              )
            }
          }
        }
      }
    }
  }
}
