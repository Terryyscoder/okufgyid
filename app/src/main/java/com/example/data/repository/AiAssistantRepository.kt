package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.detectLanguageTag
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlin.math.max
import kotlin.math.roundToLong

private const val TAG = "AiAssistantRepo"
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

data class AiExtractedItem(
    val name: String,
    val quantity: Double,
    val unit: String,
    val salePrice: Double,
    val purchasePrice: Double?,
    val lineAmount: Double,
    val languageTag: String
)

data class AiImageExtractionResult(
    val partyName: String,
    val items: List<AiExtractedItem>,
    val totalAmount: Double
)

data class AiVoiceCommandResult(
    val intent: String, // SALE, PURCHASE, UDHAAR, PAYMENT_IN, PAYMENT_OUT, ADD_ITEMS
    val partyName: String,
    val totalAmount: Double,
    val receivedAmount: Double,
    val items: List<AiExtractedItem>,
    val summary: String
)

data class AiPriceSuggestion(
    val suggestedSalePrice: Double,
    val suggestedPurchasePrice: Double?,
    val unit: String,
    val languageTag: String,
    val explanation: String
)

class AiAssistantRepository {

    private val imageExtractionSchema = Schema.obj(
        properties = mapOf(
            "partyName" to Schema.string(description = "Detected customer or store name if visible, else empty string"),
            "totalAmount" to Schema.double(description = "Total bill amount if visible"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Item name in original Hindi, English, or Hinglish"),
                        "quantity" to Schema.double(description = "Quantity numeric value, default 1.0"),
                        "unit" to Schema.string(description = "Unit like kg, kilo, ltr, pcs, pack"),
                        "salePrice" to Schema.double(description = "Unit sale price in INR"),
                        "purchasePrice" to Schema.double(description = "Unit purchase price if shown", nullable = true),
                        "lineAmount" to Schema.double(description = "Total price for this item = quantity * salePrice"),
                        "languageTag" to Schema.enumeration(
                            values = listOf("HINDI", "ENGLISH", "HINGLISH"),
                            description = "Script/language of item name"
                        )
                    ),
                    optionalProperties = listOf("purchasePrice")
                ),
                description = "All separate items extracted from the image"
            )
        ),
        optionalProperties = listOf("partyName", "totalAmount")
    )

    private val voiceCommandSchema = Schema.obj(
        properties = mapOf(
            "intent" to Schema.enumeration(
                values = listOf("SALE", "PURCHASE", "UDHAAR", "PAYMENT_IN", "PAYMENT_OUT", "ADD_ITEMS"),
                description = "Primary business action from Hindi/English/Hinglish text"
            ),
            "partyName" to Schema.string(description = "Customer or supplier name, or Cash Sale"),
            "totalAmount" to Schema.double(description = "Total calculated amount in INR"),
            "receivedAmount" to Schema.double(description = "Amount paid/received immediately (0 for udhaar, half for partial, full for cash)"),
            "summary" to Schema.string(description = "Short confirmation summary"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Item name in Hindi, English, or Hinglish"),
                        "quantity" to Schema.double(description = "Numeric quantity"),
                        "unit" to Schema.string(description = "Unit such as kg, ltr, pcs, pack"),
                        "salePrice" to Schema.double(description = "Price per unit in INR"),
                        "purchasePrice" to Schema.double(description = "Optional purchase price", nullable = true),
                        "lineAmount" to Schema.double(description = "Auto-calculated quantity * salePrice"),
                        "languageTag" to Schema.enumeration(
                            values = listOf("HINDI", "ENGLISH", "HINGLISH"),
                            description = "Language tag"
                        )
                    ),
                    optionalProperties = listOf("purchasePrice")
                ),
                description = "Parsed line items"
            )
        ),
        optionalProperties = listOf("summary")
    )

    private val priceSuggestionSchema = Schema.obj(
        properties = mapOf(
            "suggestedSalePrice" to Schema.double(description = "Calculated retail sale price per unit in INR"),
            "suggestedPurchasePrice" to Schema.double(description = "Calculated or estimated purchase cost per unit in INR", nullable = true),
            "unit" to Schema.string(description = "Normalized unit like kg, ltr, pcs, pack"),
            "languageTag" to Schema.enumeration(
                values = listOf("HINDI", "ENGLISH", "HINGLISH"),
                description = "Detected script/language"
            ),
            "explanation" to Schema.string(description = "Brief 1-sentence calculation explanation")
        ),
        optionalProperties = listOf("suggestedPurchasePrice")
    )

    private fun buildJsonConfig(schema: Schema, level: ThinkingLevel, maxTokens: Int) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildJsonConfig(imageExtractionSchema, ThinkingLevel.LOW, 8192)
        )
    }

    private val fallbackImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildJsonConfig(imageExtractionSchema, ThinkingLevel.MINIMAL, 8192)
        )
    }

    private val primaryVoiceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildJsonConfig(voiceCommandSchema, ThinkingLevel.LOW, 4096)
        )
    }

    private val fallbackVoiceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildJsonConfig(voiceCommandSchema, ThinkingLevel.MINIMAL, 4096)
        )
    }

    private val primaryPriceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildJsonConfig(priceSuggestionSchema, ThinkingLevel.LOW, 2048)
        )
    }

    private val fallbackPriceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildJsonConfig(priceSuggestionSchema, ThinkingLevel.MINIMAL, 2048)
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun collectStreamedJson(
        model: GenerativeModel,
        promptContent: Content
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }

    private fun downscaleForUpload(source: Bitmap, maxDim: Int = 1440): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val w = (source.width * scale).toInt().coerceAtLeast(1)
        val h = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    suspend fun extractItemsFromImage(bitmap: Bitmap): Result<AiImageExtractionResult> {
        return try {
            val scaled = downscaleForUpload(bitmap)
            val prompt = content {
                image(scaled)
                text(
                    "Extract and separate EVERY individual grocery/retail item visible in this image " +
                        "(bill, handwritten parchi, rate list, or product shelf). " +
                        "Preserve names in Hindi, English, or Hinglish as written. " +
                        "Do not track stock. For each item provide quantity (default 1), unit (kg, ltr, pcs, pack), " +
                        "unit salePrice in INR, and calculate lineAmount = quantity * salePrice."
                )
            }
            val jsonStr = runWithFallback(primaryImageModel, fallbackImageModel) { model ->
                collectStreamedJson(model, prompt)
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI returned empty response for image."))
            }
            val root = JSONObject(jsonStr)
            val partyName = root.optString("partyName", "").trim()
            val arr = root.optJSONArray("items")
            val items = mutableListOf<AiExtractedItem>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val qty = obj.optDouble("quantity", 1.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
                    val unit = obj.optString("unit", "pcs").ifBlank { "pcs" }
                    val salePrice = obj.optDouble("salePrice", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
                    val purchase = if (obj.has("purchasePrice") && !obj.isNull("purchasePrice")) {
                        obj.optDouble("purchasePrice").takeIf { !it.isNaN() && it >= 0.0 }
                    } else null
                    val rawLine = obj.optDouble("lineAmount", qty * salePrice)
                    val lineAmount = if (rawLine.isNaN() || rawLine <= 0.0) {
                        round2(qty * salePrice)
                    } else {
                        round2(rawLine)
                    }
                    val lang = obj.optString("languageTag", detectLanguageTag(name))
                    items.add(
                        AiExtractedItem(
                            name = name,
                            quantity = qty,
                            unit = unit,
                            salePrice = round2(salePrice),
                            purchasePrice = purchase?.let { round2(it) },
                            lineAmount = lineAmount,
                            languageTag = lang
                        )
                    )
                }
            }
            val computedTotal = round2(items.sumOf { it.lineAmount })
            val jsonTotal = root.optDouble("totalAmount", computedTotal)
            val total = if (items.isNotEmpty()) computedTotal else if (jsonTotal.isNaN()) 0.0 else round2(jsonTotal)
            Result.success(AiImageExtractionResult(partyName, items, total))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image item extraction timed out", e)
            Result.failure(IllegalStateException("Image scan timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image item extraction failed", e)
            Result.failure(e)
        }
    }

    suspend fun parseVoiceOrTextCommand(
        transcript: String,
        catalogContext: String
    ): Result<AiVoiceCommandResult> {
        return try {
            val prompt = content {
                text(
                    """
                    You are VoiceKhata Pro AI for an Indian Kirana/Retail store. Parse this Hindi, English, or Hinglish command:
                    "$transcript"
                    
                    Matching catalog items (use their prices if not stated by user):
                    $catalogContext
                    
                    Rules:
                    - If user mentions "udhaar" / "उधार" / credit without immediate payment, set intent="UDHAAR" or "SALE" with receivedAmount=0.
                    - If user mentions "half paid" / "aadha diya" / partial payment, set receivedAmount to the paid portion.
                    - If user mentions "payment in" / "diye" / "jama kiye" (settling dues), set intent="PAYMENT_IN".
                    - If user mentions "payment out" / "diya supplier ko", set intent="PAYMENT_OUT".
                    - If user only lists items with prices to save in catalog, set intent="ADD_ITEMS".
                    - Always auto-calculate lineAmount = quantity * salePrice and totalAmount = sum of lineAmounts.
                    """.trimIndent()
                )
            }
            val jsonStr = runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
                collectStreamedJson(model, prompt)
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI returned empty response."))
            }
            val root = JSONObject(jsonStr)
            val intent = root.optString("intent", "SALE")
            val partyName = root.optString("partyName", "Cash Sale").ifBlank { "Cash Sale" }
            val arr = root.optJSONArray("items")
            val items = mutableListOf<AiExtractedItem>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val qty = obj.optDouble("quantity", 1.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
                    val unit = obj.optString("unit", "pcs").ifBlank { "pcs" }
                    val salePrice = obj.optDouble("salePrice", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
                    val purchase = if (obj.has("purchasePrice") && !obj.isNull("purchasePrice")) {
                        obj.optDouble("purchasePrice").takeIf { !it.isNaN() && it >= 0.0 }
                    } else null
                    val lineAmt = round2(qty * salePrice)
                    val lang = obj.optString("languageTag", detectLanguageTag(name))
                    items.add(AiExtractedItem(name, qty, unit, round2(salePrice), purchase?.let { round2(it) }, lineAmt, lang))
                }
            }
            val itemsSum = round2(items.sumOf { it.lineAmount })
            val rawTotal = root.optDouble("totalAmount", itemsSum)
            val total = if (items.isNotEmpty() && itemsSum > 0.0) itemsSum else if (rawTotal.isNaN()) 0.0 else round2(rawTotal)
            val rawReceived = root.optDouble("receivedAmount", if (intent == "UDHAAR") 0.0 else total)
            val received = if (rawReceived.isNaN()) 0.0 else round2(rawReceived.coerceIn(0.0, total))
            val summary = root.optString("summary", "")
            Result.success(AiVoiceCommandResult(intent, partyName, total, received, items, summary))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice AI parse timed out", e)
            Result.failure(IllegalStateException("AI assistant timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice AI parse failed", e)
            Result.failure(e)
        }
    }

    suspend fun calculateItemPriceWithAi(
        itemName: String,
        unit: String,
        purchasePrice: Double?,
        noteOrMargin: String
    ): Result<AiPriceSuggestion> {
        return try {
            val prompt = content {
                text(
                    """
                    You are an Indian Kirana & Retail Pricing AI Assistant.
                    Calculate the unit sale price (and unit purchase price if needed) in INR for:
                    Item: "$itemName"
                    Unit: "$unit"
                    Entered Purchase Price: ${purchasePrice?.toString() ?: "not specified"}
                    User Note / Bulk Cost / Margin Instruction: "$noteOrMargin"
                    
                    If the user gave a bulk sack/box cost (e.g., "50 kg katta 2400, 15% margin"), compute per-unit purchase price and per-unit retail sale price accurately.
                    If no purchase price was provided, estimate a realistic current Indian retail kirana price per unit and typical wholesale purchase cost.
                    """.trimIndent()
                )
            }
            val jsonStr = runWithFallback(primaryPriceModel, fallbackPriceModel) { model ->
                collectStreamedJson(model, prompt)
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI price calculator returned empty response."))
            }
            val root = JSONObject(jsonStr)
            val sale = round2(root.optDouble("suggestedSalePrice", 0.0).coerceAtLeast(0.0))
            val purchase = if (root.has("suggestedPurchasePrice") && !root.isNull("suggestedPurchasePrice")) {
                round2(root.optDouble("suggestedPurchasePrice").coerceAtLeast(0.0))
            } else null
            val resolvedUnit = root.optString("unit", unit.ifBlank { "pcs" }).ifBlank { "pcs" }
            val lang = root.optString("languageTag", detectLanguageTag(itemName))
            val explanation = root.optString("explanation", "Calculated using retail unit margin.")
            Result.success(AiPriceSuggestion(sale, purchase, resolvedUnit, lang, explanation))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Price calculation timed out", e)
            Result.failure(IllegalStateException("Price calculation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Price calculation failed", e)
            Result.failure(e)
        }
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
