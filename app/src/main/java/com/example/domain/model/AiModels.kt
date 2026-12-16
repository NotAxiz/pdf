package com.example.domain.model

enum class AiActionType(val label: String, val shortHint: String) {
  SUMMARIZE_DOC("Summarize Document", "Full document executive overview"),
  SUMMARIZE_PAGES("Summarize Pages", "Summarize selected page range"),
  CHAPTER_SUMMARIES("Chapter Summaries", "Section-by-section breakdown"),
  EXPLAIN_PARAGRAPH("Explain Paragraph", "Clarify dense or technical text"),
  KEY_INFO("Extract Key Info", "Dates, names, figures, and entities"),
  STUDY_NOTES("Study Notes", "Structured study outline & bullets"),
  FAQS("Generate FAQs", "Common questions & grounded answers"),
  QUIZ("Generate Quiz", "Practice multiple-choice questions"),
  EXPLAIN_TABLE("Explain Table", "Interpret tabular numbers & trends"),
  TRANSLATE("Translate", "Translate text into target language"),
  SIMPLIFY("Simplify Language", "Rewrite in clear plain language"),
  ASK_QUESTION("Ask Question", "Custom Q&A grounded in pages"),
}

data class AiMessage(
  val id: String,
  val isUser: Boolean,
  val actionType: AiActionType? = null,
  val text: String,
  val referencedPages: List<Int> = emptyList(),
  val isSamplePlaceholder: Boolean = true,
  val timestamp: Long = System.currentTimeMillis(),
)

sealed interface AiUiState {
  data object Idle : AiUiState
  data object Loading : AiUiState
  data class Success(val message: AiMessage) : AiUiState
  data class Error(val message: String) : AiUiState
}
