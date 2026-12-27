package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.AppDatabase
import com.example.data.PhotoRepository
import com.example.ui.camera.CameraScreen
import com.example.ui.camera.CameraViewModel
import com.example.ui.editor.EditorScreen
import com.example.ui.editor.EditorViewModel
import com.example.ui.library.LibraryScreen
import com.example.ui.library.LibraryViewModel
import com.example.ui.theme.FramedTheme
import com.example.ui.theme.Obsidian

sealed interface AppRoute {
    data object Camera : AppRoute
    data object Library : AppRoute
    data class Editor(val photoId: Long) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Obsidian.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Obsidian.toArgb())
        )

        val db = AppDatabase.getInstance(applicationContext)
        val repository = PhotoRepository(applicationContext, db.photoDao())

        setContent {
            FramedTheme {
                Surface(
                    color = Obsidian,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Obsidian)
                ) {
                    FramedApp(
                        application = application,
                        repository = repository
                    )
                }
            }
        }
    }
}

@Composable
private fun FramedApp(
    application: Application,
    repository: PhotoRepository
) {
    LaunchedEffect(Unit) {
        repository.ensureSeeded()
    }

    val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.Camera) }
    val currentRoute = backStack.lastOrNull() ?: AppRoute.Camera

    val factory = remember(application, repository) {
        FramedViewModelFactory(application, repository)
    }
    val cameraViewModel: CameraViewModel = viewModel(factory = factory)
    val libraryViewModel: LibraryViewModel = viewModel(factory = factory)
    val editorViewModel: EditorViewModel = viewModel(factory = factory)

    val navigateTo: (AppRoute) -> Unit = { route ->
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }
    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    Crossfade(targetState = currentRoute, label = "route_crossfade") { route ->
        when (route) {
            AppRoute.Camera -> CameraScreen(
                viewModel = cameraViewModel,
                onOpenLibrary = { navigateTo(AppRoute.Library) },
                onOpenPhoto = { photoId -> navigateTo(AppRoute.Editor(photoId)) }
            )
            AppRoute.Library -> LibraryScreen(
                viewModel = libraryViewModel,
                onBack = popBack,
                onOpenPhoto = { photoId -> navigateTo(AppRoute.Editor(photoId)) }
            )
            is AppRoute.Editor -> EditorScreen(
                photoId = route.photoId,
                viewModel = editorViewModel,
                onBack = popBack
            )
        }
    }
}

private class FramedViewModelFactory(
    private val application: Application,
    private val repository: PhotoRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(CameraViewModel::class.java) ->
                CameraViewModel(application, repository) as T
            modelClass.isAssignableFrom(LibraryViewModel::class.java) ->
                LibraryViewModel(repository) as T
            modelClass.isAssignableFrom(EditorViewModel::class.java) ->
                EditorViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
