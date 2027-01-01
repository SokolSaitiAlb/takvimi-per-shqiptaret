package com.example.data.licensing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.repository.AsbabRepositoryImpl
import com.example.data.repository.AssetRepository
import com.example.data.repository.DailyAyahEngine
import com.example.data.repository.DatasetResolver
import com.example.data.repository.LocationRepository
import com.example.data.repository.MushafRepository
import com.example.data.repository.QulContentRepository
import com.example.data.repository.QuranMetadataLoader
import com.example.data.repository.QuranRepositoryImpl
import com.example.data.repository.QuranWidgetProviderRepository
import com.example.data.repository.TafsirRepositoryImpl
import com.example.data.repository.WordByWordRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/**
 * Phase 03 — fail-closed Quran/QUL licensing and packaging regression tests.
 *
 * These tests use only the real packaged registry/quarantine state. No test creates a
 * cleared record for any real resource, and none of the excluded assets may be packaged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranLicensingPackagingTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("qul_reader_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("daily_ayah_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // ---------------------------------------------------------------------
    // Registry and packaging evidence
    // ---------------------------------------------------------------------

    @Test
    fun registryLoadsAll29ResourcesAndEveryRealResourceFailsClosed() {
        val registry = QuranAssetClearanceRegistry.load(context)

        assertNull(registry.loadError)
        val records = registry.allRecords()
        assertEquals(29, records.size)
        assertEquals(29, records.map { it.assetPath }.toSet().size)
        assertEquals(29, records.count { it.clearanceStatus == "NOT_CLEARED" })
        assertEquals(29, records.count { it.distributionDecision == "EXCLUDED_FROM_PACKAGE" })
        assertFalse(registry.hasClearedAssets())

        for (record in records) {
            assertTrue(record.assetPath.startsWith("qul/") || record.assetPath.startsWith("Quran/"))
            assertTrue(record.sha256.matches(Regex("^[0-9a-fA-F]{64}$")))
            assertTrue(record.sizeBytes > 0L)
            assertFalse("Unexpectedly cleared: ${record.assetPath}", record.isExplicitlyCleared)
            assertFalse(registry.isDistributable(record.assetPath))
            assertNull(registry.readAllowedBytes(context, record.assetPath))
            assertNull(registry.readAllowedText(context, record.assetPath))
            assertTrue(registry.blockedReason(record.assetPath).isNotBlank())
        }

        // Owner declaration is present for provenance only and is explicitly not clearance evidence.
        val raw = context.assets.open(QuranAssetClearanceRegistry.REGISTRY_ASSET_PATH)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        assertTrue(raw.contains("\"isClearanceEvidence\": false"))
        assertTrue(raw.contains("OWNER.DECISION.RELIGIOUS.QUL.01"))
    }

    @Test
    fun packagedAssetsDoNotContainAnyRegisteredQuranOrQulFileOrDirectory() {
        val registry = QuranAssetClearanceRegistry.load(context)
        for (record in registry.allRecords()) {
            try {
                context.assets.open(record.assetPath).use { }
                fail("Excluded asset is still packaged: ${record.assetPath}")
            } catch (_: IOException) {
                // Expected: excluded from APK/AAB assets.
            }
        }
        for (dir in listOf("qul", "Quran", "quran")) {
            val children = context.assets.list(dir)
            assertTrue("Asset directory should be absent: $dir", children == null || children.isEmpty())
        }
    }

    @Test
    fun quarantinePreservesEveryResourceByteIdenticalToRegistryHashAndSize() {
        val registry = QuranAssetClearanceRegistry.load(context)
        val repoRoot = findRepoRoot()
        val quarantineRoot = File(repoRoot, "docs/licensing/quarantine/quran-assets")
        assertTrue(quarantineRoot.isDirectory)

        for (record in registry.allRecords()) {
            assertTrue(
                "Unexpected quarantine path: ${record.quarantinePath}",
                record.quarantinePath.startsWith("docs/licensing/quarantine/quran-assets/")
            )
            val file = File(repoRoot, record.quarantinePath)
            assertTrue("Missing quarantined copy: ${record.quarantinePath}", file.isFile)
            assertEquals(
                "Quarantine size mismatch: ${record.quarantinePath}",
                record.sizeBytes,
                file.length()
            )
            val actualHash = QuranAssetClearanceRegistry.sha256Hex(file.readBytes())
            assertEquals(
                "Quarantine hash mismatch: ${record.quarantinePath}",
                record.sha256.lowercase(),
                actualHash
            )
        }

        val filesOnDisk = quarantineRoot.walkTopDown()
            .filter { it.isFile && it.name != "README.md" }
            .map { it.relativeTo(quarantineRoot).invariantSeparatorsPath }
            .toList()
        val expectedFiles = registry.allRecords()
            .map { it.quarantinePath.removePrefix("docs/licensing/quarantine/quran-assets/") }
            .toSet()
        assertEquals(expectedFiles, filesOnDisk.toSet())
    }

    // ---------------------------------------------------------------------
    // Parser hardening / fail-closed behavior
    // ---------------------------------------------------------------------

    @Test
    fun parserFailsClosedForMissingMalformedDuplicatedOrInvalidRegistries() {
        val invalidPayloads = listOf(
            null,
            "",
            "   ",
            "not json",
            "[]",
            "{}",
            """{"schemaVersion":2,"policy":"FAIL_CLOSED","resources":[]}""",
            """{"schemaVersion":1,"policy":"ALLOW","resources":[]}""",
            """{"schemaVersion":1,"policy":"FAIL_CLOSED"}""",
            """{"schemaVersion":1,"policy":"FAIL_CLOSED","resources":"oops"}""",
            """{"schemaVersion":1,"policy":"FAIL_CLOSED","resources":[${recordJson(assetPath = "qul/a.json")},${recordJson(assetPath = "qul/a.json")}]}""",
            """{"schemaVersion":1,"policy":"FAIL_CLOSED","resources":[${recordJson(sha = "ABC")}]}""",
            """{"schemaVersion":1,"policy":"FAIL_CLOSED","resources":[${recordJson(size = 0)}]}""",
            """{"schemaVersion":1,"policy":"FAIL_CLOSED","resources":[${recordJson(clearance = "")}]}"""
        )

        for (payload in invalidPayloads) {
            val registry = QuranAssetClearanceRegistry.parse(payload)
            assertFalse(registry.isDistributable("qul/a.json"))
            assertFalse(registry.hasClearedAssets())
            assertTrue(registry.allRecords().isEmpty())
            assertNotNull(registry.loadError)
            assertTrue(registry.blockedReason("qul/a.json").isNotBlank())
            assertNull(registry.recordFor("qul/a.json"))
        }
    }

    @Test
    fun parserRequiresCompleteEvidenceBeforeMarkingSyntheticRecordCleared() {
        val incomplete = listOf(
            recordJson(rightsHolder = "UNKNOWN"),
            recordJson(rightsHolder = ""),
            recordJson(provenance = "UNRESOLVED"),
            recordJson(provenance = "UNRESOLVED_DUPLICATE_HASH_PROVENANCE_MISMATCH"),
            recordJson(evidenceRefs = "[]")
        )
        for (json in incomplete) {
            val registry = QuranAssetClearanceRegistry.parse(wrapResources(json))
            assertNull(registry.loadError)
            val record = registry.recordFor("qul/example.json")
            assertNotNull(record)
            assertFalse(record!!.isExplicitlyCleared)
            assertFalse(registry.isDistributable("qul/example.json"))
            assertNull(registry.readAllowedBytes(context, "qul/example.json"))
        }

        // A syntactically complete synthetic record passes metadata checks but still cannot
        // read bytes when the packaged asset is absent (hash/asset verification fails closed).
        val complete = QuranAssetClearanceRegistry.parse(
            wrapResources(
                recordJson(
                    rightsHolder = "Synthetic Rights Holder",
                    provenance = "VERIFIED_SYNTHETIC_TEST_ONLY",
                    evidenceRefs = """["synthetic-evidence"]""",
                    clearance = "CLEARED",
                    decision = "ALLOWED_IN_PACKAGE"
                )
            )
        )
        assertNull(complete.loadError)
        assertTrue(complete.recordFor("qul/example.json")!!.isExplicitlyCleared)
        assertTrue(complete.isDistributable("qul/example.json"))
        assertNull(complete.readAllowedBytes(context, "qul/example.json"))
        assertNull(complete.readAllowedText(context, "qul/example.json"))
        assertFalse(complete.isDistributable("qul/other.json"))
    }

    @Test
    fun sha256HelperMatchesKnownVector() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            QuranAssetClearanceRegistry.sha256Hex("abc".toByteArray(Charsets.UTF_8))
        )
    }

    // ---------------------------------------------------------------------
    // Runtime loaders fail closed without synthetic fallback content
    // ---------------------------------------------------------------------

    @Test
    fun allQuranAndQulRepositoriesReturnUnavailableEmptyState() = runBlocking {
        val preferencesManager = LocationPreferencesManager(context)
        val locationRepository = LocationRepository(
            context,
            preferencesManager,
            DatasetResolver(context)
        )
        val assetRepository = AssetRepository(context, locationRepository)
        val qulRepository = QulContentRepository(context)
        val metadataLoader = QuranMetadataLoader(context)
        val quranRepository = QuranRepositoryImpl(database.appDao(), assetRepository, context)
        val tafsirRepository = TafsirRepositoryImpl(context, quranRepository)
        val wordByWordRepository = WordByWordRepositoryImpl(context, quranRepository)
        val asbabRepository = AsbabRepositoryImpl(context, tafsirRepository)
        val mushafRepository = MushafRepository(context)

        // AssetRepository (legacy Quran/ assets)
        assertFalse(assetRepository.isQuranContentAvailable())
        assertTrue(assetRepository.getSurahs().isEmpty())
        assertTrue(assetRepository.getSurahVerses(1).isEmpty())
        assertTrue(assetRepository.getSurahVerses(2).isEmpty())

        // QulContentRepository (qul/ assets)
        assertEquals(29, qulRepository.clearanceRegistry.allRecords().size)
        assertFalse(qulRepository.isUthmaniWordByWordAvailable())
        assertFalse(qulRepository.isTafsirAvailable())
        assertFalse(qulRepository.isTranslationAvailable("hasan_efendi"))
        assertFalse(qulRepository.isTranslationAvailable("saheeh"))
        assertFalse(qulRepository.isRecitationAvailable("mishari"))
        assertTrue(qulRepository.getAvailableTranslations().isEmpty())
        assertTrue(qulRepository.getAvailableReciters().isEmpty())
        assertTrue(qulRepository.getUthmaniAyahText(1).isEmpty())
        assertTrue(qulRepository.getWordByWord(1, 1).isEmpty())
        assertNull(qulRepository.getTranslationText("hasan_efendi", 1, 1))
        assertNull(qulRepository.getTafsirText(1, 1))
        assertNull(qulRepository.getRecitationUrl("mishari", 1, 1))
        assertTrue(qulRepository.getRecitationSegments("mishari", 1, 1).isEmpty())

        // Legacy metadata and repository flows
        assertTrue(metadataLoader.loadAllSurahs().isEmpty())
        assertNull(metadataLoader.getSurah(1))
        assertTrue(quranRepository.getSurahs().isEmpty())
        assertTrue(quranRepository.getSurahVerses(1).isEmpty())
        assertTrue(quranRepository.getSurahMetaList().isEmpty())
        assertNull(quranRepository.getSurahMeta(1))
        assertTrue(quranRepository.getAyahItems(1).isEmpty())
        assertNull(quranRepository.getRandomAyah())
        assertTrue(quranRepository.getDailyAyah().toList().isEmpty())

        // Tafsir: explicit unavailable marker, no synthetic fallback text
        val tafsir = tafsirRepository.getTafsirSync(1, 1)
        assertEquals(QuranContentPolicy.TAFSIR_UNAVAILABLE_MESSAGE, tafsir.summary)
        assertTrue(tafsir.tafsirShort.isBlank())
        assertTrue(tafsir.tafsirDetailed.isBlank())
        assertEquals(
            QuranContentPolicy.TAFSIR_UNAVAILABLE_MESSAGE,
            tafsirRepository.getTafsirForAyah(1, 1).first().summary
        )
        assertTrue(tafsirRepository.searchTafsir("Allah").isEmpty())
        assertTrue(TafsirRepositoryImpl.isUnavailable(tafsir))

        // Word-by-word and Asbab: empty states, no generated content
        val wordByWord = wordByWordRepository.getWordByWordSync(1, 1)
        assertTrue(wordByWord.words.isEmpty())
        assertTrue(wordByWordRepository.getWordByWord(1, 1).first().words.isEmpty())
        assertNull(wordByWordRepository.getWordDetail(1, 1, 1))

        val asbab = asbabRepository.getAsbabSync(1, 1)
        assertFalse(asbab.exists)
        assertTrue(asbab.narration.isBlank())
        assertTrue(asbab.source.isBlank())
        val asbabFlow = asbabRepository.getAsbabAlNuzul(1, 1).first()
        assertFalse(asbabFlow.exists)
        assertTrue(asbabFlow.narration.isBlank())

        // Mushaf: unavailable and no stale/DB/JSON reads
        assertFalse(mushafRepository.isAvailable())
        assertEquals(Pair(0, 0), mushafRepository.getPageInfo())
        assertTrue(mushafRepository.getPageLines(1).isEmpty())
        assertTrue(mushafRepository.getWordsText(1, 2).isEmpty())
        assertTrue(mushafRepository.getPageContent(1).isEmpty())
        assertNull(mushafRepository.getSurahStartPage(1))
        assertNull(mushafRepository.getWordAyah(1))
        assertNull(mushafRepository.getJuzStartPage(1))

        // Daily rotation and widgets: no fabricated Quran text
        assertNull(DailyAyahEngine(context, assetRepository).getDailyAyah())

        val widgets = QuranWidgetProviderRepository(database.appDao(), quranRepository)
        val dailyWidget = widgets.getDailyAyahWidgetData().first()
        assertFalse(dailyWidget.isContentAvailable)
        assertTrue(dailyWidget.textArabic.isBlank())
        assertTrue(dailyWidget.textAlbanian.isBlank())
        assertTrue(dailyWidget.surahNameAlbanian.isBlank())

        val continueWidget = widgets.getContinueReadingWidgetData().first()
        assertFalse(continueWidget.isContentAvailable)
        assertTrue(continueWidget.surahNameAlbanian.isBlank())

        val randomWidget = widgets.getRandomAyahWidgetData().first()
        assertFalse(randomWidget.isContentAvailable)
        assertTrue(randomWidget.textArabic.isBlank())
        assertTrue(randomWidget.textAlbanian.isBlank())
    }

    @Test
    fun staleDatabaseFilesInFilesDirCannotBypassClearanceGate() = runBlocking {
        val layoutStale = File(context.filesDir, "qpc-v4-layout.db")
        val uthmaniStale = File(context.filesDir, "uthmani-wbw.db")
        layoutStale.writeBytes(byteArrayOf(1, 2, 3))
        uthmaniStale.writeBytes(byteArrayOf(4, 5, 6))
        try {
            val mushaf = MushafRepository(context)
            assertFalse(mushaf.isAvailable())
            assertEquals(Pair(0, 0), mushaf.getPageInfo())
            assertTrue(mushaf.getPageLines(1).isEmpty())
            assertTrue(mushaf.getWordsText(1, 100).isEmpty())
            assertNull(mushaf.getJuzStartPage(1))
        } finally {
            layoutStale.delete()
            uthmaniStale.delete()
        }
    }

    @Test
    fun removedHardcodedFallbackContentDoesNotReappearInSources() {
        val repoRoot = findRepoRoot()
        val dailyEngine = File(
            repoRoot,
            "app/src/main/java/com/example/data/repository/DailyContentRotationEngines.kt"
        ).readText()
        assertFalse(dailyEngine.contains("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"))
        assertFalse(dailyEngine.contains("اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ"))
        assertFalse(dailyEngine.contains("Me emrin e Allahut"))

        val assetRepo = File(
            repoRoot,
            "app/src/main/java/com/example/data/repository/AssetRepository.kt"
        ).readText()
        assertFalse(assetRepo.contains("fallbackWords"))
        assertFalse(assetRepo.contains("الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"))

        val widgetRepo = File(
            repoRoot,
            "app/src/main/java/com/example/data/repository/QuranWidgetProviderRepository.kt"
        ).readText()
        assertFalse(widgetRepo.contains("الفاتحة"))
        assertFalse(widgetRepo.contains("Fatiha"))
        assertFalse(widgetRepo.contains("بِسْمِ اللَّهِ"))
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private fun recordJson(
        assetPath: String = "qul/example.json",
        clearance: String = "CLEARED",
        decision: String = "ALLOWED_IN_PACKAGE",
        sha: String = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        size: Long = 3,
        rightsHolder: String = "Synthetic Rights Holder",
        provenance: String = "VERIFIED_SYNTHETIC_TEST_ONLY",
        evidenceRefs: String = """["synthetic-evidence"]"""
    ): String = """
        {
          "resourceId": "SYNTHETIC-01/example.json",
          "groupId": "SYNTHETIC-01",
          "category": "synthetic_test",
          "assetPath": "$assetPath",
          "quarantinePath": "docs/licensing/quarantine/quran-assets/$assetPath",
          "sha256": "$sha",
          "sizeBytes": $size,
          "provenanceStatus": "$provenance",
          "clearanceStatus": "$clearance",
          "distributionDecision": "$decision",
          "rightsHolder": "$rightsHolder",
          "rightsHolderVerification": "VERIFIED",
          "sourceProvider": "Synthetic test fixture",
          "evidenceRefs": $evidenceRefs,
          "conditions": [],
          "attribution": {
            "required": "UNKNOWN",
            "verified": false,
            "texts": [],
            "evidenceRef": null
          }
        }
    """.trimIndent()

    private fun wrapResources(vararg records: String): String =
        """{"schemaVersion":1,"policy":"FAIL_CLOSED","resources":[${records.joinToString(",")}]}"""

    private fun findRepoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "docs/licensing/quarantine/quran-assets").isDirectory &&
                File(dir, "app/src/main/assets/licensing").isDirectory
            ) {
                return dir
            }
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }
}
