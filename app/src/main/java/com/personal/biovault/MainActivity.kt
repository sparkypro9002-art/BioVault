package com.personal.biovault

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personal.biovault.ui.screens.HomeScreen
import com.personal.biovault.ui.screens.LockScreen
import com.personal.biovault.ui.screens.PersonFormScreen
import com.personal.biovault.ui.screens.ProfileDetailScreen
import com.personal.biovault.ui.screens.SettingsScreen
import com.personal.biovault.ui.theme.BioVaultTheme
import com.personal.biovault.ui.viewmodel.BioVaultViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val bioVaultApp: BioVaultApp
        get() = application as BioVaultApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()

        setContent {
            BioVaultTheme {
                val isLocked by bioVaultApp.isLocked.collectAsStateWithLifecycle()
                val viewModel: BioVaultViewModel = viewModel()
                val lockSnackbarState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                var hasUnlockedOnce by rememberSaveable { mutableStateOf(!isLocked) }

                LaunchedEffect(isLocked) {
                    if (!isLocked) {
                        hasUnlockedOnce = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasUnlockedOnce) {
                        BioVaultNavHost(viewModel = viewModel)
                    }

                    if (isLocked) {
                        BackHandler {
                            finish()
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {}
                        ) {
                            LockScreen(
                                snackbarHostState = lockSnackbarState,
                                onUnlockClick = {
                                    authenticateUser(
                                        onUnlocked = { bioVaultApp.unlock() },
                                        onError = { message ->
                                            scope.launch {
                                                lockSnackbarState.showSnackbar(message)
                                            }
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        bioVaultApp.onActivityResumed()
    }

    private fun authenticateUser(
        onUnlocked: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val biometricManager = BiometricManager.from(this)
            val keyguardManager = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL

            val authStatus = biometricManager.canAuthenticate(authenticators)
            val isDeviceSecure = keyguardManager?.isDeviceSecure == true

            if (authStatus == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED || !isDeviceSecure) {
                onUnlocked()
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                authStatus != BiometricManager.BIOMETRIC_SUCCESS
            ) {
                onUnlocked()
                return
            }

            val executor = ContextCompat.getMainExecutor(this)
            val biometricPrompt = BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        onUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        if (errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS ||
                            errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL
                        ) {
                            onUnlocked()
                        } else if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                            errorCode != BiometricPrompt.ERROR_CANCELED
                        ) {
                            onError(errString.toString().ifBlank { "Authentication failed." })
                        }
                    }
                }
            )

            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock BioVault")
                .setSubtitle("Verify your identity to access saved records")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(authenticators)
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }

            biometricPrompt.authenticate(builder.build())
        } catch (_: Exception) {
            onError("Biometric authentication unavailable. Check device lock settings.")
        }
    }
}

@Composable
private fun BioVaultNavHost(
    viewModel: BioVaultViewModel
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable(route = "home") {
            HomeScreen(
                viewModel = viewModel,
                onAddPerson = { navController.navigate("form") },
                onOpenPerson = { personId -> navController.navigate("detail/$personId") },
                onOpenSettings = { navController.navigate("settings") }
            )
        }

        composable(
            route = "detail/{personId}",
            arguments = listOf(
                navArgument("personId") {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val personId = backStackEntry.arguments?.getLong("personId") ?: -1L
            ProfileDetailScreen(
                personId = personId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEditPerson = { id -> navController.navigate("form?personId=$id") }
            )
        }

        composable(
            route = "form?personId={personId}",
            arguments = listOf(
                navArgument("personId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val personId = backStackEntry.arguments?.getLong("personId") ?: -1L
            PersonFormScreen(
                personId = personId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = "settings") {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
