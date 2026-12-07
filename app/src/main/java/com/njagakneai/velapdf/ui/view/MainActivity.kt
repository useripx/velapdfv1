package com.njagakneai.velapdf.ui.view

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.njagakneai.velapdf.data.preferences.PreferencesManager
import com.njagakneai.velapdf.ui.navigation.AppNavigation
import com.njagakneai.velapdf.ui.theme.VelaPDFTheme
import com.njagakneai.velapdf.utils.IncomingShareStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IncomingShareStore.handleIntent(this, intent)
        enableEdgeToEdge()
        setContent {
            val appTheme by preferencesManager.appTheme.collectAsState(initial = "Sistem")
            val isDarkTheme = when (appTheme) {
                "Terang" -> false
                "Gelap" -> true
                else -> isSystemInDarkTheme()
            }

            VelaPDFTheme(darkTheme = isDarkTheme) {
                AppNavigation()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        IncomingShareStore.handleIntent(this, intent)
    }
}
