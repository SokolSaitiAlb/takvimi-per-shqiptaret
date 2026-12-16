package com.example.data.datastore

import android.app.Application
import android.util.Xml
import androidx.test.core.app.ApplicationProvider
import com.example.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrivateProfileBackupPolicyTest {
    private lateinit var context: Application

    @Before
    fun setUp() { context = ApplicationProvider.getApplicationContext() }

    @Test
    fun privateAndLegacyMixedStoresAreExplicitlyExcludedFromLegacyBackupRules() {
        val parser = context.resources.getXml(R.xml.backup_rules)
        val excluded = mutableSetOf<String>()
        while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "exclude") {
                if (parser.getAttributeValue(null, "domain") == "file") {
                    excluded += parser.getAttributeValue(null, "path")
                }
            }
            parser.next()
        }
        parser.close()
        assertTrue("private profile file must never be backed up", "datastore/private_profile.preferences_pb" in excluded)
        assertTrue("legacy profile-bearing user preferences must remain excluded", "datastore/user_app_preferences.preferences_pb" in excluded)
        assertTrue("legacy profile-bearing onboarding preferences must remain excluded", "datastore/onboarding_prefs.preferences_pb" in excluded)
        assertTrue("legacy coordinate-bearing location settings must remain excluded", "datastore/location_settings.preferences_pb" in excluded)
    }

    @Test
    fun cloudAndDeviceTransferRemainFailClosedUntilApprovedAllowlistExists() {
        val parser = context.resources.getXml(R.xml.data_extraction_rules)
        var cloudEncryptionGate = false
        val channels = mutableSetOf<String>()
        val sentinels = mutableSetOf<String>()
        while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG) {
                when (parser.name) {
                    "cloud-backup" -> {
                        cloudEncryptionGate = parser.getAttributeBooleanValue(null, "disableIfNoEncryptionCapabilities", false)
                        channels += "cloud-backup"
                    }
                    "device-transfer" -> channels += "device-transfer"
                    "include" -> sentinels += parser.getAttributeValue(null, "path")
                }
            }
            parser.next()
        }
        parser.close()
        assertTrue("cloud backup must fail closed without encryption capability", cloudEncryptionGate)
        assertEquals(setOf("cloud-backup", "device-transfer"), channels)
        assertTrue("device and cloud channels must remain disabled until allowlist is approved", "__git43a_backup_allowlist_not_enabled__" in sentinels)
    }
}
