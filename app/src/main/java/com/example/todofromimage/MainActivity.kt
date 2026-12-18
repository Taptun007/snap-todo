package com.example.todofromimage

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todofromimage.theme.AppTheme
import com.example.todofromimage.theme.Palettes
import com.example.todofromimage.ui.AddTaskScreen
import com.example.todofromimage.ui.HomeScreen
import com.example.todofromimage.ui.SettingsScreen
import com.example.todofromimage.ui.TodoViewModel

private enum class Screen { Home, Add, Settings }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        enableEdgeToEdge()
        setContent {
            val vm: TodoViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val palette = Palettes.byId(settings.themeId)

            AppTheme(palette) {
                var screen by remember { mutableStateOf(Screen.Home) }
                BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

                Surface(modifier = Modifier.fillMaxSize(), color = palette.bg) {
                    when (screen) {
                        Screen.Home -> HomeScreen(
                            vm = vm,
                            palette = palette,
                            onAdd = { screen = Screen.Add },
                            onSettings = { screen = Screen.Settings }
                        )

                        Screen.Add -> AddTaskScreen(
                            vm = vm,
                            palette = palette,
                            onBack = { screen = Screen.Home }
                        )

                        Screen.Settings -> SettingsScreen(
                            vm = vm,
                            palette = palette,
                            onBack = { screen = Screen.Home }
                        )
                    }
                }
            }
        }
    }
}