package com.example.admin

import com.example.admin.data.FirebaseUserProfile
import com.example.admin.data.TrackedAppCatalog
import com.example.admin.util.DhakaTimeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminUnitTest {

    @Test
    fun `authorized admin email matches Hamja Edu account`() {
        assertEquals("amirhamja901397@gmail.com", AdminApp.AUTHORIZED_ADMIN_EMAIL)
        assertEquals("guidebookbd", AdminApp.FIREBASE_PROJECT_ID)
    }

    @Test
    fun `user suspension status flag reflects status string`() {
        val activeUser = FirebaseUserProfile(uid = "u1", status = "active")
        val suspendedUser = FirebaseUserProfile(uid = "u2", status = "suspended")

        assertFalse(activeUser.isSuspended)
        assertTrue(suspendedUser.isSuspended)
    }

    @Test
    fun `tracked app catalog includes all six core social and gaming targets`() {
        val ids = TrackedAppCatalog.targets.map { it.id }.toSet()
        assertEquals(
            setOf("facebook", "instagram", "youtube", "tiktok", "snapchat", "gaming_apps"),
            ids
        )
    }

    @Test
    fun `dhaka time helper computes weekday key and grid accurately`() {
        assertEquals("weekly_friday", DhakaTimeHelper.dayOfWeekKey("2026-11-27"))
        val grid = DhakaTimeHelper.monthDaysGrid(2026, 10) // November 2026
        assertEquals(30, grid.filterNotNull().size)
    }
}
