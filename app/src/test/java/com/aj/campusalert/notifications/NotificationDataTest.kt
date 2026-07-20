package com.aj.campusalert.notifications

import androidx.core.app.NotificationCompat
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RED Phase — Tests for NotificationData factory.
 * These will fail because createNotificationData doesn't exist yet.
 */
class NotificationDataTest {

    // --- LOCKDOWN ---

    @Test
    fun `lockdown notification has correct title`() {
        val data = createNotificationData("LOCKDOWN")
        assertEquals("Lockdown Alert", data.title)
    }

    @Test
    fun `lockdown notification has correct body`() {
        val data = createNotificationData("LOCKDOWN")
        assertEquals("A lockdown is in effect at your school.", data.body)
    }

    @Test
    fun `lockdown notification is ongoing`() {
        val data = createNotificationData("LOCKDOWN")
        assertTrue("Lockdown notification should be ongoing", data.isOngoing)
    }

    @Test
    fun `lockdown notification does not auto-cancel`() {
        val data = createNotificationData("LOCKDOWN")
        assertFalse("Lockdown notification should not auto-cancel", data.autoCancel)
    }

    @Test
    fun `lockdown notification has high priority`() {
        val data = createNotificationData("LOCKDOWN")
        assertEquals("Lockdown should have PRIORITY_HIGH", NotificationCompat.PRIORITY_HIGH, data.priority)
    }

    @Test
    fun `lockdown notification has long vibration pattern`() {
        val data = createNotificationData("LOCKDOWN")
        val expectedPattern = longArrayOf(0, 1000, 500, 1000)
        assertArrayEquals("Lockdown vibration should be long repeating pattern", expectedPattern, data.vibrationPattern)
    }

    // --- ALL_CLEAR ---

    @Test
    fun `all_clear notification has correct title`() {
        val data = createNotificationData("ALL_CLEAR")
        assertEquals("All Clear", data.title)
    }

    @Test
    fun `all_clear notification has correct body`() {
        val data = createNotificationData("ALL_CLEAR")
        assertEquals("The lockdown has been lifted.", data.body)
    }

    @Test
    fun `all_clear notification is not ongoing`() {
        val data = createNotificationData("ALL_CLEAR")
        assertFalse("All Clear notification should not be ongoing", data.isOngoing)
    }

    @Test
    fun `all_clear notification auto-cancels`() {
        val data = createNotificationData("ALL_CLEAR")
        assertTrue("All Clear notification should auto-cancel", data.autoCancel)
    }

    @Test
    fun `all_clear notification has default priority`() {
        val data = createNotificationData("ALL_CLEAR")
        assertEquals("All Clear should have PRIORITY_DEFAULT", NotificationCompat.PRIORITY_DEFAULT, data.priority)
    }

    @Test
    fun `all_clear notification has short vibration pattern`() {
        val data = createNotificationData("ALL_CLEAR")
        val expectedPattern = longArrayOf(0, 200, 100, 200)
        assertArrayEquals("All Clear vibration should be short double buzz", expectedPattern, data.vibrationPattern)
    }

    // --- Equals / HashCode ---

    @Test
    fun `two lockdown data instances are equal`() {
        val data1 = createNotificationData("LOCKDOWN")
        val data2 = createNotificationData("LOCKDOWN")
        assertEquals(data1, data2)
        assertEquals(data1.hashCode(), data2.hashCode())
    }

    @Test
    fun `lockdown and all_clear data instances are not equal`() {
        val lockdown = createNotificationData("LOCKDOWN")
        val allClear = createNotificationData("ALL_CLEAR")
        assertNotEquals(lockdown, allClear)
    }

    @Test
    fun `data with different vibration patterns are not equal`() {
        val lockdown = createNotificationData("LOCKDOWN")
        val modified = lockdown.copy(vibrationPattern = longArrayOf(1, 2, 3))
        assertNotEquals(lockdown, modified)
    }

    // --- Titles have NO emojis ---

    @Test
    fun `lockdown title does not contain emojis`() {
        val data = createNotificationData("LOCKDOWN")
        // Ensure no emoji characters in title - icons are used instead
        // Checks that title is plain ASCII text
        assertTrue("Lockdown title should be plain text", data.title.all { it.code in 0x20..0x7E || it == ' ' })
    }

    @Test
    fun `all_clear title does not contain emojis`() {
        val data = createNotificationData("ALL_CLEAR")
        assertTrue("All Clear title should be plain text", data.title.all { it.code in 0x20..0x7E || it == ' ' })
    }

    // --- Unknown type ---

    @Test(expected = IllegalArgumentException::class)
    fun `unknown type throws exception`() {
        createNotificationData("UNKNOWN_TYPE")
    }

    // --- Edge cases ---

    @Test(expected = IllegalArgumentException::class)
    fun `empty type throws exception`() {
        createNotificationData("")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `string 'null' type throws exception`() {
        createNotificationData("null")
    }
}
