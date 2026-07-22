package com.aj.campusalert.emergency

import com.aj.campusalert.data.EmergencyContact
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * RED Phase — Tests for PhoneDialer utility.
 * These will fail because PhoneDialer doesn't exist yet.
 */
class PhoneDialerTest {

    @Test
    fun `formatPhoneUri formats number with tel scheme`() {
        val uri = PhoneDialer.formatPhoneUri("+63-912-345-6789")

        assertEquals(
            "URI should have tel: scheme prefix",
            "tel:+63-912-345-6789",
            uri,
        )
    }

    @Test
    fun `formatPhoneUri handles short emergency numbers`() {
        val uri = PhoneDialer.formatPhoneUri("911")

        assertEquals("tel:911", uri)
    }

    @Test
    fun `formatPhoneUri handles numbers with spaces`() {
        val uri = PhoneDialer.formatPhoneUri("+1 800 123 4567")

        assertEquals("tel:+1 800 123 4567", uri)
    }

    @Test
    fun `formatPhoneUri preserves number from EmergencyContact`() {
        val contact = EmergencyContact(label = "Security", number = "09123456789")

        val uri = PhoneDialer.formatPhoneUri(contact.number)

        assertEquals("tel:09123456789", uri)
    }

    @Test
    fun `formatPhoneUri handles empty string`() {
        val uri = PhoneDialer.formatPhoneUri("")

        assertEquals("tel:", uri)
    }
}
