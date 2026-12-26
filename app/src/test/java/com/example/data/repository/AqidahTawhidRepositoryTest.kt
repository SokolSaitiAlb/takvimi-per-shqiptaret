package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.AqidahQuranVerse
import com.example.data.models.TawhidQuranVerse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AqidahTawhidRepositoryTest {

    @Test
    fun beliefAllahArticleLoads() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AqidahRepository(context)
        val article = repo.getArticle("belief_allah")
        assertNotNull(article)
        val verse = article!!.quran.first()
        assertTrue(verse.ayah.start == 1 && verse.ayah.end == 4)
    }

    @Test
    fun beliefLastDayArticleLoads() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AqidahRepository(context)
        val article = repo.getArticle("belief_last_day")
        assertNotNull(article)
        val verses = article!!.quran
        assertTrue(verses.size == 2)
        assertTrue(verses[0].ayah.start == 47 && verses[0].ayah.end == null)
        assertTrue(verses[1].ayah.start == 7 && verses[1].ayah.end == 8)
    }

    @Test
    fun kufrArticleLoads() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TawhidRepository(context)
        val article = repo.getArticle("kufr")
        assertNotNull(article)
        val verses = article!!.quran
        assertTrue(verses.size == 2)
        assertTrue(verses[0].ayah.start == 106 && verses[0].ayah.end == null)
        assertTrue(verses[1].ayah.start == 65 && verses[1].ayah.end == 66)
    }

    @Test
    fun allAqidahArticlesLoad() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AqidahRepository(context)
        val articles = repo.getAllArticles()
        assertTrue(articles.isNotEmpty())
        for (article in articles) {
            for (verse in article.quran) {
                // Ensure no deserialization failure
                assertNotNull(verse)
            }
        }
    }

    @Test
    fun allTawhidArticlesLoad() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TawhidRepository(context)
        // TawhidRepository doesn't have getAllArticles; test individual
        val article = repo.getArticle("introduction")
        assertNotNull(article)
    }
}