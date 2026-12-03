package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.repository.TriviaQuestion
import com.example.data.repository.TriviaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuizUiState(
    val selectedCategory: String = "Të gjitha",
    val selectedDifficulty: String = "Të gjitha",
    val questions: List<TriviaQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedAnswerIndex: Int? = null,
    val isAnswerSubmitted: Boolean = false,
    val score: Int = 0,
    val isQuizFinished: Boolean = false,
    val streakCount: Int = 0,
    val timerSecondsLeft: Int = 15
)

class TriviaQuizViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TriviaRepository(AppDatabase.getDatabase(application))

    val triviaStats = repository.triviaStats

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    init {
        loadQuestions()
    }

    fun selectCategory(category: String) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        loadQuestions()
    }

    fun selectDifficulty(difficulty: String) {
        _uiState.value = _uiState.value.copy(selectedDifficulty = difficulty)
        loadQuestions()
    }

    fun loadQuestions() {
        val questions = repository.getQuestionsForCategoryAndDifficulty(
            _uiState.value.selectedCategory,
            _uiState.value.selectedDifficulty
        )
        _uiState.value = _uiState.value.copy(
            questions = questions.shuffled(),
            currentQuestionIndex = 0,
            selectedAnswerIndex = null,
            isAnswerSubmitted = false,
            score = 0,
            isQuizFinished = false,
            streakCount = 0
        )
    }

    fun selectAnswer(index: Int) {
        if (_uiState.value.isAnswerSubmitted) return
        _uiState.value = _uiState.value.copy(selectedAnswerIndex = index)
    }

    fun submitAnswer() {
        val state = _uiState.value
        val currentQ = state.questions.getOrNull(state.currentQuestionIndex) ?: return
        val selected = state.selectedAnswerIndex ?: return

        val isCorrect = selected == currentQ.correctAnswerIndex
        val newScore = if (isCorrect) state.score + 10 else state.score
        val newStreak = if (isCorrect) state.streakCount + 1 else 0

        _uiState.value = state.copy(
            isAnswerSubmitted = true,
            score = newScore,
            streakCount = newStreak
        )
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIdx = state.currentQuestionIndex + 1
        if (nextIdx >= state.questions.size) {
            // Finish quiz
            val isPerfect = state.score == state.questions.size * 10
            val starsEarned = if (isPerfect) 3 else if (state.score > 0) 2 else 1
            viewModelScope.launch {
                repository.recordQuizScore(state.score, isPerfect, starsEarned)
            }
            _uiState.value = state.copy(isQuizFinished = true)
        } else {
            _uiState.value = state.copy(
                currentQuestionIndex = nextIdx,
                selectedAnswerIndex = null,
                isAnswerSubmitted = false
            )
        }
    }

    fun restartQuiz() {
        loadQuestions()
    }
}
