package com.pocketwatch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketwatch.app.core.datastore.UserPreferences
import com.pocketwatch.app.core.datastore.UserPreferencesManager
import com.pocketwatch.app.core.designsystem.theme.PocketwatchTheme
import com.pocketwatch.app.navigation.PocketwatchAppScaffold
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesManager: UserPreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by preferencesManager.preferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            PocketwatchTheme(themeMode = prefs.themeMode) {
                PocketwatchAppScaffold()
            }
        }
    }
}
