package com.example.myapplication.data.model

enum class Subject(val displayName: String) {
    MATH("Toán học"),
    SCIENCE("Khoa học (Lý / Hóa / Sinh)"),
    PROGRAMMING("Lập trình / IT"),
    HISTORY("Lịch sử / Xã hội"),
    LANGUAGE("Ngôn ngữ / Tiếng Anh");

    companion object {
        fun fromString(value: String): Subject {
            return entries.find { it.name.equals(value, ignoreCase = true) || it.displayName == value } ?: MATH
        }
    }
}
