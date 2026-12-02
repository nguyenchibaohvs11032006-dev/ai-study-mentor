package com.example.myapplication.data.model

enum class EducationLevel(val displayName: String) {
    AUTO("Tự động (Auto)"),
    MIDDLE_SCHOOL("Cấp 2 (THCS)"),
    HIGH_SCHOOL("Cấp 3 (THPT)"),
    UNIVERSITY("Đại học / Cao đẳng");

    companion object {
        fun fromString(value: String): EducationLevel {
            return entries.find { it.name.equals(value, ignoreCase = true) || it.displayName == value } ?: HIGH_SCHOOL
        }

        fun detectFromQuestion(questionText: String): EducationLevel? {
            val lower = questionText.lowercase().trim()
            if (lower.isEmpty()) return null

            // 1. Kiểm tra từ khóa Cấp 2 (THCS) / Middle School
            if (lower.contains("cấp 2") || lower.contains("thcs") ||
                lower.contains("lớp 6") || lower.contains("lớp 7") || lower.contains("lớp 8") || lower.contains("lớp 9") ||
                lower.contains("middle school") || lower.contains("grade 6") || lower.contains("grade 7") ||
                lower.contains("grade 8") || lower.contains("grade 9") || lower.contains("junior high")) {
                return MIDDLE_SCHOOL
            }

            // 2. Kiểm tra từ khóa Cấp 3 (THPT) / High School
            if (lower.contains("cấp 3") || lower.contains("thpt") ||
                lower.contains("lớp 10") || lower.contains("lớp 11") || lower.contains("lớp 12") ||
                lower.contains("high school") || lower.contains("grade 10") || lower.contains("grade 11") ||
                lower.contains("grade 12") || lower.contains("senior high")) {
                return HIGH_SCHOOL
            }

            // 3. Kiểm tra từ khóa Đại học / Cao đẳng / University
            if (lower.contains("đại học") || lower.contains("cao đẳng") || lower.contains("university") ||
                lower.contains("college") || lower.contains("sinh viên") || lower.contains("giải tích 1") ||
                lower.contains("giải tích 2") || lower.contains("tích phân kép") || lower.contains("ma trận") ||
                lower.contains("vật lý đại cương")) {
                return UNIVERSITY
            }

            return null
        }

        fun resolveEffectiveLevel(selectedLevel: EducationLevel, questionText: String): EducationLevel {
            // Nếu phát hiện rõ ràng cấp học từ câu hỏi (ví dụ nhập "Bài toán lớp 8..."), ưu tiên dùng cấp học đó
            val detected = detectFromQuestion(questionText)
            if (detected != null) {
                return detected
            }

            // Nếu người dùng chọn Tự động (AUTO) và câu hỏi không ghi rõ, mặc định quy về Cấp 3 (THPT)
            if (selectedLevel == AUTO) {
                return HIGH_SCHOOL
            }

            // Mặc định giữ cấp học người dùng đã chọn
            return selectedLevel
        }
    }
}
