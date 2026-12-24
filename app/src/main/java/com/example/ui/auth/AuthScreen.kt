package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.auth.screens.AuthCheckEmailScreen
import com.example.ui.auth.screens.AuthForgotPasswordScreen
import com.example.ui.auth.screens.AuthPasswordResetSuccessScreen
import com.example.ui.auth.screens.AuthRegisterScreen
import com.example.ui.auth.screens.AuthResetPasswordScreen
import com.example.ui.auth.screens.AuthSignInScreen
import com.example.ui.auth.screens.AuthVerifyEmailScreen
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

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
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run { onUnauthenticated(); return }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
                val credResult = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                AuthSessionPrefs.setRememberMe(context, true)
                val signedIn = Firebase.auth.currentUser ?: credResult.user
                AuthVerificationCoordinator.syncSessionFromServerReload(signedIn)
                onAuthSuccess()
            } else onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val credResult = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                AuthSessionPrefs.setRememberMe(context, true)
                val signedIn = Firebase.auth.currentUser ?: credResult.user
                AuthVerificationCoordinator.syncSessionFromServerReload(signedIn)
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapFirebaseAuthError(e, AuthErrorContext.SIGN_IN))
        }
    }
}

fun signOutUser(
    context: Context,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    val credentialManager = CredentialManager.create(context)
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                AuthSessionPrefs.setRememberMe(context, true)
                Firebase.auth.signOut()
                AuthVerificationCoordinator.clearSessionState()
                onComplete()
            }
        }
    }
}

/**
 * Legacy entry-point preserved for compatibility; routes directly into StudyArenaAuthHost.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    StudyArenaAuthHost(
        initialRoute = AuthRoute.Login,
        onAuthVerified = onAuthSuccess
    )
}

/**
 * Centralized authentication flow host managing all 7 StudyArena auth routes:
 * /login, /register, /forgot-password, /check-email, /verify-email,
 * /reset-password, and /password-reset-success.
 */
@Composable
fun StudyArenaAuthHost(
    initialRoute: AuthRoute = AuthRoute.Login,
    forceVerifyEmail: Boolean = false,
    allowAutoGoogleSignIn: Boolean = false,
    onAuthVerified: () -> Unit,
    onClearForcedAuthRoute: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val isRegisteringInFlight by AuthVerificationCoordinator.isRegisteringInFlight.collectAsStateWithLifecycle()
    val isSigningInInFlight by AuthVerificationCoordinator.isSigningInInFlight.collectAsStateWithLifecycle()
    val sessionState by AuthVerificationCoordinator.sessionState.collectAsStateWithLifecycle()
    val verificationDispatchStatus by AuthVerificationCoordinator.dispatchStatus.collectAsStateWithLifecycle()
    val authFlowBusy = isRegisteringInFlight || isSigningInInFlight

    val backStack = remember {
        mutableStateListOf<AuthRoute>(
            if (forceVerifyEmail && !authFlowBusy) AuthRoute.VerifyEmail() else initialRoute
        )
    }
    var loginInfoMessage by remember { mutableStateOf<String?>(null) }

    // Respond to incoming auth deep links without cancelling an in-flight registration/sign-in reload
    LaunchedEffect(initialRoute, forceVerifyEmail, authFlowBusy, sessionState.verificationRevision) {
        val activeRoute = backStack.lastOrNull()
        val alreadyVerifiedUser = sessionState.uid != null && !sessionState.needsEmailVerification
        when {
            initialRoute is AuthRoute.ResetPassword ||
                initialRoute is AuthRoute.PasswordResetSuccess -> {
                backStack.clear()
                backStack.add(initialRoute)
            }
            initialRoute is AuthRoute.VerifyEmail && initialRoute.incomingOobCode != null -> {
                if (alreadyVerifiedUser) {
                    onClearForcedAuthRoute()
                    onAuthVerified()
                } else {
                    backStack.clear()
                    backStack.add(initialRoute)
                }
            }
            activeRoute is AuthRoute.VerifyEmail && activeRoute.incomingOobCode == null && alreadyVerifiedUser && !authFlowBusy -> {
                onClearForcedAuthRoute()
                onAuthVerified()
            }
            forceVerifyEmail && !authFlowBusy && backStack.lastOrNull() !is AuthRoute.VerifyEmail -> {
                backStack.clear()
                backStack.add(AuthRoute.VerifyEmail())
            }
        }
    }

    // Attempt silent Google auto sign-in only when explicitly allowed on the guest login screen
    LaunchedEffect(allowAutoGoogleSignIn) {
        if (allowAutoGoogleSignIn && !forceVerifyEmail && backStack.lastOrNull() == AuthRoute.Login) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthVerified,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    fun navigate(route: AuthRoute, clearStack: Boolean = false) {
        if (clearStack) {
            backStack.clear()
            backStack.add(route)
        } else if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    val currentRoute = backStack.lastOrNull() ?: AuthRoute.Login

    if (backStack.size > 1 && !forceVerifyEmail) {
        BackHandler {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    Crossfade(
        targetState = currentRoute,
        animationSpec = tween(220),
        label = "auth_route_crossfade"
    ) { route ->
        when (route) {
            AuthRoute.Login -> {
                AuthSignInScreen(
                    credentialManager = credentialManager,
                    infoMessage = loginInfoMessage,
                    onSignedInVerified = {
                        loginInfoMessage = null
                        onClearForcedAuthRoute()
                        onAuthVerified()
                    },
                    onRequiresVerification = {
                        loginInfoMessage = null
                        AuthVerificationCoordinator.markNotSent()
                        navigate(AuthRoute.VerifyEmail(), clearStack = true)
                    },
                    onNavigateRegister = {
                        loginInfoMessage = null
                        navigate(AuthRoute.Register)
                    },
                    onNavigateForgotPassword = {
                        loginInfoMessage = null
                        navigate(AuthRoute.ForgotPassword)
                    }
                )
            }

            AuthRoute.Register -> {
                AuthRegisterScreen(
                    credentialManager = credentialManager,
                    onRegisteredNeedsVerification = { status ->
                        AuthVerificationCoordinator.setStatus(status)
                        navigate(AuthRoute.VerifyEmail(), clearStack = true)
                    },
                    onGoogleSignedIn = {
                        onClearForcedAuthRoute()
                        onAuthVerified()
                    },
                    onNavigateSignIn = {
                        navigate(AuthRoute.Login, clearStack = true)
                    }
                )
            }

            AuthRoute.ForgotPassword -> {
                AuthForgotPasswordScreen(
                    onResetRequested = { masked, rawForResend ->
                        navigate(AuthRoute.CheckEmail(emailMasked = masked, emailForResend = rawForResend))
                    },
                    onBackToSignIn = {
                        navigate(AuthRoute.Login, clearStack = true)
                    }
                )
            }

            is AuthRoute.CheckEmail -> {
                AuthCheckEmailScreen(
                    emailMasked = route.emailMasked,
                    emailForResend = route.emailForResend,
                    onChangeEmail = {
                        navigate(AuthRoute.ForgotPassword, clearStack = true)
                    },
                    onBackToSignIn = {
                        navigate(AuthRoute.Login, clearStack = true)
                    }
                )
            }

            is AuthRoute.VerifyEmail -> {
                AuthVerifyEmailScreen(
                    incomingOobCode = route.incomingOobCode,
                    initialDispatchStatus = verificationDispatchStatus,
                    onVerified = {
                        onClearForcedAuthRoute()
                        onAuthVerified()
                    },
                    onSignedOutToLogin = {
                        onClearForcedAuthRoute()
                        AuthVerificationCoordinator.markNotSent()
                        loginInfoMessage = null
                        navigate(AuthRoute.Login, clearStack = true)
                    }
                )
            }

            is AuthRoute.ResetPassword -> {
                AuthResetPasswordScreen(
                    oobCode = route.oobCode,
                    onResetSuccess = {
                        onClearForcedAuthRoute()
                        navigate(AuthRoute.PasswordResetSuccess, clearStack = true)
                    },
                    onRequestNewLink = {
                        onClearForcedAuthRoute()
                        navigate(AuthRoute.ForgotPassword, clearStack = true)
                    },
                    onBackToSignIn = {
                        onClearForcedAuthRoute()
                        navigate(AuthRoute.Login, clearStack = true)
                    }
                )
            }

            AuthRoute.PasswordResetSuccess -> {
                AuthPasswordResetSuccessScreen(
                    onContinueToSignIn = {
                        onClearForcedAuthRoute()
                        loginInfoMessage = "Your password has been updated. Please sign in with your new password."
                        navigate(AuthRoute.Login, clearStack = true)
                    }
                )
            }
        }
    }
}
