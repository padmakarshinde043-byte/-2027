package com.bachatgat.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bachatgat.app.data.local.BachatGatDatabase
import com.bachatgat.app.data.preferences.UserPreferencesRepository
import com.bachatgat.app.data.repository.BachatGatRepository
import com.bachatgat.app.ui.BachatGatApp
import com.bachatgat.app.ui.theme.BachatGatTheme
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Locale.setDefault(Locale.Builder().setLanguage("mr").setRegion("IN").build())
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val database = BachatGatDatabase.getInstance(applicationContext)
        val repository = BachatGatRepository(database.bachatGatDao())
        val preferences = UserPreferencesRepository(applicationContext)

        setContent {
            BachatGatTheme {
                val viewModel: BachatGatViewModel = viewModel(
                    factory = BachatGatViewModel.factory(repository, preferences)
                )
                BachatGatApp(viewModel = viewModel)
            }
        }
    }
}
