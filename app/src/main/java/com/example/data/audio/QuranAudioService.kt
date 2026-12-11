package com.example.data.audio

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryResult
import androidx.media3.session.MediaSession
import com.example.data.repository.QulContentRepository
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.json.JSONArray

/** Media3 library exposed to Android Auto; the phone app uses the same service/player. */
@UnstableApi
class QuranAudioService : MediaLibraryService() {
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var qulRepository: QulContentRepository
    private var surahs: List<SurahEntry> = emptyList()

    private data class SurahEntry(val number: Int, val name: String, val verses: Int)
    private data class ReciterEntry(val id: String, val name: String)

    private val reciters = listOf(
        ReciterEntry("qul_mishari", "Mishari Rashid al-Afasy"),
        ReciterEntry("qul_husary", "Mahmoud Khalil Al-Husary"),
        ReciterEntry("qul_sudais", "Abdur-Rahman as-Sudais"),
        ReciterEntry("ar.alafasy", "Mishary Rashid Alafasy"),
        ReciterEntry("ar.abdulbasitmurattal", "Abdul Basit (Murattal)"),
        ReciterEntry("ar.maheralmuaiqly", "Maher Al-Muaiqly"),
        ReciterEntry("ar.saadghamidi", "Saad Al-Ghamdi"),
        ReciterEntry("ar.shahtri", "Abu Bakr Al-Shatri"),
        ReciterEntry("ar.hudhaify", "Ali Al-Huthaify")
    )

    private val libraryCallback = object : MediaLibrarySession.Callback {
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT_ID, "Kurani"), params))

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val children = when {
                parentId == ROOT_ID -> listOf(folder(RECITERS_ID, "Recituesit"))
                parentId == RECITERS_ID -> reciters.map { folder(reciterFolderId(it.id), it.name) }
                parentId.startsWith(RECITER_PREFIX) -> {
                    val reciterId = parentId.removePrefix(RECITER_PREFIX)
                    val reciter = reciters.firstOrNull { it.id == reciterId }
                    if (reciter == null) emptyList() else surahs.map { playableSurah(reciter, it) }
                }
                else -> emptyList()
            }
            val start = (page * pageSize).coerceAtMost(children.size)
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.copyOf(children.drop(start).take(pageSize)), params)
            )
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val item = when {
                mediaId == ROOT_ID -> folder(ROOT_ID, "Kurani")
                mediaId == RECITERS_ID -> folder(RECITERS_ID, "Recituesit")
                mediaId.startsWith(RECITER_PREFIX) -> {
                    val id = mediaId.removePrefix(RECITER_PREFIX)
                    reciters.firstOrNull { it.id == id }?.let { folder(mediaId, it.name) }
                }
                mediaId.startsWith(SURAH_PREFIX) -> parseSurahItem(mediaId)
                else -> null
            }
            val result = if (item == null) LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            else LibraryResult.ofItem(item, null)
            return Futures.immediateFuture(result)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>
        ): ListenableFuture<List<MediaItem>> {
            val expanded = mediaItems.flatMap { item ->
                val parsed = parseSurahId(item.mediaId)
                if (parsed == null) listOf(item)
                else {
                    val reciter = reciters.firstOrNull { it.id == parsed.first }
                    val surah = surahs.firstOrNull { it.number == parsed.second }
                    if (reciter == null || surah == null) emptyList()
                    else buildSurahPlaylist(reciter, surah)
                }
            }
            return Futures.immediateFuture(expanded)
        }
    }

    override fun onCreate() {
        super.onCreate()
        qulRepository = QulContentRepository(this)
        surahs = loadSurahs()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
        mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession

    override fun onDestroy() {
        mediaLibrarySession?.run {
            player.release()
            release()
        }
        mediaLibrarySession = null
        super.onDestroy()
    }

    private fun loadSurahs(): List<SurahEntry> = try {
        val json = assets.open("Quran/surahs.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(json)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val number = item.optInt("number", 0)
            val name = item.optString("name", "").trim()
            val verses = item.optInt("verses", 0)
            if (number !in 1..114 || name.isBlank() || verses !in 1..300) null
            else SurahEntry(number, name, verses)
        }.sortedBy { it.number }
    } catch (_: Exception) {
        emptyList()
    }

    private fun folder(id: String, title: String): MediaItem =
        MediaItem.Builder().setMediaId(id).setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setIsBrowsable(true).setIsPlayable(false).build()
        ).build()

    private fun playableSurah(reciter: ReciterEntry, surah: SurahEntry): MediaItem =
        MediaItem.Builder().setMediaId(surahMediaId(reciter.id, surah.number)).setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle("${surah.number}. ${surah.name}")
                .setArtist(reciter.name)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .build()
        ).build()

    private fun parseSurahItem(mediaId: String): MediaItem? {
        val parsed = parseSurahId(mediaId) ?: return null
        val reciter = reciters.firstOrNull { it.id == parsed.first } ?: return null
        val surah = surahs.firstOrNull { it.number == parsed.second } ?: return null
        return playableSurah(reciter, surah)
    }

    private fun buildSurahPlaylist(reciter: ReciterEntry, surah: SurahEntry): List<MediaItem> =
        (1..surah.verses).mapNotNull { verse ->
            val url = if (reciter.id.startsWith("qul_")) {
                qulRepository.getRecitationUrl(reciter.id.removePrefix("qul_"), surah.number, verse)
            } else {
                val globalVerse = globalVerseNumber(surah.number, verse)
                "https://cdn.alquran.cloud/media/audio/ayah/${reciter.id}/$globalVerse"
            } ?: return@mapNotNull null

            MediaItem.Builder()
                .setMediaId("ayah:${reciter.id}:${surah.number}:$verse")
                .setUri(url)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("${surah.name} — Ajeti $verse")
                        .setArtist(reciter.name)
                        .setAlbumTitle("Kurani")
                        .setIsBrowsable(false)
                        .setIsPlayable(true)
                        .build()
                )
                .build()
        }

    private fun globalVerseNumber(surahNumber: Int, verseNumber: Int): Int =
        surahs.filter { it.number < surahNumber }.sumOf { it.verses } + verseNumber

    private fun parseSurahId(mediaId: String): Pair<String, Int>? {
        if (!mediaId.startsWith(SURAH_PREFIX)) return null
        val parts = mediaId.removePrefix(SURAH_PREFIX).split(":")
        if (parts.size != 2) return null
        val number = parts[1].toIntOrNull() ?: return null
        return parts[0] to number
    }

    private fun surahMediaId(reciterId: String, surahNumber: Int) = "$SURAH_PREFIX$reciterId:$surahNumber"
    private fun reciterFolderId(reciterId: String) = "$RECITER_PREFIX$reciterId"

    private companion object {
        const val ROOT_ID = "quran_root"
        const val RECITERS_ID = "quran_reciters"
        const val RECITER_PREFIX = "reciter:"
        const val SURAH_PREFIX = "surah:"
    }
}
