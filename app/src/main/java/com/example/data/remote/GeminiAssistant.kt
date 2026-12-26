package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "GeminiAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIM_PX = 1024

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class CaptionDraftResult(
  val caption: String,
  val audioSuggestion: String,
)

/**
 * Gemini API integration backed by Firebase AI Logic (`Firebase.ai`) and App Check.
 * No client-side API key is used.
 */
object GeminiAssistant {

  private val draftSchema = Schema.obj(
    properties = mapOf(
      "caption" to Schema.string(description = "A punchy, engaging X-style post caption under 220 characters"),
      "audioSuggestion" to Schema.string(description = "Short 2-4 word vibe or audio track label"),
    ),
  )

  private fun draftConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = draftSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private fun textConfig(level: ThinkingLevel) = generationConfig {
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryDraftModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = draftConfig(ThinkingLevel.LOW),
    )
  }

  private val fallbackDraftModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = draftConfig(ThinkingLevel.MINIMAL),
    )
  }

  private val primaryTextModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = textConfig(ThinkingLevel.LOW),
    )
  }

  private val fallbackTextModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = textConfig(ThinkingLevel.MINIMAL),
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun draftPostCaption(
    context: Context,
    topicHint: String,
    imageUriString: String?,
  ): CaptionDraftResult {
    val bitmap = imageUriString?.let { loadScaledBitmap(context, it) }
    val cleanHint = topicHint.trim()
    val prompt = content {
      if (bitmap != null) {
        image(bitmap)
      }
      val base = buildString {
        append("You are helping a creator write a short, sharp post for Flex, an X-style social media app. ")
        if (cleanHint.isNotEmpty()) {
          append("Incorporate or polish this draft/idea: \"$cleanHint\". ")
        }
        if (bitmap != null) {
          append("Match the mood and details visible in the attached image. ")
        }
        append("Keep it authentic, conversational, under 220 characters, with 1-2 natural hashtags max.")
      }
      text(base)
    }

    val jsonString = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        chunk.text?.let { if (it.isNotEmpty()) buffer.append(it) }
      }
      buffer.toString()
    }

    if (jsonString.isBlank()) {
      throw IllegalStateException("Gemini returned an empty draft.")
    }

    val json = JSONObject(jsonString)
    val caption = json.optString("caption").trim()
    val audio = json.optString("audioSuggestion").trim()
    if (caption.isBlank()) {
      throw IllegalStateException("Gemini did not include a caption in its response.")
    }
    return CaptionDraftResult(
      caption = caption,
      audioSuggestion = audio,
    )
  }

  suspend fun streamPostInsight(
    authorUsername: String,
    postDescription: String,
    collabTags: List<String>,
    onDelta: (String) -> Unit,
  ): String {
    val collabPart = if (collabTags.isNotEmpty()) {
      " Collaborators tagged: @${collabTags.joinToString(", @")}."
    } else ""
    val prompt = """
      Analyze this social post from @$authorUsername on Flex:
      "$postDescription"$collabPart

      Provide a crisp 2-bullet takeaway (context & tone) followed by one short reply idea users could post. Keep the total response concise and under 80 words.
    """.trimIndent()

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onDelta(accumulated.toString())
        }
      }
      accumulated.toString()
    }
  }

  private suspend fun loadScaledBitmap(context: Context, uriString: String): Bitmap? =
    withContext(Dispatchers.IO) {
      try {
        val uri = Uri.parse(uriString)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > MAX_IMAGE_DIM_PX) {
          sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
      } catch (e: Exception) {
        Log.w(TAG, "Could not decode image for multimodal draft; proceeding text-only", e)
        null
      }
    }
}
