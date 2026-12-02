package com.example.myapplication.data.model

enum class ExplanationStyle(val displayName: String, val description: String) {
    CONCISE("Ngắn gọn", "Tập trung vào công thức chính và đáp án trực diện"),
    DETAILED("Chi tiết", "Giải thích chuyên sâu khái niệm và cơ sở lý thuyết"),
    STEP_BY_STEP("Từng bước", "Chia nhỏ bài toán thành từng bước thực hiện rõ ràng");

    companion object {
        fun fromString(value: String): ExplanationStyle {
            return entries.find { it.name.equals(value, ignoreCase = true) || it.displayName == value } ?: STEP_BY_STEP
        }
    }
}
