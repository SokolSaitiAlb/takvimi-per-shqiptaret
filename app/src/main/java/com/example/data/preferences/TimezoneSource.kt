package com.example.data.preferences

/**
 * Provenance of the persisted timezone.
 *
 * The distinction matters because an automatic (live location) update must never
 * silently replace a timezone the user selected by hand, while an explicit user
 * selection must always win.
 */
object TimezoneSource {

    /** The timezone was derived from the live location coordinates. */
    const val AUTO = "auto"

    /** The timezone was selected explicitly by the user. */
    const val MANUAL = "manual"
}
