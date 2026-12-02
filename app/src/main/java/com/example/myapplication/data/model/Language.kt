package com.example.myapplication.data.model

enum class Language(val code: String, val displayName: String) {
    VIETNAMESE("vi", "Tiếng Việt"),
    ENGLISH("en", "English"),
    OTHER("other", "Khác / Other");

    companion object {
        fun detect(text: String): Language {
            val clean = text.trim()
            if (clean.isEmpty()) return VIETNAMESE
            val lower = clean.lowercase()

            // 1. Kiểm tra ký tự tiếng Việt có dấu đặc trưng
            val viAccentsRegex = Regex("""[àáảãạăằắẳẵặâầấẩẫậđèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵ]""")
            if (viAccentsRegex.containsMatchIn(lower)) {
                return VIETNAMESE
            }

            // 2. Kiểm tra từ khóa tiếng Việt không dấu phổ biến
            val viUnaccentedWords = setOf(
                "giai", "phuong", "trinh", "bai", "tap", "tinh", "tam", "giac",
                "hinh", "hoc", "dien", "tich", "chu", "vi", "giai", "thich",
                "la", "gi", "nhu", "the", "nao", "cach", "lam", "cho", "biet"
            )
            val words = lower.split(Regex("""\s+"""))
            val viMatchCount = words.count { it in viUnaccentedWords }
            if (viMatchCount >= 2) {
                return VIETNAMESE
            }

            // 3. Kiểm tra ký tự thuộc ngôn ngữ khác (CJK, Cyrillic, Arabic, etc.)
            val nonLatinRegex = Regex("""[\u4e00-\u9fa5\u3040-\u30ff\u0400-\u04FF\u0600-\u06FF]""")
            if (nonLatinRegex.containsMatchIn(clean)) {
                return OTHER
            }

            // 4. Kiểm tra từ khóa tiếng Anh phổ biến
            val enWords = setOf(
                "solve", "equation", "find", "calculate", "what", "how", "explain",
                "write", "function", "code", "show", "prove", "derivative", "integral",
                "area", "volume", "mass", "force", "acceleration", "history", "when",
                "why", "where", "is", "are", "the", "with", "for", "from", "linear",
                "quadratic", "root", "solution", "value", "prime", "number", "check"
            )
            val enMatchCount = words.count { it in enWords }
            if (enMatchCount >= 1) {
                return ENGLISH
            }

            // 5. Kiểm tra ký tự đặc trưng của tiếng Pháp / Tây Ban Nha / Đức (Other)
            val otherAccentsRegex = Regex("""[éèêëàâäôöùûüçñ¿¡]""")
            if (otherAccentsRegex.containsMatchIn(lower)) {
                return OTHER
            }

            return VIETNAMESE
        }
    }
}
