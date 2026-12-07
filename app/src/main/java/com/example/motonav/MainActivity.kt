package com.example.motonav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.rememberNavController
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.AppNavGraph
import com.example.motonav.ui.theme.MotoThemeState
import com.example.motonav.ui.theme.MotonavTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize central dependency provider with application context
        AppModule.init(this.applicationContext)

        setContent {
            val isDarkMode by AppModule.dataStoreManagerInstance.isDarkModeFlow.collectAsState(initial = true)
            LaunchedEffect(isDarkMode) {
                MotoThemeState.isDarkMode = isDarkMode
            }

            MotonavTheme(isDarkTheme = isDarkMode) {
                val navController = rememberNavController()
                AppNavGraph(navController = navController)
            }
        }
    }
}
