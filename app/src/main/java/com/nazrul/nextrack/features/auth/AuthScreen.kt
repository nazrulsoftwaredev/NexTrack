package com.nazrul.nextrack.features.auth

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.tooling.preview.Preview
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.nazrul.nextrack.R
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.UUID
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AuthScreen(
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val signInError by viewModel.signInError.collectAsStateWithLifecycle()
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(signInError) {
        signInError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    AuthContent(
        isLoading = isLoading,
        onSignInClick = {
            isLoading = true
            scope.launch {
                try {
                    val webClientId = getWebClientId(context)
                    if (webClientId.isEmpty()) {
                        Toast.makeText(context, "Google Sign-In not configured.", Toast.LENGTH_LONG).show()
                        isLoading = false
                        return@launch
                    }
                    val activity = context as Activity
                    val credentialManager = CredentialManager.create(context)

                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .setAutoSelectEnabled(false)
                        .setNonce(UUID.randomUUID().toString())
                        .build()

                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()

                    val result = credentialManager.getCredential(activity, request)
                    val googleIdToken = GoogleIdTokenCredential.createFrom(result.credential.data)
                    viewModel.signInWithGoogle(googleIdToken.idToken)
                } catch (e: GetCredentialCancellationException) {
                    Timber.d("Sign-in cancelled by user")
                } catch (e: NoCredentialException) {
                    Toast.makeText(context, "No Google account found on device.", Toast.LENGTH_LONG).show()
                } catch (e: GetCredentialException) {
                    Timber.e(e, "Sign-in error: type=${e.type}")
                    Toast.makeText(context, "Sign-in error: ${e.message}", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Timber.e(e, "Unexpected sign-in error")
                    Toast.makeText(context, "Sign-in failed: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    isLoading = false
                }
            }
        }
    )
}

@Composable
fun AuthContent(
    isLoading: Boolean,
    onSignInClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(spacing.xxxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Logo
            Image(
                painter = painterResource(id = R.drawable.ic_nextrack_logo),
                contentDescription = "NexTrack Logo",
                modifier = Modifier.size(80.dp)
            )
            Spacer(modifier = Modifier.height(spacing.lg))
            Text(
                text = "NexTrack",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = colors.primary
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = "Your personal finance companion",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(spacing.massive))

            AppButton(
                onClick = onSignInClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                containerColor = colors.surfaceVariant,
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = colors.primary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Signing in...", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary)
                } else {
                    Text("Sign in with Google", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
            }
        }

        // Full-screen loading overlay
        AnimatedVisibility(
            visible = isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(spacing.lg))
                    Text(
                        "Signing you in...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AuthScreenPreview() {
    NexTrackTheme {
        AuthContent(
            isLoading = false,
            onSignInClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AuthScreenLoadingPreview() {
    NexTrackTheme {
        AuthContent(
            isLoading = true,
            onSignInClick = {}
        )
    }
}

private fun getWebClientId(context: android.content.Context): String {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId)
    else "152071162346-0beusju769cnl7ng56h3i98f4td5qbhj.apps.googleusercontent.com"
}
