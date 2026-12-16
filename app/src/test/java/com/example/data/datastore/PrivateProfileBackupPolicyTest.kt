package com.example.data.datastore

import android.app.Application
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
        var legacyEncryptedOnlyGate = false
        while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG) {
                if (parser.name == "exclude" && parser.getAttributeValue(null, "domain") == "file") {
                    excluded += parser.getAttributeValue(null, "path")
                }
                if (parser.name == "include" &&
                    parser.getAttributeValue(null, "path") == "__git43a_backup_allowlist_not_enabled__" &&
                    parser.getAttributeValue(null, "requireFlags") == "clientSideEncryption"
                ) {
                    legacyEncryptedOnlyGate = true
                }
            }
            parser.next()
        }
        parser.close()
        assertTrue("API 26-30 backup must remain disabled unless client-side encryption is supported", legacyEncryptedOnlyGate)
        assertTrue("private profile file must never be backed up", "datastore/private_profile.preferences_pb" in excluded)
        assertTrue("legacy profile-bearing user preferences must remain excluded", "datastore/user_app_preferences.preferences_pb" in excluded)
        assertTrue("legacy profile-bearing onboarding preferences must remain excluded", "datastore/onboarding_prefs.preferences_pb" in excluded)
        assertTrue("legacy coordinate-bearing location settings must remain excluded", "datastore/location_settings.preferences_pb" in excluded)
        assertTrue("isolated precise coordinates must never be backed up", "datastore/location_coordinates.preferences_pb" in excluded)
        assertTrue("legacy SharedPreferences GPS values must remain excluded", "location_prefs.xml" in excluded)
    }

    @Test
    fun cloudAndDeviceTransferRemainFailClosedUntilApprovedAllowlistExists() {
        val parser = context.resources.getXml(R.xml.data_extraction_rules)
        var cloudEncryptionGate = false
        var activeChannel: String? = null
        val channels = mutableSetOf<String>()
        val sentinels = mutableSetOf<String>()
        val excludedByChannel = mutableMapOf<String, MutableSet<String>>()
        while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> when (parser.name) {
                    "cloud-backup" -> {
                        activeChannel = "cloud-backup"
                        cloudEncryptionGate = parser.getAttributeBooleanValue(null, "disableIfNoEncryptionCapabilities", false)
                        channels += activeChannel!!
                    }
                    "device-transfer" -> {
                        activeChannel = "device-transfer"
                        channels += activeChannel!!
                    }
                    "include" -> sentinels += parser.getAttributeValue(null, "path")
                    "exclude" -> if (parser.getAttributeValue(null, "domain") == "file") {
                        val path = parser.getAttributeValue(null, "path")
                        excludedByChannel.getOrPut(activeChannel ?: "unknown") { mutableSetOf() }.add(path)
                    }
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> if (parser.name == "cloud-backup" || parser.name == "device-transfer") {
                    activeChannel = null
                }
            }
            parser.next()
        }
        parser.close()
        assertTrue("cloud backup must fail closed without encryption capability", cloudEncryptionGate)
        assertEquals(setOf("cloud-backup", "device-transfer"), channels)
        assertTrue("device and cloud channels must remain disabled until allowlist is approved", "__git43a_backup_allowlist_not_enabled__" in sentinels)
        val privateProfilePath = "datastore/private_profile.preferences_pb"
        val coordinatePath = "datastore/location_coordinates.preferences_pb"
        val legacySharedPreferencesPath = "location_prefs.xml"
        assertTrue("private profile must be excluded from cloud backup", privateProfilePath in excludedByChannel["cloud-backup"].orEmpty())
        assertTrue("private profile must be excluded from device transfer", privateProfilePath in excludedByChannel["device-transfer"].orEmpty())
        assertTrue("precise coordinates must be excluded from cloud backup", coordinatePath in excludedByChannel["cloud-backup"].orEmpty())
        assertTrue("precise coordinates must be excluded from device transfer", coordinatePath in excludedByChannel["device-transfer"].orEmpty())
        assertTrue("legacy GPS SharedPreferences must be excluded from cloud backup", legacySharedPreferencesPath in excludedByChannel["cloud-backup"].orEmpty())
        assertTrue("legacy GPS SharedPreferences must be excluded from device transfer", legacySharedPreferencesPath in excludedByChannel["device-transfer"].orEmpty())
    }
}
