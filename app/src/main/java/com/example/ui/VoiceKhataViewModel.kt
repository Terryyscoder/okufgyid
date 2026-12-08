package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.detectLanguageTag
import com.example.data.local.BulkImportResult
import com.example.data.local.CatalogItemEntity
import com.example.data.local.ExcelCsvParser
import com.example.data.local.ParsedSpreadsheetItem
import com.example.data.local.SpreadsheetParseResult
import com.example.data.local.VoiceKhataDatabase
import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.BillType
import com.example.data.model.BusinessProfile
import com.example.data.model.Party
import com.example.data.model.PartyType
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AiImageExtractionResult
import com.example.data.repository.AiPriceSuggestion
import com.example.data.repository.AiVoiceCommandResult
import com.example.data.repository.CatalogRepository
import com.example.data.repository.KhataRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val label: String) : AiTaskState
    data class ImageItemsReady(
        val result: AiImageExtractionResult,
        val targetMode: ImageTargetMode
    ) : AiTaskState
    data class VoiceCommandReady(val result: AiVoiceCommandResult) : AiTaskState
    data class PriceCalculated(val suggestion: AiPriceSuggestion) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

enum class ImageTargetMode {
    SEPARATE_CATALOG_ITEMS,
    SCAN_BILL_TO_INVOICE
}

data class SpreadsheetImportDialogState(
    val isLoading: Boolean = false,
    val parsed: SpreadsheetParseResult? = null,
    val percentAdjustment: String = "0",
    val flatAdjustment: String = "0",
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceKhataViewModel(
    private val khataRepository: KhataRepository,
    private val catalogRepository: CatalogRepository,
    private val aiRepository: AiAssistantRepository,
    val currentUserId: String
) : ViewModel() {

    val businessProfileState: StateFlow<StreamState<BusinessProfile>> =
        khataRepository.observeBusinessProfile(currentUserId)
            .map<BusinessProfile?, StreamState<BusinessProfile>> { profile ->
                StreamState.Success(profile ?: BusinessProfile(userId = currentUserId))
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing business profile", root)
                emit(StreamState.Error(root.message ?: "Failed to load business profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamState.Loading
            )

    val partiesState: StateFlow<StreamState<List<Party>>> =
        khataRepository.observeParties(currentUserId)
            .map<List<Party>, StreamState<List<Party>>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing parties", root)
                emit(StreamState.Error(root.message ?: "Failed to load parties"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamState.Loading
            )

    val billsState: StateFlow<StreamState<List<Bill>>> =
        khataRepository.observeBills(currentUserId)
            .map<List<Bill>, StreamState<List<Bill>>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing bills", root)
                emit(StreamState.Error(root.message ?: "Failed to load bills"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamState.Loading
            )

    private val _itemSearchQuery = MutableStateFlow("")
    val itemSearchQuery: StateFlow<String> = _itemSearchQuery.asStateFlow()

    private val _itemLanguageFilter = MutableStateFlow("ALL")
    val itemLanguageFilter: StateFlow<String> = _itemLanguageFilter.asStateFlow()

    val catalogCount: StateFlow<Int> = catalogRepository.observeItemCount(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val catalogItems: StateFlow<List<CatalogItemEntity>> = combine(
        _itemSearchQuery,
        _itemLanguageFilter
    ) { query, lang -> query to lang }
        .flatMapLatest { (query, lang) ->
            catalogRepository.observeItems(currentUserId, query, lang, limit = 250)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _aiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiState: StateFlow<AiTaskState> = _aiState.asStateFlow()

    private val _spreadsheetState = MutableStateFlow<SpreadsheetImportDialogState?>(null)
    val spreadsheetState: StateFlow<SpreadsheetImportDialogState?> = _spreadsheetState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun setItemSearchQuery(q: String) {
        _itemSearchQuery.value = q
    }

    fun setItemLanguageFilter(lang: String) {
        _itemLanguageFilter.value = lang
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun resetAiState() {
        _aiState.value = AiTaskState.Idle
    }

    fun closeSpreadsheetDialog() {
        _spreadsheetState.value = null
    }

    fun saveBusinessProfile(profile: BusinessProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = khataRepository.saveBusinessProfile(profile)
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Business profile saved"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save profile"
                }
            )
        }
    }

    fun addOrUpdateParty(
        partyId: String? = null,
        name: String,
        phone: String,
        partyType: PartyType,
        balanceDeltaOrInitial: Double,
        isAbsoluteBalance: Boolean = false,
        notes: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            khataRepository.addOrUpdateParty(
                partyId = partyId,
                name = name,
                phone = phone,
                partyType = partyType,
                balanceDeltaOrInitial = balanceDeltaOrInitial,
                isAbsoluteBalance = isAbsoluteBalance,
                notes = notes
            ).fold(
                onSuccess = {
                    _snackbarMessage.value = "Party saved"
                    onDone()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save party"
                }
            )
        }
    }

    fun deleteParty(partyId: String) {
        viewModelScope.launch {
            khataRepository.deleteParty(partyId).onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to delete party"
            }
        }
    }

    fun createBill(
        billType: BillType,
        partyId: String?,
        partyName: String,
        items: List<BillLineItem>,
        totalAmount: Double,
        receivedAmount: Double,
        notes: String = "",
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val existingBills = (billsState.value as? StreamState.Success)?.data.orEmpty()
            val nextInvoiceNo = (existingBills.maxOfOrNull { it.invoiceNumber } ?: 0L) + 1L
            khataRepository.createBill(
                invoiceNumber = nextInvoiceNo,
                billType = billType,
                partyId = partyId,
                partyName = partyName,
                items = items,
                totalAmount = totalAmount,
                receivedAmount = receivedAmount,
                notes = notes
            ).fold(
                onSuccess = { billId ->
                    _snackbarMessage.value = "Invoice #$nextInvoiceNo saved"
                    onCreated(billId)
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save invoice"
                }
            )
        }
    }

    fun updateBillPayment(bill: Bill, newReceivedAmount: Double) {
        viewModelScope.launch {
            khataRepository.updateBillPayment(bill, newReceivedAmount).fold(
                onSuccess = {
                    _snackbarMessage.value = "Invoice #${bill.invoiceNumber} payment updated"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to update payment"
                }
            )
        }
    }

    fun deleteBill(bill: Bill) {
        viewModelScope.launch {
            khataRepository.deleteBill(bill).fold(
                onSuccess = { _snackbarMessage.value = "Bill deleted" },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun saveCatalogItem(
        existingId: Long? = null,
        name: String,
        code: String,
        languageTag: String?,
        unit: String,
        salePrice: Double,
        purchasePrice: Double?,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            catalogRepository.saveItem(
                userId = currentUserId,
                existingId = existingId,
                name = name,
                code = code,
                languageTag = languageTag,
                unit = unit,
                salePrice = salePrice,
                purchasePrice = purchasePrice,
                syncToCloud = true
            ).fold(
                onSuccess = {
                    _snackbarMessage.value = "Item saved"
                    onSaved()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save item"
                }
            )
        }
    }

    fun deleteCatalogItem(id: Long) {
        viewModelScope.launch {
            catalogRepository.deleteItem(currentUserId, id)
            _snackbarMessage.value = "Item removed"
        }
    }

    fun saveExtractedCatalogItems(items: List<ParsedSpreadsheetItem>) {
        viewModelScope.launch {
            val res: BulkImportResult = withContext(Dispatchers.IO) {
                catalogRepository.bulkImportFromSpreadsheet(currentUserId, items)
            }
            _aiState.value = AiTaskState.Idle
            _snackbarMessage.value = "Added ${res.insertedCount}, updated ${res.updatedCount} items"
        }
    }

    fun parseSpreadsheetFile(context: Context, uri: Uri) {
        viewModelScope.launch {
            _spreadsheetState.value = SpreadsheetImportDialogState(isLoading = true)
            try {
                val parsed = withContext(Dispatchers.IO) {
                    ExcelCsvParser.parseUri(context, uri, VoiceKhataDatabase.MAX_ITEM_CAPACITY)
                }
                if (parsed.items.isEmpty()) {
                    _spreadsheetState.value = SpreadsheetImportDialogState(
                        isLoading = false,
                        error = "No valid item rows found. Ensure columns include Name and Sale Price."
                    )
                } else {
                    _spreadsheetState.value = SpreadsheetImportDialogState(
                        isLoading = false,
                        parsed = parsed
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _spreadsheetState.value = SpreadsheetImportDialogState(
                    isLoading = false,
                    error = e.localizedMessage ?: "Failed to read Excel/CSV file."
                )
            }
        }
    }

    fun updateSpreadsheetAdjustments(percent: String, flat: String) {
        val current = _spreadsheetState.value ?: return
        _spreadsheetState.value = current.copy(percentAdjustment = percent, flatAdjustment = flat)
    }

    fun commitSpreadsheetImport() {
        val state = _spreadsheetState.value ?: return
        val parsed = state.parsed ?: return
        val pct = state.percentAdjustment.toDoubleOrNull() ?: 0.0
        val flat = state.flatAdjustment.toDoubleOrNull() ?: 0.0
        viewModelScope.launch {
            _spreadsheetState.value = state.copy(isLoading = true)
            val result = withContext(Dispatchers.IO) {
                catalogRepository.bulkImportFromSpreadsheet(
                    userId = currentUserId,
                    parsedItems = parsed.items,
                    percentAdjustment = pct,
                    flatAdjustment = flat
                )
            }
            _spreadsheetState.value = null
            val skippedNote = if (result.skippedCount > 0) " (${result.skippedCount} over 20,000 cap)" else ""
            _snackbarMessage.value =
                "Imported ${result.insertedCount} new & updated ${result.updatedCount} items$skippedNote"
        }
    }

    fun adjustAllCatalogPrices(percentDelta: Double, flatDelta: Double, adjustPurchase: Boolean) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                catalogRepository.adjustAllCatalogPrices(currentUserId, percentDelta, flatDelta, adjustPurchase)
            }
            _snackbarMessage.value = "Adjusted prices for $count items"
        }
    }

    suspend fun getAllCatalogItemsForExport(): List<CatalogItemEntity> =
        withContext(Dispatchers.IO) { catalogRepository.getAllItems(currentUserId) }

    suspend fun findCatalogMatches(query: String): List<CatalogItemEntity> =
        withContext(Dispatchers.IO) { catalogRepository.findBestMatches(currentUserId, query) }

    fun analyzeImageWithAi(context: Context, uri: Uri, mode: ImageTargetMode) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("AI is separating items from image...")
            try {
                val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, uri) }
                aiRepository.extractItemsFromImage(bitmap).fold(
                    onSuccess = { extracted ->
                        if (extracted.items.isEmpty()) {
                            _aiState.value = AiTaskState.Error("No items could be detected in this photo. Try a clearer image.")
                        } else {
                            _aiState.value = AiTaskState.ImageItemsReady(extracted, mode)
                        }
                    },
                    onFailure = { e ->
                        _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to analyze image")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Unable to read image")
            }
        }
    }

    fun parseVoiceOrTextWithAi(transcript: String) {
        if (transcript.isBlank()) return
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("AI calculating Hindi/English/Hinglish entry...")
            val hints = withContext(Dispatchers.IO) {
                val words = transcript.split(Regex("\\s+")).filter { it.length >= 3 }.take(6)
                val matches = words.flatMap { catalogRepository.findBestMatches(currentUserId, it) }
                    .distinctBy { it.id }
                    .take(15)
                if (matches.isEmpty()) "None"
                else matches.joinToString("\n") { "- ${it.name} (${it.unit}): Sale ₹${it.salePrice}" }
            }
            aiRepository.parseVoiceOrTextCommand(transcript, hints).fold(
                onSuccess = { parsed ->
                    _aiState.value = AiTaskState.VoiceCommandReady(parsed)
                },
                onFailure = { e ->
                    _aiState.value = AiTaskState.Error(e.localizedMessage ?: "AI parsing failed")
                }
            )
        }
    }

    fun calculateItemPriceWithAi(
        itemName: String,
        unit: String,
        purchasePrice: Double?,
        noteOrMargin: String
    ) {
        if (itemName.isBlank()) {
            _snackbarMessage.value = "Enter an item name first for AI calculation"
            return
        }
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("AI calculating retail price...")
            aiRepository.calculateItemPriceWithAi(itemName, unit, purchasePrice, noteOrMargin).fold(
                onSuccess = { suggestion ->
                    _aiState.value = AiTaskState.PriceCalculated(suggestion)
                },
                onFailure = { e ->
                    _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Price calculation failed")
                }
            )
        }
    }

    fun applyVoiceCommandToLedger(
        command: AiVoiceCommandResult,
        parties: List<Party>,
        onInvoiceCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (command.intent == "ADD_ITEMS") {
                val itemsToSave = command.items.map {
                    ParsedSpreadsheetItem(
                        name = it.name,
                        code = "",
                        languageTag = it.languageTag.ifBlank { detectLanguageTag(it.name) },
                        unit = it.unit,
                        salePrice = it.salePrice,
                        purchasePrice = it.purchasePrice
                    )
                }
                val res = withContext(Dispatchers.IO) {
                    catalogRepository.bulkImportFromSpreadsheet(currentUserId, itemsToSave)
                }
                _aiState.value = AiTaskState.Idle
                _snackbarMessage.value = "Added ${res.insertedCount} items to catalog"
                return@launch
            }

            val cleanParty = command.partyName.trim().ifBlank { "Cash Sale" }
            val matchedParty = parties.firstOrNull {
                it.name.equals(cleanParty, ignoreCase = true)
            }

            val billType = when (command.intent) {
                "PURCHASE" -> BillType.PURCHASE
                "PAYMENT_IN" -> BillType.PAYMENT_IN
                "PAYMENT_OUT" -> BillType.PAYMENT_OUT
                else -> BillType.SALE
            }

            var targetPartyId = matchedParty?.id
            if (targetPartyId == null && !cleanParty.equals("Cash Sale", ignoreCase = true)) {
                val pType = if (billType == BillType.PURCHASE || billType == BillType.PAYMENT_OUT) {
                    PartyType.SUPPLIER
                } else {
                    PartyType.CUSTOMER
                }
                val createdParty = khataRepository.addOrUpdateParty(
                    name = cleanParty,
                    phone = "",
                    partyType = pType,
                    balanceDeltaOrInitial = 0.0
                )
                targetPartyId = createdParty.getOrNull()
            }

            val lineItems = command.items.map {
                BillLineItem(
                    name = it.name,
                    quantity = it.quantity,
                    unit = it.unit,
                    pricePerUnit = it.salePrice,
                    amount = it.lineAmount
                )
            }
            val existingBills = (billsState.value as? StreamState.Success)?.data.orEmpty()
            val nextInv = (existingBills.maxOfOrNull { it.invoiceNumber } ?: 0L) + 1L
            val received = when (billType) {
                BillType.PAYMENT_IN, BillType.PAYMENT_OUT -> command.totalAmount
                else -> if (command.intent == "UDHAAR") 0.0 else command.receivedAmount
            }

            khataRepository.createBill(
                invoiceNumber = nextInv,
                billType = billType,
                partyId = targetPartyId,
                partyName = cleanParty,
                items = lineItems,
                totalAmount = command.totalAmount,
                receivedAmount = received,
                notes = command.summary
            ).fold(
                onSuccess = { billId ->
                    _aiState.value = AiTaskState.Idle
                    _snackbarMessage.value = "Invoice #$nextInv recorded"
                    onInvoiceCreated(billId)
                },
                onFailure = { e ->
                    _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to record transaction")
                }
            )
        }
    }

    private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalStateException("Cannot decode selected image.")
        }
    }

    private companion object {
        const val TAG = "VoiceKhataVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
