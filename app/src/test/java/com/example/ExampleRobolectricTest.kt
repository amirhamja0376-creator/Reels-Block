package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.ReelsBlockDatabase
import com.example.data.model.EducationalContentCatalog
import com.example.data.model.MotivationalMessages
import com.example.data.model.SupportedAppCatalog
import com.example.data.repository.ReelsBlockRepository
import com.example.service.ContentClassification
import com.example.service.EducationalContentClassifier
import com.example.util.PermissionChecker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app branding and mission strings match Hamja Edu specification`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Reels Block", context.getString(R.string.app_name))
        assertEquals("Created by Hamja Edu", context.getString(R.string.brand_created_by))
        assertEquals("Developed by Hamja Edu.", context.getString(R.string.brand_developed_by))
        assertEquals(
            "Helping people build better digital habits through technology.",
            context.getString(R.string.brand_mission)
        )
    }

    @Test
    fun `accessibility service reports inactive by default when not enabled in system settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val status = PermissionChecker.checkAll(context)
        assertFalse(status.isAccessibilityActive)
    }

    @Test
    fun `educational classifier allows enabled study topics and restricts entertainment`() {
        val allCats = EducationalContentCatalog.defaultEnabledCategoryIds

        val codingResult = EducationalContentClassifier.classifyText(
            rawVisibleText = "Learn Kotlin and Android Programming tutorial",
            studyModeEnabled = true,
            enabledEducationalCategoryIds = allCats
        )
        assertTrue(codingResult is ContentClassification.EducationalAllowed)

        val comedyResult = EducationalContentClassifier.classifyText(
            rawVisibleText = "Hilarious viral prank comedy meme challenge",
            studyModeEnabled = true,
            enabledEducationalCategoryIds = allCats
        )
        assertTrue(comedyResult is ContentClassification.Restricted)

        val unverifiedResult = EducationalContentClassifier.classifyText(
            rawVisibleText = "",
            studyModeEnabled = true,
            enabledEducationalCategoryIds = allCats
        )
        assertTrue(unverifiedResult is ContentClassification.Restricted)

        // When Study Mode is disabled, even educational captions are blocked strictly
        val strictResult = EducationalContentClassifier.classifyText(
            rawVisibleText = "Physics thermodynamics lecture",
            studyModeEnabled = false,
            enabledEducationalCategoryIds = allCats
        )
        assertTrue(strictResult is ContentClassification.Restricted)
    }

    @Test
    fun `motivational message rotation never repeats consecutive messages`() {
        var lastId = -1
        repeat(50) {
            val next = MotivationalMessages.pickNextMessage(lastId)
            assertNotEquals(lastId, next.id)
            assertTrue(next.bengaliText.isNotBlank())
            lastId = next.id
        }
    }

    @Test
    fun `recording block and productivity events updates Room counters accurately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ReelsBlockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ReelsBlockRepository(db.blockEventDao(), db.productivityEventDao())
            val instagram = SupportedAppCatalog.allApps.first { it.id == "instagram" }
            val facebook = SupportedAppCatalog.allApps.first { it.id == "facebook" }

            repo.recordBlockEvent(instagram, "com.instagram.android")
            repo.recordBlockEvent(facebook, "com.facebook.katana")
            repo.recordMotivationalMessageShown("instagram", "Entertainment Reels")
            repo.recordEducationalContentAllowed("youtube", "Physics and Chemistry")
            repo.recordStudySessionMinutes(15, "Study Focus")

            assertEquals(2, repo.observeTotalBlockedCount().first())
            assertEquals(2, repo.observeTodayBlockedCount().first())
            assertEquals(2, repo.observeRecentEvents().first().size)
            assertEquals(1, repo.observeTotalMotivationalMessages()!!.first())
            assertEquals(1, repo.observeTodayEducationalAllowedCount()!!.first())
            assertEquals(15, repo.observeTodayStudyMinutes()!!.first())

            repo.clearHistory()
            assertEquals(0, repo.observeTotalBlockedCount().first())
            assertEquals(0, repo.observeTotalMotivationalMessages()!!.first())
        } finally {
            db.close()
        }
    }
}
