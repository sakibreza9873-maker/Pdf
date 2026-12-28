package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

fun safeFirebaseAuthOrNull(context: Context? = null): FirebaseAuth? {
    return try {
        if (context != null && FirebaseApp.getApps(context).isEmpty()) {
            val initialized = runCatching { FirebaseApp.initializeApp(context) }.getOrNull()
            if (initialized == null && FirebaseApp.getApps(context).isEmpty()) {
                return null
            }
        }
        Firebase.auth
    } catch (t: Throwable) {
        Log.w(AUTH_TAG, "FirebaseAuth unavailable (offline/no google-services.json): ${t.message}")
        null
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    val auth = safeFirebaseAuthOrNull(context) ?: run {
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId.isEmpty()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null),
                ).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private fun resolveDefaultWebClientId(context: Context): String {
    return try {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId).trim() else ""
    } catch (_: Exception) {
        ""
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val auth = safeFirebaseAuthOrNull(context) ?: run {
        onAuthError("Cloud Sign-In is unavailable in this build. Please continue offline.")
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId.isEmpty()) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            FasynqEventLogger.info(AUTH_TAG, "Starting interactive Google Sign-In via CredentialManager")
            val cred = try {
                credentialManager.getCredential(activity, primaryRequest).credential
            } catch (primaryErr: NoCredentialException) {
                FasynqEventLogger.warn(AUTH_TAG, "Primary Google option empty; trying broader GetGoogleIdOption", primaryErr)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                if (idToken.isBlank()) {
                    FasynqEventLogger.warn(AUTH_TAG, "Google returned empty ID token")
                    onAuthError("Google returned an empty ID token. Please try again.")
                    return@launch
                }
                val result = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(idToken, null),
                ).await()
                val user = result.user ?: auth.currentUser
                if (user != null) {
                    FasynqEventLogger.info(AUTH_TAG, "Google Sign-In succeeded for ${user.email ?: user.uid.take(8)}")
                    onAuthSuccess()
                } else {
                    FasynqEventLogger.error(AUTH_TAG, "Firebase session remained null after signInWithCredential")
                    onAuthError("Google sign-in completed, but Firebase session could not be created. Please try again.")
                }
            } else {
                FasynqEventLogger.warn(AUTH_TAG, "Unexpected credential type: ${cred.type}")
                onAuthError("Unexpected credential type received (${cred.type}). Please try again.")
            }
        } catch (e: GetCredentialCancellationException) {
            // Play Services status code [16] (CommonStatusCodes.CANCELED) is a normal user dismissal.
            val msg = e.message.orEmpty()
            val isExplicitConfigError = (
                msg.contains("reauth", ignoreCase = true) ||
                    msg.contains("28444", ignoreCase = true) ||
                    msg.contains("developer", ignoreCase = true) ||
                    msg.contains("10:", ignoreCase = true)
                ) && !msg.contains("cancelled by user", ignoreCase = true) &&
                !msg.contains("canceled by user", ignoreCase = true)
            if (isExplicitConfigError) {
                FasynqEventLogger.warn(AUTH_TAG, "Google Sign-In configuration or reauth warning: $msg", e)
                val friendlyHint = if (msg.contains("reauth", ignoreCase = true) || msg.contains("10:", ignoreCase = true) || msg.contains("28444", ignoreCase = true)) {
                    "Google Sign-In setup incomplete ($msg). Ensure this app's SHA-1 fingerprint is added in Firebase Console for com.minesaf.everytool, then retry."
                } else {
                    "Google Sign-In verification failed ($msg). Check internet and Google Play Services, then try again."
                }
                onAuthError(friendlyHint)
            } else {
                FasynqEventLogger.warn(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: $msg", e)
                onAuthCancelled()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            FasynqEventLogger.warn(AUTH_TAG, "No Google credential available on device", e)
            onAuthError("No Google account found on this device. Add a Gmail account in phone Settings or continue offline.")
        } catch (e: Throwable) {
            FasynqEventLogger.error(AUTH_TAG, "Google Sign-In failed", e)
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
            onAuthError("Google Sign-In failed: $detail")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                safeFirebaseAuthOrNull()?.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Sign in with Google",
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    shape: Shape = MaterialTheme.shapes.medium,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    iconSize: Dp = 20.dp,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (credentialManager == null) {
                onAuthError("Google Sign-In is unavailable on this device. Please continue offline.")
                return@Button
            }
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = {
                    isLoading = false
                },
            )
        },
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button"),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = contentColor,
                strokeWidth = 2.5.dp,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = textStyle,
            )
        }
    }
}
