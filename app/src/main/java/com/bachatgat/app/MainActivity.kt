package com.bachatgat.app

import android.graphics.Color
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bachatgat.app.data.local.BachatGatDatabase
import com.bachatgat.app.data.preferences.UserPreferencesRepository
import com.bachatgat.app.data.remote.HostKarleCloudSyncRepository
import com.bachatgat.app.data.repository.BachatGatRepository
import com.bachatgat.app.ui.AppLaunchSplashOverlay
import com.bachatgat.app.ui.BachatGatApp
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.i18n.MarathiBankingStrings
import com.bachatgat.app.ui.theme.BachatGatTheme
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel
import com.bachatgat.app.update.PlayInAppUpdateManager
import java.util.Locale

class MainActivity : FragmentActivity() {

    private lateinit var updateManager: PlayInAppUpdateManager
    private var minSupportedFromServer: Int = 1

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) {
        // User either accepted/completed or canceled the optional Play Store prompt
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Locale.setDefault(Locale.Builder().setLanguage("mr").setRegion("IN").build())
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        updateManager = PlayInAppUpdateManager(applicationContext)
        updateManager.startListening()

        val database = BachatGatDatabase.getInstance(applicationContext)
        val repository = BachatGatRepository(database.bachatGatDao())
        val preferences = UserPreferencesRepository(applicationContext)
        val cloudSync = HostKarleCloudSyncRepository(
            onSessionUpdated = { session ->
                if (session == null) {
                    preferences.clearHostKarleSession()
                } else {
                    preferences.setHostKarleSession(
                        token = session.token,
                        role = session.role,
                        groupId = session.groupId,
                        officerRole = session.officerRole,
                        elevated = session.elevated,
                        expiresAtMillis = session.expiresAtMillis
                    )
                }
            }
        )

        setContent {
            BachatGatTheme {
                CompositionLocalProvider(LocalAppStrings provides MarathiBankingStrings) {
                    var showLaunchSplash by remember { mutableStateOf(true) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        val viewModel: BachatGatViewModel = viewModel(
                            factory = BachatGatViewModel.factory(
                                repository = repository,
                                preferences = preferences,
                                cloudSync = cloudSync
                            )
                        )
                        val remoteConfig by viewModel.remoteAppConfig.collectAsStateWithLifecycle()
                        val playUpdateState by updateManager.state.collectAsStateWithLifecycle()

                        LaunchedEffect(remoteConfig.minSupportedVersionCode) {
                            minSupportedFromServer = remoteConfig.minSupportedVersionCode
                        }

                        LaunchedEffect(Unit) {
                            updateManager.checkForUpdate(
                                launcher = inAppUpdateLauncher,
                                forceImmediate = remoteConfig.minSupportedVersionCode > BuildConfig.VERSION_CODE,
                                autoStartPrompt = true
                            )
                        }

                        BachatGatApp(
                            viewModel = viewModel,
                            playUpdateState = playUpdateState,
                            onTriggerInAppUpdate = {
                                updateManager.startAvailableUpdate(
                                    launcher = inAppUpdateLauncher,
                                    forceImmediate = remoteConfig.minSupportedVersionCode > BuildConfig.VERSION_CODE
                                )
                            },
                            onCheckForUpdateClick = { onMsg ->
                                updateManager.checkForUpdate(
                                    launcher = inAppUpdateLauncher,
                                    forceImmediate = remoteConfig.minSupportedVersionCode > BuildConfig.VERSION_CODE,
                                    autoStartPrompt = true,
                                    onResultMessage = onMsg
                                )
                            },
                            onCompleteFlexibleUpdate = { updateManager.completeFlexibleUpdate() }
                        )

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

    override fun onResume() {
        super.onResume()
        if (::updateManager.isInitialized) {
            updateManager.checkForUpdate(
                launcher = inAppUpdateLauncher,
                forceImmediate = minSupportedFromServer > BuildConfig.VERSION_CODE,
                autoStartPrompt = false
            )
        }
    }

    override fun onDestroy() {
        if (::updateManager.isInitialized) {
            updateManager.stopListening()
        }
        super.onDestroy()
    }
}
