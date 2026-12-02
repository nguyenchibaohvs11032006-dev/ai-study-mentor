package com.example.myapplication.data.service

import com.example.myapplication.data.db.StudyDatabaseHelper
import com.example.myapplication.data.model.QuestionItem
import com.example.myapplication.data.model.StudyProfile

class MentorCache(private val dbHelper: StudyDatabaseHelper) {

    fun getCachedAnswer(
        questionText: String,
        profile: StudyProfile,
        imageUri: String?,
        languageCode: String
    ): QuestionItem? {
        val cached = dbHelper.findCachedQuestion(
            questionText = questionText,
            subject = profile.selectedSubject,
            educationLevel = profile.educationLevel,
            style = profile.explanationStyle,
            hasImage = !imageUri.isNullOrEmpty(),
            languageCode = languageCode
        )
        return cached?.copy(
            id = 0,
            timestamp = System.currentTimeMillis(),
            isFromCache = true
        )
    }
}
