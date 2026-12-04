package com.example.myapplication

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.data.model.*
import com.example.myapplication.ui.adapter.QuestionAdapter
import com.example.myapplication.ui.viewmodel.MainViewModel
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    private lateinit var nestedScrollView: NestedScrollView

    private lateinit var tvUserDisplay: TextView
    private lateinit var btnAuthDialog: MaterialButton
    private lateinit var btnLogout: MaterialButton

    private lateinit var tvStatTotal: TextView
    private lateinit var tvStatBookmarked: TextView
    private lateinit var tvStatCached: TextView

    private lateinit var spinnerEducationLevel: Spinner
    private lateinit var spinnerSubject: Spinner
    private lateinit var spinnerStyle: Spinner

    private lateinit var etQuestionInput: EditText
    private lateinit var tvInputError: TextView
    private lateinit var btnAttachImage: MaterialButton
    private lateinit var layoutAttachedImage: LinearLayout
    private lateinit var tvAttachedFileName: TextView
    private lateinit var btnRemoveImage: ImageButton

    private lateinit var btnAskQuestion: MaterialButton
    private lateinit var progressBarAsk: ProgressBar
    private lateinit var tvStatusMessage: TextView

    private lateinit var btnFilterBookmark: MaterialButton
    private lateinit var etSearchQuery: EditText
    private lateinit var chipFilterAll: TextView
    private lateinit var chipFilterMath: TextView
    private lateinit var chipFilterScience: TextView
    private lateinit var chipFilterProgramming: TextView
    private lateinit var chipFilterHistory: TextView
    private lateinit var chipFilterLanguage: TextView

    private lateinit var layoutEmptyState: LinearLayout
    private lateinit var rvHistory: RecyclerView
    private lateinit var questionAdapter: QuestionAdapter

    private var activeAuthAlertDialog: AlertDialog? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            viewModel.setAttachedImageUri(uri.toString())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        setupWindowInsets()
        initViews()
        setupSpinners()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupWindowInsets() {
        val root = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomPadding = maxOf(systemBars.bottom, ime.bottom)
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding)
            insets
        }
    }

    private fun initViews() {
        nestedScrollView = findViewById(R.id.nestedScrollView)

        tvUserDisplay = findViewById(R.id.tvUserDisplay)
        btnAuthDialog = findViewById(R.id.btnAuthDialog)
        btnLogout = findViewById(R.id.btnLogout)

        tvStatTotal = findViewById(R.id.tvStatTotal)
        tvStatBookmarked = findViewById(R.id.tvStatBookmarked)
        tvStatCached = findViewById(R.id.tvStatCached)

        spinnerEducationLevel = findViewById(R.id.spinnerEducationLevel)
        spinnerSubject = findViewById(R.id.spinnerSubject)
        spinnerStyle = findViewById(R.id.spinnerStyle)

        etQuestionInput = findViewById(R.id.etQuestionInput)
        tvInputError = findViewById(R.id.tvInputError)
        btnAttachImage = findViewById(R.id.btnAttachImage)
        layoutAttachedImage = findViewById(R.id.layoutAttachedImage)
        tvAttachedFileName = findViewById(R.id.tvAttachedFileName)
        btnRemoveImage = findViewById(R.id.btnRemoveImage)

        btnAskQuestion = findViewById(R.id.btnAskQuestion)
        progressBarAsk = findViewById(R.id.progressBarAsk)
        tvStatusMessage = findViewById(R.id.tvStatusMessage)

        btnFilterBookmark = findViewById(R.id.btnFilterBookmark)
        etSearchQuery = findViewById(R.id.etSearchQuery)
        chipFilterAll = findViewById(R.id.chipFilterAll)
        chipFilterMath = findViewById(R.id.chipFilterMath)
        chipFilterScience = findViewById(R.id.chipFilterScience)
        chipFilterProgramming = findViewById(R.id.chipFilterProgramming)
        chipFilterHistory = findViewById(R.id.chipFilterHistory)
        chipFilterLanguage = findViewById(R.id.chipFilterLanguage)

        layoutEmptyState = findViewById(R.id.layoutEmptyState)
        rvHistory = findViewById(R.id.rvHistory)
    }

    private fun setupSpinners() {
        // Education Levels
        val levelNames = EducationLevel.entries.map { it.displayName }
        val levelAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, levelNames)
        spinnerEducationLevel.adapter = levelAdapter
        spinnerEducationLevel.setSelection(EducationLevel.AUTO.ordinal)

        // Subjects
        val subjectNames = Subject.entries.map { it.displayName }
        val subjectAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, subjectNames)
        spinnerSubject.adapter = subjectAdapter
        spinnerSubject.setSelection(Subject.MATH.ordinal)

        // Explanation Styles
        val styleNames = ExplanationStyle.entries.map { "${it.displayName} (${it.description})" }
        val styleAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, styleNames)
        spinnerStyle.adapter = styleAdapter
        spinnerStyle.setSelection(ExplanationStyle.STEP_BY_STEP.ordinal)
    }

    private fun setupRecyclerView() {
        questionAdapter = QuestionAdapter(
            onBookmarkClick = { item -> viewModel.toggleBookmark(item) },
            onDeleteClick = { item -> viewModel.deleteQuestion(item) },
            onFollowUpClick = { questionText -> handleFollowUpClick(questionText) },
            onCopyClick = { item -> copySolutionToClipboard(item) },
            onShareClick = { item -> shareSolution(item) }
        )
        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = questionAdapter
    }

    private fun setupListeners() {
        btnAuthDialog.setOnClickListener {
            showAuthDialog()
        }

        btnLogout.setOnClickListener {
            viewModel.logout()
            Toast.makeText(this, "Đã đăng xuất tài khoản", Toast.LENGTH_SHORT).show()
        }

        // Spinner Listeners
        spinnerEducationLevel.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.setEducationLevel(EducationLevel.entries[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerSubject.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.setSubject(Subject.entries[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerStyle.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.setExplanationStyle(ExplanationStyle.entries[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Image Attachment
        btnAttachImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnRemoveImage.setOnClickListener {
            viewModel.setAttachedImageUri(null)
        }

        // Ask Button
        btnAskQuestion.setOnClickListener {
            tvInputError.visibility = View.GONE
            val text = etQuestionInput.text.toString()
            if (text.trim().isEmpty()) {
                tvInputError.text = "Vui lòng nhập nội dung câu hỏi trước khi gửi."
                tvInputError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            viewModel.askQuestion(text)
        }

        // Search Query
        etSearchQuery.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Subject Filters
        chipFilterAll.setOnClickListener { viewModel.setSubjectFilter(null) }
        chipFilterMath.setOnClickListener { viewModel.setSubjectFilter(Subject.MATH) }
        chipFilterScience.setOnClickListener { viewModel.setSubjectFilter(Subject.SCIENCE) }
        chipFilterProgramming.setOnClickListener { viewModel.setSubjectFilter(Subject.PROGRAMMING) }
        chipFilterHistory.setOnClickListener { viewModel.setSubjectFilter(Subject.HISTORY) }
        chipFilterLanguage.setOnClickListener { viewModel.setSubjectFilter(Subject.LANGUAGE) }

        // Bookmark Filter Toggle
        btnFilterBookmark.setOnClickListener {
            viewModel.toggleOnlyBookmarkedFilter()
        }
    }

    private fun handleFollowUpClick(rawText: String) {
        // Strip prefixes if present
        val cleanText = rawText
            .replace(Regex("""^[•👉🎯1234567890.\s]+"""), "")
            .replace(Regex("""^Thử đặt câu hỏi Toán học:\s*"""), "")
            .replace(Regex("""^Try asking a Math problem:\s*"""), "")
            .trim()
            .trim('\'', '"', '?') + "?"

        etQuestionInput.setText(cleanText)
        etQuestionInput.requestFocus()
        nestedScrollView.smoothScrollTo(0, etQuestionInput.top)

        Toast.makeText(this, "Đã điền câu hỏi luyện tập: $cleanText", Toast.LENGTH_SHORT).show()
    }

    private fun copySolutionToClipboard(item: QuestionItem) {
        val isEn = item.language == "en" || item.language == "other"
        val sb = StringBuilder()
        if (isEn) {
            sb.append("🎓 AI Study Mentor Solution\n")
            sb.append("Question: ${item.questionText}\n")
            sb.append("💡 Final Answer: ${item.answer.finalAnswer}\n\n")
            if (item.answer.steps.isNotEmpty()) {
                sb.append("📌 Detailed Steps:\n")
                item.answer.steps.forEachIndexed { i, s -> sb.append("${i + 1}. $s\n") }
                sb.append("\n")
            }
            if (item.answer.formulasOrConcepts.isNotEmpty()) {
                sb.append("📐 Key Formulas: ${item.answer.formulasOrConcepts.joinToString("; ")}\n")
            }
        } else {
            sb.append("🎓 Lời giải từ AI Study Mentor\n")
            sb.append("Câu hỏi: ${item.questionText}\n")
            sb.append("💡 Đáp án cuối cùng: ${item.answer.finalAnswer}\n\n")
            if (item.answer.steps.isNotEmpty()) {
                sb.append("📌 Các bước giải chi tiết:\n")
                item.answer.steps.forEachIndexed { i, s -> sb.append("${i + 1}. $s\n") }
                sb.append("\n")
            }
            if (item.answer.formulasOrConcepts.isNotEmpty()) {
                sb.append("📐 Công thức chính: ${item.answer.formulasOrConcepts.joinToString("; ")}\n")
            }
        }

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("AI Solution", sb.toString())
        clipboard.setPrimaryClip(clip)

        val msg = if (isEn) "Solution copied to clipboard!" else "Đã sao chép lời giải vào bộ nhớ tạm!"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun shareSolution(item: QuestionItem) {
        val isEn = item.language == "en" || item.language == "other"
        val sb = StringBuilder()
        if (isEn) {
            sb.append("🎓 AI Study Mentor Solution\n")
            sb.append("Question: ${item.questionText}\n")
            sb.append("💡 Final Answer: ${item.answer.finalAnswer}\n\n")
            if (item.answer.steps.isNotEmpty()) {
                sb.append("📌 Detailed Steps:\n")
                item.answer.steps.forEachIndexed { i, s -> sb.append("${i + 1}. $s\n") }
                sb.append("\n")
            }
            if (item.answer.formulasOrConcepts.isNotEmpty()) {
                sb.append("📐 Key Formulas: ${item.answer.formulasOrConcepts.joinToString("; ")}\n")
            }
        } else {
            sb.append("🎓 Lời giải từ AI Study Mentor\n")
            sb.append("Câu hỏi: ${item.questionText}\n")
            sb.append("💡 Đáp án cuối cùng: ${item.answer.finalAnswer}\n\n")
            if (item.answer.steps.isNotEmpty()) {
                sb.append("📌 Các bước giải chi tiết:\n")
                item.answer.steps.forEachIndexed { i, s -> sb.append("${i + 1}. $s\n") }
                sb.append("\n")
            }
            if (item.answer.formulasOrConcepts.isNotEmpty()) {
                sb.append("📐 Công thức chính: ${item.answer.formulasOrConcepts.joinToString("; ")}\n")
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, if (isEn) "AI Mentor Solution" else "Lời giải AI Mentor")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        val chooserTitle = if (isEn) "Share AI Solution via" else "Chia sẻ lời giải AI qua"
        startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    private fun observeViewModel() {
        // Auth State
        viewModel.authState.observe(this) { state ->
            when (state) {
                is AuthState.LoggedOut -> {
                    tvUserDisplay.text = "👤 Chưa đăng nhập (Chế độ Cục bộ & Firestore Sync)"
                    btnAuthDialog.visibility = View.VISIBLE
                    btnLogout.visibility = View.GONE
                }
                is AuthState.Loading -> {
                    // Handled inside Auth Dialog
                }
                is AuthState.LoggedIn -> {
                    val u = state.user
                    tvUserDisplay.text = "👤 Xin chào, ${u.displayName} (${u.email})"
                    btnAuthDialog.visibility = View.GONE
                    btnLogout.visibility = View.VISIBLE
                    activeAuthAlertDialog?.dismiss()
                    activeAuthAlertDialog = null
                }
                is AuthState.Error -> {
                    // Handled in Auth Dialog or Toast
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        // Attached Image URI
        viewModel.attachedImageUri.observe(this) { uri ->
            if (!uri.isNullOrEmpty()) {
                layoutAttachedImage.visibility = View.VISIBLE
                val fileName = uri.substringAfterLast("/")
                tvAttachedFileName.text = if (fileName.length > 20) "...${fileName.takeLast(18)}" else fileName
            } else {
                layoutAttachedImage.visibility = View.GONE
            }
        }

        // Ask UI State
        viewModel.askUiState.observe(this) { state ->
            when (state) {
                is UiState.Idle -> {
                    btnAskQuestion.isEnabled = true
                    progressBarAsk.visibility = View.GONE
                    tvStatusMessage.visibility = View.GONE
                }
                is UiState.Loading -> {
                    btnAskQuestion.isEnabled = false
                    progressBarAsk.visibility = View.VISIBLE
                    tvStatusMessage.visibility = View.GONE
                    tvInputError.visibility = View.GONE
                }
                is UiState.Success -> {
                    btnAskQuestion.isEnabled = true
                    progressBarAsk.visibility = View.GONE
                    etQuestionInput.text.clear()
                    tvStatusMessage.text = state.message ?: "Đã nhận được đáp án từ AI Mentor"
                    tvStatusMessage.visibility = View.VISIBLE
                }
                is UiState.Error -> {
                    btnAskQuestion.isEnabled = true
                    progressBarAsk.visibility = View.GONE
                    tvStatusMessage.visibility = View.GONE
                    tvInputError.text = state.message
                    tvInputError.visibility = View.VISIBLE
                }
            }
        }

        // Questions List
        viewModel.questionsList.observe(this) { list ->
            questionAdapter.submitList(list)
            if (list.isEmpty()) {
                layoutEmptyState.visibility = View.VISIBLE
                rvHistory.visibility = View.GONE
            } else {
                layoutEmptyState.visibility = View.GONE
                rvHistory.visibility = View.VISIBLE
            }
        }

        // Stats
        viewModel.stats.observe(this) { stats ->
            tvStatTotal.text = stats.totalQuestions.toString()
            tvStatBookmarked.text = stats.bookmarkedCount.toString()
            tvStatCached.text = stats.cachedCount.toString()
        }

        // Subject Filter selection highlight
        viewModel.selectedFilterSubject.observe(this) { selectedSubject ->
            updateSubjectFilterHighlight(selectedSubject)
        }

        // Bookmark Filter highlight
        viewModel.onlyBookmarkedFilter.observe(this) { isOnlyBookmarked ->
            if (isOnlyBookmarked) {
                btnFilterBookmark.setBackgroundColor(ContextCompat.getColor(this, R.color.bookmark_active))
                btnFilterBookmark.setTextColor(ContextCompat.getColor(this, R.color.white))
            } else {
                btnFilterBookmark.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent))
                btnFilterBookmark.setTextColor(ContextCompat.getColor(this, R.color.bookmark_active))
            }
        }
    }

    private fun showAuthDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_auth, null)

        val btnTabLogin = dialogView.findViewById<TextView>(R.id.btnTabLogin)
        val btnTabRegister = dialogView.findViewById<TextView>(R.id.btnTabRegister)
        val etAuthDisplayName = dialogView.findViewById<EditText>(R.id.etAuthDisplayName)
        val etAuthEmail = dialogView.findViewById<EditText>(R.id.etAuthEmail)
        val etAuthPassword = dialogView.findViewById<EditText>(R.id.etAuthPassword)
        val tvAuthError = dialogView.findViewById<TextView>(R.id.tvAuthError)
        val progressBarAuth = dialogView.findViewById<ProgressBar>(R.id.progressBarAuth)
        val btnCancelAuth = dialogView.findViewById<MaterialButton>(R.id.btnCancelAuth)
        val btnSubmitAuth = dialogView.findViewById<MaterialButton>(R.id.btnSubmitAuth)

        var isRegisterMode = false

        val activeBgTint = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.navy_primary))
        val activeTextColor = ContextCompat.getColor(this, R.color.white)
        val inactiveTextColor = ContextCompat.getColor(this, R.color.text_secondary)

        fun updateModeUI() {
            tvAuthError.visibility = View.GONE
            if (isRegisterMode) {
                btnTabRegister.backgroundTintList = activeBgTint
                btnTabRegister.setBackgroundResource(R.drawable.bg_rounded_chip)
                btnTabRegister.setTextColor(activeTextColor)

                btnTabLogin.backgroundTintList = null
                btnTabLogin.setBackgroundResource(0)
                btnTabLogin.setTextColor(inactiveTextColor)

                etAuthDisplayName.visibility = View.VISIBLE
                btnSubmitAuth.text = "Tạo tài khoản"
            } else {
                btnTabLogin.backgroundTintList = activeBgTint
                btnTabLogin.setBackgroundResource(R.drawable.bg_rounded_chip)
                btnTabLogin.setTextColor(activeTextColor)

                btnTabRegister.backgroundTintList = null
                btnTabRegister.setBackgroundResource(0)
                btnTabRegister.setTextColor(inactiveTextColor)

                etAuthDisplayName.visibility = View.GONE
                btnSubmitAuth.text = "Đăng nhập"
            }
        }

        btnTabLogin.setOnClickListener {
            if (isRegisterMode) {
                isRegisterMode = false
                updateModeUI()
            }
        }

        btnTabRegister.setOnClickListener {
            if (!isRegisterMode) {
                isRegisterMode = true
                updateModeUI()
            }
        }

        val alertDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        activeAuthAlertDialog = alertDialog

        btnCancelAuth.setOnClickListener {
            alertDialog.dismiss()
        }

        btnSubmitAuth.setOnClickListener {
            tvAuthError.visibility = View.GONE
            val email = etAuthEmail.text.toString().trim()
            val pass = etAuthPassword.text.toString().trim()
            val displayName = etAuthDisplayName.text.toString().trim()

            // Validate Email
            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tvAuthError.text = "Vui lòng nhập Email đúng định dạng (ví dụ: user@gmail.com)."
                tvAuthError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            // Validate Password
            if (pass.length < 6) {
                tvAuthError.text = "Mật khẩu phải chứa tối thiểu 6 ký tự."
                tvAuthError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            progressBarAuth.visibility = View.VISIBLE
            btnSubmitAuth.isEnabled = false

            if (isRegisterMode) {
                if (displayName.isEmpty()) {
                    tvAuthError.text = "Vui lòng nhập họ tên hiển thị."
                    tvAuthError.visibility = View.VISIBLE
                    progressBarAuth.visibility = View.GONE
                    btnSubmitAuth.isEnabled = true
                    return@setOnClickListener
                }
                viewModel.register(email, pass, displayName)
            } else {
                viewModel.login(email, pass)
            }
        }

        alertDialog.show()
    }

    private fun updateSubjectFilterHighlight(selected: Subject?) {
        val activeBgTint = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.navy_primary))
        val activeTextColor = ContextCompat.getColor(this, R.color.white)

        val inactiveBgTint = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.navy_container_light))
        val inactiveTextColor = ContextCompat.getColor(this, R.color.text_primary)

        val chipsMap = mapOf(
            null to chipFilterAll,
            Subject.MATH to chipFilterMath,
            Subject.SCIENCE to chipFilterScience,
            Subject.PROGRAMMING to chipFilterProgramming,
            Subject.HISTORY to chipFilterHistory,
            Subject.LANGUAGE to chipFilterLanguage
        )

        chipsMap.forEach { (subject, view) ->
            if (subject == selected) {
                view.backgroundTintList = activeBgTint
                view.setTextColor(activeTextColor)
            } else {
                view.backgroundTintList = inactiveBgTint
                view.setTextColor(inactiveTextColor)
            }
        }
    }
}
