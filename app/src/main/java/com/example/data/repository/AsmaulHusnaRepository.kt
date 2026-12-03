package com.example.data.repository

import android.content.Context
import com.example.data.models.AsmaulHusnaArticleContent
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.nio.charset.Charset

class AsmaulHusnaRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun loadJSONFromAsset(fileName: String): String? {
        return try {
            val inputStream: InputStream = context.assets.open(fileName)
            val size: Int = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            String(buffer, Charset.forName("UTF-8"))
        } catch (ex: Exception) {
            ex.printStackTrace()
            null
        }
    }

    fun getArticle(articleId: String): AsmaulHusnaArticleContent? {
        val path1 = "library/allah_names/$articleId/article.json"
        val path2 = "library/allah_names/$articleId/content.json"
        val path3 = "library/asmaul_husna/$articleId/article.json"
        
        val contentJson = loadJSONFromAsset(path1) 
            ?: loadJSONFromAsset(path2) 
            ?: loadJSONFromAsset(path3) 
            ?: return null

        return try {
            json.decodeFromString<AsmaulHusnaArticleContent>(contentJson)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getAllArticleIds(): List<String> {
        return listOf(
            "ar_rahman", "ar_rahim", "al_malik", "al_quddus", "as_salam",
            "al_mumin", "al_muhaymin", "al_aziz", "al_jabbar", "al_mutakabbir",
            "al_khaliq", "al_bari", "al_musawwir", "al_ghaffar", "al_qahhar",
            "al_wahhab", "ar_razzaq", "al_fattah", "al_alim", "al_qabid",
            "al_basit", "al_khafidh", "ar_rafi", "al_muizz", "al_mudhill",
            "as_sami", "al_basir", "al_hakam", "al_adl", "al_latif",
            "al_khabir", "al_halim", "al_adhim", "al_ghafur", "ash_shakur",
            "al_aliyy", "al_kabir", "al_hafidh", "al_muqit", "al_hasib",
            "al_jalil", "al_karim", "ar_raqib", "al_mujib", "al_wasi",
            "al_hakim", "al_wadud", "al_majid", "al_baith", "ash_shahid",
            "al_haqq", "al_wakil", "al_qawiyy", "al_matin", "al_waliyy",
            "al_hamid", "al_muhsi", "al_mubdi", "al_muid", "al_muhyi",
            "al_mumit", "al_hayy", "al_qayyum", "al_wajid", "al_majid_2",
            "al_wahid", "al_ahad", "as_samad", "al_qadir", "al_muqtadir",
            "al_muqaddim", "al_muakhkhir", "al_awwal", "al_akhir", "az_zahir",
            "al_batin", "al_wali", "al_mutaali", "al_barr", "at_tawwab",
            "al_muntaqim", "al_afuww", "ar_rauf", "malik_al_mulk", "dhul_jalali_wal_ikram",
            "al_muqsit", "al_jami", "al_ghaniyy", "al_mughni", "al_mani",
            "ad_darr", "an_nafi", "an_nur", "al_hadi", "al_badi",
            "al_baqi", "al_warith", "ar_rashid", "as_sabur"
        )
    }

    fun getAllArticles(): List<AsmaulHusnaArticleContent> {
        val list = mutableListOf<AsmaulHusnaArticleContent>()
        val ids = getAllArticleIds()
        for (id in ids) {
            val article = getArticle(id)
            if (article != null) {
                list.add(article)
            }
        }
        return list
    }

    fun getRecommendedNames(contextTag: String): List<AsmaulHusnaArticleContent> {
        val all = getAllArticles()
        if (all.isEmpty()) return emptyList()

        return when (contextTag.lowercase()) {
            "ramadan", "laylatul_qadr" -> all.filter { it.id in listOf("al_afuww", "at_tawwab", "al_ghaffar", "al_ghafur", "ar_rahman", "ar_rahim") }
            "morning", "evening" -> all.filter { it.id in listOf("as_salam", "al_mumin", "al_hafidh", "ar_razzaq", "al_hayy", "al_qayyum") }
            "friday" -> all.filter { it.id in listOf("al_jami", "al_karim", "al_wadud", "an_nur", "al_jalil") }
            "dhikr" -> all.filter { it.id in listOf("ar_rahman", "ar_rahim", "al_quddus", "as_samad", "al_wahhab", "al_latif") }
            else -> all.take(5)
        }
    }
}
