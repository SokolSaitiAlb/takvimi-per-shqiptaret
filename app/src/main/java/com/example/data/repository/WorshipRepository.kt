package com.example.data.repository

import com.example.data.models.WorshipArticleContent

class WorshipRepository(private val articleLoader: WorshipArticleLoader) {
    
    fun getArticle(articleId: String): WorshipArticleContent? {
        return articleLoader.loadArticle(articleId)
    }

    fun getAllArticles(): List<WorshipArticleContent> {
        return articleLoader.getAllArticleIds().mapNotNull { id ->
            articleLoader.loadArticle(id)
        }
    }
}
