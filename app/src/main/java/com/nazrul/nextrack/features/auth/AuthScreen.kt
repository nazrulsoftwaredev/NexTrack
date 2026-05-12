package com.nazrul.nextrack.features.auth

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.nazrul.nextrack.core.ui.theme.*
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.UUID

@Composable
fun AuthScreen(
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val signInError by viewModel.signInError.collectAsState()
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(signInError) {
        signInError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "NexTrack",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = Primary500
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Your personal finance companion",
            style = MaterialTheme.typography.bodyLarge,
            color = Neutral100.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(64.dp))

        Button(
            onClick = {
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
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Neutral750),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Primary500, strokeWidth = 2.dp)
            } else {
                Text("Sign in with Google", style = MaterialTheme.typography.titleMedium, color = Neutral100)
            }
        }
    }
}

private fun getWebClientId(context: android.content.Context): String {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId)
    else "152071162346-0beusju769cnl7ng56h3i98f4td5qbhj.apps.googleusercontent.com"
}
