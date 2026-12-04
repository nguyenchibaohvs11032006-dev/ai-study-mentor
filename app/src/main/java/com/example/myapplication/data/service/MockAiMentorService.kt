package com.example.myapplication.data.service

import com.example.myapplication.data.model.*
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.sqrt

class MockAiMentorService(
    private val apiKey: String? = null // Hỗ trợ cấu hình AI Key thực tế (ví dụ: Gemini API) khi nâng cấp
) : MentorService {

    override suspend fun askQuestion(
        questionText: String,
        imageUri: String?,
        profile: StudyProfile
    ): QuestionItem {
        // Giả lập trễ mạng cho cuộc gọi AI Service
        delay(1200)

        val cleanText = questionText.trim()
        val subject = profile.selectedSubject
        val level = profile.educationLevel
        val style = profile.explanationStyle
        val difficulty = determineDifficulty(cleanText, level)

        val detectedLang = Language.detect(cleanText)
        val answer = generateStructuredAnswer(cleanText, subject, level, style, imageUri, detectedLang)

        return QuestionItem(
            id = 0,
            questionText = cleanText,
            imageUri = imageUri,
            subject = subject,
            educationLevel = level,
            style = style,
            difficulty = difficulty,
            answer = answer,
            timestamp = System.currentTimeMillis(),
            isBookmarked = false,
            isFromCache = false,
            language = detectedLang.code
        )
    }

    private fun determineDifficulty(text: String, level: EducationLevel): DifficultyLevel {
        val lower = text.lowercase()
        return when {
            lower.contains("tích phân") || lower.contains("integral") || lower.contains("thuật toán") || lower.contains("algorithm") -> DifficultyLevel.EXPERT
            lower.contains("chứng minh") || lower.contains("prove") || lower.contains("phức tạp") || lower.contains("complex") -> DifficultyLevel.HARD
            level == EducationLevel.UNIVERSITY -> DifficultyLevel.HARD
            level == EducationLevel.HIGH_SCHOOL -> DifficultyLevel.MEDIUM
            else -> DifficultyLevel.EASY
        }
    }

    private fun generateStructuredAnswer(
        text: String,
        subject: Subject,
        level: EducationLevel,
        style: ExplanationStyle,
        imageUri: String?,
        language: Language
    ): StructuredAnswer {
        val isEn = language == Language.ENGLISH
        val isOther = language == Language.OTHER

        val hasImageNotice = when {
            isEn -> if (!imageUri.isNullOrEmpty()) " [Analyzed from attached exercise image]" else ""
            isOther -> if (!imageUri.isNullOrEmpty()) " [Analyzed from attached exercise image]" else ""
            else -> if (!imageUri.isNullOrEmpty()) " [Đã phân tích từ ảnh đính kèm bài tập]" else ""
        }

        val notePrefix = if (isOther) "[Note: Detected language is in basic support mode. Here is the structured analysis:]\n" else ""

        return if (isEn || isOther) {
            when (subject) {
                Subject.MATH -> generateMathAnswerEn(text, level, style, hasImageNotice, notePrefix)
                Subject.PROGRAMMING -> generateProgrammingAnswerEn(text, style, hasImageNotice, notePrefix)
                Subject.SCIENCE -> generateScienceAnswerEn(text, style, hasImageNotice, notePrefix)
                Subject.HISTORY -> generateHistoryAnswerEn(text, style, hasImageNotice, notePrefix)
                Subject.LANGUAGE -> generateLanguageAnswerEn(text, style, hasImageNotice, notePrefix)
            }
        } else {
            when (subject) {
                Subject.MATH -> generateMathAnswerVi(text, level, style, hasImageNotice)
                Subject.PROGRAMMING -> generateProgrammingAnswerVi(text, style, hasImageNotice)
                Subject.SCIENCE -> generateScienceAnswerVi(text, style, hasImageNotice)
                Subject.HISTORY -> generateHistoryAnswerVi(text, style, hasImageNotice)
                Subject.LANGUAGE -> generateLanguageAnswerVi(text, style, hasImageNotice)
            }
        }
    }

    // ==========================================
    // NHẬN DIỆN CÂU HỎI MÔN TOÁN HỌC
    // ==========================================
    private fun isMathQuestion(text: String): Boolean {
        val clean = text.trim()
        val lower = clean.lowercase()

        val mathKeywords = setOf(
            "x", "y", "z", "phương trình", "bất phương trình", "hàm số", "nghiệm", "bậc nhất", "bậc hai",
            "tích phân", "đạo hàm", "vi phân", "nguyên hàm", "giới hạn", "hình", "tam giác", "hình tròn",
            "hình vuông", "hình chữ nhật", "diện tích", "chu vi", "thể tích", "bán kính", "góc", "sin",
            "cos", "tan", "vận tốc", "xác suất", "thống kê", "phân số", "rút gọn", "biểu thức", "ma trận",
            "đại số", "mẫu số", "tử số", "delta", "số học", "phép tính", "cộng", "trừ", "nhân", "chia",
            "solve", "equation", "inequality", "function", "root", "linear", "quadratic", "integral",
            "derivative", "calculus", "limit", "geometry", "triangle", "circle", "area", "perimeter",
            "volume", "radius", "angle", "probability", "statistics", "fraction", "simplify", "expression",
            "matrix", "algebra", "calculate", "math", "sum", "product"
        )

        val nonMathKeywords = setOf(
            "rượu", "bia", "uong", "uống", "lái xe", "giao thông", "phạt", "luật", "thời tiết", "mẹo",
            "ăn gì", "du lịch", "phim", "bác hồ", "thủ đô", "quần áo", "sức khỏe", "bệnh", "chơi",
            "drink", "driving", "traffic", "law", "weather", "president", "capital", "health", "movie"
        )

        val words = lower.split(Regex("""[\s,.?!;:]+"""))

        if (words.any { it in nonMathKeywords } && !words.any { it in setOf("x", "y", "z", "phương trình", "solve", "equation") }) {
            return false
        }

        if (words.any { it in mathKeywords }) {
            return true
        }

        if (Regex("""\d+\s*[-+*/=^<>]\s*\d+""").containsMatchIn(lower) ||
            Regex("""\d*\s*[a-zA-Z]\s*[-+*/=^<>]""").containsMatchIn(lower) ||
            Regex("""\d+\s*[a-zA-Z]""").containsMatchIn(lower)) {
            return true
        }

        return (Regex("""\d+""").containsMatchIn(clean) && clean.length <= 15)
    }

    private fun parseQuadraticCoefficients(text: String): Triple<Double, Double, Double> {
        val lower = text.lowercase()

        val parts = lower.split("=")
        val lhsRaw = if (parts.isNotEmpty()) parts[0] else lower
        val rhsRaw = if (parts.size > 1) parts[1] else "0"

        var a = 1.0
        val aMatch = Regex("""([+-]?\s*\d*(?:\.\d*)?)\s*x(?:\^2|²)""").find(lhsRaw)
        if (aMatch != null) {
            val aStr = aMatch.groupValues[1].replace(" ", "")
            a = when (aStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> aStr.toDoubleOrNull() ?: 1.0
            }
        }

        val lhsWithoutX2 = lhsRaw.replace(Regex("""[+-]?\s*\d*(?:\.\d*)?\s*x(?:\^2|²)"""), "")
        var b = 0.0
        val bMatch = Regex("""([+-]?\s*\d*(?:\.\d*)?)\s*x(?![^=\n]*\^)""").find(lhsWithoutX2)
        if (bMatch != null) {
            val bStr = bMatch.groupValues[1].replace(" ", "")
            b = when (bStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> bStr.toDoubleOrNull() ?: 0.0
            }
        }

        val lhsCleanForConst = lhsWithoutX2.replace(Regex("""[+-]?\s*\d*(?:\.\d*)?\s*x"""), "")
        val rhsCleanForConst = rhsRaw.replace(Regex("""[+-]?\s*\d*(?:\.\d*)?\s*x(?:\^2|²)"""), "")
                                     .replace(Regex("""[+-]?\s*\d*(?:\.\d*)?\s*x"""), "")

        val numRegex = Regex("""[+-]?\s*\d+(?:\.\d+)?""")

        val lhsSum = numRegex.findAll(lhsCleanForConst)
            .mapNotNull { it.value.replace(" ", "").toDoubleOrNull() }
            .sum()

        val rhsSum = numRegex.findAll(rhsCleanForConst)
            .mapNotNull { it.value.replace(" ", "").toDoubleOrNull() }
            .sum()

        val c = lhsSum - rhsSum

        if (a == 0.0) a = 1.0

        return Triple(a, b, c)
    }

    private fun formatNum(n: Double): String {
        return if (n % 1.0 == 0.0) n.toInt().toString() else String.format(Locale.US, "%.2f", n)
    }

    private fun generateNonMathNoticeVi(text: String, imageNotice: String): StructuredAnswer {
        val steps = listOf(
            "Bước 1: Phân tích nội dung câu hỏi '$text'$imageNotice.",
            "Bước 2: Xác định chủ đề: Đây là câu hỏi thuộc lĩnh vực Đời sống / Pháp luật / Giao thông, không chứa bài tập, công thức hay phép tính toán học.",
            "Bước 3: Khuyến nghị: Bạn vui lòng chuyển sang môn học phù hợp hơn (Khoa học / Ngôn ngữ / Lịch sử) hoặc nhập lại bài tập Toán học cụ thể."
        )

        val formulas = listOf(
            "Môn học đang chọn: Toán học (Yêu cầu đề bài có công thức, phương trình hoặc phép tính toán học).",
            "Các môn học hỗ trợ khác: Khoa học (Lý/Hóa/Sinh), Lập trình / IT, Lịch sử / Xã hội, Ngôn ngữ / Tiếng Anh."
        )

        val finalAns = "⚠️ Câu hỏi nằm ngoài phạm vi môn Toán học. Bạn vui lòng chuyển sang môn học tương ứng hoặc nhập bài tập Toán học cụ thể."

        val mistakes = listOf(
            "Gửi câu hỏi thuộc lĩnh vực giao thông/pháp luật/đời sống khi đang chọn môn Toán học.",
            "Kỳ vọng AI tự động ép câu hỏi đời sống thành bài toán ảo giác."
        )

        val followUps = listOf(
            "Thử đặt câu hỏi Toán học: 'Giải phương trình 2x + 6 = 0'?",
            "Thử đặt câu hỏi Toán học: 'Giải phương trình bậc hai x^2 - 5x + 6 = 0'?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateNonMathNoticeEn(text: String, imageNotice: String, notePrefix: String): StructuredAnswer {
        val steps = listOf(
            "Step 1: Analyze question content '$text'$imageNotice.",
            "Step 2: Topic identification: This question relates to General Life / Law / Traffic regulations, containing no mathematical formulas or calculations.",
            "Step 3: Recommendation: Please switch to a more relevant subject (Science / History / Language / IT) or enter a specific math problem."
        )

        val formulas = listOf(
            "Currently selected subject: Mathematics (Requires math formulas, equations, or numerical calculations).",
            "Other available subjects: Science, Programming / IT, History / Social, Language / English."
        )

        val finalAns = "${notePrefix}⚠️ Question is outside the scope of Mathematics. Please switch to a relevant subject or enter a specific math problem."

        val mistakes = listOf(
            "Submitting a general life/law question while Mathematics subject is selected.",
            "Expecting AI to force non-mathematical questions into hallucinated equations."
        )

        val followUps = listOf(
            "Try asking a Math problem: 'Solve 2x + 6 = 0'?",
            "Try asking a Math problem: 'Solve quadratic equation x^2 - 5x + 6 = 0'?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    // ==========================================
    // TIẾNG VIỆT (VIETNAMESE LOGIC)
    // ==========================================
    private fun generateMathAnswerVi(
        text: String,
        level: EducationLevel,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        if (!isMathQuestion(text)) {
            return generateNonMathNoticeVi(text, imageNotice)
        }

        val lower = text.lowercase()

        if (isLinearEquation(lower)) {
            return solveLinearEquationVi(text, style, imageNotice)
        }
        if (isQuadraticEquation(lower)) {
            return solveQuadraticEquationVi(text, style, imageNotice)
        }
        if (lower.contains("tích phân") || lower.contains("đạo hàm") || lower.contains("vi phân")) {
            return solveCalculusMathVi(text, level, style, imageNotice)
        }
        if (lower.contains("hình") || lower.contains("tam giác") || lower.contains("diện tích") || lower.contains("chu vi")) {
            return solveGeometryMathVi(text, style, imageNotice)
        }
        return solveGeneralAlgebraMathVi(text, level, style, imageNotice)
    }

    private fun isLinearEquation(text: String): Boolean {
        if (text.contains("x^2") || text.contains("x²") || text.contains("x^3") ||
            text.contains("bậc hai") || text.contains("bậc 2") || text.contains("quadratic") ||
            text.contains("tích phân") || text.contains("đạo hàm") || text.contains("hệ phương trình")) {
            return false
        }
        return text.contains("x") || text.contains("phương trình bậc nhất") || text.contains("linear")
    }

    private fun isQuadraticEquation(text: String): Boolean {
        return text.contains("x^2") || text.contains("x²") || text.contains("bậc hai") || text.contains("bậc 2") || text.contains("quadratic")
    }

    private fun solveLinearEquationVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        var a = 2.0
        var b = 6.0
        var c = 0.0

        val linearRegex = Regex("""([+-]?\s*\d*\.?\d*)\s*x\s*([+-]\s*\d+\.?\d*)?\s*=\s*([+-]?\s*\d+\.?\d*)""")
        val match = linearRegex.find(text.lowercase())
        if (match != null) {
            val aStr = match.groupValues[1].replace(" ", "")
            a = when (aStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> aStr.toDoubleOrNull() ?: 2.0
            }
            val bStr = match.groupValues[2].replace(" ", "")
            b = bStr.toDoubleOrNull() ?: 0.0
            val cStr = match.groupValues[3].replace(" ", "")
            c = cStr.toDoubleOrNull() ?: 0.0
        } else if (text.contains("3x - 9", ignoreCase = true)) {
            a = 3.0; b = -9.0; c = 0.0
        }

        val x = (c - b) / a
        val xFormatted = formatNum(x)

        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Phân tích phương trình bậc nhất: ${formatNum(a)}x = ${formatNum(c - b)}.",
                "Nghiệm duy nhất: x = $xFormatted."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Chuyển số hạng tự do sang vế phải và đổi dấu: ${formatNum(a)}x = ${formatNum(c - b)}.",
                "Bước 2: Chia hai vế cho hệ số a = ${formatNum(a)} ($a ≠ 0) thu được x = $xFormatted.",
                "Bước 3: Thử lại nghiệm x = $xFormatted vào phương trình ban đầu."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Nhận dạng phương trình bậc nhất một ẩn có dạng ax + b = c$imageNotice. Ở đây a = ${formatNum(a)}, b = ${formatNum(b)}, c = ${formatNum(c)}.",
                "Bước 2: Chuyển số hạng tự do (${formatNum(b)}) từ vế trái sang vế phải và đổi dấu thu được: ${formatNum(a)}x = ${formatNum(c)} - (${formatNum(b)}) = ${formatNum(c - b)}.",
                "Bước 3: Chia cả hai vế cho hệ số của x là a = ${formatNum(a)} (vì a ≠ 0): x = ${formatNum(c - b)} / ${formatNum(a)} = $xFormatted.",
                "Bước 4: Kiểm tra thử lại: Thay x = $xFormatted vào vế trái: ${formatNum(a)}*($xFormatted) + (${formatNum(b)}) = ${formatNum(a * x + b)} (Khớp đúng vế phải ${formatNum(c)})."
            )
        }

        val formulas = listOf(
            "Dạng tổng quát phương trình bậc nhất một ẩn: ax + b = 0 (a ≠ 0)",
            "Quy tắc chuyển vế: Khi chuyển một số hạng từ vế này sang vế kia của phương trình, ta phải đổi dấu số hạng đó.",
            "Công thức nghiệm duy nhất: x = -b/a"
        )

        val finalAns = "Phương trình có nghiệm duy nhất x = $xFormatted (Đã thử lại chính xác: ${formatNum(a)}*($xFormatted) + (${formatNum(b)}) = ${formatNum(c)})."

        val mistakes = listOf(
            "Quên đổi dấu khi chuyển số hạng tự do sang vế phải (ví dụ nhầm 2x + 6 = 0 thành 2x = 6).",
            "Chia sai vị trí hệ số (nhầm x = a/b thay vì x = -b/a).",
            "Tuyệt đối KHÔNG áp dụng công thức Delta (Δ) hay định lý Vi-ét của phương trình bậc hai cho phương trình bậc nhất."
        )

        val followUps = listOf(
            "Giải phương trình bậc nhất tương tự: 3x - 12 = 0?",
            "Tìm giá trị của m để phương trình (m - 1)x + 8 = 0 có nghiệm x = 4?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun solveQuadraticEquationVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val (a, b, c) = parseQuadraticCoefficients(text)
        val delta = b * b - 4 * a * c

        val aStr = formatNum(a)
        val bStr = formatNum(b)
        val cStr = formatNum(c)
        val deltaStr = formatNum(delta)

        return when {
            delta > 0 -> {
                val x1 = (-b + sqrt(delta)) / (2 * a)
                val x2 = (-b - sqrt(delta)) / (2 * a)
                val x1Str = formatNum(x1)
                val x2Str = formatNum(x2)

                val steps = when (style) {
                    ExplanationStyle.CONCISE -> listOf(
                        "Hệ số: a = $aStr, b = $bStr, c = $cStr ➔ Biệt thức Δ = b^2 - 4ac = $deltaStr > 0.",
                        "Phương trình có 2 nghiệm phân biệt: x1 = $x1Str và x2 = $x2Str."
                    )
                    ExplanationStyle.STEP_BY_STEP -> listOf(
                        "Bước 1: Xác định các hệ số a = $aStr, b = $bStr, c = $cStr.",
                        "Bước 2: Tính biệt thức Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = $deltaStr.",
                        "Bước 3: Vì Δ > 0, tính hai nghiệm x1 = (-b + √Δ)/(2a) = $x1Str, x2 = (-b - √Δ)/(2a) = $x2Str."
                    )
                    ExplanationStyle.DETAILED -> listOf(
                        "Bước 1: Phân tích các hệ số phương trình bậc hai $text$imageNotice: a = $aStr, b = $bStr, c = $cStr (với a ≠ 0).",
                        "Bước 2: Tính biệt thức Delta: Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = $deltaStr.",
                        "Bước 3: Vì Δ = $deltaStr > 0, phương trình có 2 nghiệm phân biệt: x1 = (-b + √Δ)/(2a) = $x1Str, x2 = (-b - √Δ)/(2a) = $x2Str.",
                        "Bước 4: Kiểm tra thử lại: Thay x1 = $x1Str và x2 = $x2Str vào phương trình ban đầu đều thu được vế trái bằng 0 (Thỏa mãn)."
                    )
                }

                val formulas = listOf(
                    "Công thức tính Biệt thức Delta: Δ = b^2 - 4ac",
                    "Công thức nghiệm phương trình bậc hai: x1,2 = (-b ± √Δ) / (2a)",
                    "Định lý Vi-ét: x1 + x2 = -b/a và x1 * x2 = c/a"
                )

                val finalAns = "Phương trình có 2 nghiệm phân biệt: x1 = $x1Str và x2 = $x2Str (Đã thử lại chính xác: $aStr*($x1Str)^2 + ($bStr)*($x1Str) + ($cStr) = 0)."

                val mistakes = listOf(
                    "Tính sai dấu khi tính Delta khi hệ số b hoặc c âm.",
                    "Quên chia cho 2a ở mẫu số.",
                    "Quên kiểm tra điều kiện a ≠ 0 trước khi tính Delta."
                )

                val followUps = listOf(
                    "Giải phương trình bậc hai tương tự: x^2 - 7x + 12 = 0?",
                    "Tìm giá trị của m để phương trình x^2 - 2mx + m - 1 = 0 có nghiệm kép?"
                )

                StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
            }
            delta == 0.0 -> {
                val x = -b / (2 * a)
                val xStr = formatNum(x)

                val steps = when (style) {
                    ExplanationStyle.CONCISE -> listOf(
                        "Hệ số: a = $aStr, b = $bStr, c = $cStr ➔ Biệt thức Δ = 0.",
                        "Phương trình có nghiệm kép: x1 = x2 = $xStr."
                    )
                    ExplanationStyle.STEP_BY_STEP -> listOf(
                        "Bước 1: Xác định các hệ số a = $aStr, b = $bStr, c = $cStr.",
                        "Bước 2: Tính biệt thức Δ = b^2 - 4ac = 0.",
                        "Bước 3: Phương trình có nghiệm kép x1 = x2 = -b/(2a) = $xStr."
                    )
                    ExplanationStyle.DETAILED -> listOf(
                        "Bước 1: Phân tích các hệ số phương trình bậc hai $text$imageNotice: a = $aStr, b = $bStr, c = $cStr (với a ≠ 0).",
                        "Bước 2: Tính biệt thức Delta: Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = 0.",
                        "Bước 3: Vì Δ = 0, phương trình có nghiệm kép: x1 = x2 = -b / (2a) = $xStr.",
                        "Bước 4: Kiểm tra thử lại: Thay x = $xStr vào vế trái phương trình ban đầu thu được kết quả bằng 0 (Chính xác)."
                    )
                }

                val formulas = listOf(
                    "Công thức nghiệm kép khi Δ = 0: x1 = x2 = -b / (2a)",
                    "Biệt thức Delta: Δ = b^2 - 4ac = 0"
                )

                val finalAns = "Phương trình có nghiệm kép: x1 = x2 = $xStr (Đã thử lại chính xác)."

                val mistakes = listOf(
                    "Tính nhầm nghiệm kép thành 2 nghiệm phân biệt khi Δ = 0.",
                    "Quên dấu trừ trong công thức nghiệm kép -b/(2a)."
                )

                val followUps = listOf(
                    "Giải phương trình có nghiệm kép: x^2 - 6x + 9 = 0?"
                )

                StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
            }
            else -> {
                val steps = when (style) {
                    ExplanationStyle.CONCISE -> listOf(
                        "Hệ số: a = $aStr, b = $bStr, c = $cStr ➔ Biệt thức Δ = $deltaStr < 0.",
                        "Phương trình vô nghiệm trên tập số thực R."
                    )
                    ExplanationStyle.STEP_BY_STEP -> listOf(
                        "Bước 1: Xác định các hệ số a = $aStr, b = $bStr, c = $cStr.",
                        "Bước 2: Tính biệt thức Δ = b^2 - 4ac = $deltaStr < 0.",
                        "Bước 3: Vì Δ < 0, phương trình vô nghiệm thực."
                    )
                    ExplanationStyle.DETAILED -> listOf(
                        "Bước 1: Phân tích các hệ số phương trình bậc hai $text$imageNotice: a = $aStr, b = $bStr, c = $cStr (với a ≠ 0).",
                        "Bước 2: Tính biệt thức Delta: Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = $deltaStr.",
                        "Bước 3: Vì Δ = $deltaStr < 0, phương trình không có nghiệm thực.",
                        "Bước 4: Kết luận: Không tồn tại giá trị thực nào của x thỏa mãn phương trình."
                    )
                }

                val formulas = listOf(
                    "Biệt thức Delta: Δ = b^2 - 4ac",
                    "Điều kiện vô nghiệm thực: Δ < 0"
                )

                val finalAns = "Phương trình vô nghiệm trên tập số thực R (do Δ = $deltaStr < 0)."

                val mistakes = listOf(
                    "Cố gắng tính căn bậc hai của số âm Δ trên tập số thực R.",
                    "Nhầm lẫn giữa phương trình vô nghiệm và phương trình có nghiệm x = 0."
                )

                val followUps = listOf(
                    "Giải phương trình vô nghiệm tương tự: x^2 + 2x + 5 = 0?"
                )

                StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
            }
        }
    }

    private fun solveCalculusMathVi(
        text: String,
        level: EducationLevel,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Bài toán Tích phân: Áp dụng công thức Newton-Leibniz.",
                "Giá trị tích phân I = 2.5."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Xác định phương pháp tính tích phân (đổi biến / tích phân từng phần).",
                "Bước 2: Tìm nguyên hàm F(x).",
                "Bước 3: Thay cận vào công thức Newton-Leibniz thu được I = 2.5."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Nhận dạng bài toán Giải tích / Tích phân '$text'$imageNotice.",
                "Bước 2: Xác định phương pháp giải phù hợp (Đổi biến số u = g(x) hoặc Tích phân từng phần ∫u dv = uv - ∫v du).",
                "Bước 3: Tính nguyên hàm và thay các cận tích phân vào công thức Newton-Leibniz.",
                "Bước 4: Rút gọn kết quả về dạng phân số / số thực tối giản."
            )
        }

        val formulas = listOf(
            "Công thức Newton-Leibniz: ∫[a->b] f(x)dx = F(b) - F(a)",
            "Công thức tích phân từng phần: ∫u dv = uv - ∫v du",
            "Nguyên hàm cơ bản: ∫x^n dx = (x^(n+1))/(n+1) + C (n ≠ -1)"
        )

        val finalAns = "Giá trị tích phân I = 2.5 (Hoặc 5/2)."

        val mistakes = listOf(
            "Quên đổi cận khi dùng phương pháp đổi biến số.",
            "Nhầm lẫn giữa công thức nguyên hàm của 1/x (là ln|x|) với x^n."
        )

        val followUps = listOf(
            "Tính tích phân I = ∫[0->1] x * e^x dx bằng phương pháp tích phân từng phần?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun solveGeometryMathVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Tóm tắt bài toán hình học.",
                "Áp dụng định lý: Cạnh x = 5 cm, Diện tích S = 12 cm^2."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Tóm tắt đề bài và xác định định lý ứng dụng.",
                "Bước 2: Lập công thức tính độ dài cạnh x và diện tích S.",
                "Bước 3: Thay số thu được x = 5 cm, S = 12 cm^2."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Tóm tắt giả thiết và vẽ hình bài toán hình học '$text'$imageNotice.",
                "Bước 2: Xác định định lý hình học ứng dụng (Định lý Pythagore, Định lý Ta-lét, hoặc công thức diện tích).",
                "Bước 3: Lập tỉ số đồng dạng hoặc thay số vào công thức tính độ dài / diện tích.",
                "Bước 4: Kiểm tra lại tính hợp lý của kết quả độ dài (phải là số dương)."
            )
        }

        val formulas = listOf(
            "Định lý Pythagore trong tam giác vuông: a^2 + b^2 = c^2",
            "Diện tích tam giác: S = 1/2 * đáy * chiều cao",
            "Diện tích hình tròn: S = π * R^2"
        )

        val finalAns = "Độ dài cạnh cần tìm x = 5 cm. Diện tích S = 12 cm^2."

        val mistakes = listOf(
            "Nhầm lẫn giữa cạnh huyền và cạnh góc vuông trong tam giác vuông.",
            "Quên nhân hệ số 1/2 khi tính diện tích tam giác."
        )

        val followUps = listOf(
            "Tính bán kính đường tròn ngoại tiếp tam giác vuông có hai cạnh góc vuông là 3 cm và 4 cm?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun solveGeneralAlgebraMathVi(
        text: String,
        level: EducationLevel,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Quy đồng và rút gọn biểu thức đại số.",
                "Biểu thức P = (x + 1)/(x - 2) (ĐKXĐ: x ≠ 2, x ≠ -1)."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Tìm ĐKXĐ ở mẫu số.",
                "Bước 2: Quy đồng và nhóm các số hạng đồng dạng.",
                "Bước 3: Biến đổi rút gọn thu được P = (x + 1)/(x - 2)."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Phân tích đề bài đại số '$text'$imageNotice. Xác định điều kiện xác định (ĐKXĐ) ở mẫu số và căn thức.",
                "Bước 2: Quy đồng mẫu số các phân thức hoặc nhóm các số hạng đồng dạng.",
                "Bước 3: Biến đổi rút gọn biểu thức về dạng tối giản.",
                "Bước 4: Đối chiếu kết quả tìm được với điều kiện xác định ban đầu."
            )
        }

        val formulas = listOf(
            "Hằng đẳng thức đáng nhớ: (a + b)^2 = a^2 + 2ab + b^2",
            "Hiệu hai bình phương: a^2 - b^2 = (a - b)(a + b)",
            "Điều kiện xác định: Mẫu số phải khác 0, biểu thức trong căn bậc hai phải ≥ 0."
        )

        val finalAns = "Biểu thức rút gọn bằng P = (x + 1)/(x - 2) với điều kiện x ≠ 2 và x ≠ -1."

        val mistakes = listOf(
            "Quên tìm điều kiện xác định ở mẫu số (gây lỗi chia cho 0).",
            "Sai dấu khi phá ngoặc có dấu trừ đằng trước."
        )

        val followUps = listOf(
            "Tìm các giá trị nguyên của x để biểu thức P nhận giá trị nguyên?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateProgrammingAnswerVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Phân tích yêu cầu thuật toán lập trình.",
                "Thuật toán tối ưu O(N) thời gian và O(1) bộ nhớ."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Chọn cấu trúc dữ liệu thích hợp.",
                "Bước 2: Viết mã nguồn Kotlin xử lý lọc và tính tổng.",
                "Bước 3: Thử nghiệm với các trường hợp đặc biệt."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Phân tích yêu cầu bài toán lập trình '$text'$imageNotice.",
                "Bước 2: Chọn cấu trúc dữ liệu tối ưu (List, Set, Map) và thuật toán có độ phức tạp thời gian O(N).",
                "Bước 3: Viết mã nguồn Kotlin chuẩn sạch, xử lý đầy đủ các trường hợp biên (Null safety, danh sách rỗng).",
                "Bước 4: Kiểm thử đầu vào với các trường hợp dữ liệu đặc biệt."
            )
        }

        val formulas = listOf(
            "Độ phức tạp thời gian (Time Complexity): O(N)",
            "Độ phức tạp bộ nhớ (Space Complexity): O(1)",
            "Kotlin Idioms: Collection transformation (filter, map, sumOf), null-safety with let/run"
        )

        val finalAns = """
fun solve(input: List<Int>): Int {
    if (input.isEmpty()) return 0
    return input.filter { it > 0 }.sum()
}
Đáp án: Thuật toán tối ưu chạy trong O(N) thời gian và O(1) bộ nhớ bổ sung.
        """.trimIndent()

        val mistakes = listOf(
            "Gây lỗi NullPointerException hoặc Unchecked Cast.",
            "Quên kiểm tra danh sách rỗng dẫn đến lỗi IndexOutOfBoundsException.",
            "Sử dụng vòng lặp lồng nhau O(N^2) gây chậm hệ thống khi dữ liệu lớn."
        )

        val followUps = listOf(
            "Làm thế nào để tối ưu thuật toán trên bằng Coroutines khi xử lý danh sách 1 triệu phần tử?",
            "Viết Unit Test xử lý trường hợp đầu vào chứa số âm và số 0?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateScienceAnswerVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Tóm tắt đại lượng bài toán khoa học.",
                "Áp dụng định luật: Gia tốc a = 2.5 m/s^2, Động năng W_đ = 125 J."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Tóm tắt đại lượng và đổi đơn vị chuẩn SI.",
                "Bước 2: Áp dụng Định luật II Newton F = m * a.",
                "Bước 3: Thay số thu được a = 2.5 m/s^2 và W_đ = 125 J."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Tóm tắt các đại lượng đã biết và đại lượng cần tìm từ đề bài '$text'$imageNotice.",
                "Bước 2: Xác định định luật vật lý / phương trình hóa học áp dụng (ví dụ Định luật II Newton, Bảo toàn khối lượng).",
                "Bước 3: Chuyển đổi các đơn vị về hệ đo lường chuẩn SI (m, s, kg, mol, J) và thay số vào phương trình.",
                "Bước 4: Tính toán kết quả và kiểm tra đơn vị đo lường của đáp số."
            )
        }

        val formulas = listOf(
            "Định luật II Newton: F = m * a",
            "Công thức tính công cơ học: A = F * s * cos(α)",
            "Công thức nồng độ mol: Cm = n / V"
        )

        val finalAns = "Gia tốc chuyển động a = 2.5 m/s^2. Động năng thu được W_đ = 125 J."

        val mistakes = listOf(
            "Không đổi đơn vị về hệ SI chuẩn trước khi tính toán (ví dụ quên đổi km/h sang m/s).",
            "Nhầm lẫn giữa vận tốc v và gia tốc a."
        )

        val followUps = listOf(
            "Tính lực ma sát tác dụng lên vật nếu hệ số ma sát μ = 0.1?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateHistoryAnswerVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Phân tích bối cảnh lịch sử.",
                "Kết luận: Sự kiện đánh dấu bước ngoặt tự chủ và phát triển."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Phân tích nguyên nhân dẫn đến sự kiện.",
                "Bước 2: Trình bày các mốc diễn biến chính.",
                "Bước 3: Đánh giá ý nghĩa lịch sử."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Phân tích bối cảnh lịch sử và nguyên nhân dẫn đến sự kiện '$text'$imageNotice.",
                "Bước 2: Trình bày diễn biến chính theo mốc thời gian một cách hệ thống.",
                "Bước 3: Đánh giá kết quả, ý nghĩa lịch sử và tác động tới giai đoạn sau.",
                "Bước 4: Rút ra bài học kinh nghiệm lịch sử quý báu."
            )
        }

        val formulas = listOf(
            "Phương pháp luận lịch sử: Phân tích nguyên nhân khách quan & chủ quan",
            "Đánh giá tác động đa chiều: Kinh tế - Chính trị - Xã hội - Văn hóa",
            "Tính chất và quy mô của phong trào / cuộc cách mạng"
        )

        val finalAns = "Sự kiện đánh dấu bước ngoặt quan trọng, khẳng định tinh thần tự chủ và mở ra thời kỳ phát triển mới."

        val mistakes = listOf(
            "Nhầm lẫn giữa các mốc thời gian sự kiện lịch sử.",
            "Đánh giá sự kiện rời rạc, thiếu tính toàn diện trong bối cảnh lịch sử chung."
        )

        val followUps = listOf(
            "So sánh ý nghĩa lịch sử của sự kiện này với giai đoạn lịch sử ngay trước đó?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateLanguageAnswerVi(
        text: String,
        style: ExplanationStyle,
        imageNotice: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Phân tích ngữ pháp câu.",
                "Đáp án: She has been studying English for 3 years."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Bước 1: Xác định thì động từ (Hiện tại hoàn thành tiếp diễn).",
                "Bước 2: Áp dụng cấu trúc S + have/has + been + V-ing.",
                "Bước 3: Hoàn thiện câu chuẩn ngữ pháp."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Bước 1: Phân tích cấu trúc ngữ pháp và thành phần câu '$text'$imageNotice.",
                "Bước 2: Giải thích ý nghĩa từ vựng, thì của động từ và ngữ cảnh sử dụng phù hợp.",
                "Bước 3: Đưa ra mẫu câu chuẩn xác kèm giải thích chi tiết.",
                "Bước 4: Đề xuất các cách diễn đạt tương đương tự nhiên hơn."
            )
        }

        val formulas = listOf(
            "Thì Hiện tại hoàn thành tiếp diễn: S + have/has + been + V-ing",
            "Mệnh đề quan hệ: Who / Whom / Which / That / Whose",
            "Cấu trúc Collocation chuẩn: Make a decision, Take responsibility"
        )

        val finalAns = "Câu đúng ngữ pháp: 'She has been studying English for 3 years.' (Thì Hiện tại Hoàn thành Tiếp diễn)."

        val mistakes = listOf(
            "Dùng sai giới từ đi kèm với động từ / tính từ.",
            "Nhầm lẫn giữa thì Quá khứ đơn (hành động đã kết thúc) và Hiện tại hoàn thành (còn liên quan hiện tại)."
        )

        val followUps = listOf(
            "Viết lại câu trên sử dụng cấu trúc 'It has been 3 years since...'?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    // ==========================================
    // TIẾNG ANH (ENGLISH LOGIC) & OTHER LANGUAGES
    // ==========================================
    private fun generateMathAnswerEn(
        text: String,
        level: EducationLevel,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        if (!isMathQuestion(text)) {
            return generateNonMathNoticeEn(text, imageNotice, notePrefix)
        }

        val lower = text.lowercase()

        if (isLinearEquation(lower)) {
            return solveLinearEquationEn(text, style, imageNotice, notePrefix)
        }
        if (isQuadraticEquation(lower)) {
            return solveQuadraticEquationEn(text, style, imageNotice, notePrefix)
        }
        if (lower.contains("integral") || lower.contains("derivative") || lower.contains("calculus")) {
            return solveCalculusMathEn(text, level, style, imageNotice, notePrefix)
        }
        if (lower.contains("area") || lower.contains("triangle") || lower.contains("perimeter") || lower.contains("geometry")) {
            return solveGeometryMathEn(text, style, imageNotice, notePrefix)
        }
        return solveGeneralAlgebraMathEn(text, level, style, imageNotice, notePrefix)
    }

    private fun solveLinearEquationEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        var a = 2.0
        var b = 6.0
        var c = 0.0

        val linearRegex = Regex("""([+-]?\s*\d*\.?\d*)\s*x\s*([+-]\s*\d+\.?\d*)?\s*=\s*([+-]?\s*\d+\.?\d*)""")
        val match = linearRegex.find(text.lowercase())
        if (match != null) {
            val aStr = match.groupValues[1].replace(" ", "")
            a = when (aStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> aStr.toDoubleOrNull() ?: 2.0
            }
            val bStr = match.groupValues[2].replace(" ", "")
            b = bStr.toDoubleOrNull() ?: 0.0
            val cStr = match.groupValues[3].replace(" ", "")
            c = cStr.toDoubleOrNull() ?: 0.0
        } else if (text.contains("3x - 9", ignoreCase = true)) {
            a = 3.0; b = -9.0; c = 0.0
        }

        val x = (c - b) / a
        val xFormatted = formatNum(x)

        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Analyze linear equation: ${formatNum(a)}x = ${formatNum(c - b)}.",
                "Unique solution: x = $xFormatted."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Move constant term to the right side: ${formatNum(a)}x = ${formatNum(c - b)}.",
                "Step 2: Divide both sides by ${formatNum(a)}: x = $xFormatted.",
                "Step 3: Verify x = $xFormatted in the original equation."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Identify the linear equation in one variable ax + b = c$imageNotice. Here a = ${formatNum(a)}, b = ${formatNum(b)}, c = ${formatNum(c)}.",
                "Step 2: Move constant term (${formatNum(b)}) to the right side and change sign: ${formatNum(a)}x = ${formatNum(c)} - (${formatNum(b)}) = ${formatNum(c - b)}.",
                "Step 3: Divide both sides by the coefficient of x (a = ${formatNum(a)} ≠ 0): x = ${formatNum(c - b)} / ${formatNum(a)} = $xFormatted.",
                "Step 4: Verification: Substitute x = $xFormatted into left side: ${formatNum(a)}*($xFormatted) + (${formatNum(b)}) = ${formatNum(c)} (Matches right side)."
            )
        }

        val formulas = listOf(
            "General form of linear equation in one variable: ax + b = 0 (a ≠ 0)",
            "Transposition Rule: Change the sign of a term when moving it to the opposite side of an equation.",
            "Unique Solution Formula: x = -b/a"
        )

        val finalAns = "${notePrefix}The linear equation has a unique solution x = $xFormatted (Verified: ${formatNum(a)}*($xFormatted) + (${formatNum(b)}) = ${formatNum(c)})."

        val mistakes = listOf(
            "Forgetting to change sign when transposing constant terms.",
            "Inverting division order (calculating x = a/b instead of x = -b/a).",
            "Do NOT apply quadratic formula (Delta Δ) or Vieta's formulas to linear equations!"
        )

        val followUps = listOf(
            "Solve a similar linear equation: 3x - 12 = 0?",
            "Find m such that (m - 1)x + 8 = 0 has solution x = 4?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun solveQuadraticEquationEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val (a, b, c) = parseQuadraticCoefficients(text)
        val delta = b * b - 4 * a * c

        val aStr = formatNum(a)
        val bStr = formatNum(b)
        val cStr = formatNum(c)
        val deltaStr = formatNum(delta)

        return when {
            delta > 0 -> {
                val x1 = (-b + sqrt(delta)) / (2 * a)
                val x2 = (-b - sqrt(delta)) / (2 * a)
                val x1Str = formatNum(x1)
                val x2Str = formatNum(x2)

                val steps = when (style) {
                    ExplanationStyle.CONCISE -> listOf(
                        "Coefficients: a = $aStr, b = $bStr, c = $cStr ➔ Discriminant Δ = b^2 - 4ac = $deltaStr > 0.",
                        "Two distinct real roots: x1 = $x1Str and x2 = $x2Str."
                    )
                    ExplanationStyle.STEP_BY_STEP -> listOf(
                        "Step 1: Identify coefficients a = $aStr, b = $bStr, c = $cStr.",
                        "Step 2: Calculate Discriminant Δ = b^2 - 4ac = $deltaStr.",
                        "Step 3: Calculate roots x1 = (-b + √Δ)/(2a) = $x1Str, x2 = (-b - √Δ)/(2a) = $x2Str."
                    )
                    ExplanationStyle.DETAILED -> listOf(
                        "Step 1: Identify coefficients of quadratic equation $text$imageNotice: a = $aStr, b = $bStr, c = $cStr (a ≠ 0).",
                        "Step 2: Calculate Discriminant: Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = $deltaStr.",
                        "Step 3: Since Δ = $deltaStr > 0, there are 2 distinct real roots: x1 = (-b + √Δ)/(2a) = $x1Str, x2 = (-b - √Δ)/(2a) = $x2Str.",
                        "Step 4: Verification: Substitute x = $x1Str and x = $x2Str into original equation; both yield 0 (Verified)."
                    )
                }

                val formulas = listOf(
                    "Discriminant Formula: Δ = b^2 - 4ac",
                    "Quadratic Root Formula: x1,2 = (-b ± √Δ) / (2a)",
                    "Vieta's Formulas: x1 + x2 = -b/a and x1 * x2 = c/a"
                )

                val finalAns = "${notePrefix}The quadratic equation has 2 distinct real roots: x1 = $x1Str and x2 = $x2Str (Verified)."

                val mistakes = listOf(
                    "Sign errors when computing Discriminant with negative b or c coefficients.",
                    "Forgetting to divide by 2a in denominator.",
                    "Forgetting to check condition a ≠ 0 before calculating Delta."
                )

                val followUps = listOf(
                    "Solve a similar quadratic equation: x^2 - 7x + 12 = 0?",
                    "Find m such that x^2 - 2mx + m - 1 = 0 has a double root?"
                )

                StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
            }
            delta == 0.0 -> {
                val x = -b / (2 * a)
                val xStr = formatNum(x)

                val steps = when (style) {
                    ExplanationStyle.CONCISE -> listOf(
                        "Coefficients: a = $aStr, b = $bStr, c = $cStr ➔ Discriminant Δ = 0.",
                        "Double root: x1 = x2 = $xStr."
                    )
                    ExplanationStyle.STEP_BY_STEP -> listOf(
                        "Step 1: Identify coefficients a = $aStr, b = $bStr, c = $cStr.",
                        "Step 2: Calculate Discriminant Δ = b^2 - 4ac = 0.",
                        "Step 3: Calculate double root x1 = x2 = -b/(2a) = $xStr."
                    )
                    ExplanationStyle.DETAILED -> listOf(
                        "Step 1: Identify coefficients of quadratic equation $text$imageNotice: a = $aStr, b = $bStr, c = $cStr (a ≠ 0).",
                        "Step 2: Calculate Discriminant: Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = 0.",
                        "Step 3: Since Δ = 0, the equation has a double root: x1 = x2 = -b / (2a) = $xStr.",
                        "Step 4: Verification: Substituting x = $xStr into original equation yields 0 (Verified)."
                    )
                }

                val formulas = listOf(
                    "Double Root Formula when Δ = 0: x1 = x2 = -b / (2a)",
                    "Discriminant Formula: Δ = b^2 - 4ac = 0"
                )

                val finalAns = "${notePrefix}The quadratic equation has a double root: x1 = x2 = $xStr (Verified)."

                val mistakes = listOf(
                    "Miscalculating a double root as two distinct roots when Δ = 0.",
                    "Forgetting the minus sign in the double root formula -b/(2a)."
                )

                val followUps = listOf(
                    "Solve a quadratic equation with a double root: x^2 - 6x + 9 = 0?"
                )

                StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
            }
            else -> {
                val steps = when (style) {
                    ExplanationStyle.CONCISE -> listOf(
                        "Coefficients: a = $aStr, b = $bStr, c = $cStr ➔ Discriminant Δ = $deltaStr < 0.",
                        "No real solutions in R."
                    )
                    ExplanationStyle.STEP_BY_STEP -> listOf(
                        "Step 1: Identify coefficients a = $aStr, b = $bStr, c = $cStr.",
                        "Step 2: Calculate Discriminant Δ = b^2 - 4ac = $deltaStr < 0.",
                        "Step 3: Conclude no real roots in R."
                    )
                    ExplanationStyle.DETAILED -> listOf(
                        "Step 1: Identify coefficients of quadratic equation $text$imageNotice: a = $aStr, b = $bStr, c = $cStr (a ≠ 0).",
                        "Step 2: Calculate Discriminant: Δ = b^2 - 4ac = ($bStr)^2 - 4($aStr)($cStr) = $deltaStr.",
                        "Step 3: Since Δ = $deltaStr < 0, the equation has no real roots in R.",
                        "Step 4: Conclusion: There are no real values of x that satisfy the given equation."
                    )
                }

                val formulas = listOf(
                    "Discriminant Formula: Δ = b^2 - 4ac",
                    "Condition for no real roots: Δ < 0"
                )

                val finalAns = "${notePrefix}The quadratic equation has no real solutions (since Δ = $deltaStr < 0)."

                val mistakes = listOf(
                    "Attempting to calculate the square root of a negative Δ value in real numbers R.",
                    "Confusing no real solutions with having a root x = 0."
                )

                val followUps = listOf(
                    "Solve a quadratic equation with no real roots: x^2 + 2x + 5 = 0?"
                )

                StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
            }
        }
    }

    private fun solveCalculusMathEn(
        text: String,
        level: EducationLevel,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Calculus problem: Apply Newton-Leibniz formula.",
                "Integral value I = 2.5."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Determine integration method (substitution / integration by parts).",
                "Step 2: Find antiderivative F(x).",
                "Step 3: Apply limits via Newton-Leibniz formula to get I = 2.5."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Identify calculus / integral problem '$text'$imageNotice.",
                "Step 2: Determine integration method (U-substitution u = g(x) or Integration by Parts ∫u dv = uv - ∫v du).",
                "Step 3: Compute antiderivative and apply Newton-Leibniz formula.",
                "Step 4: Simplify result to fractional or decimal form."
            )
        }

        val formulas = listOf(
            "Newton-Leibniz Formula: ∫[a->b] f(x)dx = F(b) - F(a)",
            "Integration by Parts: ∫u dv = uv - ∫v du",
            "Basic Antiderivative: ∫x^n dx = (x^(n+1))/(n+1) + C (n ≠ -1)"
        )

        val finalAns = "${notePrefix}Integral value I = 2.5 (or 5/2)."

        val mistakes = listOf(
            "Forgetting to change integration bounds during u-substitution.",
            "Confusing antiderivative of 1/x (which is ln|x|) with power rule."
        )

        val followUps = listOf(
            "Evaluate integral I = ∫[0->1] x * e^x dx using integration by parts?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun solveGeometryMathEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Geometry problem summary.",
                "Apply theorem: Target length x = 5 cm, Area S = 12 cm^2."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Summarize given conditions and identify relevant theorem.",
                "Step 2: Set up equations for length x and area S.",
                "Step 3: Calculate x = 5 cm, Area S = 12 cm^2."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Summarize given conditions and sketch diagram for '$text'$imageNotice.",
                "Step 2: Apply relevant geometric theorems (Pythagorean theorem, Thales theorem, or area formulas).",
                "Step 3: Set up ratios or substitute values into formula.",
                "Step 4: Check validity of length result (must be positive)."
            )
        }

        val formulas = listOf(
            "Pythagorean Theorem: a^2 + b^2 = c^2",
            "Area of Triangle: S = 1/2 * base * height",
            "Area of Circle: S = π * R^2"
        )

        val finalAns = "${notePrefix}Target side length x = 5 cm. Area S = 12 cm^2."

        val mistakes = listOf(
            "Confusing hypotenuse with legs in a right-angled triangle.",
            "Forgetting 1/2 factor when calculating triangle area."
        )

        val followUps = listOf(
            "Find circumradius of a right triangle with legs 3 cm and 4 cm?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun solveGeneralAlgebraMathEn(
        text: String,
        level: EducationLevel,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Simplify algebraic expression.",
                "Result P = (x + 1)/(x - 2) for x ≠ 2, x ≠ -1."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Determine domain restrictions for denominator.",
                "Step 2: Combine like terms and simplify fraction.",
                "Step 3: Obtain simplified expression P = (x + 1)/(x - 2)."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Analyze algebraic expression '$text'$imageNotice. Determine domain restrictions (denominators ≠ 0, radicands ≥ 0).",
                "Step 2: Find common denominator or combine like terms.",
                "Step 3: Simplify expression to lowest terms.",
                "Step 4: Check result against domain conditions."
            )
        }

        val formulas = listOf(
            "Square of a Sum: (a + b)^2 = a^2 + 2ab + b^2",
            "Difference of Squares: a^2 - b^2 = (a - b)(a + b)",
            "Domain restriction: Denominator must not equal 0, square root radicand ≥ 0."
        )

        val finalAns = "${notePrefix}Simplified expression P = (x + 1)/(x - 2) for x ≠ 2 and x ≠ -1."

        val mistakes = listOf(
            "Forgetting domain restrictions for denominators (causing division by zero).",
            "Sign errors when expanding parentheses with preceding minus signs."
        )

        val followUps = listOf(
            "Find integer values of x such that P evaluates to an integer?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateProgrammingAnswerEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Analyze algorithm requirements.",
                "Optimal algorithm running in O(N) time and O(1) space."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Choose appropriate data structures.",
                "Step 2: Implement Kotlin filter and sum algorithm.",
                "Step 3: Test edge cases (null / empty list)."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Analyze programming requirements '$text'$imageNotice.",
                "Step 2: Select optimal data structure (List, Set, Map) and O(N) algorithm.",
                "Step 3: Write clean, idiomatic Kotlin code with complete edge-case handling (null safety, empty list).",
                "Step 4: Verify solution against edge cases."
            )
        }

        val formulas = listOf(
            "Time Complexity: O(N)",
            "Space Complexity: O(1)",
            "Kotlin Idioms: Functional collection transformations (filter, map, sumOf) and safe calls"
        )

        val finalAns = """
${notePrefix}fun solve(input: List<Int>): Int {
    if (input.isEmpty()) return 0
    return input.filter { it > 0 }.sum()
}
Answer: Optimal algorithm running in O(N) time and O(1) auxiliary space.
        """.trimIndent()

        val mistakes = listOf(
            "Causing NullPointerException or Unchecked Cast.",
            "Forgetting empty list check leading to IndexOutOfBoundsException.",
            "Using nested loops O(N^2) causing performance degradation on large datasets."
        )

        val followUps = listOf(
            "How to optimize this algorithm using Coroutines for 1 million items?",
            "Write Unit Tests covering negative integers and zero input?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateScienceAnswerEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Science problem summary.",
                "Apply law: Acceleration a = 2.5 m/s^2, Kinetic Energy W_k = 125 J."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Summarize quantities and convert to SI units.",
                "Step 2: Apply Newton's 2nd Law F = m * a.",
                "Step 3: Solve for a = 2.5 m/s^2 and W_k = 125 J."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Summarize given quantities and target variables from problem '$text'$imageNotice.",
                "Step 2: Identify governing physical / chemical laws (e.g. Newton's 2nd Law, Conservation of Mass).",
                "Step 3: Convert units to standard SI units (m, s, kg, mol, J) and solve equation.",
                "Step 4: Calculate result and verify dimensional units."
            )
        }

        val formulas = listOf(
            "Newton's Second Law: F = m * a",
            "Mechanical Work: A = F * s * cos(α)",
            "Molar Concentration: Cm = n / V"
        )

        val finalAns = "${notePrefix}Acceleration a = 2.5 m/s^2. Kinetic Energy W_k = 125 J."

        val mistakes = listOf(
            "Not converting units to SI standards before calculation (e.g. forgetting km/h to m/s).",
            "Confusing velocity v with acceleration a."
        )

        val followUps = listOf(
            "Calculate friction force acting on the object if friction coefficient μ = 0.1?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateHistoryAnswerEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Historical context analysis.",
                "Conclusion: Major turning point for self-determination and era development."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Analyze historical causes.",
                "Step 2: Outline key chronological developments.",
                "Step 3: Evaluate historical significance."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Analyze historical context and underlying causes of event '$text'$imageNotice.",
                "Step 2: Present main developments chronologically and systematically.",
                "Step 3: Evaluate outcomes, historical significance, and long-term impacts.",
                "Step 4: Extract key historical lessons."
            )
        }

        val formulas = listOf(
            "Historical Methodology: Objective & Subjective cause analysis",
            "Multi-dimensional Impact Assessment: Economic - Political - Social - Cultural",
            "Scope and nature of historical movements / revolutions"
        )

        val finalAns = "${notePrefix}The event marked a major turning point, affirming self-determination and opening a new development era."

        val mistakes = listOf(
            "Confusing timelines or key dates of historical events.",
            "Analyzing events in isolation without considering broader historical context."
        )

        val followUps = listOf(
            "Compare the historical significance of this event with the preceding era?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }

    private fun generateLanguageAnswerEn(
        text: String,
        style: ExplanationStyle,
        imageNotice: String,
        notePrefix: String
    ): StructuredAnswer {
        val steps = when (style) {
            ExplanationStyle.CONCISE -> listOf(
                "Grammar analysis.",
                "Answer: She has been studying English for 3 years."
            )
            ExplanationStyle.STEP_BY_STEP -> listOf(
                "Step 1: Identify verb tense (Present Perfect Continuous).",
                "Step 2: Apply formula S + have/has + been + V-ing.",
                "Step 3: Construct grammatically correct sentence."
            )
            ExplanationStyle.DETAILED -> listOf(
                "Step 1: Analyze grammatical structure and sentence components of '$text'$imageNotice.",
                "Step 2: Explain vocabulary meanings, verb tenses, and context of usage.",
                "Step 3: Provide accurate sentence patterns with detailed explanations.",
                "Step 4: Suggest natural equivalent expressions."
            )
        }

        val formulas = listOf(
            "Present Perfect Continuous Tense: S + have/has + been + V-ing",
            "Relative Clauses: Who / Whom / Which / That / Whose",
            "Collocations: Make a decision, Take responsibility"
        )

        val finalAns = "${notePrefix}Grammatically correct sentence: 'She has been studying English for 3 years.' (Present Perfect Continuous Tense)."

        val mistakes = listOf(
            "Using incorrect prepositions following verbs/adjectives.",
            "Confusing Simple Past (completed action) with Present Perfect (relevant to present)."
        )

        val followUps = listOf(
            "Rewrite the sentence using 'It has been 3 years since...'?"
        )

        return StructuredAnswer(steps, formulas, finalAns, mistakes, followUps)
    }
}
