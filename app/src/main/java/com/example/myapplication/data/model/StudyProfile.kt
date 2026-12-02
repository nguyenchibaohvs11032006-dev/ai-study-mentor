package com.example.myapplication.data.model

data class StudyProfile(
    val educationLevel: EducationLevel = EducationLevel.HIGH_SCHOOL,
    val selectedSubject: Subject = Subject.MATH,
    val explanationStyle: ExplanationStyle = ExplanationStyle.STEP_BY_STEP
)
