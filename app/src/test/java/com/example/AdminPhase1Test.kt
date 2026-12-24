package com.example

import android.net.Uri
import com.example.model.AdminRole
import com.example.model.AdminRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdminPhase1Test {

    @Test
    fun adminRole_fromClaimMapsStrictly() {
        assertEquals(AdminRole.SUPER_ADMIN, AdminRole.fromClaim("super_admin"))
        assertEquals(AdminRole.CONTENT_MANAGER, AdminRole.fromClaim("content_manager"))
        assertEquals(AdminRole.MODERATOR, AdminRole.fromClaim("moderator"))
        assertEquals(AdminRole.ANALYTICS_VIEWER, AdminRole.fromClaim("analytics_viewer"))
        assertEquals(AdminRole.NONE, AdminRole.fromClaim("student"))
        assertEquals(AdminRole.NONE, AdminRole.fromClaim(""))
        assertEquals(AdminRole.NONE, AdminRole.fromClaim(null))
    }

    @Test
    fun adminRole_fromClaimsRequiresVerifiedAdminFlag() {
        assertEquals(
            AdminRole.SUPER_ADMIN,
            AdminRole.fromClaims(mapOf("admin" to true, "role" to "super_admin"))
        )
        assertEquals(
            AdminRole.CONTENT_MANAGER,
            AdminRole.fromClaims(mapOf("admin" to true, "role" to "content_manager"))
        )
        assertEquals(
            AdminRole.SUPER_ADMIN,
            AdminRole.fromClaims(mapOf("adminRole" to "super_admin"))
        )
        assertEquals(
            AdminRole.NONE,
            AdminRole.fromClaims(mapOf("admin" to false, "role" to "super_admin"))
        )
        assertEquals(
            AdminRole.NONE,
            AdminRole.fromClaims(mapOf("admin" to false, "adminRole" to "super_admin"))
        )
        assertEquals(
            AdminRole.NONE,
            AdminRole.fromClaims(mapOf("role" to "super_admin"))
        )
        assertEquals(
            AdminRole.NONE,
            AdminRole.fromClaims(mapOf("admin" to true, "role" to "student"))
        )
        assertEquals(
            AdminRole.NONE,
            AdminRole.fromClaims(emptyMap())
        )
    }

    @Test
    fun studentRole_cannotAccessProtectedAdminRoutes() {
        val protectedRoutes = listOf(
            AdminRoute.Dashboard,
            AdminRoute.Analytics,
            AdminRoute.Users,
            AdminRoute.UserDetail("abc"),
            AdminRoute.QuestionBank,
            AdminRoute.CreateQuestion,
            AdminRoute.ImportQuestions,
            AdminRoute.AiGenerator,
            AdminRoute.Exams,
            AdminRoute.Subjects,
            AdminRoute.Chapters,
            AdminRoute.MockTests,
            AdminRoute.CreateMockTest,
            AdminRoute.Battles,
            AdminRoute.Subscriptions,
            AdminRoute.Revenue,
            AdminRoute.AiManagement,
            AdminRoute.Notifications,
            AdminRoute.Reports,
            AdminRoute.FeatureControls,
            AdminRoute.Administrators,
            AdminRoute.ActivityLogs,
            AdminRoute.Settings
        )
        assertTrue(AdminRole.NONE.canAccess(AdminRoute.Login))
        assertTrue(AdminRole.NONE.canAccess(AdminRoute.AccessDenied))
        protectedRoutes.forEach { route ->
            assertFalse("Student role must be blocked from ${route.path}", AdminRole.NONE.canAccess(route))
            assertTrue("Super Admin must access ${route.path}", AdminRole.SUPER_ADMIN.canAccess(route))
        }
    }

    @Test
    fun adminRoute_fromUriParsesLoginAccessDeniedAndDashboard() {
        assertEquals(AdminRoute.Login, AdminRoute.fromUri(Uri.parse("studyarena://admin/login")))
        assertEquals(AdminRoute.AccessDenied, AdminRoute.fromUri(Uri.parse("studyarena://admin/access-denied")))
        assertEquals(AdminRoute.Dashboard, AdminRoute.fromUri(Uri.parse("studyarena://admin/dashboard")))
        assertEquals(AdminRoute.Login, AdminRoute.fromUri(Uri.parse("https://studyarena.app/admin/login")))
        assertEquals(AdminRoute.AccessDenied, AdminRoute.fromUri(Uri.parse("https://studyarena.app/admin/access-denied")))
        assertNull(AdminRoute.fromUri(Uri.parse("https://studyarena.app/login")))
    }
}
