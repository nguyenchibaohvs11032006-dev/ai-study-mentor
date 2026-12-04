package com.example.myapplication.ui.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.data.model.ExplanationStyle
import com.example.myapplication.data.model.QuestionItem
import com.example.myapplication.data.model.Subject
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*

class QuestionAdapter(
    private val onBookmarkClick: (QuestionItem) -> Unit,
    private val onDeleteClick: (QuestionItem) -> Unit,
    private val onFollowUpClick: (String) -> Unit = {},
    private val onCopyClick: (QuestionItem) -> Unit = {},
    private val onShareClick: (QuestionItem) -> Unit = {}
) : ListAdapter<QuestionItem, QuestionAdapter.QuestionViewHolder>(QuestionDiffCallback()) {

    private val expandedItemIds = mutableSetOf<Long>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuestionViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_question, parent, false)
        return QuestionViewHolder(view)
    }

    override fun onBindViewHolder(holder: QuestionViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item)
    }

    inner class QuestionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvSubjectBadge: TextView = itemView.findViewById(R.id.tvSubjectBadge)
        private val tvLevelTag: TextView = itemView.findViewById(R.id.tvLevelTag)
        private val tvStyleTag: TextView = itemView.findViewById(R.id.tvStyleTag)
        private val tvCacheBadge: TextView = itemView.findViewById(R.id.tvCacheBadge)
        private val btnBookmark: ImageButton = itemView.findViewById(R.id.btnBookmark)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        private val tvQuestionText: TextView = itemView.findViewById(R.id.tvQuestionText)
        private val tvImageIndicator: TextView = itemView.findViewById(R.id.tvImageIndicator)
        private val tvTimestamp: TextView = itemView.findViewById(R.id.tvTimestamp)
        private val btnToggleExpand: MaterialButton = itemView.findViewById(R.id.btnToggleExpand)

        private val layoutExpandedDetails: LinearLayout = itemView.findViewById(R.id.layoutExpandedDetails)
        private val tvLabelFinalAnswer: TextView = itemView.findViewById(R.id.tvLabelFinalAnswer)
        private val tvFinalAnswer: TextView = itemView.findViewById(R.id.tvFinalAnswer)
        private val tvLabelSteps: TextView = itemView.findViewById(R.id.tvLabelSteps)
        private val tvStepsList: TextView = itemView.findViewById(R.id.tvStepsList)
        private val tvLabelFormulas: TextView = itemView.findViewById(R.id.tvLabelFormulas)
        private val tvFormulasList: TextView = itemView.findViewById(R.id.tvFormulasList)
        private val layoutMistakesContainer: LinearLayout = itemView.findViewById(R.id.layoutMistakesContainer)
        private val tvLabelMistakes: TextView = itemView.findViewById(R.id.tvLabelMistakes)
        private val tvCommonMistakes: TextView = itemView.findViewById(R.id.tvCommonMistakes)
        private val tvLabelFollowUps: TextView = itemView.findViewById(R.id.tvLabelFollowUps)
        private val layoutFollowUpsContainer: LinearLayout = itemView.findViewById(R.id.layoutFollowUpsContainer)
        private val btnCopySolution: MaterialButton = itemView.findViewById(R.id.btnCopySolution)
        private val btnShareSolution: MaterialButton = itemView.findViewById(R.id.btnShareSolution)

        fun bind(item: QuestionItem) {
            val context = itemView.context
            val isEn = item.language == "en" || item.language == "other"

            // Subject Badge
            tvSubjectBadge.text = item.subject.displayName
            val subjectColorRes = when (item.subject) {
                Subject.MATH -> R.color.subject_math
                Subject.SCIENCE -> R.color.subject_science
                Subject.PROGRAMMING -> R.color.subject_programming
                Subject.HISTORY -> R.color.subject_history
                Subject.LANGUAGE -> R.color.subject_language
            }
            tvSubjectBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, subjectColorRes))

            // Tags
            tvLevelTag.text = item.educationLevel.displayName
            tvStyleTag.text = item.style.displayName
            tvCacheBadge.visibility = if (item.isFromCache) View.VISIBLE else View.GONE

            // Question Text & Image Indicator
            tvQuestionText.text = item.questionText
            tvImageIndicator.visibility = if (!item.imageUri.isNullOrEmpty()) View.VISIBLE else View.GONE
            tvImageIndicator.text = if (isEn) "📷 Image attached" else "📷 Có ảnh đính kèm"

            // Timestamp
            val dateFormat = SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault())
            tvTimestamp.text = dateFormat.format(Date(item.timestamp))

            // Bookmark Button
            if (item.isBookmarked) {
                btnBookmark.setImageResource(android.R.drawable.btn_star_big_on)
                btnBookmark.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.bookmark_active))
            } else {
                btnBookmark.setImageResource(android.R.drawable.btn_star_big_off)
                btnBookmark.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.bookmark_inactive))
            }

            btnBookmark.setOnClickListener {
                onBookmarkClick(item)
            }

            btnDelete.setOnClickListener {
                onDeleteClick(item)
            }

            // Copy & Share buttons
            btnCopySolution.setOnClickListener {
                onCopyClick(item)
            }

            btnShareSolution.setOnClickListener {
                onShareClick(item)
            }

            // Expansion logic
            val isExpanded = expandedItemIds.contains(item.id)
            layoutExpandedDetails.visibility = if (isExpanded) View.VISIBLE else View.GONE
            btnToggleExpand.text = if (isExpanded) {
                if (isEn) "▲ Collapse AI Solution" else "▲ Thu gọn lời giải AI"
            } else {
                if (isEn) "▼ View Detailed AI Solution" else "▼ Xem chi tiết lời giải AI"
            }

            btnToggleExpand.setOnClickListener {
                if (expandedItemIds.contains(item.id)) {
                    expandedItemIds.remove(item.id)
                } else {
                    expandedItemIds.add(item.id)
                }
                notifyItemChanged(bindingAdapterPosition)
            }

            // Bind Section Labels in user's question language
            tvLabelFinalAnswer.text = if (isEn) "💡 Final Answer:" else "💡 Đáp án cuối cùng:"
            tvLabelSteps.text = if (isEn) "📌 Detailed Solution Steps:" else "📌 Các bước giải chi tiết:"
            tvLabelFormulas.text = if (isEn) "📐 Key Formulas & Concepts:" else "📐 Công thức & Khái niệm chính:"
            tvLabelMistakes.text = if (isEn) "⚠️ Common Mistakes to Avoid:" else "⚠️ Lỗi sai thường gặp cần tránh:"
            tvLabelFollowUps.text = if (isEn) "🎯 Suggested Practice Questions (Tap to try):" else "🎯 Câu hỏi gợi ý luyện tập thêm (Nhấn vào để đặt câu hỏi):"

            // Check explanation style:
            // CONCISE ("Ngắn gọn"): Show Final Answer + Follow-ups, hide Steps, Formulas, Mistakes
            // STEP_BY_STEP ("Từng bước"): Show Final Answer + Steps + Key Formulas + Follow-ups, hide heavy Mistakes warning container
            // DETAILED ("Chi tiết"): Show ALL sections (Final Answer + Full Steps + Formulas + Mistakes + Follow-ups)
            // NOTE: Follow-up practice questions are ALWAYS VISIBLE & CLICKABLE across all 3 styles!
            when (item.style) {
                ExplanationStyle.CONCISE -> {
                    tvLabelSteps.visibility = View.GONE
                    tvStepsList.visibility = View.GONE
                    tvLabelFormulas.visibility = View.GONE
                    tvFormulasList.visibility = View.GONE
                    layoutMistakesContainer.visibility = View.GONE
                    tvLabelFollowUps.visibility = View.VISIBLE
                    layoutFollowUpsContainer.visibility = View.VISIBLE
                }
                ExplanationStyle.STEP_BY_STEP -> {
                    tvLabelSteps.visibility = View.VISIBLE
                    tvStepsList.visibility = View.VISIBLE
                    tvLabelFormulas.visibility = View.VISIBLE
                    tvFormulasList.visibility = View.VISIBLE
                    layoutMistakesContainer.visibility = View.GONE
                    tvLabelFollowUps.visibility = View.VISIBLE
                    layoutFollowUpsContainer.visibility = View.VISIBLE
                }
                ExplanationStyle.DETAILED -> {
                    tvLabelSteps.visibility = View.VISIBLE
                    tvStepsList.visibility = View.VISIBLE
                    tvLabelFormulas.visibility = View.VISIBLE
                    tvFormulasList.visibility = View.VISIBLE
                    layoutMistakesContainer.visibility = View.VISIBLE
                    tvLabelFollowUps.visibility = View.VISIBLE
                    layoutFollowUpsContainer.visibility = View.VISIBLE
                }
            }

            // Bind structured details
            val ans = item.answer
            tvFinalAnswer.text = if (ans.finalAnswer.isNotBlank()) {
                ans.finalAnswer
            } else {
                if (isEn) "No specific final answer." else "Không có đáp án cụ thể."
            }

            val stepsFormatted = if (ans.steps.isNotEmpty()) {
                ans.steps.mapIndexed { index, step -> "${index + 1}. $step" }.joinToString("\n")
            } else {
                if (isEn) "No detailed solution steps." else "Không có các bước giải chi tiết."
            }
            tvStepsList.text = stepsFormatted

            val formulasFormatted = if (ans.formulasOrConcepts.isNotEmpty()) {
                ans.formulasOrConcepts.joinToString("\n") { "• $it" }
            } else {
                if (isEn) "No special formulas required." else "Không có công thức đặc biệt."
            }
            tvFormulasList.text = formulasFormatted

            val mistakesFormatted = if (ans.commonMistakes.isNotEmpty()) {
                ans.commonMistakes.joinToString("\n") { "• $it" }
            } else {
                if (isEn) "No common mistakes noted." else "Không có lưu ý lỗi sai đặc biệt."
            }
            tvCommonMistakes.text = mistakesFormatted

            // Populate Follow-up Questions dynamically as clickable chips
            layoutFollowUpsContainer.removeAllViews()
            if (ans.followUpQuestions.isNotEmpty()) {
                ans.followUpQuestions.forEach { followUp ->
                    val tvChip = TextView(context).apply {
                        text = "👉 $followUp"
                        textSize = 12f
                        setTextColor(ContextCompat.getColor(context, R.color.navy_accent))
                        setPadding(20, 12, 20, 12)
                        background = ContextCompat.getDrawable(context, R.drawable.bg_rounded_chip)
                        backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.navy_container_light))
                        isClickable = true
                        isFocusable = true
                        val params = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            setMargins(0, 6, 0, 6)
                        }
                        layoutParams = params
                        setOnClickListener {
                            onFollowUpClick(followUp)
                        }
                    }
                    layoutFollowUpsContainer.addView(tvChip)
                }
            } else {
                val emptyTv = TextView(context).apply {
                    text = if (isEn) "No follow-up practice questions." else "Chưa có câu hỏi mở rộng."
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                }
                layoutFollowUpsContainer.addView(emptyTv)
            }
        }
    }

    private class QuestionDiffCallback : DiffUtil.ItemCallback<QuestionItem>() {
        override fun areItemsTheSame(oldItem: QuestionItem, newItem: QuestionItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: QuestionItem, newItem: QuestionItem): Boolean {
            return oldItem == newItem
        }
    }
}
