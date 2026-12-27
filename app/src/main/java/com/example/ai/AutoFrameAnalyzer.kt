package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import com.example.data.AspectRatioOption
import com.example.data.AutoFrameResult
import com.example.data.FilmLook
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AutoFrameAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

private val autoFrameSchema = Schema.obj(
    properties = mapOf(
        "headline" to Schema.string(description = "Short 2-4 word aesthetic shot title"),
        "directionTip" to Schema.string(description = "Concise framing instruction under 12 words telling photographer how to move, tilt, or compose"),
        "lightingNote" to Schema.string(description = "Brief 3-6 word description of scene light quality"),
        "boxLeft" to Schema.double(description = "Normalized left edge 0.05..0.65 of ideal composition frame"),
        "boxTop" to Schema.double(description = "Normalized top edge 0.05..0.65 of ideal composition frame"),
        "boxRight" to Schema.double(description = "Normalized right edge 0.35..0.95 of ideal composition frame"),
        "boxBottom" to Schema.double(description = "Normalized bottom edge 0.35..0.95 of ideal composition frame"),
        "recommendedAspect" to Schema.enumeration(
            values = listOf("3:4", "4:5", "1:1", "9:16"),
            description = "Best aesthetic aspect ratio for this scene"
        ),
        "recommendedZoom" to Schema.double(description = "Suggested zoom multiplier between 1.0 and 2.5"),
        "recommendedEv" to Schema.double(description = "Suggested exposure compensation between -1.5 and 1.5"),
        "recommendedLook" to Schema.enumeration(
            values = FilmLook.entries.map { it.name },
            description = "Best film look preset ID for the scene mood and colors"
        ),
        "confidenceScore" to Schema.integer(description = "Composition potential score from 60 to 99")
    )
)

class AutoFrameAnalyzer {

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoFrameSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeScene(bitmap: Bitmap): Result<AutoFrameResult> {
        return try {
            val scaled = scaleDownForAnalysis(bitmap, 768)
            val promptContent = content {
                image(scaled)
                text(
                    "You are the composition director inside Framed, an editorial aesthetic camera app. " +
                        "Inspect this viewfinder image carefully. Identify the strongest subject, light direction, " +
                        "leading lines, and mood. Suggest the ideal crop framing box in normalized [0..1] coordinates " +
                        "(ensuring boxRight - boxLeft >= 0.35 and boxBottom - boxTop >= 0.35), best aspect ratio, " +
                        "subtle zoom (1.0-2.5), exposure bias EV (-1.5 to 1.5), best matching film look preset, " +
                        "a crisp directionTip telling the photographer how to move or align, and a short lightingNote."
                )
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Auto Frame returned an empty response."))
            }

            val json = JSONObject(jsonString)
            val rawLeft = json.optDouble("boxLeft", 0.14).toFloat().coerceIn(0.04f, 0.55f)
            val rawTop = json.optDouble("boxTop", 0.14).toFloat().coerceIn(0.04f, 0.55f)
            val rawRight = json.optDouble("boxRight", 0.86).toFloat().coerceIn(rawLeft + 0.30f, 0.96f)
            val rawBottom = json.optDouble("boxBottom", 0.86).toFloat().coerceIn(rawTop + 0.30f, 0.96f)

            val aspectStr = json.optString("recommendedAspect", "3:4")
            val aspect = AspectRatioOption.entries.firstOrNull { it.label == aspectStr }
                ?: AspectRatioOption.RATIO_3_4

            val lookStr = json.optString("recommendedLook", FilmLook.PORTRA_400.name)
            val look = FilmLook.entries.firstOrNull { it.name == lookStr }
                ?: FilmLook.PORTRA_400

            Result.success(
                AutoFrameResult(
                    headline = json.optString("headline", "Balanced Frame"),
                    directionTip = json.optString("directionTip", "Align subject with corner brackets"),
                    lightingNote = json.optString("lightingNote", "Soft ambient light"),
                    boxLeft = rawLeft,
                    boxTop = rawTop,
                    boxRight = rawRight,
                    boxBottom = rawBottom,
                    recommendedAspect = aspect,
                    recommendedZoom = json.optDouble("recommendedZoom", 1.15).toFloat().coerceIn(1.0f, 2.5f),
                    recommendedEv = json.optDouble("recommendedEv", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
                    recommendedLook = look,
                    confidenceScore = json.optInt("confidenceScore", 88).coerceIn(50, 99)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Auto Frame analysis timed out", e)
            Result.failure(Exception("Auto Frame timed out. Check your connection and try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Auto Frame analysis failed", e)
            Result.failure(e)
        }
    }

    private fun scaleDownForAnalysis(source: Bitmap, maxDim: Int): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= maxDim) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        val w = (source.width * scale).toInt().coerceAtLeast(1)
        val h = (source.height * scale).toInt().coerceAtLeast(1)
        return source.scale(w, h)
    }
}
