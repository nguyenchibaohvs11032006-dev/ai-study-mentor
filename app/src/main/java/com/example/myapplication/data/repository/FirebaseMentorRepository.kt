package com.example.myapplication.data.repository

import com.example.myapplication.data.db.StudyDatabaseHelper
import com.example.myapplication.data.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class FirebaseMentorRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private var historyListener: ListenerRegistration? = null

    fun getCurrentUserProfile(): UserProfile? {
        val firebaseUser = auth.currentUser ?: return null
        return UserProfile(
            uid = firebaseUser.uid,
            email = firebaseUser.email ?: "",
            displayName = firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@") ?: "User"
        )
    }

    fun register(
        email: String,
        pass: String,
        displayName: String,
        onResult: (Result<UserProfile>) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email.trim(), pass.trim())
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid ?: ""
                val name = displayName.trim().ifEmpty { email.substringBefore("@") }
                val profile = UserProfile(
                    uid = uid,
                    email = email.trim(),
                    displayName = name,
                    createdAt = System.currentTimeMillis()
                )

                // Save user profile to Firestore users/{uid}
                firestore.collection("users").document(uid)
                    .set(profile.toMap())
                    .addOnSuccessListener {
                        onResult(Result.success(profile))
                    }
                    .addOnFailureListener {
                        onResult(Result.success(profile))
                    }
            }
            .addOnFailureListener { e ->
                onResult(Result.failure(e))
            }
    }

    fun login(
        email: String,
        pass: String,
        onResult: (Result<UserProfile>) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email.trim(), pass.trim())
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid ?: ""
                val currentEmail = authResult.user?.email ?: email.trim()

                firestore.collection("users").document(uid)
                    .get()
                    .addOnSuccessListener { doc ->
                        val name = doc.getString("displayName") ?: currentEmail.substringBefore("@")
                        val profile = UserProfile(
                            uid = uid,
                            email = currentEmail,
                            displayName = name
                        )
                        onResult(Result.success(profile))
                    }
                    .addOnFailureListener {
                        val profile = UserProfile(
                            uid = uid,
                            email = currentEmail,
                            displayName = currentEmail.substringBefore("@")
                        )
                        onResult(Result.success(profile))
                    }
            }
            .addOnFailureListener { e ->
                onResult(Result.failure(e))
            }
    }

    fun detachHistoryListener() {
        historyListener?.remove()
        historyListener = null
    }

    fun logout() {
        detachHistoryListener()
        auth.signOut()
    }

    fun syncQuestionToCloud(userId: String, item: QuestionItem) {
        if (userId.isBlank()) return

        val docData = mapOf(
            "id" to item.id,
            "questionText" to item.questionText,
            "imageUri" to (item.imageUri ?: ""),
            "subject" to item.subject.name,
            "educationLevel" to item.educationLevel.name,
            "style" to item.style.name,
            "difficulty" to item.difficulty.name,
            "answerJson" to item.answer.toJson(),
            "timestamp" to item.timestamp,
            "isBookmarked" to item.isBookmarked,
            "isFromCache" to item.isFromCache,
            "language" to item.language
        )

        firestore.collection("users")
            .document(userId)
            .collection("history")
            .document(item.id.toString())
            .set(docData)
    }

    fun syncBookmarkToCloud(userId: String, questionId: Long, isBookmarked: Boolean) {
        if (userId.isBlank()) return

        firestore.collection("users")
            .document(userId)
            .collection("history")
            .document(questionId.toString())
            .update("isBookmarked", isBookmarked)
    }

    fun deleteQuestionFromCloud(userId: String, questionId: Long) {
        if (userId.isBlank()) return

        firestore.collection("users")
            .document(userId)
            .collection("history")
            .document(questionId.toString())
            .delete()
    }

    fun fetchRemoteHistoryAndSyncLocal(
        userId: String,
        dbHelper: StudyDatabaseHelper,
        onComplete: () -> Unit
    ) {
        detachHistoryListener()

        if (userId.isBlank()) {
            onComplete()
            return
        }

        // Attached single realtime snapshot listener to prevent duplicate attachments and keep local synced
        historyListener = firestore.collection("users")
            .document(userId)
            .collection("history")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onComplete()
                    return@addSnapshotListener
                }

                for (doc in snapshot.documents) {
                    try {
                        val id = doc.getLong("id") ?: continue
                        val questionText = doc.getString("questionText") ?: ""
                        val imageUri = doc.getString("imageUri").takeIf { !it.isNullOrEmpty() }
                        val subjectStr = doc.getString("subject") ?: "MATH"
                        val levelStr = doc.getString("educationLevel") ?: "HIGH_SCHOOL"
                        val styleStr = doc.getString("style") ?: "STEP_BY_STEP"
                        val diffStr = doc.getString("difficulty") ?: "MEDIUM"
                        val answerJson = doc.getString("answerJson") ?: ""
                        val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                        val isBookmarked = doc.getBoolean("isBookmarked") ?: false
                        val isFromCache = doc.getBoolean("isFromCache") ?: false
                        val language = doc.getString("language") ?: "vi"

                        val item = QuestionItem(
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

                        // UPSERT into local SQLite DB to prevent row duplicates
                        dbHelper.upsertQuestion(item)
                    } catch (_: Exception) {}
                }
                onComplete()
            }
    }
}
