package com.bachatgat.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bachatgat.app.data.local.BachatGatDatabase
import com.bachatgat.app.data.preferences.UserPreferencesRepository
import com.bachatgat.app.data.remote.FirestoreCloudSyncRepository
import com.bachatgat.app.data.remote.GoogleAuthManager
import com.bachatgat.app.data.remote.authStateFlow
import com.bachatgat.app.data.repository.BachatGatRepository
import com.bachatgat.app.ui.AppLaunchSplashOverlay
import com.bachatgat.app.ui.BachatGatApp
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.i18n.MarathiBankingStrings
import com.bachatgat.app.ui.screens.GoogleAuthScreen
import com.bachatgat.app.ui.theme.BachatGatTheme
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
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
        val cloudSync = FirestoreCloudSyncRepository(applicationContext)
        val authManager = GoogleAuthManager()

        setContent {
            BachatGatTheme {
                CompositionLocalProvider(LocalAppStrings provides MarathiBankingStrings) {
                    val firebaseAuth = remember { Firebase.auth }
                    val currentUser by firebaseAuth.authStateFlow()
                        .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)
                    val scope = rememberCoroutineScope()
                    var showLaunchSplash by remember { mutableStateOf(true) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        val user = currentUser
                        if (user == null) {
                            // Unauthenticated session: render Google Sign-In screen only.
                            // Feature ViewModel and Firestore queries are NOT composed here.
                            GoogleAuthScreen(authManager = authManager)
                        } else {
                            // Authenticated session: key composition and ViewModel by uid so signing out
                            // or switching accounts tears down and recreates state cleanly.
                            key(user.uid) {
                                LaunchedEffect(user.uid) {
                                    cloudSync.ensureUserProfile(user)
                                }
                                val viewModel: BachatGatViewModel = viewModel(
                                    key = user.uid,
                                    factory = BachatGatViewModel.factory(
                                        repository = repository,
                                        preferences = preferences,
                                        cloudSync = cloudSync,
                                        currentUserId = user.uid,
                                        currentUserEmail = user.email,
                                        currentUserDisplayName = user.displayName
                                    )
                                )
                                BachatGatApp(
                                    viewModel = viewModel,
                                    onGoogleSignOutClick = {
                                        scope.launch {
                                            authManager.signOut(this@MainActivity)
                                        }
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showLaunchSplash,
                            exit = fadeOut(animationSpec = tween(420)) + scaleOut(
                                targetScale = 1.05f,
                                animationSpec = tween(420)
                            )
                        ) {
                            AppLaunchSplashOverlay(
                                onAnimationComplete = { showLaunchSplash = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
