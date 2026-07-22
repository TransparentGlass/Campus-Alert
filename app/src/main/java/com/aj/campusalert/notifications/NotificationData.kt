package com.aj.campusalert.notifications

import androidx.core.app.NotificationCompat
import com.aj.campusalert.R

/**
 * Pure data class describing all properties needed to build a notification.
 * No Android framework dependencies — fully testable in plain JUnit.
 */
data class NotificationData(
    val title: String,
    val body: String,
    val smallIconResId: Int,
    val priority: Int,
    val isOngoing: Boolean,
    val vibrationPattern: LongArray,
    val autoCancel: Boolean,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NotificationData) return false

        if (title != other.title) return false
        if (body != other.body) return false
        if (smallIconResId != other.smallIconResId) return false
        if (priority != other.priority) return false
        if (isOngoing != other.isOngoing) return false
        if (!vibrationPattern.contentEquals(other.vibrationPattern)) return false
        if (autoCancel != other.autoCancel) return false

        return true
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + body.hashCode()
        result = 31 * result + smallIconResId
        result = 31 * result + priority
        result = 31 * result + isOngoing.hashCode()
        result = 31 * result + vibrationPattern.contentHashCode()
        result = 31 * result + autoCancel.hashCode()
        return result
    }
}

/**
 * Factory function that maps a lockdown alert type to the corresponding [NotificationData].
 * No emojis are used in text — the custom vector drawable icons provide visual distinction.
 *
 * @param type The alert type string ("LOCKDOWN" or "ALL_CLEAR").
 * @return Fully populated [NotificationData] for the given type.
 * @throws IllegalArgumentException if [type] is not a recognized value.
 */
fun createNotificationData(type: String): NotificationData =
    when (type) {
        "LOCKDOWN" ->
            NotificationData(
                title = "Lockdown Alert",
                body = "A lockdown is in effect at your school.",
                smallIconResId = R.drawable.ic_lockdown_alert,
                priority = NotificationCompat.PRIORITY_HIGH,
                isOngoing = true,
                vibrationPattern = longArrayOf(0, 1000, 500, 1000),
                autoCancel = false,
            )

        "ALL_CLEAR" ->
            NotificationData(
                title = "All Clear",
                body = "The lockdown has been lifted.",
                smallIconResId = R.drawable.ic_all_clear,
                priority = NotificationCompat.PRIORITY_DEFAULT,
                isOngoing = false,
                vibrationPattern = longArrayOf(0, 200, 100, 200),
                autoCancel = true,
            )

        else -> throw IllegalArgumentException("Unknown notification type: $type")
    }
