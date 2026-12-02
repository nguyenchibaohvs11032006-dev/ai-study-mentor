package com.example.myapplication.data.service

import com.example.myapplication.data.model.QuestionItem
import com.example.myapplication.data.model.StudyProfile

interface MentorService {
    suspend fun askQuestion(
        questionText: String,
        imageUri: String?,
        profile: StudyProfile
    ): QuestionItem
}
