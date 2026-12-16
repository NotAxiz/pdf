package com.example.data.ai

import com.example.domain.model.AiActionType
import com.example.domain.model.AiMessage
import com.example.domain.model.AiResponseLength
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
  ): AiMessage {
    delay(350)
    val relevantPages =
      pagesText
        .filter { (idx, txt) ->
          txt.isNotBlank() && (pageRange == null || (idx + 1) in pageRange)
        }
        .map { it.first + 1 }
        .take(5)
        .ifEmpty { listOf(1) }

    val snippetPreview =
      selectedText?.trim()?.take(180)
        ?: pagesText
          .firstOrNull { (idx, txt) ->
            txt.isNotBlank() && (pageRange == null || (idx + 1) in pageRange)
          }
          ?.second
          ?.replace(Regex("\\s+"), " ")
          ?.take(180)
          ?: "No selectable text extracted from this PDF yet (try running OCR on scanned pages)."

    val header = "[Sample Preview — Firebase AI Logic Required]"
    val body =
      when (action) {
        AiActionType.SUMMARIZE_DOC ->
          """
          $header
          Document: "$docTitle" (${pagesText.size.coerceAtLeast(1)} pages analyzed locally)
          Language: $language | Length: ${responseLength.label}

          Sample Summary:
          • Opening Context (Pages ${relevantPages.joinToString(", ")}): "$snippetPreview..."
          • Enable Firebase AI Logic in AI Studio project setup to generate live Gemini summaries grounded across every section of "$docTitle".
          """.trimIndent()
        AiActionType.SUMMARIZE_PAGES ->
          """
          $header
          Selected Pages (${pageRange?.first ?: 1}–${pageRange?.last ?: pagesText.size}) of "$docTitle":

          Sample Page Summary:
          • Extracted excerpt: "$snippetPreview..."
          • Connect Firebase AI Logic to synthesize live page-by-page takeaways.
          """.trimIndent()
        AiActionType.QUIZ ->
          """
          $header
          Sample Practice Question for "$docTitle" (Ref: Page ${relevantPages.first()}):

          Q1. Based on the excerpt "$snippetPreview...", which core concept is introduced?
          A) Primary document topic (Sample placeholder)
          B) Secondary reference item
          C) Appendix metadata

          Connect Firebase AI Logic to generate full interactive quizzes from your PDF.
          """.trimIndent()
        AiActionType.STUDY_NOTES ->
          """
          $header
          Sample Study Notes — "$docTitle" (Pages ${relevantPages.joinToString(", ")}):
          • Key Excerpt: "$snippetPreview..."
          • Action Item: Enable Firebase AI Logic for full Gemini-generated study guides.
          """.trimIndent()
        AiActionType.FAQS ->
          """
          $header
          Sample FAQ for "$docTitle" (Page ${relevantPages.first()}):
          Q: What does this section cover?
          A: Sample preview based on extracted text: "$snippetPreview..."
          """.trimIndent()
        AiActionType.KEY_INFO ->
          """
          $header
          Sample Extracted Entities — "$docTitle":
          • Pages scanned locally: ${pagesText.count { it.second.isNotBlank() }}
          • Excerpt preview: "$snippetPreview..."
          • Enable Firebase AI Logic to extract live dates, names, obligations, and entities.
          """.trimIndent()
        AiActionType.TRANSLATE ->
          """
          $header
          Target Language: $language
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
          Document Context ("$docTitle", Pages ${relevantPages.joinToString(", ")}): "$snippetPreview..."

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
