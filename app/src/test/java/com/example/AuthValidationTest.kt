package com.example

import com.example.ui.auth.AuthErrorContext
import com.example.ui.auth.AuthGateDestination
import com.example.ui.auth.AuthRoute
import com.example.ui.auth.AuthSessionState
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.ui.auth.PasswordStrength
import com.example.ui.auth.VerificationDispatchStatus
import com.example.ui.auth.computeNextSessionState
import com.example.ui.auth.mapFirebaseAuthError
import com.example.ui.auth.resolveAuthGate
import com.example.ui.auth.safeFirebaseErrorCode
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthValidationTest {

    @Test
    fun emailValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(AuthValidation.isValidEmail("student@example.com"))
        assertTrue(AuthValidation.isValidEmail("user.name+tag@study-arena.edu.in"))
        assertFalse(AuthValidation.isValidEmail(""))
        assertFalse(AuthValidation.isValidEmail("not-an-email"))
        assertFalse(AuthValidation.isValidEmail("missing@domain"))
        assertFalse(AuthValidation.isValidEmail("@example.com"))
    }

    @Test
    fun usernameValidation_enforcesBounds() {
        assertFalse(AuthValidation.isValidUsername("A"))
        assertTrue(AuthValidation.isValidUsername("Arjun"))
        assertTrue(AuthValidation.isValidUsername("A".repeat(40)))
        assertFalse(AuthValidation.isValidUsername("A".repeat(41)))
    }

    @Test
    fun passwordPolicy_evaluatesStrengthAndRequirements() {
        val empty = AuthValidation.evaluatePassword("")
        assertEquals(PasswordStrength.EMPTY, empty.strength)
        assertFalse(empty.isValid)

        val weak = AuthValidation.evaluatePassword("abc123")
        assertEquals(PasswordStrength.WEAK, weak.strength)
        assertFalse(weak.isValid)

        val fair = AuthValidation.evaluatePassword("abcdefgh")
        assertFalse(fair.isValid)
        assertTrue(fair.hasMinLength)
        assertTrue(fair.hasLowercase)
        assertFalse(fair.hasUppercase)

        val good = AuthValidation.evaluatePassword("Abcdefg1")
        assertEquals(PasswordStrength.GOOD, good.strength)
        assertFalse(good.isValid) // Missing special char

        val strong = AuthValidation.evaluatePassword("StudyArena#2026")
        assertEquals(PasswordStrength.STRONG, strong.strength)
        assertTrue(strong.isValid)
    }

    @Test
    fun passwordsMatch_checksEqualityAndNonEmpty() {
        assertFalse(AuthValidation.passwordsMatch("", ""))
        assertFalse(AuthValidation.passwordsMatch("Secret#1", "Secret#2"))
        assertTrue(AuthValidation.passwordsMatch("Secret#1", "Secret#1"))
    }

    @Test
    fun maskEmail_masksLocalPartSafely() {
        assertEquals("st***@example.com", AuthValidation.maskEmail("student@example.com"))
        assertEquals("a***@example.com", AuthValidation.maskEmail("ab@example.com"))
        assertEquals("your email", AuthValidation.maskEmail("invalid"))
        assertEquals("your email", AuthValidation.maskEmail(null))
    }

    @Test
    fun inviteTokenValidation_rejectsUnsafeStrings() {
        assertEquals("ARENA_2026", AuthValidation.validateInternalInviteToken("ARENA_2026"))
        assertNull(AuthValidation.validateInternalInviteToken("https://evil.example/steal"))
        assertNull(AuthValidation.validateInternalInviteToken("a"))
        assertNull(AuthValidation.validateInternalInviteToken("bad token!"))
    }

    @Test
    fun authRouteParser_resolvesAllSevenRoutes() {
        assertEquals(AuthRoute.Login, AuthRoute.parseRouteKey("login"))
        assertEquals(AuthRoute.Register, AuthRoute.parseRouteKey("register"))
        assertEquals(AuthRoute.ForgotPassword, AuthRoute.parseRouteKey("forgot-password"))
        assertTrue(AuthRoute.parseRouteKey("check-email") is AuthRoute.CheckEmail)
        assertTrue(AuthRoute.parseRouteKey("verify-email") is AuthRoute.VerifyEmail)
        assertEquals(
            AuthRoute.ResetPassword("sample-code-123"),
            AuthRoute.parseRouteKey("/reset-password", "sample-code-123")
        )
        assertEquals(AuthRoute.PasswordResetSuccess, AuthRoute.parseRouteKey("password-reset-success"))
        assertNull(AuthRoute.parseRouteKey("unknown-route"))
    }

    @Test
    fun errorMapper_returnsFriendlyEnumerationSafeMessages() {
        assertEquals(
            "Please check your internet connection.",
            mapFirebaseAuthError(FirebaseNetworkException("raw network error"))
        )
        assertEquals(
            "Please enter a valid email address.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_INVALID_EMAIL", "raw"))
        )
        assertEquals(
            "Incorrect email or password.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_USER_NOT_FOUND", "raw"), AuthErrorContext.SIGN_IN)
        )
        assertEquals(
            "We couldn't create your account. If you already registered, please sign in to resend your verification email or reset your password.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_EMAIL_ALREADY_IN_USE", "raw"), AuthErrorContext.REGISTER)
        )
        assertEquals(
            "Your password does not meet the requirements.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_WEAK_PASSWORD", "raw"), AuthErrorContext.REGISTER)
        )
        assertEquals(
            "Too many verification requests. Please wait a few minutes before trying again.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_TOO_MANY_REQUESTS", "raw"))
        )
        assertEquals(
            "Firebase email sending quota has been exceeded. Please try again later or check Firebase Console quotas.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_QUOTA_EXCEEDED", "raw"))
        )
        assertEquals(
            "This Android app is not authorized for Firebase Authentication. Check package name and SHA-1 in Firebase Console.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_APP_NOT_AUTHORIZED", "raw"))
        )
        assertEquals(
            "Firebase API key configuration is invalid. Verify app/google-services.json matches your Firebase project.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_INVALID_API_KEY", "raw"))
        )
        assertEquals(
            "Security verification (App Check) rejected this request. Register your debug token in Firebase Console.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_APP_CHECK_TOKEN_INVALID", "raw"))
        )
        assertEquals(
            "Firebase encountered a temporary server error while sending the email. Please try again shortly.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_INTERNAL_ERROR", "raw"))
        )
        assertEquals(
            "Unable to sign in. Please contact support.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_USER_DISABLED", "raw"))
        )
        assertEquals(
            "This password reset link is invalid or has expired. Please request a new link.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_EXPIRED_ACTION_CODE", "raw"), AuthErrorContext.CONFIRM_RESET)
        )
        assertEquals(
            "The verification redirect domain is not authorized in Firebase Console.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_UNAUTHORIZED_CONTINUE_URI", "raw"), AuthErrorContext.VERIFY_EMAIL)
        )
        assertEquals(
            "The verification link configuration is invalid. Please contact support.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_INVALID_CONTINUE_URI", "raw"), AuthErrorContext.VERIFY_EMAIL)
        )
        assertEquals(
            "Your session has expired. Please sign in again to continue.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_USER_TOKEN_EXPIRED", "raw"), AuthErrorContext.VERIFY_EMAIL)
        )
        assertEquals(
            "Email and password authentication is not enabled in Firebase Console yet. Enable it in Authentication -> Sign-in method.",
            mapFirebaseAuthError(FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "raw"), AuthErrorContext.VERIFY_EMAIL)
        )
        assertEquals(
            "auth/too-many-requests",
            safeFirebaseErrorCode(FirebaseAuthException("ERROR_TOO_MANY_REQUESTS", "raw"))
        )
        assertEquals(
            "auth/quota-exceeded",
            safeFirebaseErrorCode(IllegalStateException("QUOTA_EXCEEDED for project secret-free"))
        )
        assertEquals(
            "auth/app-check-error",
            safeFirebaseErrorCode(RuntimeException("Firebase APP_CHECK token rejected"))
        )
        assertEquals(
            "auth/network-request-failed",
            safeFirebaseErrorCode(RuntimeException("wrapper", FirebaseNetworkException("raw")))
        )
        assertNull(safeFirebaseErrorCode(IllegalStateException("some arbitrary message with token=xyz")))
        assertNotNull(
            mapFirebaseAuthError(IllegalStateException("internal stack trace"), AuthErrorContext.SIGN_IN)
        )
    }

    @Test
    fun verificationCoordinator_tracksStatusWithoutEmulator() {
        assertFalse(AuthVerificationCoordinator.AUTH_EMULATOR_ENABLED)

        AuthVerificationCoordinator.markNotSent()
        assertEquals(VerificationDispatchStatus.NotSent, AuthVerificationCoordinator.dispatchStatus.value)
        assertNull(AuthVerificationCoordinator.diagnostics.value.lastErrorCode)
        assertEquals(0, AuthVerificationCoordinator.diagnostics.value.attemptCount)

        AuthVerificationCoordinator.markSending(source = "registration")
        assertEquals(VerificationDispatchStatus.Sending, AuthVerificationCoordinator.dispatchStatus.value)
        assertEquals("registration", AuthVerificationCoordinator.diagnostics.value.lastActionSource)
        assertEquals(1, AuthVerificationCoordinator.diagnostics.value.attemptCount)

        AuthVerificationCoordinator.setStatus(
            VerificationDispatchStatus.Failed("Rate limited", "auth/too-many-requests"),
            source = "resend"
        )
        assertEquals("auth/too-many-requests", AuthVerificationCoordinator.diagnostics.value.lastErrorCode)
        assertEquals("Failed", AuthVerificationCoordinator.diagnostics.value.requestStatusLabel)

        AuthVerificationCoordinator.markNotSent()
        assertEquals(VerificationDispatchStatus.NotSent, AuthVerificationCoordinator.dispatchStatus.value)
        assertNull(AuthVerificationCoordinator.diagnostics.value.lastErrorCode)

        AuthVerificationCoordinator.setSigningIn(true)
        assertTrue(AuthVerificationCoordinator.isSigningInInFlight.value)
        AuthVerificationCoordinator.setSigningIn(false)
        assertFalse(AuthVerificationCoordinator.isSigningInInFlight.value)
    }

    @Test
    fun resolveAuthGate_enforcesExactRedirectOrder() {
        // Loading always wins
        assertEquals(
            AuthGateDestination.LOADING,
            resolveAuthGate(
                loading = true,
                hasUser = false,
                hasPasswordProvider = false,
                emailVerified = false,
                onboardingCompleted = null
            )
        )
        // Unauthenticated -> Login
        assertEquals(
            AuthGateDestination.LOGIN,
            resolveAuthGate(
                loading = false,
                hasUser = false,
                hasPasswordProvider = false,
                emailVerified = false,
                onboardingCompleted = false
            )
        )
        // Unverified email/password user -> Verify Email
        assertEquals(
            AuthGateDestination.VERIFY_EMAIL,
            resolveAuthGate(
                loading = false,
                hasUser = true,
                hasPasswordProvider = true,
                emailVerified = false,
                onboardingCompleted = true
            )
        )
        // Verified user awaiting profile load -> Loading
        assertEquals(
            AuthGateDestination.LOADING,
            resolveAuthGate(
                loading = false,
                hasUser = true,
                hasPasswordProvider = true,
                emailVerified = true,
                onboardingCompleted = null
            )
        )
        // Verified user with incomplete onboarding -> Onboarding
        assertEquals(
            AuthGateDestination.ONBOARDING,
            resolveAuthGate(
                loading = false,
                hasUser = true,
                hasPasswordProvider = true,
                emailVerified = true,
                onboardingCompleted = false
            )
        )
        // Verified user with complete onboarding -> Dashboard
        assertEquals(
            AuthGateDestination.DASHBOARD,
            resolveAuthGate(
                loading = false,
                hasUser = true,
                hasPasswordProvider = true,
                emailVerified = true,
                onboardingCompleted = true
            )
        )
        // Google-only user bypasses email verification screen
        assertEquals(
            AuthGateDestination.DASHBOARD,
            resolveAuthGate(
                loading = false,
                hasUser = true,
                hasPasswordProvider = false,
                emailVerified = false,
                onboardingCompleted = true
            )
        )
    }

    @Test
    fun computeNextSessionState_preventsStaleListenerDowngradeAndResetsProperly() {
        val initial = AuthSessionState()

        // 1. Fresh registration: unverified password user
        val registered = computeNextSessionState(
            previous = initial,
            uid = "u1",
            email = "student@example.com",
            hasPasswordProvider = true,
            reportedEmailVerified = false,
            fromServerReload = true,
            currentUser = null,
            loading = false,
            isAdmin = false
        )
        assertFalse(registered.emailVerified)
        assertTrue(registered.needsEmailVerification)

        // 2. User verifies email -> server reload confirms true
        val verified = computeNextSessionState(
            previous = registered,
            uid = "u1",
            email = "student@example.com",
            hasPasswordProvider = true,
            reportedEmailVerified = true,
            fromServerReload = true,
            currentUser = null,
            loading = false,
            isAdmin = true
        )
        assertTrue(verified.emailVerified)
        assertFalse(verified.needsEmailVerification)
        assertTrue(verified.isAdmin)
        assertTrue(verified.verificationRevision > registered.verificationRevision)

        // 3. Stale AuthStateListener fires for same (uid, email) with cached false -> stays verified!
        val afterStaleListener = computeNextSessionState(
            previous = verified,
            uid = "u1",
            email = "student@example.com",
            hasPasswordProvider = true,
            reportedEmailVerified = false,
            fromServerReload = false,
            currentUser = null,
            loading = false
        )
        assertTrue(afterStaleListener.emailVerified)
        assertFalse(afterStaleListener.needsEmailVerification)
        assertTrue(afterStaleListener.isAdmin)

        // 4. Server reload reporting false for changed email DOES require verification again
        val afterEmailChange = computeNextSessionState(
            previous = afterStaleListener,
            uid = "u1",
            email = "newaddress@example.com",
            hasPasswordProvider = true,
            reportedEmailVerified = false,
            fromServerReload = true,
            currentUser = null,
            loading = false
        )
        assertFalse(afterEmailChange.emailVerified)
        assertTrue(afterEmailChange.needsEmailVerification)

        // 5. Logout clears all session state cleanly
        val signedOut = computeNextSessionState(
            previous = afterStaleListener,
            uid = null,
            email = null,
            hasPasswordProvider = false,
            reportedEmailVerified = false,
            fromServerReload = true,
            currentUser = null,
            loading = false,
            isAdmin = false
        )
        assertNull(signedOut.uid)
        assertFalse(signedOut.emailVerified)
        assertFalse(signedOut.isAdmin)
        assertFalse(signedOut.needsEmailVerification)

        // 6. Re-login as verified user proceeds directly to dashboard without repeat verification
        val reloginVerified = computeNextSessionState(
            previous = signedOut,
            uid = "u1",
            email = "student@example.com",
            hasPasswordProvider = true,
            reportedEmailVerified = true,
            fromServerReload = true,
            currentUser = null,
            loading = false,
            isAdmin = false
        )
        assertTrue(reloginVerified.emailVerified)
        assertFalse(reloginVerified.needsEmailVerification)
        assertEquals(
            AuthGateDestination.DASHBOARD,
            resolveAuthGate(
                loading = reloginVerified.loading,
                hasUser = reloginVerified.uid != null,
                hasPasswordProvider = reloginVerified.hasPasswordProvider,
                emailVerified = reloginVerified.emailVerified,
                onboardingCompleted = true
            )
        )
    }
}
