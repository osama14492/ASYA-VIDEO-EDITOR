package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ColorGradeConfig
import com.example.data.model.TextStylePreset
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AsyaAiRepository"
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

data class AiColorSuggestion(
    val lookTitle: String,
    val rationale: String,
    val grade: ColorGradeConfig
)

data class AiCaptionLine(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val styleId: String
)

class AsyaAiRepository {

    private val colorSchema = Schema.obj(
        properties = mapOf(
            "lookTitle" to Schema.string(description = "Short Arabic title for the color look"),
            "rationale" to Schema.string(description = "Brief Arabic explanation of why these color settings fit"),
            "brightness" to Schema.double(description = "Float between -0.45 and 0.45"),
            "contrast" to Schema.double(description = "Float between -0.45 and 0.45"),
            "saturation" to Schema.double(description = "Float between -1.0 and 0.8"),
            "temperature" to Schema.double(description = "Float between -0.45 (cool) and 0.45 (warm)"),
            "vignette" to Schema.double(description = "Float between 0.0 and 0.7"),
            "sharpen" to Schema.double(description = "Float between 0.0 and 0.8")
        )
    )

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Short punchy Arabic caption or title line"),
                        "startMs" to Schema.integer(description = "Start timestamp in milliseconds"),
                        "endMs" to Schema.integer(description = "End timestamp in milliseconds"),
                        "styleId" to Schema.enumeration(
                            values = TextStylePreset.entries.map { it.id },
                            description = "Visual badge style id"
                        )
                    )
                ),
                description = "3 to 6 timed caption/title blocks"
            )
        )
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "أنت مخرج مونتاج ومصحح ألوان سينمائي محترف داخل تطبيق ASYA Video Editor Pro. " +
                        "قدّم إجابات عملية مختصرة باللغة العربية تساعد صانع المحتوى فوراً على تعديل التايم لاين، " +
                        "وتصحيح الألوان، والسرعة، والنصوص."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryColorModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, colorSchema)
    }
    private val fallbackColorModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, colorSchema)
    }

    private val primaryCaptionsModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, captionsSchema)
    }
    private val fallbackCaptionsModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, captionsSchema)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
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
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun suggestColorGrade(
        moodPrompt: String,
        frameBitmap: Bitmap?
    ): AiColorSuggestion {
        val promptContent = content {
            if (frameBitmap != null) {
                image(frameBitmap)
            }
            text(
                "اقترح إعدادات تصحيح ألوان احترافية لهذا الفيديو بناءً على الطلب التالي: \"$moodPrompt\". " +
                    "أرجع قيماً متوازنة للسطوع والتباين والتشبع وحرارة اللون والفينيت والحدة باللغة العربية."
            )
        }

        val rawJson = runWithFallback(primaryColorModel, fallbackColorModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        val obj = JSONObject(rawJson)
        return AiColorSuggestion(
            lookTitle = obj.optString("lookTitle", "تدرج ذكي"),
            rationale = obj.optString("rationale", "توازن ألوان مقترح بالذكاء الاصطناعي"),
            grade = ColorGradeConfig(
                presetId = "ai_custom",
                brightness = obj.optDouble("brightness", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
                contrast = obj.optDouble("contrast", 0.1).toFloat().coerceIn(-0.45f, 0.45f),
                saturation = obj.optDouble("saturation", 0.1).toFloat().coerceIn(-1.0f, 0.8f),
                temperature = obj.optDouble("temperature", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
                vignette = obj.optDouble("vignette", 0.15).toFloat().coerceIn(0f, 0.7f),
                sharpen = obj.optDouble("sharpen", 0.2).toFloat().coerceIn(0f, 0.8f)
            )
        )
    }

    suspend fun generateTimedCaptions(
        topic: String,
        totalDurationMs: Long
    ): List<AiCaptionLine> {
        val safeDuration = totalDurationMs.coerceAtLeast(4000L)
        val prompt = "اكتب 4 عناوين أو ترجمات قصيرة وجذابة باللغة العربية لفيديو مدته ${safeDuration / 1000} ثانية " +
            "عن الموضوع التالي: \"$topic\". وزّع startMs و endMs بالتسلسل ضمن المدة من 0 إلى $safeDuration."

        val rawJson = runWithFallback(primaryCaptionsModel, fallbackCaptionsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("lines")
        return (0 until arr.length()).map { idx ->
            val item = arr.getJSONObject(idx)
            val start = item.optLong("startMs", idx * 1500L).coerceIn(0L, safeDuration - 500L)
            val end = item.optLong("endMs", start + 1500L).coerceIn(start + 500L, safeDuration)
            AiCaptionLine(
                text = item.getString("text"),
                startMs = start,
                endMs = end,
                styleId = item.optString("styleId", TextStylePreset.NEON_GLOW.id)
            )
        }
    }

    fun streamDirectorAdvice(
        userPrompt: String,
        projectSummary: String
    ): Flow<String> = flow {
        val fullPrompt = "سياق المشروع الحالي:\n$projectSummary\n\nطلب المستخدم:\n$userPrompt"
        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    emit(acc.toString())
                }
            }
            acc.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("لم يُرجع المساعد استجابة نصية.")
        }
    }
}
