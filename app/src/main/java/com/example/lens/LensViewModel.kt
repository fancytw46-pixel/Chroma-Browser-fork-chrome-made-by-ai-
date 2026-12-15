package com.example.lens

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "LensViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_BITMAP_EDGE_PX = 1280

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

enum class LensMode(val label: String) {
    TRANSLATE("Translate"),
    TEXT("Text"),
    SEARCH("Search"),
    HOMEWORK("Homework")
}

data class LensRelatedMatch(
    val name: String,
    val subtitle: String,
    val searchQuery: String
)

data class LensAnalysisResult(
    val mode: LensMode,
    val title: String,
    val category: String,
    val summary: String,
    val extractedText: String,
    val translatedText: String,
    val detectedLanguage: String,
    val relatedMatches: List<LensRelatedMatch>,
    val searchQueries: List<String>,
    val homeworkSteps: List<String>
)

sealed interface LensUiState {
    data object Idle : LensUiState
    data object Loading : LensUiState
    data class Success(val result: LensAnalysisResult) : LensUiState
    data class Error(val message: String) : LensUiState
}

sealed interface LensFollowUpState {
    data object Idle : LensFollowUpState
    data object Loading : LensFollowUpState
    data class Streaming(val text: String) : LensFollowUpState
    data class Success(val answer: String) : LensFollowUpState
    data class Error(val message: String) : LensFollowUpState
}

class LensViewModel(application: Application) : AndroidViewModel(application) {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val lensSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Primary identified subject, object, title, or topic"),
            "category" to Schema.string(description = "Short 1-2 word category label like Product, Landmark, Plant, Animal, Food, Text, Translation, Math, or General"),
            "summary" to Schema.string(description = "Concise, helpful visual search description or direct answer"),
            "extractedText" to Schema.string(description = "Visible text extracted verbatim from the image, or empty string if none"),
            "translatedText" to Schema.string(description = "Translated text when in Translate mode or foreign text is detected, or empty string"),
            "detectedLanguage" to Schema.string(description = "Detected language name of text in the image, or Unknown"),
            "relatedMatches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Name of visual match, product, landmark, or key detail"),
                        "subtitle" to Schema.string(description = "Concise 1-line detail, context, or attribute"),
                        "searchQuery" to Schema.string(description = "Specific Google Search query for this item")
                    )
                ),
                description = "Up to 4 relevant visual matches, entities, or helpful takeaways"
            ),
            "searchQueries" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 useful Google Search queries for exploring further"
            ),
            "homeworkSteps" to Schema.array(
                items = Schema.string(),
                description = "Ordered step-by-step solution lines for Homework mode or math/study questions"
            )
        ),
        optionalProperties = listOf("extractedText", "translatedText", "detectedLanguage", "homeworkSteps")
    )

    private val sharedSystemInstruction = content {
        text(
            "You are Google Lens visual search inside Chroma Browser. " +
                "Analyze the image accurately, concisely, and helpfully according to the requested mode. " +
                "Never invent text that is not visible in the image. Always provide accurate Google Search queries."
        )
    }

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = lensSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val primaryFollowUpModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackFollowUpModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val _selectedMode = MutableStateFlow(LensMode.SEARCH)
    val selectedMode: StateFlow<LensMode> = _selectedMode.asStateFlow()

    private val _targetLanguageName = MutableStateFlow("English")
    val targetLanguageName: StateFlow<String> = _targetLanguageName.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    private val _sourceImageUrl = MutableStateFlow<String?>(null)
    val sourceImageUrl: StateFlow<String?> = _sourceImageUrl.asStateFlow()

    private val _uiState = MutableStateFlow<LensUiState>(LensUiState.Idle)
    val uiState: StateFlow<LensUiState> = _uiState.asStateFlow()

    private val _followUpState = MutableStateFlow<LensFollowUpState>(LensFollowUpState.Idle)
    val followUpState: StateFlow<LensFollowUpState> = _followUpState.asStateFlow()

    private var activeJob: Job? = null
    private var followUpJob: Job? = null

    fun selectMode(mode: LensMode) {
        if (_selectedMode.value == mode) return
        _selectedMode.value = mode
        val currentBitmap = _capturedBitmap.value
        if (currentBitmap != null) {
            analyzeBitmap(currentBitmap, mode, _sourceImageUrl.value)
        }
    }

    fun setTargetLanguage(languageName: String) {
        if (_targetLanguageName.value == languageName) return
        _targetLanguageName.value = languageName
        val currentBitmap = _capturedBitmap.value
        if (currentBitmap != null && _selectedMode.value == LensMode.TRANSLATE) {
            analyzeBitmap(currentBitmap, LensMode.TRANSLATE, _sourceImageUrl.value)
        }
    }

    fun clearCapture() {
        activeJob?.cancel()
        followUpJob?.cancel()
        _capturedBitmap.value = null
        _sourceImageUrl.value = null
        _uiState.value = LensUiState.Idle
        _followUpState.value = LensFollowUpState.Idle
    }

    fun retryAnalysis() {
        val bitmap = _capturedBitmap.value
        if (bitmap != null) {
            analyzeBitmap(bitmap, _selectedMode.value, _sourceImageUrl.value)
        } else {
            val url = _sourceImageUrl.value
            if (!url.isNullOrBlank()) {
                analyzeImageUrl(url)
            }
        }
    }

    fun analyzeCapturedBitmap(rawBitmap: Bitmap, rotationDegrees: Int = 0) {
        viewModelScope.launch {
            val prepared = withContext(Dispatchers.Default) {
                prepareBitmap(rawBitmap, rotationDegrees)
            }
            _sourceImageUrl.value = null
            _capturedBitmap.value = prepared
            analyzeBitmap(prepared, _selectedMode.value, null)
        }
    }

    fun analyzeGalleryUri(uri: Uri) {
        activeJob?.cancel()
        followUpJob?.cancel()
        _followUpState.value = LensFollowUpState.Idle
        _uiState.value = LensUiState.Loading
        activeJob = viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeUriToBitmap(uri)
                }
                if (bitmap == null) {
                    _uiState.value = LensUiState.Error("Could not read the selected image.")
                    return@launch
                }
                val prepared = withContext(Dispatchers.Default) {
                    prepareBitmap(bitmap, 0)
                }
                _sourceImageUrl.value = null
                _capturedBitmap.value = prepared
                runAnalysis(prepared, _selectedMode.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load gallery image", e)
                _uiState.value = LensUiState.Error(e.localizedMessage ?: "Failed to load image.")
            }
        }
    }

    fun analyzeImageUrl(imageUrl: String) {
        activeJob?.cancel()
        followUpJob?.cancel()
        _followUpState.value = LensFollowUpState.Idle
        _sourceImageUrl.value = imageUrl
        _capturedBitmap.value = null
        _selectedMode.value = LensMode.SEARCH
        _uiState.value = LensUiState.Loading
        activeJob = viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    downloadImageBitmap(imageUrl)
                }
                if (bitmap == null) {
                    _uiState.value = LensUiState.Error(
                        "Could not download this web image directly. You can search its URL on Google Lens below."
                    )
                    return@launch
                }
                val prepared = withContext(Dispatchers.Default) {
                    prepareBitmap(bitmap, 0)
                }
                _capturedBitmap.value = prepared
                runAnalysis(prepared, _selectedMode.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch web image for Lens", e)
                _uiState.value = LensUiState.Error(
                    e.localizedMessage ?: "Unable to load web image for visual search."
                )
            }
        }
    }

    fun askFollowUp(question: String) {
        val clean = question.trim()
        val bitmap = _capturedBitmap.value ?: return
        if (clean.isEmpty()) return

        followUpJob?.cancel()
        followUpJob = viewModelScope.launch {
            _followUpState.value = LensFollowUpState.Loading
            try {
                val prompt = content {
                    image(bitmap)
                    text(
                        "Answer this follow-up question about the image concisely in plain text: $clean"
                    )
                }
                val answer = runWithFallback(
                    primary = primaryFollowUpModel,
                    fallback = fallbackFollowUpModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _followUpState.value = LensFollowUpState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString().trim()
                }
                if (answer.isNotBlank()) {
                    _followUpState.value = LensFollowUpState.Success(answer)
                } else {
                    _followUpState.value = LensFollowUpState.Error("No answer returned. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Follow-up request timed out", e)
                _followUpState.value = LensFollowUpState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Follow-up question failed", e)
                _followUpState.value = LensFollowUpState.Error(
                    e.localizedMessage ?: "Unable to answer follow-up question."
                )
            }
        }
    }

    private fun analyzeBitmap(bitmap: Bitmap, mode: LensMode, sourceUrl: String?) {
        activeJob?.cancel()
        followUpJob?.cancel()
        _followUpState.value = LensFollowUpState.Idle
        _sourceImageUrl.value = sourceUrl
        _uiState.value = LensUiState.Loading
        activeJob = viewModelScope.launch {
            runAnalysis(bitmap, mode)
        }
    }

    private suspend fun runAnalysis(bitmap: Bitmap, mode: LensMode) {
        try {
            val modePrompt = buildModePrompt(mode, _targetLanguageName.value)
            val prompt = content {
                image(bitmap)
                text(modePrompt)
            }
            val jsonString = runWithFallback(
                primary = primaryStructuredModel,
                fallback = fallbackStructuredModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                _uiState.value = LensUiState.Error("Lens did not receive a response. Please try again.")
                return
            }

            val parsed = parseAnalysisJson(jsonString, mode)
            _uiState.value = LensUiState.Success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Lens analysis timed out after fallback attempt", e)
            _uiState.value = LensUiState.Error("Visual search timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Lens analysis failed", e)
            _uiState.value = LensUiState.Error(
                e.localizedMessage ?: "Unable to analyze image right now."
            )
        }
    }

    private fun buildModePrompt(mode: LensMode, targetLanguage: String): String = when (mode) {
        LensMode.SEARCH ->
            "Mode: Visual Search. Identify the main subject, object, product, landmark, plant, animal, dish, or scene in this image. " +
                "Provide a clear title, short category, helpful summary, any visible text, up to 4 related visual matches with Google Search queries, and 3-5 useful search queries."

        LensMode.TEXT ->
            "Mode: Text Extraction (OCR). Carefully read and transcribe all visible text in this image into extractedText preserving logical line breaks. " +
                "Set title to a brief label for the text/document, summarize what it says, detect its language, and suggest relevant search queries."

        LensMode.TRANSLATE ->
            "Mode: Translate. Read all visible text in the image into extractedText, detect its source language into detectedLanguage, " +
                "and translate the full text naturally into $targetLanguage inside translatedText. Also provide a brief summary and relevant search queries."

        LensMode.HOMEWORK ->
            "Mode: Homework Helper. Read the problem, equation, or study question shown in this image into extractedText. " +
                "Put the final answer or core topic in title, explain clearly in summary, list ordered step-by-step reasoning in homeworkSteps, " +
                "and include helpful related study search queries."
    }

    private fun parseAnalysisJson(rawJson: String, mode: LensMode): LensAnalysisResult {
        val json = JSONObject(rawJson)
        val title = json.optString("title").trim().ifBlank { "Visual search result" }
        val category = json.optString("category").trim().ifBlank { mode.label }
        val summary = json.optString("summary").trim()
        val extractedText = json.optString("extractedText").trim()
        val translatedText = json.optString("translatedText").trim()
        val detectedLanguage = json.optString("detectedLanguage").trim().ifBlank { "Unknown" }

        val relatedArr = json.optJSONArray("relatedMatches")
        val relatedMatches = buildList {
            if (relatedArr != null) {
                for (i in 0 until relatedArr.length()) {
                    val obj = relatedArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val subtitle = obj.optString("subtitle").trim()
                    val query = obj.optString("searchQuery").trim().ifBlank { name }
                    if (name.isNotBlank()) {
                        add(LensRelatedMatch(name = name, subtitle = subtitle, searchQuery = query))
                    }
                }
            }
        }

        val queriesArr = json.optJSONArray("searchQueries")
        val searchQueries = buildList {
            if (queriesArr != null) {
                for (i in 0 until queriesArr.length()) {
                    val q = queriesArr.optString(i).trim()
                    if (q.isNotBlank()) add(q)
                }
            }
        }.ifEmpty { listOf(title) }

        val stepsArr = json.optJSONArray("homeworkSteps")
        val homeworkSteps = buildList {
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val s = stepsArr.optString(i).trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }

        return LensAnalysisResult(
            mode = mode,
            title = title,
            category = category,
            summary = summary,
            extractedText = extractedText,
            translatedText = translatedText,
            detectedLanguage = detectedLanguage,
            relatedMatches = relatedMatches,
            searchQueries = searchQueries,
            homeworkSteps = homeworkSteps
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Lens model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Lens model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun decodeUriToBitmap(uri: Uri): Bitmap? {
        val resolver = getApplication<Application>().contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.isMutableRequired = false
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDim = max(info.size.width, info.size.height)
                if (maxDim > MAX_BITMAP_EDGE_PX) {
                    val scale = MAX_BITMAP_EDGE_PX.toFloat() / maxDim.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }

    private fun downloadImageBitmap(imageUrl: String): Bitmap? {
        if (imageUrl.startsWith("data:image", ignoreCase = true)) {
            val base64Part = imageUrl.substringAfter("base64,", "")
            if (base64Part.isNotBlank()) {
                val bytes = android.util.Base64.decode(base64Part, android.util.Base64.DEFAULT)
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            return null
        }
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            return null
        }
        val request = Request.Builder()
            .url(imageUrl)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            .build()
        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val bytes = response.body?.bytes() ?: return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }

    private fun prepareBitmap(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
        val rotated = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }
        val maxEdge = max(rotated.width, rotated.height)
        if (maxEdge <= MAX_BITMAP_EDGE_PX) {
            return rotated
        }
        val scale = MAX_BITMAP_EDGE_PX.toFloat() / maxEdge.toFloat()
        val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
    }
}
