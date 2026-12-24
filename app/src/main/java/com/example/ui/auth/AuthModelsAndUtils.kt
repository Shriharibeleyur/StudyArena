package com.example.ui.auth

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.model.AdminRole
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthActionCodeException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Type-safe routes for the StudyArena authentication flow.
 * Mirrors the web/deep-link paths while keeping action codes strictly in memory.
 */
sealed interface AuthRoute {
    val path: String

    data object Login : AuthRoute {
        override val path = "/login"
    }

    data object Register : AuthRoute {
        override val path = "/register"
    }

    data object ForgotPassword : AuthRoute {
        override val path = "/forgot-password"
    }

    data class CheckEmail(
        val emailMasked: String,
        val emailForResend: String = ""
    ) : AuthRoute {
        override val path = "/check-email"
    }

    data class VerifyEmail(
        val incomingOobCode: String? = null
    ) : AuthRoute {
        override val path = "/verify-email"
    }

    data class ResetPassword(
        val oobCode: String? = null
    ) : AuthRoute {
        override val path = "/reset-password"
    }

    data object PasswordResetSuccess : AuthRoute {
        override val path = "/password-reset-success"
    }

    companion object {
        fun fromUri(uri: Uri?): AuthRoute? {
            if (uri == null) return null
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            if (scheme !in setOf("https", "studyarena")) return null

            val routeKey = when {
                scheme == "studyarena" && host in setOf(
                    "login", "register", "forgot-password", "check-email",
                    "verify-email", "reset-password", "password-reset-success"
                ) -> host

                scheme == "studyarena" && host == "auth" ->
                    uri.pathSegments.firstOrNull()?.lowercase().orEmpty()

                scheme == "https" && host == "studyarena.app" ->
                    uri.path?.trim('/')?.lowercase().orEmpty()

                else -> ""
            }

            // Firebase email action parameters (never log oobCode)
            val actionMode = uri.getQueryParameter("mode")?.lowercase()
            val oobCode = uri.getQueryParameter("oobCode")?.trim()?.takeIf { it.isNotEmpty() }

            if (actionMode == "resetpassword") {
                return ResetPassword(oobCode = oobCode)
            }
            if (actionMode == "verifyemail") {
                return VerifyEmail(incomingOobCode = oobCode)
            }

            return parseRouteKey(routeKey, oobCode)
        }

        fun parseRouteKey(rawKey: String, oobCode: String? = null): AuthRoute? {
            val clean = rawKey.trim().trim('/').lowercase()
            return when (clean) {
                "login" -> Login
                "register", "signup", "sign-up" -> Register
                "forgot-password" -> ForgotPassword
                "check-email" -> CheckEmail(emailMasked = "")
                "verify-email" -> VerifyEmail(incomingOobCode = oobCode)
                "reset-password" -> ResetPassword(oobCode = oobCode)
                "password-reset-success" -> PasswordResetSuccess
                else -> null
            }
        }
    }
}

// ---------------- VALIDATION & PASSWORD POLICY ----------------

enum class PasswordStrength(val label: String, val score: Float) {
    EMPTY("", 0f),
    WEAK("Weak", 0.25f),
    FAIR("Fair", 0.50f),
    GOOD("Good", 0.75f),
    STRONG("Strong", 1.0f)
}

data class PasswordEvaluation(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecial: Boolean,
    val strength: PasswordStrength
) {
    val isValid: Boolean
        get() = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecial
}

object AuthValidation {
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    )
    private val SPECIAL_REGEX = Regex("[^A-Za-z0-9\\s]")

    const val MIN_PASSWORD_LENGTH = 8
    const val MIN_USERNAME_LENGTH = 2
    const val MAX_USERNAME_LENGTH = 40
    const val RESEND_COOLDOWN_SECONDS = 60

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.length in 5..254 && EMAIL_REGEX.matches(trimmed)
    }

    fun isValidUsername(username: String): Boolean {
        val trimmed = username.trim()
        return trimmed.length in MIN_USERNAME_LENGTH..MAX_USERNAME_LENGTH
    }

    fun evaluatePassword(password: String): PasswordEvaluation {
        if (password.isEmpty()) {
            return PasswordEvaluation(
                hasMinLength = false,
                hasUppercase = false,
                hasLowercase = false,
                hasDigit = false,
                hasSpecial = false,
                strength = PasswordStrength.EMPTY
            )
        }
        val hasMinLength = password.length >= MIN_PASSWORD_LENGTH
        val hasUppercase = password.any { it.isUpperCase() }
        val hasLowercase = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = SPECIAL_REGEX.containsMatchIn(password)

        val met = listOf(hasMinLength, hasUppercase, hasLowercase, hasDigit, hasSpecial).count { it }
        val strength = when {
            met <= 2 || !hasMinLength -> PasswordStrength.WEAK
            met == 3 -> PasswordStrength.FAIR
            met == 4 -> PasswordStrength.GOOD
            else -> PasswordStrength.STRONG
        }

        return PasswordEvaluation(
            hasMinLength = hasMinLength,
            hasUppercase = hasUppercase,
            hasLowercase = hasLowercase,
            hasDigit = hasDigit,
            hasSpecial = hasSpecial,
            strength = strength
        )
    }

    fun passwordsMatch(password: String, confirm: String): Boolean =
        password.isNotEmpty() && password == confirm

    fun maskEmail(email: String?): String {
        val trimmed = email?.trim().orEmpty()
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 0 || atIdx >= trimmed.lastIndex) return "your email"
        val local = trimmed.substring(0, atIdx)
        val domain = trimmed.substring(atIdx + 1)
        val visible = local.take(if (local.length <= 2) 1 else 2)
        return "$visible***@$domain"
    }

    fun validateInternalInviteToken(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
        return if (Regex("^[A-Za-z0-9_\\-]{4,64}$").matches(cleaned)) cleaned else null
    }
}

// ---------------- FRIENDLY ERROR MAPPING ----------------

enum class AuthErrorContext {
    SIGN_IN,
    REGISTER,
    PASSWORD_RESET,
    VERIFY_RESET_CODE,
    CONFIRM_RESET,
    VERIFY_EMAIL,
    CHANGE_PASSWORD
}

/**
 * Extracts a safe, standardized Firebase Auth error code (e.g., "auth/too-many-requests")
 * suitable for development logging without exposing emails, passwords, or tokens.
 */
fun safeFirebaseErrorCode(error: Throwable): String? {
    val seq = generateSequence(error) { it.cause }
    for (err in seq) {
        if (err is FirebaseNetworkException) return "auth/network-request-failed"
        if (err is FirebaseTooManyRequestsException) return "auth/too-many-requests"
        if (err is FirebaseAuthException) {
            val raw = err.errorCode.trim().uppercase()
            if (raw.isNotEmpty()) {
                val normalized = raw.removePrefix("ERROR_").lowercase().replace('_', '-')
                return "auth/$normalized"
            }
        }
    }
    // Safe pattern-based classification without ever returning raw error text
    val msg = error.message.orEmpty().uppercase()
    return when {
        "TOO_MANY_ATTEMPTS_TRY_LATER" in msg || "TOO_MANY_REQUESTS" in msg -> "auth/too-many-requests"
        "QUOTA_EXCEEDED" in msg -> "auth/quota-exceeded"
        "APP_CHECK" in msg -> "auth/app-check-error"
        "OPERATION_NOT_ALLOWED" in msg -> "auth/operation-not-allowed"
        "API_KEY_INVALID" in msg || "INVALID_API_KEY" in msg -> "auth/invalid-api-key"
        "APP_NOT_AUTHORIZED" in msg -> "auth/app-not-authorized"
        "NETWORK" in msg && "ERROR" in msg -> "auth/network-request-failed"
        else -> null
    }
}

private fun logSafeAuthError(tag: String, action: String, error: Throwable) {
    if (BuildConfig.DEBUG) {
        val code = safeFirebaseErrorCode(error) ?: error.javaClass.simpleName
        Log.w(tag, "$action failed ($code)")
    }
}

/**
 * Converts Firebase Authentication exceptions into friendly, enumeration-safe messages.
 * Never returns raw Firebase error messages or stack traces to the UI.
 */
fun mapFirebaseAuthError(
    error: Throwable,
    context: AuthErrorContext = AuthErrorContext.SIGN_IN
): String {
    if (error is FirebaseNetworkException) {
        return "Please check your internet connection."
    }
    if (error is FirebaseTooManyRequestsException) {
        return "Too many attempts. Please wait a minute and try again."
    }

    val code = (error as? FirebaseAuthException)?.errorCode.orEmpty().uppercase()

    // Explicit error-code mapping (covers both modern and legacy Firebase Auth codes)
    when (code) {
        "ERROR_INVALID_EMAIL", "INVALID_EMAIL" ->
            return "Please enter a valid email address."

        "ERROR_USER_DISABLED", "USER_DISABLED" ->
            return "Unable to sign in. Please contact support."

        "ERROR_TOO_MANY_REQUESTS", "TOO_MANY_REQUESTS" ->
            return "Too many verification requests. Please wait a few minutes before trying again."

        "ERROR_QUOTA_EXCEEDED", "QUOTA_EXCEEDED" ->
            return "Firebase email sending quota has been exceeded. Please try again later or check Firebase Console quotas."

        "ERROR_NETWORK_REQUEST_FAILED", "NETWORK_REQUEST_FAILED" ->
            return "Please check your internet connection."

        "ERROR_APP_NOT_AUTHORIZED", "APP_NOT_AUTHORIZED" ->
            return "This Android app is not authorized for Firebase Authentication. Check package name and SHA-1 in Firebase Console."

        "ERROR_INVALID_API_KEY", "INVALID_API_KEY", "API_KEY_INVALID" ->
            return "Firebase API key configuration is invalid. Verify app/google-services.json matches your Firebase project."

        "ERROR_APP_CHECK_TOKEN_INVALID", "APP_CHECK_TOKEN_INVALID",
        "ERROR_CAPTCHA_CHECK_FAILED", "ERROR_MISSING_APP_CREDENTIAL",
        "ERROR_INVALID_APP_CREDENTIAL" ->
            return "Security verification (App Check) rejected this request. Register your debug token in Firebase Console."

        "ERROR_INTERNAL_ERROR", "INTERNAL_ERROR" ->
            return "Firebase encountered a temporary server error while sending the email. Please try again shortly."

        "ERROR_WEAK_PASSWORD", "WEAK_PASSWORD" ->
            return "Your password does not meet the requirements."

        "ERROR_UNAUTHORIZED_CONTINUE_URI", "UNAUTHORIZED_CONTINUE_URI",
        "ERROR_UNAUTHORIZED_DOMAIN", "UNAUTHORIZED_DOMAIN" ->
            return "The verification redirect domain is not authorized in Firebase Console."

        "ERROR_INVALID_CONTINUE_URI", "INVALID_CONTINUE_URI",
        "ERROR_MISSING_CONTINUE_URI", "MISSING_CONTINUE_URI" ->
            return "The verification link configuration is invalid. Please contact support."

        "ERROR_USER_TOKEN_EXPIRED", "USER_TOKEN_EXPIRED" ->
            return "Your session has expired. Please sign in again to continue."

        "ERROR_EXPIRED_ACTION_CODE", "EXPIRED_OOB_CODE" ->
            return if (context == AuthErrorContext.VERIFY_EMAIL) {
                "This verification link has expired. Please request a new one."
            } else {
                "This password reset link is invalid or has expired. Please request a new link."
            }

        "ERROR_INVALID_ACTION_CODE", "INVALID_OOB_CODE" ->
            return if (context == AuthErrorContext.VERIFY_EMAIL) {
                "This verification link is invalid or has already been used. Please request a new one."
            } else {
                "This password reset link is invalid or has expired. Please request a new link."
            }

        "ERROR_REQUIRES_RECENT_LOGIN", "CREDENTIAL_TOO_OLD_LOGIN_AGAIN" ->
            return "Please verify your current password and try again."

        "ERROR_WRONG_PASSWORD", "WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL", "INVALID_CREDENTIAL",
        "ERROR_INVALID_LOGIN_CREDENTIALS", "INVALID_LOGIN_CREDENTIALS",
        "ERROR_USER_NOT_FOUND", "USER_NOT_FOUND" -> {
            return when (context) {
                AuthErrorContext.REGISTER ->
                    "We couldn't create your account. Try signing in or resetting your password."
                AuthErrorContext.CHANGE_PASSWORD ->
                    "Your current password is incorrect."
                AuthErrorContext.PASSWORD_RESET ->
                    "If an account exists with this email address, you will receive a password reset link."
                AuthErrorContext.VERIFY_RESET_CODE, AuthErrorContext.CONFIRM_RESET ->
                    "This password reset link is invalid or has expired. Please request a new link."
                AuthErrorContext.VERIFY_EMAIL ->
                    "Your session could not be verified. Please sign in again and tap Resend."
                else ->
                    "Incorrect email or password."
            }
        }

        "ERROR_EMAIL_ALREADY_IN_USE", "EMAIL_EXISTS" -> {
            // Guide existing unverified users without creating duplicate accounts
            return "We couldn't create your account. If you already registered, please sign in to resend your verification email or reset your password."
        }

        "ERROR_OPERATION_NOT_ALLOWED", "OPERATION_NOT_ALLOWED" ->
            return "Email and password authentication is not enabled in Firebase Console yet. Enable it in Authentication -> Sign-in method."

        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            return "We couldn't complete sign-in with this method. Try continuing with Google."
    }

    // Class-based fallback
    return when (error) {
        is FirebaseAuthWeakPasswordException -> "Your password does not meet the requirements."
        is FirebaseAuthActionCodeException ->
            if (context == AuthErrorContext.VERIFY_EMAIL) {
                "This verification link is invalid or has expired. Please request a new one."
            } else {
                "This password reset link is invalid or has expired. Please request a new link."
            }
        is FirebaseAuthUserCollisionException ->
            "We couldn't create your account. If you already registered, please sign in to resend your verification email or reset your password."
        is FirebaseAuthInvalidCredentialsException -> {
            if (context == AuthErrorContext.CHANGE_PASSWORD) {
                "Your current password is incorrect."
            } else {
                "Incorrect email or password."
            }
        }
        is FirebaseAuthInvalidUserException -> {
            when (context) {
                AuthErrorContext.REGISTER ->
                    "We couldn't create your account. Try signing in or resetting your password."
                AuthErrorContext.PASSWORD_RESET ->
                    "If an account exists with this email address, you will receive a password reset link."
                AuthErrorContext.VERIFY_EMAIL ->
                    "Your session is no longer valid. Please sign in again."
                else ->
                    "Incorrect email or password."
            }
        }
        else -> when (context) {
            AuthErrorContext.REGISTER ->
                "We couldn't create your account. Try signing in or resetting your password."
            AuthErrorContext.VERIFY_RESET_CODE, AuthErrorContext.CONFIRM_RESET ->
                "This password reset link is invalid or has expired. Please request a new link."
            AuthErrorContext.CHANGE_PASSWORD ->
                "Unable to update your password right now. Please try again."
            AuthErrorContext.PASSWORD_RESET ->
                "Unable to send a reset email right now. Please try again later."
            AuthErrorContext.VERIFY_EMAIL ->
                "Could not send or check verification right now. Please check your internet connection and try again."
            AuthErrorContext.SIGN_IN ->
                "Unable to sign in right now. Please check your details and try again."
        }
    }
}

// ---------------- PROVIDER & SESSION PREFERENCES ----------------

object AuthSessionPrefs {
    private const val PREFS_NAME = "studyarena_auth_session_prefs"
    private const val KEY_REMEMBER_ME = "remember_me_enabled"

    // Tracks whether this cold process launch has already applied session-only sign-out.
    // Never stores passwords, emails, or tokens.
    @Volatile
    private var processSessionChecked = false

    fun setRememberMe(context: Context, rememberMe: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMEMBER_ME, rememberMe)
            .apply()
    }

    fun isRememberMeEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMEMBER_ME, true)

    /**
     * When the user explicitly unchecked "Remember me" on their last sign-in,
     * sign them out on a fresh cold launch (equivalent to session persistence on Android).
     */
    fun enforceSessionPolicyOnColdStart(context: Context, auth: FirebaseAuth) {
        if (processSessionChecked) return
        processSessionChecked = true
        if (!isRememberMeEnabled(context) && auth.currentUser != null) {
            auth.signOut()
            // Restore default for subsequent interactive sign-ins
            setRememberMe(context, true)
        }
    }
}

fun hasPasswordProvider(user: FirebaseUser?): Boolean =
    user?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true

fun hasGoogleProvider(user: FirebaseUser?): Boolean =
    user?.providerData?.any { it.providerId == "google.com" } == true

fun isGoogleOnlyAccount(user: FirebaseUser?): Boolean =
    user != null && hasGoogleProvider(user) && !hasPasswordProvider(user)

/**
 * Only password-based accounts must complete email verification before entering the dashboard.
 * Existing Google Sign-In accounts remain untouched.
 */
fun requiresEmailVerification(user: FirebaseUser?): Boolean =
    user != null && hasPasswordProvider(user) && !user.isEmailVerified

fun providerSummaryLabel(user: FirebaseUser?): String {
    val hasPwd = hasPasswordProvider(user)
    val hasGoogle = hasGoogleProvider(user)
    return when {
        hasPwd && hasGoogle -> "Google & Email/Password"
        hasPwd -> "Email & Password"
        hasGoogle -> "Google Account"
        else -> "StudyArena Account"
    }
}

// ---------------- VERIFICATION STATE COORDINATOR ----------------

/**
 * Tracks the real Firebase verification email dispatch status so the UI never
 * shows fake success messages or prematurely unmounts Register before
 * sendEmailVerification() finishes.
 */
sealed interface VerificationDispatchStatus {
    data object NotSent : VerificationDispatchStatus
    data object Sending : VerificationDispatchStatus
    data object Sent : VerificationDispatchStatus
    data class Failed(
        val message: String,
        val errorCode: String? = null
    ) : VerificationDispatchStatus
}

sealed interface ResendVerificationResult {
    data object Sent : ResendVerificationResult
    data object AlreadyVerified : ResendVerificationResult
    data class Failed(
        val message: String,
        val errorCode: String? = null
    ) : ResendVerificationResult
}

/**
 * Safe, non-sensitive diagnostics snapshot for the DEBUG-only panel.
 * Never holds passwords, ID tokens, API keys, oobCodes, or verification links.
 */
data class AuthVerificationDiagnostics(
    val requestStatusLabel: String = "Not requested yet",
    val lastActionSource: String = "None",
    val lastErrorCode: String? = null,
    val lastAttemptTimestampMs: Long? = null,
    val lastReloadResult: String = "Not checked yet",
    val lastReloadTimestampMs: Long? = null,
    val attemptCount: Int = 0
)

// ---------------- CENTRALIZED AUTH SESSION & ROUTING GATE ----------------

enum class AuthGateDestination {
    LOADING,
    LOGIN,
    VERIFY_EMAIL,
    ONBOARDING,
    DASHBOARD
}

/**
 * Deterministic protected-route decision engine.
 * Firebase Auth emailVerified is always authoritative; Firestore profile flags
 * never override email verification status.
 */
fun resolveAuthGate(
    loading: Boolean,
    hasUser: Boolean,
    hasPasswordProvider: Boolean,
    emailVerified: Boolean,
    onboardingCompleted: Boolean?,
    isForcedResetAction: Boolean = false
): AuthGateDestination = when {
    loading -> AuthGateDestination.LOADING
    isForcedResetAction -> AuthGateDestination.LOGIN
    !hasUser -> AuthGateDestination.LOGIN
    hasPasswordProvider && !emailVerified -> AuthGateDestination.VERIFY_EMAIL
    onboardingCompleted == null -> AuthGateDestination.LOADING
    !onboardingCompleted -> AuthGateDestination.ONBOARDING
    else -> AuthGateDestination.DASHBOARD
}

/**
 * Centralized reactive snapshot of Firebase Authentication state.
 * Includes a monotonic verificationRevision so UI always updates after
 * reload()/getIdToken(true) even when FirebaseUser keeps the same object reference.
 */
data class AuthSessionState(
    val currentUser: FirebaseUser? = null,
    val uid: String? = null,
    val email: String? = null,
    val loading: Boolean = true,
    val hasPasswordProvider: Boolean = false,
    val emailVerified: Boolean = false,
    val isAdmin: Boolean = false,
    val serverVerifiedUid: String? = null,
    val serverVerifiedEmail: String? = null,
    val verificationRevision: Long = 0L
) {
    val needsEmailVerification: Boolean
        get() = uid != null && hasPasswordProvider && !emailVerified
}

/**
 * Pure state transition function ensuring asynchronous AuthStateListener events
 * with stale cached FirebaseUser fields never downgrade an already server-verified
 * (uid, email) pair back to unverified.
 */
fun computeNextSessionState(
    previous: AuthSessionState,
    uid: String?,
    email: String?,
    hasPasswordProvider: Boolean,
    reportedEmailVerified: Boolean,
    fromServerReload: Boolean,
    currentUser: FirebaseUser? = previous.currentUser,
    loading: Boolean = false,
    isAdmin: Boolean? = null
): AuthSessionState {
    if (uid == null) {
        return AuthSessionState(
            currentUser = null,
            uid = null,
            email = null,
            loading = loading,
            hasPasswordProvider = false,
            emailVerified = false,
            isAdmin = false,
            serverVerifiedUid = null,
            serverVerifiedEmail = null,
            verificationRevision = previous.verificationRevision + 1L
        )
    }

    val sameIdentity = previous.uid == uid &&
        previous.email.orEmpty().equals(email.orEmpty(), ignoreCase = true)
    val hadServerVerifiedSameIdentity = previous.serverVerifiedUid == uid &&
        previous.serverVerifiedEmail.orEmpty().equals(email.orEmpty(), ignoreCase = true)

    val resolvedVerified = when {
        fromServerReload -> reportedEmailVerified
        reportedEmailVerified -> true
        hadServerVerifiedSameIdentity -> true
        else -> false
    }

    val nextServerVerifiedUid = when {
        fromServerReload && reportedEmailVerified -> uid
        fromServerReload && !reportedEmailVerified -> null
        hadServerVerifiedSameIdentity -> previous.serverVerifiedUid
        else -> null
    }
    val nextServerVerifiedEmail = when {
        fromServerReload && reportedEmailVerified -> email
        fromServerReload && !reportedEmailVerified -> null
        hadServerVerifiedSameIdentity -> previous.serverVerifiedEmail
        else -> null
    }

    val resolvedIsAdmin = when {
        isAdmin != null -> isAdmin
        sameIdentity -> previous.isAdmin
        else -> false
    }

    return AuthSessionState(
        currentUser = currentUser,
        uid = uid,
        email = email,
        loading = loading,
        hasPasswordProvider = hasPasswordProvider,
        emailVerified = resolvedVerified,
        isAdmin = resolvedIsAdmin,
        serverVerifiedUid = nextServerVerifiedUid,
        serverVerifiedEmail = nextServerVerifiedEmail,
        verificationRevision = previous.verificationRevision + 1L
    )
}

object AuthVerificationCoordinator {
    const val AUTH_EMULATOR_ENABLED: Boolean = false
    const val AUTO_CHECK_COOLDOWN_MS: Long = 4_000L

    private val _sessionState = MutableStateFlow(AuthSessionState())
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val _isRegisteringInFlight = MutableStateFlow(false)
    val isRegisteringInFlight: StateFlow<Boolean> = _isRegisteringInFlight.asStateFlow()

    private val _isSigningInInFlight = MutableStateFlow(false)
    val isSigningInInFlight: StateFlow<Boolean> = _isSigningInInFlight.asStateFlow()

    private val _dispatchStatus = MutableStateFlow<VerificationDispatchStatus>(VerificationDispatchStatus.NotSent)
    val dispatchStatus: StateFlow<VerificationDispatchStatus> = _dispatchStatus.asStateFlow()

    private val _diagnostics = MutableStateFlow(AuthVerificationDiagnostics())
    val diagnostics: StateFlow<AuthVerificationDiagnostics> = _diagnostics.asStateFlow()

    fun syncSessionFromListener(user: FirebaseUser?) {
        _sessionState.value = computeNextSessionState(
            previous = _sessionState.value,
            uid = user?.uid,
            email = user?.email,
            hasPasswordProvider = hasPasswordProvider(user),
            reportedEmailVerified = user?.isEmailVerified == true,
            fromServerReload = false,
            currentUser = user,
            loading = false
        )
    }

    fun syncSessionFromServerReload(
        user: FirebaseUser?,
        emailVerifiedOverride: Boolean? = null,
        isAdmin: Boolean? = null,
        loading: Boolean = false
    ) {
        _sessionState.value = computeNextSessionState(
            previous = _sessionState.value,
            uid = user?.uid,
            email = user?.email,
            hasPasswordProvider = hasPasswordProvider(user),
            reportedEmailVerified = emailVerifiedOverride ?: (user?.isEmailVerified == true),
            fromServerReload = true,
            currentUser = user,
            loading = loading,
            isAdmin = isAdmin
        )
    }

    fun updateAdminClaimState(uid: String, isAdmin: Boolean) {
        val current = _sessionState.value
        if (current.uid == uid) {
            _sessionState.value = current.copy(
                isAdmin = isAdmin,
                verificationRevision = current.verificationRevision + 1L
            )
        }
    }

    fun setSessionLoading(loading: Boolean) {
        val current = _sessionState.value
        if (current.loading != loading) {
            _sessionState.value = current.copy(loading = loading)
        }
    }

    fun clearSessionState() {
        _isRegisteringInFlight.value = false
        _isSigningInInFlight.value = false
        _dispatchStatus.value = VerificationDispatchStatus.NotSent
        _diagnostics.value = AuthVerificationDiagnostics()
        _sessionState.value = computeNextSessionState(
            previous = _sessionState.value,
            uid = null,
            email = null,
            hasPasswordProvider = false,
            reportedEmailVerified = false,
            fromServerReload = true,
            currentUser = null,
            loading = false,
            isAdmin = false
        )
    }

    fun setRegistering(inFlight: Boolean) {
        _isRegisteringInFlight.value = inFlight
    }

    fun setSigningIn(inFlight: Boolean) {
        _isSigningInInFlight.value = inFlight
    }

    fun markSending(source: String) {
        _dispatchStatus.value = VerificationDispatchStatus.Sending
        _diagnostics.value = _diagnostics.value.copy(
            requestStatusLabel = "Sending request to Firebase...",
            lastActionSource = source,
            lastErrorCode = null,
            lastAttemptTimestampMs = System.currentTimeMillis(),
            attemptCount = _diagnostics.value.attemptCount + 1
        )
    }

    fun setStatus(
        status: VerificationDispatchStatus,
        source: String = _diagnostics.value.lastActionSource
    ) {
        _dispatchStatus.value = status
        val now = System.currentTimeMillis()
        _diagnostics.value = when (status) {
            VerificationDispatchStatus.NotSent -> _diagnostics.value.copy(
                requestStatusLabel = "Not requested yet",
                lastActionSource = source,
                lastErrorCode = null
            )
            VerificationDispatchStatus.Sending -> _diagnostics.value.copy(
                requestStatusLabel = "Sending request to Firebase...",
                lastActionSource = source,
                lastErrorCode = null,
                lastAttemptTimestampMs = now
            )
            VerificationDispatchStatus.Sent -> _diagnostics.value.copy(
                requestStatusLabel = "Accepted by Firebase (awaiting inbox delivery)",
                lastActionSource = source,
                lastErrorCode = null,
                lastAttemptTimestampMs = now
            )
            is VerificationDispatchStatus.Failed -> _diagnostics.value.copy(
                requestStatusLabel = "Failed",
                lastActionSource = source,
                lastErrorCode = status.errorCode ?: "auth/unknown-error",
                lastAttemptTimestampMs = now
            )
        }
    }

    fun recordReloadResult(resultLabel: String, errorCode: String? = null) {
        _diagnostics.value = _diagnostics.value.copy(
            lastReloadResult = resultLabel,
            lastReloadTimestampMs = System.currentTimeMillis(),
            lastErrorCode = errorCode ?: _diagnostics.value.lastErrorCode
        )
    }

    fun markNotSent() {
        _dispatchStatus.value = VerificationDispatchStatus.NotSent
        _diagnostics.value = AuthVerificationDiagnostics()
    }
}

// ---------------- FIREBASE AUTH OPERATIONS (SINGLE SHARED INSTANCE) ----------------

data class RegistrationOutcome(
    val uid: String,
    val emailMasked: String,
    val verificationStatus: VerificationDispatchStatus,
    val profileWarning: String? = null
)

object StudyArenaAuthService {
    private const val TAG = "StudyArenaAuth"

    private val auth: FirebaseAuth
        get() = Firebase.auth

    suspend fun signInWithEmail(
        context: Context,
        email: String,
        password: String,
        rememberMe: Boolean
    ): Result<FirebaseUser> = try {
        val trimmedEmail = email.trim()
        val result = auth.signInWithEmailAndPassword(trimmedEmail, password).await()
        val user = result.user
            ?: return Result.failure(IllegalStateException("Incorrect email or password."))
        AuthSessionPrefs.setRememberMe(context, rememberMe)
        // Always reload user AND force-refresh ID token inside NonCancellable before checking
        // emailVerified so stale cached state or AuthStateListener recompositions cannot
        // falsely redirect an already-verified user back to /verify-email.
        // Never calls sendEmailVerification() during normal login.
        val refreshed = withContext(NonCancellable) {
            var verifiedFromServer: Boolean? = null
            var isAdminFromClaims: Boolean? = null
            try {
                user.reload().await()
                val latestAfterReload = auth.currentUser ?: user
                val tokenResult = latestAfterReload.getIdToken(true).await()
                val finalUser = auth.currentUser ?: latestAfterReload
                isAdminFromClaims = AdminRole.fromClaims(tokenResult.claims).isAuthorized
                verifiedFromServer = finalUser.isEmailVerified
                AuthVerificationCoordinator.recordReloadResult(
                    if (finalUser.isEmailVerified) "Verified" else "Unverified"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = safeFirebaseErrorCode(e)
                logSafeAuthError(TAG, "post-signin reload/token refresh", e)
                AuthVerificationCoordinator.recordReloadResult("Failed", code)
            }
            val latest = auth.currentUser ?: user
            if (verifiedFromServer != null) {
                AuthVerificationCoordinator.syncSessionFromServerReload(
                    user = latest,
                    emailVerifiedOverride = verifiedFromServer,
                    isAdmin = isAdminFromClaims
                )
            } else {
                AuthVerificationCoordinator.syncSessionFromListener(latest)
            }
            latest
        }
        if (requiresEmailVerification(refreshed)) {
            // Do not falsely report that a verification email was just sent on sign-in
            AuthVerificationCoordinator.markNotSent()
        }
        Result.success(refreshed)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logSafeAuthError(TAG, "signInWithEmail", e)
        Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.SIGN_IN)))
    }

    /**
     * Creates the Firebase Auth account and IMMEDIATELY dispatches sendEmailVerification()
     * using Firebase's default hosted verification handler (no custom redirect ActionCodeSettings).
     * Runs inside NonCancellable so AuthStateListener recompositions cannot cancel the email request.
     * Display name updates and Firestore profile writes happen separately and never block verification.
     */
    suspend fun registerWithEmail(
        context: Context,
        username: String,
        email: String,
        password: String
    ): Result<RegistrationOutcome> = withContext(NonCancellable) {
        val trimmedName = username.trim().take(AuthValidation.MAX_USERNAME_LENGTH)
        val trimmedEmail = email.trim()
        val user: FirebaseUser = try {
            val authResult = auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            authResult.user
                ?: return@withContext Result.failure(
                    IllegalStateException("We couldn't create your account. Try signing in or resetting your password.")
                )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSafeAuthError(TAG, "createUserWithEmailAndPassword", e)
            return@withContext Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.REGISTER)))
        }

        AuthSessionPrefs.setRememberMe(context, true)

        // 1. Call sendEmailVerification() IMMEDIATELY on auth.currentUser after account creation.
        // Uses Firebase's default hosted verification handler (no custom redirect ActionCodeSettings).
        AuthVerificationCoordinator.markSending(source = "registration")
        val targetUser = auth.currentUser ?: user
        val verificationStatus: VerificationDispatchStatus = try {
            targetUser.sendEmailVerification().await()
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "sendEmailVerification (register) accepted by Firebase.")
            }
            VerificationDispatchStatus.Sent
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = safeFirebaseErrorCode(e)
            logSafeAuthError(TAG, "sendEmailVerification (register)", e)
            VerificationDispatchStatus.Failed(
                message = mapFirebaseAuthError(e, AuthErrorContext.VERIFY_EMAIL),
                errorCode = code
            )
        }
        AuthVerificationCoordinator.setStatus(verificationStatus, source = "registration")

        // 2. Update display name separately — failure cannot overwrite or undo verification status
        try {
            targetUser.updateProfile(userProfileChangeRequest { displayName = trimmedName }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSafeAuthError(TAG, "updateProfile (displayName)", e)
        }

        // 3. Synchronize centralized auth state with the newly created user
        AuthVerificationCoordinator.syncSessionFromServerReload(
            user = auth.currentUser ?: targetUser,
            emailVerifiedOverride = (auth.currentUser ?: targetUser).isEmailVerified,
            isAdmin = false
        )

        Result.success(
            RegistrationOutcome(
                uid = targetUser.uid,
                emailMasked = AuthValidation.maskEmail(targetUser.email ?: trimmedEmail),
                verificationStatus = verificationStatus
            )
        )
    }

    /**
     * Reloads auth.currentUser, verifies emailVerified is still false,
     * and only then executes sendEmailVerification() via Firebase's default hosted handler.
     */
    suspend fun sendVerificationEmailToCurrentUser(): ResendVerificationResult {
        val user = auth.currentUser
            ?: run {
                val msg = "Please sign in again to resend your verification email."
                AuthVerificationCoordinator.setStatus(
                    VerificationDispatchStatus.Failed(msg, "auth/no-current-user"),
                    source = "resend"
                )
                return ResendVerificationResult.Failed(msg, "auth/no-current-user")
            }

        AuthVerificationCoordinator.markSending(source = "resend")

        // Reload authentication state first
        try {
            user.reload().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = safeFirebaseErrorCode(e)
            logSafeAuthError(TAG, "reload before resendVerification", e)
            val msg = mapFirebaseAuthError(e, AuthErrorContext.VERIFY_EMAIL)
            AuthVerificationCoordinator.recordReloadResult("Failed", code)
            AuthVerificationCoordinator.setStatus(VerificationDispatchStatus.Failed(msg, code), source = "resend")
            return ResendVerificationResult.Failed(msg, code)
        }

        val refreshed = auth.currentUser
            ?: run {
                val msg = "Your session has expired. Please sign in again."
                AuthVerificationCoordinator.recordReloadResult("Session expired", "auth/user-token-expired")
                AuthVerificationCoordinator.setStatus(
                    VerificationDispatchStatus.Failed(msg, "auth/user-token-expired"),
                    source = "resend"
                )
                return ResendVerificationResult.Failed(msg, "auth/user-token-expired")
            }

        if (refreshed.isEmailVerified) {
            var isAdminFromClaims: Boolean? = null
            try {
                val tokenResult = refreshed.getIdToken(true).await()
                isAdminFromClaims = AdminRole.fromClaims(tokenResult.claims).isAuthorized
            } catch (_: Exception) {
                // Non-fatal
            }
            AuthVerificationCoordinator.syncSessionFromServerReload(
                user = auth.currentUser ?: refreshed,
                emailVerifiedOverride = true,
                isAdmin = isAdminFromClaims
            )
            AuthVerificationCoordinator.recordReloadResult("Verified")
            return ResendVerificationResult.AlreadyVerified
        }

        AuthVerificationCoordinator.recordReloadResult("Unverified (ready to send)")

        return try {
            refreshed.sendEmailVerification().await()
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "sendEmailVerification (resend) accepted by Firebase.")
            }
            AuthVerificationCoordinator.setStatus(VerificationDispatchStatus.Sent, source = "resend")
            ResendVerificationResult.Sent
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = safeFirebaseErrorCode(e)
            logSafeAuthError(TAG, "sendEmailVerification (resend)", e)
            val msg = mapFirebaseAuthError(e, AuthErrorContext.VERIFY_EMAIL)
            AuthVerificationCoordinator.setStatus(VerificationDispatchStatus.Failed(msg, code), source = "resend")
            ResendVerificationResult.Failed(msg, code)
        }
    }

    suspend fun applyVerificationActionCode(oobCode: String): Result<Unit> = try {
        auth.applyActionCode(oobCode).await()
        val user = auth.currentUser
        if (user != null) {
            user.reload().await()
            val refreshed = auth.currentUser ?: user
            val tokenResult = refreshed.getIdToken(true).await()
            val isAdmin = AdminRole.fromClaims(tokenResult.claims).isAuthorized
            AuthVerificationCoordinator.syncSessionFromServerReload(
                user = auth.currentUser ?: refreshed,
                emailVerifiedOverride = (auth.currentUser ?: refreshed).isEmailVerified,
                isAdmin = isAdmin
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // If the user already applied this link earlier (e.g. in a browser tab),
        // reload Firebase Auth state so an already-verified account proceeds immediately.
        val existingUser = auth.currentUser
        if (existingUser != null) {
            try {
                existingUser.reload().await()
                val refreshed = auth.currentUser ?: existingUser
                if (refreshed.isEmailVerified) {
                    val tokenResult = refreshed.getIdToken(true).await()
                    val isAdmin = AdminRole.fromClaims(tokenResult.claims).isAuthorized
                    AuthVerificationCoordinator.syncSessionFromServerReload(
                        user = auth.currentUser ?: refreshed,
                        emailVerifiedOverride = true,
                        isAdmin = isAdmin
                    )
                    AuthVerificationCoordinator.recordReloadResult("Verified")
                    return Result.success(Unit)
                }
            } catch (reloadErr: CancellationException) {
                throw reloadErr
            } catch (_: Exception) {
                // Fall through to report the original action-code error
            }
        }
        logSafeAuthError(TAG, "applyActionCode (verifyEmail)", e)
        Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.VERIFY_EMAIL)))
    }

    suspend fun reloadAndCheckEmailVerified(
        forceTokenRefresh: Boolean = true
    ): Result<Boolean> {
        val user = auth.currentUser
            ?: run {
                AuthVerificationCoordinator.clearSessionState()
                AuthVerificationCoordinator.recordReloadResult("No signed-in user", "auth/no-current-user")
                return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
            }
        return withContext(NonCancellable) {
            try {
                user.reload().await()
                val refreshed = auth.currentUser
                    ?: run {
                        AuthVerificationCoordinator.clearSessionState()
                        AuthVerificationCoordinator.recordReloadResult("Session expired", "auth/user-token-expired")
                        return@withContext Result.failure(
                            IllegalStateException("Your session has expired. Please sign in again.")
                        )
                    }
                val isVerified = refreshed.isEmailVerified
                var isAdminFromClaims: Boolean? = null
                if (isVerified || forceTokenRefresh) {
                    try {
                        val tokenResult = refreshed.getIdToken(true).await()
                        isAdminFromClaims = AdminRole.fromClaims(tokenResult.claims).isAuthorized
                    } catch (tokenErr: CancellationException) {
                        throw tokenErr
                    } catch (tokenErr: Exception) {
                        logSafeAuthError(TAG, "getIdToken(true) after reload", tokenErr)
                    }
                }
                val latest = auth.currentUser ?: refreshed
                AuthVerificationCoordinator.syncSessionFromServerReload(
                    user = latest,
                    emailVerifiedOverride = latest.isEmailVerified,
                    isAdmin = isAdminFromClaims
                )
                AuthVerificationCoordinator.recordReloadResult(
                    if (latest.isEmailVerified) "Verified" else "Unverified"
                )
                Result.success(latest.isEmailVerified)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = safeFirebaseErrorCode(e)
                logSafeAuthError(TAG, "reloadAndCheckEmailVerified", e)
                AuthVerificationCoordinator.recordReloadResult("Failed", code)
                Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.VERIFY_EMAIL)))
            }
        }
    }

    /**
     * Always completes quietly with success for non-existent emails to preserve
     * email enumeration protection. Only surfaces network or rate-limit errors.
     */
    suspend fun sendPasswordReset(email: String): Result<Unit> = try {
        auth.sendPasswordResetEmail(email.trim()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthInvalidUserException) {
        // Privacy-preserving: treat unknown account identically to success
        Result.success(Unit)
    } catch (e: Exception) {
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty().uppercase()
        if (code == "ERROR_USER_NOT_FOUND" || code == "USER_NOT_FOUND") {
            Result.success(Unit)
        } else {
            Log.w(TAG, "Password reset request failed: ${code.ifBlank { e.javaClass.simpleName }}")
            Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.PASSWORD_RESET)))
        }
    }

    suspend fun verifyPasswordResetCodeSafe(oobCode: String): Result<String> = try {
        val masked = AuthValidation.maskEmail(auth.verifyPasswordResetCode(oobCode).await())
        Result.success(masked)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Reset code verification failed: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
        Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.VERIFY_RESET_CODE)))
    }

    suspend fun confirmPasswordResetSafe(oobCode: String, newPassword: String): Result<Unit> = try {
        auth.confirmPasswordReset(oobCode, newPassword).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Confirm password reset failed: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
        Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.CONFIRM_RESET)))
    }

    suspend fun reauthenticateAndUpdatePassword(
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in again to change your password."))
        val email = user.email
        if (email.isNullOrBlank() || !hasPasswordProvider(user)) {
            return Result.failure(
                IllegalStateException("Password changes are only available for email and password accounts.")
            )
        }
        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            user.getIdToken(true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Password update failed: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
            Result.failure(IllegalStateException(mapFirebaseAuthError(e, AuthErrorContext.CHANGE_PASSWORD)))
        }
    }
}
