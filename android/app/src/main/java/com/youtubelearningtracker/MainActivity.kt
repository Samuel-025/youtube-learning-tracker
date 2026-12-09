package com.youtubelearningtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.google.accompanist.systemuicontroller.setStatusBarColor
import com.google.accompanist.systemuicontroller.setNavigationBarColor
import com.youtubelearningtracker.ui.AddVideoScreen
import com.youtubelearningtracker.ui.CollectionsScreen
import com.youtubelearningtracker.ui.LibraryScreen
import com.youtubelearningtracker.ui.SettingsScreen
import com.youtubelearningtracker.ui.StudyScreen
import com.youtubelearningtracker.ui.VideoDetailScreen
import com.youtubelearningtracker.ui.theme.Theme
import com.youtubelearningtracker.ui.theme.darkColorScheme
import com.youtubelearningtracker.ui.theme.lightColorScheme
import com.youtubelearningtracker.viewmodel.VideoViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val videoViewModel: VideoViewModel by viewModels()
    private val navController = rememberNavController()
    private val systemUiController = rememberSystemUiController()
    var isDarkTheme by remember { mutableStateOf(isSystemInDarkTheme()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Theme(
                darkColorScheme = darkColorScheme,
                lightColorScheme = lightColorScheme,
                content = {
                    Surface(
                        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        systemUiController.setStatusBarColor(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            darkIcons = !isDarkTheme
                        )
                        systemUiController.setNavigationBarColor(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            darkIcons = !isDarkTheme
                        )

                        NavHost(navController, "library") {
                            composable("library") {
                                LibraryScreen(
                                    viewModel = videoViewModel,
                                    onVideoClick = { video ->
                                        navController.navigate("detail/$video.videoId")
                                    },
                                    onAddClick = {
                                        navController.navigate("add")
                                    },
                                    onCollectionsClick = {
                                        navController.navigate("collections")
                                    },
                                    onStudyClick = {
                                        navController.navigate("study")
                                    },
                                    onSettingsClick = {
                                        navController.navigate("settings")
                                    }
                                )
                            }
                            composable(
                                route = "detail/{videoId}",
                                arguments = listOf(androidx.navigation.navArgument("videoId") { type = androidx.navigation.NavType.StringType })
                            ) { backStackEntry ->
                                val videoId = backStackEntry.getString()!!
                                VideoDetailScreen(
                                    viewModel = videoViewModel,
                                    videoId = videoId,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("add") {
                                AddVideoScreen(
                                    viewModel = videoViewModel,
                                    onBack = { navController.popBackStack() },
                                    onSave = { navController.popBackStack() }
                                )
                            }
                            composable("collections") {
                                CollectionsScreen(
                                    viewModel = videoViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("study") {
                                StudyScreen(
                                    viewModel = videoViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}
