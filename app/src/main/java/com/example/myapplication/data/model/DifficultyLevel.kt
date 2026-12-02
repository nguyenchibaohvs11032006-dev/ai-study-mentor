package com.example.myapplication.data.model

enum class DifficultyLevel(val displayName: String) {
    EASY("Cơ bản"),
    MEDIUM("Trung bình"),
    HARD("Nâng cao"),
    EXPERT("Chuyên sâu");

    companion object {
        fun fromString(value: String): DifficultyLevel {
            return entries.find { it.name.equals(value, ignoreCase = true) || it.displayName == value } ?: MEDIUM
        }
    }
}
