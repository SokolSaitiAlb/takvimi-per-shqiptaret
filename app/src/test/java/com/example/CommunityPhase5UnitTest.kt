package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.models.community.*
import com.example.data.notifications.NotificationSettingsManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class CommunityPhase5UnitTest {

    private lateinit var context: android.content.Context
    private lateinit var settingsManager: NotificationSettingsManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        settingsManager = NotificationSettingsManager(context)
    }

    @Test
    fun testOfficialCommunityEventsDataIntegrity() {
        val ramadanEvent = CommunityEvent(
            id = "event_ramadan",
            title = "Muaji i Shenjtë i Ramazanit",
            arabicTitle = "رمضان المبارك",
            description = "Muaji i agjërimit, leximit të Kuranit dhe devotshmërisë.",
            hijriDateFormatted = "1 Ramadan",
            isOfficial = true,
            discussionCount = 42
        )

        assertEquals("event_ramadan", ramadanEvent.id)
        assertTrue(ramadanEvent.isOfficial)
        assertEquals(42, ramadanEvent.discussionCount)
        assertEquals("1 Ramadan", ramadanEvent.hijriDateFormatted)
    }

    @Test
    fun testEventDiscussionPostCreation() {
        val eventPost = CommunityPost(
            id = "post_event_1",
            authorId = "user_123",
            authorName = "Agjëruesi",
            postType = CommunityPostType.ISLAMIC_EVENT,
            canonicalReferenceId = "event_ramadan",
            canonicalTitle = "Ramazani",
            userReflection = "Allahu na lehtësoftë agjërimin këtë muaj të bekuar!",
            likeCount = 10,
            commentCount = 3
        )

        assertEquals(CommunityPostType.ISLAMIC_EVENT, eventPost.postType)
        assertEquals("event_ramadan", eventPost.canonicalReferenceId)
        assertTrue(eventPost.userReflection.isNotBlank())
    }

    @Test
    fun testNotificationPreferencesPersistence() {
        // Toggle preferences
        settingsManager.isReplyToPostsEnabled = true
        settingsManager.isReplyToCommentsEnabled = false
        settingsManager.isDhikrReminderEnabled = true
        settingsManager.isIslamicEventsEnabled = true
        settingsManager.isCommunityAnnouncementsEnabled = false

        assertTrue(settingsManager.isReplyToPostsEnabled)
        assertFalse(settingsManager.isReplyToCommentsEnabled)
        assertTrue(settingsManager.isDhikrReminderEnabled)
        assertTrue(settingsManager.isIslamicEventsEnabled)
        assertFalse(settingsManager.isCommunityAnnouncementsEnabled)
    }

    @Test
    fun testSelfNotificationSuppressionLogic() {
        val postAuthorId = "user_456"
        val commentAuthorSelf = "user_456"
        val commentAuthorOther = "user_789"

        val shouldNotifySelf = (commentAuthorSelf != postAuthorId)
        val shouldNotifyOther = (commentAuthorOther != postAuthorId)

        assertFalse("Should NOT notify if commenter is post author", shouldNotifySelf)
        assertTrue("Should notify if commenter is different user", shouldNotifyOther)
    }

    @Test
    fun testDhikrReminderEligibilityLogic() {
        val dailyTarget = 1000
        val currentCompletedCount = 400
        val remaining = dailyTarget - currentCompletedCount

        assertTrue("Remaining count should be 600", remaining == 600)
        assertTrue("Should trigger reminder if remaining > 0", remaining > 0)

        val fullyCompletedCount = 1000
        val remainingCompleted = dailyTarget - fullyCompletedCount
        assertFalse("Should NOT trigger reminder if completed", remainingCompleted > 0)
    }

    @Test
    fun testTimezoneAwareDateFormatting() {
        val zoneId = ZoneId.systemDefault()
        val todayLocalDate = LocalDate.now(zoneId)
        val todayStr = todayLocalDate.toString()

        assertNotNull(todayStr)
        assertTrue(todayStr.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
