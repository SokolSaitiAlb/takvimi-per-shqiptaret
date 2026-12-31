package com.example.learning.domain

import kotlinx.serialization.Serializable

enum class LessonStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED
}

enum class ExerciseType {
    LETTER_IDENTIFICATION,
    LETTER_MATCHING,
    ARABIC_READING,
    HARAKAT_IDENTIFICATION,
    AUDIO_RECOGNITION,
    ORDERING,
    QUIZ
}

@Serializable
data class LessonSection(
    val id: String,
    val titleSq: String,
    val explanationSq: String,
    val arabicText: String? = null,
    val audioAssetId: String? = null,
    val sourceReference: String? = null
)

@Serializable
data class LearningExercise(
    val id: String,
    val type: ExerciseType,
    val questionSq: String,
    val arabicContent: List<String> = emptyList(),
    val options: List<String> = emptyList(),
    val correctAnswerId: String,
    val explanationSq: String? = null
)

@Serializable
data class LearningLesson(
    val id: String,
    val number: Int,
    val titleSq: String,
    val descriptionSq: String,
    val objectives: List<String> = emptyList(),
    val sections: List<LessonSection> = emptyList(),
    val exercises: List<LearningExercise> = emptyList(),
    val isPublished: Boolean = true,
    val contentStatus: String = "DRAFT"
)

@Serializable
data class LearningProgress(
    val lessonId: String,
    val status: LessonStatus = LessonStatus.NOT_STARTED,
    val completedSectionIds: Set<String> = emptySet(),
    val bestScorePercent: Int? = null,
    val attempts: Int = 0,
    val lastAccessedEpochMillis: Long? = null
)

data class LearningLessonItem(
    val lesson: LearningLesson,
    val progress: LearningProgress
)
