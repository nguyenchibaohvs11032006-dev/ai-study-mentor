package com.example.myapplication.data.model

data class QuestionItem(
    val id: Long = 0,
    val questionText: String,
    val imageUri: String? = null,
    val subject: Subject,
    val educationLevel: EducationLevel,
    val style: ExplanationStyle,
    val difficulty: DifficultyLevel,
    val answer: StructuredAnswer,
    val timestamp: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false,
    val isFromCache: Boolean = false,
    val language: String = "vi"
)
