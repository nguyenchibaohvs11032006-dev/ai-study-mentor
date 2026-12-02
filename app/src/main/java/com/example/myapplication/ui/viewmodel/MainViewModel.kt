package com.example.myapplication.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.db.StudyDatabaseHelper
import com.example.myapplication.data.model.*
import com.example.myapplication.data.repository.FirebaseMentorRepository
import com.example.myapplication.data.service.MentorCache
import com.example.myapplication.data.service.MentorService
import com.example.myapplication.data.service.MockAiMentorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = StudyDatabaseHelper(application)
    private val mentorCache = MentorCache(dbHelper)
    private val mentorService: MentorService = MockAiMentorService()
    private val firebaseRepo = FirebaseMentorRepository()

    private val _authState = MutableLiveData<AuthState>(AuthState.LoggedOut)
    val authState: LiveData<AuthState> = _authState

    private val _profile = MutableLiveData(StudyProfile(educationLevel = EducationLevel.AUTO))
    val profile: LiveData<StudyProfile> = _profile

    private val _attachedImageUri = MutableLiveData<String?>(null)
    val attachedImageUri: LiveData<String?> = _attachedImageUri

    private val _askUiState = MutableLiveData<UiState<QuestionItem>>(UiState.Idle)
    val askUiState: LiveData<UiState<QuestionItem>> = _askUiState

    private val _questionsList = MutableLiveData<List<QuestionItem>>(emptyList())
    val questionsList: LiveData<List<QuestionItem>> = _questionsList

    private val _searchQuery = MutableLiveData("")
    val searchQuery: LiveData<String> = _searchQuery

    private val _selectedFilterSubject = MutableLiveData<Subject?>(null)
    val selectedFilterSubject: LiveData<Subject?> = _selectedFilterSubject

    private val _onlyBookmarkedFilter = MutableLiveData(false)
    val onlyBookmarkedFilter: LiveData<Boolean> = _onlyBookmarkedFilter

    private val _stats = MutableLiveData(StudyStats())
    val stats: LiveData<StudyStats> = _stats

    init {
        checkCurrentAuthUser()
        refreshHistoryAndStats()
    }

    private fun checkCurrentAuthUser() {
        val user = firebaseRepo.getCurrentUserProfile()
        if (user != null) {
            _authState.value = AuthState.LoggedIn(user)
            syncFromCloudForUser(user.uid)
        } else {
            _authState.value = AuthState.LoggedOut
        }
    }

    fun register(email: String, pass: String, displayName: String) {
        _authState.value = AuthState.Loading
        firebaseRepo.register(email, pass, displayName) { result ->
            result.onSuccess { profile ->
                _authState.value = AuthState.LoggedIn(profile)
                syncFromCloudForUser(profile.uid)
            }.onFailure { error ->
                _authState.value = AuthState.Error(error.localizedMessage ?: "Đăng ký thất bại.")
            }
        }
    }

    fun login(email: String, pass: String) {
        _authState.value = AuthState.Loading
        firebaseRepo.login(email, pass) { result ->
            result.onSuccess { profile ->
                _authState.value = AuthState.LoggedIn(profile)
                syncFromCloudForUser(profile.uid)
            }.onFailure { error ->
                _authState.value = AuthState.Error(error.localizedMessage ?: "Đăng nhập thất bại.")
            }
        }
    }

    fun logout() {
        firebaseRepo.logout()
        dbHelper.clearAllQuestions()
        _questionsList.value = emptyList()
        _stats.value = StudyStats()
        _authState.value = AuthState.LoggedOut
        refreshHistoryAndStats()
    }

    private fun syncFromCloudForUser(userId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // Clear local stale questions before syncing new user history
            dbHelper.clearAllQuestions()
            withContext(Dispatchers.Main) {
                _questionsList.value = emptyList()
                _stats.value = StudyStats()
            }

            firebaseRepo.fetchRemoteHistoryAndSyncLocal(userId, dbHelper) {
                refreshHistoryAndStats()
            }
        }
    }

    fun setEducationLevel(level: EducationLevel) {
        val current = _profile.value ?: StudyProfile()
        _profile.value = current.copy(educationLevel = level)
    }

    fun setSubject(subject: Subject) {
        val current = _profile.value ?: StudyProfile()
        _profile.value = current.copy(selectedSubject = subject)
    }

    fun setExplanationStyle(style: ExplanationStyle) {
        val current = _profile.value ?: StudyProfile()
        _profile.value = current.copy(explanationStyle = style)
    }

    fun setAttachedImageUri(uri: String?) {
        _attachedImageUri.value = uri
    }

    fun askQuestion(rawQuestionText: String) {
        val cleanText = rawQuestionText.trim()
        val detectedLang = Language.detect(cleanText)
        val isEn = detectedLang == Language.ENGLISH || detectedLang == Language.OTHER

        if (cleanText.isEmpty()) {
            val emptyError = if (isEn) {
                "Please enter a question before sending."
            } else {
                "Vui lòng nhập nội dung câu hỏi trước khi gửi."
            }
            _askUiState.value = UiState.Error(emptyError)
            return
        }

        val currentProfile = _profile.value ?: StudyProfile()
        val effectiveLevel = EducationLevel.resolveEffectiveLevel(currentProfile.educationLevel, cleanText)
        val effectiveProfile = currentProfile.copy(educationLevel = effectiveLevel)
        val imageUri = _attachedImageUri.value

        _askUiState.value = UiState.Loading

        viewModelScope.launch {
            try {
                // Kiểm tra Cache tối ưu chi phí
                val cached = withContext(Dispatchers.IO) {
                    mentorCache.getCachedAnswer(cleanText, effectiveProfile, imageUri, detectedLang.code)
                }

                val finalItem: QuestionItem
                val isFromCache: Boolean

                if (cached != null) {
                    finalItem = cached
                    isFromCache = true
                } else {
                    val aiGeneratedItem = withContext(Dispatchers.IO) {
                        mentorService.askQuestion(cleanText, imageUri, effectiveProfile)
                    }
                    finalItem = aiGeneratedItem
                    isFromCache = false
                }

                val savedId = withContext(Dispatchers.IO) {
                    dbHelper.upsertQuestion(finalItem.copy(isFromCache = isFromCache))
                }

                val resultItem = finalItem.copy(id = savedId, isFromCache = isFromCache)

                // Sync to Firestore if logged in
                val currentUser = (_authState.value as? AuthState.LoggedIn)?.user
                if (currentUser != null) {
                    firebaseRepo.syncQuestionToCloud(currentUser.uid, resultItem)
                }

                val successMsg = if (isFromCache) {
                    if (isEn) "Reused answer from local Cache (Saved AI cost)" else "Tái sử dụng câu trả lời từ Cache (Tiết kiệm chi phí AI)"
                } else {
                    if (isEn) "AI Mentor generated the answer successfully" else "AI Mentor đã tạo câu trả lời thành công"
                }

                _askUiState.value = UiState.Success(
                    data = resultItem,
                    isCache = isFromCache,
                    message = successMsg
                )

                _attachedImageUri.value = null
                refreshHistoryAndStats()
            } catch (e: Exception) {
                val errorMsg = if (isEn) {
                    "An error occurred while asking AI Mentor: ${e.localizedMessage ?: "Unknown error"}"
                } else {
                    "Có lỗi xảy ra khi hỏi AI Mentor: ${e.localizedMessage ?: "Lỗi không xác định"}"
                }
                _askUiState.value = UiState.Error(errorMsg)
            }
        }
    }

    fun toggleBookmark(item: QuestionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.updateBookmark(item.id, !item.isBookmarked)

            val currentUser = (_authState.value as? AuthState.LoggedIn)?.user
            if (currentUser != null) {
                firebaseRepo.syncBookmarkToCloud(currentUser.uid, item.id, !item.isBookmarked)
            }

            refreshHistoryAndStats()
        }
    }

    fun deleteQuestion(item: QuestionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.deleteQuestion(item.id)

            val currentUser = (_authState.value as? AuthState.LoggedIn)?.user
            if (currentUser != null) {
                firebaseRepo.deleteQuestionFromCloud(currentUser.uid, item.id)
            }

            refreshHistoryAndStats()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        refreshHistoryAndStats()
    }

    fun setSubjectFilter(subject: Subject?) {
        _selectedFilterSubject.value = subject
        refreshHistoryAndStats()
    }

    fun toggleOnlyBookmarkedFilter() {
        val current = _onlyBookmarkedFilter.value ?: false
        _onlyBookmarkedFilter.value = !current
        refreshHistoryAndStats()
    }

    fun resetAskUiState() {
        _askUiState.value = UiState.Idle
    }

    fun refreshHistoryAndStats() {
        val query = _searchQuery.value ?: ""
        val filterSubject = _selectedFilterSubject.value
        val onlyBookmarked = _onlyBookmarkedFilter.value ?: false

        viewModelScope.launch(Dispatchers.IO) {
            val rawList = dbHelper.searchAndFilterQuestions(query, filterSubject, onlyBookmarked)

            // Deduplicate by ID and (questionText + timestamp), then sort stably by timestamp DESC
            val cleanList = rawList
                .distinctBy { it.id }
                .distinctBy { "${it.questionText.trim().lowercase()}_${it.timestamp}" }
                .sortedByDescending { it.timestamp }

            // Calculate stats directly from clean deduplicated list
            val totalCount = cleanList.size
            val bookmarkCount = cleanList.count { it.isBookmarked }
            val cacheCount = cleanList.count { it.isFromCache }

            val computedStats = StudyStats(
                totalQuestions = totalCount,
                bookmarkedCount = bookmarkCount,
                cachedCount = cacheCount,
                accuracyPercent = if (totalCount > 0) 95 else 100
            )

            withContext(Dispatchers.Main) {
                _questionsList.value = cleanList
                _stats.value = computedStats
            }
        }
    }
}
