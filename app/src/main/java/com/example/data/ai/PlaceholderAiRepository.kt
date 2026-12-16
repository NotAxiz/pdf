package com.example.data.ai

import com.example.domain.model.AiActionType
import com.example.domain.model.AiExplanationStyle
import com.example.domain.model.AiMessage
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AiSummaryDetail
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay

interface AiRepository {
  val isLiveGeminiEnabled: Boolean

  suspend fun runDocumentAction(
    docTitle: String,
    pagesText: List<Pair<Int, String>>,
    action: AiActionType,
    userPrompt: String,
    selectedText: String?,
    pageRange: IntRange?,
    language: String,
    responseLength: AiResponseLength,
    summaryDetail: AiSummaryDetail = AiSummaryDetail.SECTION_OVERVIEW,
    explanationStyle: AiExplanationStyle = AiExplanationStyle.PLAIN_LANGUAGE,
    includeDocumentContext: Boolean = true,
    includePageReferences: Boolean = true,
    autoDetectLanguage: Boolean = false,
  ): AiMessage
}

@Singleton
class PlaceholderAiRepository @Inject constructor() : AiRepository {
  override val isLiveGeminiEnabled: Boolean = false

  override suspend fun runDocumentAction(
    docTitle: String,
    pagesText: List<Pair<Int, String>>,
    action: AiActionType,
    userPrompt: String,
    selectedText: String?,
    pageRange: IntRange?,
    language: String,
    responseLength: AiResponseLength,
    summaryDetail: AiSummaryDetail,
    explanationStyle: AiExplanationStyle,
    includeDocumentContext: Boolean,
    includePageReferences: Boolean,
    autoDetectLanguage: Boolean,
  ): AiMessage {
    delay(350)
    val relevantPages =
      if (!includePageReferences) {
        emptyList()
      } else {
        pagesText
          .filter { (idx, txt) ->
            txt.isNotBlank() && (pageRange == null || (idx + 1) in pageRange)
          }
          .map { it.first + 1 }
          .take(5)
          .ifEmpty { listOf(1) }
      }

    val charLimit =
      when (responseLength) {
        AiResponseLength.CONCISE -> 110
        AiResponseLength.BALANCED -> 180
        AiResponseLength.DETAILED -> 280
      }

    val snippetPreview =
      selectedText?.trim()?.take(charLimit)
        ?: if (!includeDocumentContext) {
          "Document context excluded per Privacy/AI Settings."
        } else {
          pagesText
            .firstOrNull { (idx, txt) ->
              txt.isNotBlank() && (pageRange == null || (idx + 1) in pageRange)
            }
            ?.second
            ?.replace(Regex("\\s+"), " ")
            ?.take(charLimit)
            ?: "No selectable text extracted from this PDF yet (try running OCR on scanned pages)."
        }

    val effectiveLang = if (autoDetectLanguage) "Auto-detected ($language fallback)" else language
    val prefsLine =
      "Style: ${explanationStyle.label} | Detail: ${summaryDetail.label} | Length: ${responseLength.label} | Lang: $effectiveLang"
    val refTag =
      if (includePageReferences && relevantPages.isNotEmpty()) {
        "Pages ${relevantPages.joinToString(", ")}"
      } else {
        "Page refs hidden"
      }

    val header = "[Sample Preview — Firebase AI Logic Required]"
    val body =
      when (action) {
        AiActionType.SUMMARIZE_DOC ->
          """
          $header
          Document: "$docTitle" (${pagesText.size.coerceAtLeast(1)} pages analyzed locally)
          $prefsLine

          Sample Summary:
          • Opening Context ($refTag): "$snippetPreview..."
          • Enable Firebase AI Logic in AI Studio project setup to generate live Gemini summaries grounded across every section of "$docTitle".
          """.trimIndent()
        AiActionType.SUMMARIZE_PAGES ->
          """
          $header
          Selected Pages (${pageRange?.first ?: 1}–${pageRange?.last ?: pagesText.size}) of "$docTitle" ($prefsLine):

          Sample Page Summary:
          • Extracted excerpt: "$snippetPreview..."
          • Connect Firebase AI Logic to synthesize live page-by-page takeaways.
          """.trimIndent()
        AiActionType.QUIZ ->
          """
          $header
          Sample Practice Question for "$docTitle" ($refTag | $prefsLine):

          Q1. Based on the excerpt "$snippetPreview...", which core concept is introduced?
          A) Primary document topic (Sample placeholder)
          B) Secondary reference item
          C) Appendix metadata

          Connect Firebase AI Logic to generate full interactive quizzes from your PDF.
          """.trimIndent()
        AiActionType.STUDY_NOTES ->
          """
          $header
          Sample Study Notes — "$docTitle" ($refTag):
          $prefsLine
          • Key Excerpt: "$snippetPreview..."
          • Action Item: Enable Firebase AI Logic for full Gemini-generated study guides.
          """.trimIndent()
        AiActionType.FAQS ->
          """
          $header
          Sample FAQ for "$docTitle" ($refTag | $prefsLine):
          Q: What does this section cover?
          A: Sample preview based on extracted text: "$snippetPreview..."
          """.trimIndent()
        AiActionType.KEY_INFO ->
          """
          $header
          Sample Extracted Entities — "$docTitle" ($prefsLine):
          • Pages scanned locally: ${pagesText.count { it.second.isNotBlank() }}
          • Excerpt preview: "$snippetPreview..."
          • Enable Firebase AI Logic to extract live dates, names, obligations, and entities.
          """.trimIndent()
        AiActionType.TRANSLATE ->
          """
          $header
          Target Language: $effectiveLang
          Source Excerpt: "$snippetPreview..."
          Live neural translation requires enabling Firebase AI Logic.
          """.trimIndent()
        AiActionType.SIMPLIFY,
        AiActionType.EXPLAIN_PARAGRAPH,
        AiActionType.EXPLAIN_TABLE,
        AiActionType.CHAPTER_SUMMARIES,
        AiActionType.ASK_QUESTION ->
          """
          $header
          Prompt: ${userPrompt.ifBlank { action.label }}
          $prefsLine
          Document Context ("$docTitle", $refTag): "$snippetPreview..."

          Live Gemini reasoning requires enabling Firebase AI Logic in project setup.
          """.trimIndent()
      }

    return AiMessage(
      id = UUID.randomUUID().toString(),
      isUser = false,
      actionType = action,
      text = body,
      referencedPages = relevantPages,
      isSamplePlaceholder = true,
    )
  }
}
