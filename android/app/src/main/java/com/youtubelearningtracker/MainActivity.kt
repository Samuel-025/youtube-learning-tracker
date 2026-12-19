package com.youtubelearningtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.youtubelearningtracker.ui.AddVideoScreen
import com.youtubelearningtracker.ui.CollectionsScreen
import com.youtubelearningtracker.ui.LibraryScreen
import com.youtubelearningtracker.ui.SettingsScreen
import com.youtubelearningtracker.ui.StudyScreen
import com.youtubelearningtracker.ui.VideoDetailScreen
import com.youtubelearningtracker.ui.theme.DarkColorScheme
import com.youtubelearningtracker.ui.theme.LightColorScheme
import com.youtubelearningtracker.ui.theme.Theme
import com.youtubelearningtracker.viewmodel.VideoViewModel

class MainActivity : ComponentActivity() {
    private val videoViewModel: VideoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Theme(
                darkColorScheme = DarkColorScheme,
                lightColorScheme = LightColorScheme,
                content = {
                    Surface(
                        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppNavHost(videoViewModel = videoViewModel)
                    }
                }
            )
        }
    }
}

@Composable
private fun AppNavHost(videoViewModel: VideoViewModel) {
    val navController = rememberNavController()
    NavHost(navController, "library") {
        composable("library") {
            LibraryScreen(
                viewModel = videoViewModel,
                onVideoClick = { video ->
                    navController.navigate("detail/${video.videoId}")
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
            arguments = listOf(navArgument("videoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val videoId = backStackEntry.arguments?.getString("videoId") ?: return@composable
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
                viewModel = videoViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
