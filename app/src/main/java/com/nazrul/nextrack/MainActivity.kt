package com.nazrul.nextrack

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.automation.AutoWorkScheduler
import com.nazrul.nextrack.core.domain.connectivity.ConnectivityObserver
import com.nazrul.nextrack.core.domain.model.AppSettings
import com.nazrul.nextrack.core.domain.model.AuthState
import com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.sync.offline.OfflineSyncManager
import com.nazrul.nextrack.core.ui.components.OfflineBadge
import com.nazrul.nextrack.core.ui.theme.NexThemeMode
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.features.auth.AuthScreen
import com.nazrul.nextrack.features.auth.AuthViewModel
import com.nazrul.nextrack.ui.NexTrackAppShell
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var autoWorkScheduler: AutoWorkScheduler
    @Inject lateinit var firestoreSyncRepository: FirestoreSyncRepository
    @Inject lateinit var connectivityObserver: ConnectivityObserver
    @Inject lateinit var offlineSyncManager: OfflineSyncManager
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        requestPermissions()
        autoWorkScheduler.initializeAll()
        offlineSyncManager.startAutoSync()
        enableEdgeToEdge()

        // Keep splash visible while auth state is loading
        var isReady = false
        splashScreen.setKeepOnScreenCondition { !isReady }

        val navigateTo = intent?.getStringExtra("navigate_to")

        setContent {
            val settings by settingsRepository.getSettings().collectAsState(initial = AppSettings())
            val themeMode = when (settings.themeMode) {
                "Light" -> NexThemeMode.Light
                "Dark" -> NexThemeMode.Dark
                "Amoled" -> NexThemeMode.Amoled
                else -> NexThemeMode.System
            }

            NexTrackTheme(themeMode = themeMode) {
                val authViewModel: AuthViewModel = hiltViewModel()
                val authState by authViewModel.authState.collectAsState()
                val isOnline by connectivityObserver.isOnline.collectAsState(initial = true)

                // Dismiss splash once auth state is determined
                androidx.compose.runtime.LaunchedEffect(authState) {
                    if (authState !is AuthState.Loading) isReady = true
                }

                when (authState) {
                    is AuthState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is AuthState.Unauthenticated -> {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            firestoreSyncRepository.stopRealtimeSync()
                        }
                        AuthScreen(viewModel = authViewModel)
                    }
                    is AuthState.Authenticated -> {
                        val user = (authState as AuthState.Authenticated).user
                        DisposableEffect(user.uid) {
                            firestoreSyncRepository.startRealtimeSync()
                            onDispose { firestoreSyncRepository.stopRealtimeSync() }
                        }
                        Box(Modifier.fillMaxSize()) {
                            NexTrackAppShell(
                                userName = user.displayName ?: "User",
                                userEmail = user.email ?: "",
                                userPhotoUrl = user.photoUrl,
                                onLogout = { authViewModel.signOut() },
                                startDestination = navigateTo
                            )
                            OfflineBadge(
                                isOffline = !isOnline,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                            com.nazrul.nextrack.core.ui.components.AppToastHost(
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestPermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_SMS)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECEIVE_SMS)
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 1001)
        }
    }
}
