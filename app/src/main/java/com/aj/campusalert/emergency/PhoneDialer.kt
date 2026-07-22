package com.aj.campusalert.emergency

import android.content.Intent
import android.net.Uri

/**
 * Utility for creating phone dial intents from emergency contact numbers.
 */
object PhoneDialer {

    /**
     * Formats a phone number string into a tel: URI string.
     * Pure function — testable without Android SDK.
     */
    fun formatPhoneUri(phoneNumber: String): String = "tel:$phoneNumber"

    /**
     * Creates an ACTION_DIAL Intent for the given phone number.
     */
    fun createDialIntent(phoneNumber: String): Intent =
        Intent(Intent.ACTION_DIAL, Uri.parse(formatPhoneUri(phoneNumber)))
}
