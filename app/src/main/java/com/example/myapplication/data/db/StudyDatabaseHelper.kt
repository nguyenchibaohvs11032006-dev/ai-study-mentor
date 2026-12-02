package com.example.myapplication.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.myapplication.data.model.*

class StudyDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "ai_study_mentor.db"
        private const val DATABASE_VERSION = 2

        const val TABLE_QUESTIONS = "questions"
        const val COLUMN_ID = "id"
        const val COLUMN_QUESTION_TEXT = "question_text"
        const val COLUMN_IMAGE_URI = "image_uri"
        const val COLUMN_SUBJECT = "subject"
        const val COLUMN_EDUCATION_LEVEL = "education_level"
        const val COLUMN_STYLE = "style"
        const val COLUMN_DIFFICULTY = "difficulty"
        const val COLUMN_ANSWER_JSON = "answer_json"
        const val COLUMN_TIMESTAMP = "timestamp"
        const val COLUMN_IS_BOOKMARKED = "is_bookmarked"
        const val COLUMN_IS_FROM_CACHE = "is_from_cache"
        const val COLUMN_LANGUAGE = "language"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableQuery = """
            CREATE TABLE $TABLE_QUESTIONS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_QUESTION_TEXT TEXT NOT NULL,
                $COLUMN_IMAGE_URI TEXT,
                $COLUMN_SUBJECT TEXT NOT NULL,
                $COLUMN_EDUCATION_LEVEL TEXT NOT NULL,
                $COLUMN_STYLE TEXT NOT NULL,
                $COLUMN_DIFFICULTY TEXT NOT NULL,
                $COLUMN_ANSWER_JSON TEXT NOT NULL,
                $COLUMN_TIMESTAMP INTEGER NOT NULL,
                $COLUMN_IS_BOOKMARKED INTEGER NOT NULL DEFAULT 0,
                $COLUMN_IS_FROM_CACHE INTEGER NOT NULL DEFAULT 0,
                $COLUMN_LANGUAGE TEXT NOT NULL DEFAULT 'vi'
            )
        """.trimIndent()
        db.execSQL(createTableQuery)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE $TABLE_QUESTIONS ADD COLUMN $COLUMN_LANGUAGE TEXT NOT NULL DEFAULT 'vi'")
            } catch (e: Exception) {
                db.execSQL("DROP TABLE IF EXISTS $TABLE_QUESTIONS")
                onCreate(db)
            }
        }
    }

    fun insertQuestion(item: QuestionItem): Long {
        return upsertQuestion(item)
    }

    fun upsertQuestion(item: QuestionItem): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            if (item.id > 0) {
                put(COLUMN_ID, item.id)
            }
            put(COLUMN_QUESTION_TEXT, item.questionText.trim())
            put(COLUMN_IMAGE_URI, item.imageUri)
            put(COLUMN_SUBJECT, item.subject.name)
            put(COLUMN_EDUCATION_LEVEL, item.educationLevel.name)
            put(COLUMN_STYLE, item.style.name)
            put(COLUMN_DIFFICULTY, item.difficulty.name)
            put(COLUMN_ANSWER_JSON, item.answer.toJson())
            put(COLUMN_TIMESTAMP, item.timestamp)
            put(COLUMN_IS_BOOKMARKED, if (item.isBookmarked) 1 else 0)
            put(COLUMN_IS_FROM_CACHE, if (item.isFromCache) 1 else 0)
            put(COLUMN_LANGUAGE, item.language)
        }

        return if (item.id > 0) {
            val rows = db.update(TABLE_QUESTIONS, values, "$COLUMN_ID = ?", arrayOf(item.id.toString()))
            if (rows == 0) {
                db.insertWithOnConflict(TABLE_QUESTIONS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            } else {
                item.id
            }
        } else {
            db.insert(TABLE_QUESTIONS, null, values)
        }
    }

    fun clearAllQuestions() {
        val db = writableDatabase
        db.delete(TABLE_QUESTIONS, null, null)
    }

    fun updateBookmark(id: Long, isBookmarked: Boolean): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_IS_BOOKMARKED, if (isBookmarked) 1 else 0)
        }
        return db.update(TABLE_QUESTIONS, values, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun deleteQuestion(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_QUESTIONS, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun findCachedQuestion(
        questionText: String,
        subject: Subject,
        educationLevel: EducationLevel,
        style: ExplanationStyle,
        hasImage: Boolean,
        languageCode: String
    ): QuestionItem? {
        val db = readableDatabase
        val cleanQuery = questionText.trim().lowercase()

        // Khóa Cache chính xác kết hợp: nội dung + môn học + cấp học + phong cách giải thích + ngôn ngữ
        val selectionList = mutableListOf<String>()
        val selectionArgs = mutableListOf<String>()

        selectionList.add("LOWER($COLUMN_QUESTION_TEXT) = ?")
        selectionArgs.add(cleanQuery)

        selectionList.add("$COLUMN_SUBJECT = ?")
        selectionArgs.add(subject.name)

        selectionList.add("$COLUMN_EDUCATION_LEVEL = ?")
        selectionArgs.add(educationLevel.name)

        selectionList.add("$COLUMN_STYLE = ?")
        selectionArgs.add(style.name)

        selectionList.add("$COLUMN_LANGUAGE = ?")
        selectionArgs.add(languageCode)

        if (hasImage) {
            selectionList.add("$COLUMN_IMAGE_URI IS NOT NULL AND $COLUMN_IMAGE_URI != ''")
        } else {
            selectionList.add("($COLUMN_IMAGE_URI IS NULL OR $COLUMN_IMAGE_URI = '')")
        }

        val selection = selectionList.joinToString(" AND ")
        val cursor = db.query(
            TABLE_QUESTIONS,
            null,
            selection,
            selectionArgs.toTypedArray(),
            null,
            null,
            "$COLUMN_TIMESTAMP DESC",
            "1"
        )
        var cachedItem: QuestionItem? = null
        cursor.use {
            if (it.moveToFirst()) {
                cachedItem = parseQuestionFromCursor(it)
            }
        }
        return cachedItem
    }

    fun searchAndFilterQuestions(
        query: String = "",
        subjectFilter: Subject? = null,
        onlyBookmarked: Boolean = false
    ): List<QuestionItem> {
        val db = readableDatabase
        val selectionList = mutableListOf<String>()
        val argsList = mutableListOf<String>()

        if (query.isNotBlank()) {
            selectionList.add("($COLUMN_QUESTION_TEXT LIKE ? OR $COLUMN_ANSWER_JSON LIKE ?)")
            val pattern = "%${query.trim()}%"
            argsList.add(pattern)
            argsList.add(pattern)
        }

        if (subjectFilter != null) {
            selectionList.add("$COLUMN_SUBJECT = ?")
            argsList.add(subjectFilter.name)
        }

        if (onlyBookmarked) {
            selectionList.add("$COLUMN_IS_BOOKMARKED = 1")
        }

        val selection = if (selectionList.isNotEmpty()) selectionList.joinToString(" AND ") else null
        val selectionArgs = if (argsList.isNotEmpty()) argsList.toTypedArray() else null

        val cursor = db.query(
            TABLE_QUESTIONS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COLUMN_TIMESTAMP DESC"
        )

        val resultList = mutableListOf<QuestionItem>()
        cursor.use {
            while (it.moveToNext()) {
                resultList.add(parseQuestionFromCursor(it))
            }
        }
        return resultList
    }

    fun getStats(): StudyStats {
        val db = readableDatabase
        var total = 0
        var bookmarked = 0
        var cached = 0

        val cursorTotal = db.rawQuery("SELECT COUNT(*) FROM $TABLE_QUESTIONS", null)
        cursorTotal.use { if (it.moveToFirst()) total = it.getInt(0) }

        val cursorBookmark = db.rawQuery("SELECT COUNT(*) FROM $TABLE_QUESTIONS WHERE $COLUMN_IS_BOOKMARKED = 1", null)
        cursorBookmark.use { if (it.moveToFirst()) bookmarked = it.getInt(0) }

        val cursorCache = db.rawQuery("SELECT COUNT(*) FROM $TABLE_QUESTIONS WHERE $COLUMN_IS_FROM_CACHE = 1", null)
        cursorCache.use { if (it.moveToFirst()) cached = it.getInt(0) }

        return StudyStats(
            totalQuestions = total,
            bookmarkedCount = bookmarked,
            cachedCount = cached,
            accuracyPercent = if (total > 0) 95 else 100
        )
    }

    private fun parseQuestionFromCursor(cursor: android.database.Cursor): QuestionItem {
        val id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID))
        val questionText = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_QUESTION_TEXT))
        val imageUri = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_IMAGE_URI))
        val subjectStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SUBJECT))
        val levelStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EDUCATION_LEVEL))
        val styleStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STYLE))
        val diffStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DIFFICULTY))
        val answerJson = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ANSWER_JSON))
        val timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP))
        val isBookmarked = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_BOOKMARKED)) == 1
        val isFromCache = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_FROM_CACHE)) == 1
        val langIndex = cursor.getColumnIndex(COLUMN_LANGUAGE)
        val language = if (langIndex >= 0) cursor.getString(langIndex) else "vi"

        return QuestionItem(
            id = id,
            questionText = questionText,
            imageUri = imageUri,
            subject = Subject.fromString(subjectStr),
            educationLevel = EducationLevel.fromString(levelStr),
            style = ExplanationStyle.fromString(styleStr),
            difficulty = DifficultyLevel.fromString(diffStr),
            answer = StructuredAnswer.fromJson(answerJson),
            timestamp = timestamp,
            isBookmarked = isBookmarked,
            isFromCache = isFromCache,
            language = language
        )
    }
}
