package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.detectLanguageTag
import com.example.core.handleFirestoreError
import com.example.data.local.BulkImportResult
import com.example.data.local.CatalogDao
import com.example.data.local.CatalogItemEntity
import com.example.data.local.ParsedSpreadsheetItem
import com.example.data.local.VoiceKhataDatabase
import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.BillType
import com.example.data.model.BusinessProfile
import com.example.data.model.Party
import com.example.data.model.PartyType
import com.example.data.model.PaymentStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

class KhataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.wrapFirestoreFlow(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeBusinessProfile(userId: String): Flow<BusinessProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeBusinessProfile" }
        val docRef = db.collection("users").document(uid)
            .collection("business_profile").document("main")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BusinessProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .wrapFirestoreFlow(uid, docRef.path)
        )
    }

    suspend fun saveBusinessProfile(profile: BusinessProfile): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/business_profile/main"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("business_profile").document("main")
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(profile.toUpdateMap()).await()
            } else {
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeParties(userId: String): Flow<List<Party>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeParties" }
        val colPath = "users/$uid/parties"
        emitAll(
            db.collection("users").document(uid).collection("parties")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Party::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreFlow(uid, colPath)
        )
    }

    suspend fun addOrUpdateParty(
        partyId: String? = null,
        name: String,
        phone: String,
        partyType: PartyType,
        balanceDeltaOrInitial: Double,
        isAbsoluteBalance: Boolean = false,
        notes: String = ""
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parties"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Party name is required" }

            val colRef = db.collection("users").document(uid).collection("parties")
            if (!partyId.isNullOrBlank()) {
                val docRef = colRef.document(partyId)
                path = docRef.path
                val currentSnap = docRef.get().await()
                val currentBal = currentSnap.getDouble("balance") ?: 0.0
                val nextBal = if (isAbsoluteBalance) balanceDeltaOrInitial else currentBal + balanceDeltaOrInitial
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to phone.trim().take(20),
                        "partyType" to partyType.name,
                        "balance" to nextBal,
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(partyId)
            } else {
                val docRef = colRef.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "phone" to phone.trim().take(20),
                        "partyType" to partyType.name,
                        "balance" to balanceDeltaOrInitial,
                        "notes" to notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteParty(partyId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/parties/$partyId"
        return try {
            val uid = requireUserId()
            require(partyId.isNotBlank()) { "Party ID required" }
            val docRef = db.collection("users").document(uid).collection("parties").document(partyId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBills(userId: String): Flow<List<Bill>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeBills" }
        val colPath = "users/$uid/bills"
        emitAll(
            db.collection("users").document(uid).collection("bills")
                .orderBy("invoiceNumber", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Bill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreFlow(uid, colPath)
        )
    }

    suspend fun createBill(
        invoiceNumber: Long,
        billType: BillType,
        partyId: String?,
        partyName: String,
        items: List<BillLineItem>,
        totalAmount: Double,
        receivedAmount: Double,
        notes: String = ""
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bills"
        return try {
            val uid = requireUserId()
            val cleanParty = partyName.trim().ifBlank { "Cash Sale" }.take(100)
            val cleanTotal = ((totalAmount.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
            val cleanReceived = ((receivedAmount.coerceIn(0.0, cleanTotal)) * 100.0).roundToLong() / 100.0
            val cleanBalance = ((cleanTotal - cleanReceived).coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
            val status = PaymentStatus.compute(cleanTotal, cleanReceived)

            val docRef = db.collection("users").document(uid).collection("bills").document()
            path = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "invoiceNumber" to invoiceNumber.coerceAtLeast(1L),
                "billType" to billType.name,
                "partyName" to cleanParty,
                "totalAmount" to cleanTotal,
                "receivedAmount" to cleanReceived,
                "balanceAmount" to cleanBalance,
                "paymentStatus" to status.name,
                "items" to items.take(100).map { it.toMap() },
                "notes" to notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!partyId.isNullOrBlank()) {
                payload["partyId"] = partyId.take(128)
            }

            docRef.set(payload).await()

            // Update party udhaar balance if linked to a party and there is an unpaid balance
            if (!partyId.isNullOrBlank() && billType in listOf(BillType.SALE, BillType.PURCHASE) && cleanBalance > 0.01) {
                val partyRef = db.collection("users").document(uid).collection("parties").document(partyId)
                val snap = partyRef.get().await()
                if (snap.exists()) {
                    val prev = snap.getDouble("balance") ?: 0.0
                    partyRef.update(
                        mapOf(
                            "balance" to prev + cleanBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (!partyId.isNullOrBlank() && billType in listOf(BillType.PAYMENT_IN, BillType.PAYMENT_OUT) && cleanTotal > 0.01) {
                val partyRef = db.collection("users").document(uid).collection("parties").document(partyId)
                val snap = partyRef.get().await()
                if (snap.exists()) {
                    val prev = snap.getDouble("balance") ?: 0.0
                    partyRef.update(
                        mapOf(
                            "balance" to (prev - cleanTotal).coerceAtLeast(0.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBillPayment(
        bill: Bill,
        newReceivedAmount: Double
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bills/${bill.id}"
        return try {
            val uid = requireUserId()
            require(bill.id.isNotBlank()) { "Bill ID required" }
            val cleanTotal = bill.totalAmount.coerceAtLeast(0.0)
            val cleanReceived = ((newReceivedAmount.coerceIn(0.0, cleanTotal)) * 100.0).roundToLong() / 100.0
            val cleanBalance = ((cleanTotal - cleanReceived).coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
            val status = PaymentStatus.compute(cleanTotal, cleanReceived)

            val docRef = db.collection("users").document(uid).collection("bills").document(bill.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "receivedAmount" to cleanReceived,
                    "balanceAmount" to cleanBalance,
                    "paymentStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val balanceDelta = cleanBalance - bill.balanceAmount
            if (bill.partyId.isNotBlank() && abs(balanceDelta) > 0.01) {
                val partyRef = db.collection("users").document(uid).collection("parties").document(bill.partyId)
                val snap = partyRef.get().await()
                if (snap.exists()) {
                    val prev = snap.getDouble("balance") ?: 0.0
                    partyRef.update(
                        mapOf(
                            "balance" to (prev + balanceDelta).coerceAtLeast(0.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBill(bill: Bill): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bills/${bill.id}"
        return try {
            val uid = requireUserId()
            require(bill.id.isNotBlank()) { "Bill ID required" }
            val docRef = db.collection("users").document(uid).collection("bills").document(bill.id)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncSingleCatalogItemToCloud(
        name: String,
        code: String,
        languageTag: String,
        unit: String,
        salePrice: Double,
        purchasePrice: Double?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("items").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to name.trim().take(160),
                "code" to code.trim().take(64),
                "languageTag" to languageTag.take(16),
                "unit" to unit.ifBlank { "pcs" }.take(24),
                "salePrice" to salePrice.coerceAtLeast(0.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (purchasePrice != null && purchasePrice >= 0.0) {
                payload["purchasePrice"] = purchasePrice
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}

class CatalogRepository(
    private val dao: CatalogDao,
    private val khataRepository: KhataRepository
) {
    fun observeItemCount(userId: String): Flow<Int> = dao.observeCount(userId)

    fun observeItems(
        userId: String,
        query: String,
        languageFilter: String,
        limit: Int = 250
    ): Flow<List<CatalogItemEntity>> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        return dao.observeItems(userId, normalized, languageFilter, limit)
    }

    suspend fun getAllItems(userId: String): List<CatalogItemEntity> =
        dao.getAllForUser(userId)

    suspend fun findBestMatches(userId: String, query: String): List<CatalogItemEntity> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank()) return emptyList()
        return dao.searchTopMatches(userId, normalized)
    }

    suspend fun saveItem(
        userId: String,
        existingId: Long? = null,
        name: String,
        code: String,
        languageTag: String?,
        unit: String,
        salePrice: Double,
        purchasePrice: Double?,
        syncToCloud: Boolean = true
    ): Result<Unit> {
        return try {
            val cleanName = name.trim().take(160)
            require(cleanName.isNotEmpty()) { "Item name cannot be empty" }
            val resolvedLang = languageTag?.takeIf { it in listOf("HINDI", "ENGLISH", "HINGLISH") }
                ?: detectLanguageTag(cleanName)
            val normalized = cleanName.lowercase(Locale.ROOT)
            val entity = CatalogItemEntity(
                id = existingId ?: 0L,
                userId = userId,
                name = cleanName,
                normalizedName = normalized,
                code = code.trim().take(64),
                languageTag = resolvedLang,
                unit = unit.trim().ifBlank { "pcs" }.take(24),
                salePrice = (salePrice.coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0,
                purchasePrice = purchasePrice?.let { (it.coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0 },
                updatedAtMillis = System.currentTimeMillis()
            )

            if (existingId != null && existingId > 0L) {
                dao.updateItem(entity)
            } else {
                val existingByName = dao.findByNormalizedName(userId, normalized)
                if (existingByName != null) {
                    dao.updateItem(entity.copy(id = existingByName.id))
                } else {
                    val count = dao.getCount(userId)
                    if (count >= VoiceKhataDatabase.MAX_ITEM_CAPACITY) {
                        return Result.failure(
                            IllegalStateException("Catalog capacity limit of ${VoiceKhataDatabase.MAX_ITEM_CAPACITY} items reached.")
                        )
                    }
                    dao.insertItem(entity)
                }
            }

            if (syncToCloud) {
                khataRepository.syncSingleCatalogItemToCloud(
                    name = entity.name,
                    code = entity.code,
                    languageTag = entity.languageTag,
                    unit = entity.unit,
                    salePrice = entity.salePrice,
                    purchasePrice = entity.purchasePrice
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteItem(userId: String, id: Long) {
        dao.deleteById(id, userId)
    }

    suspend fun bulkImportFromSpreadsheet(
        userId: String,
        parsedItems: List<ParsedSpreadsheetItem>,
        percentAdjustment: Double = 0.0,
        flatAdjustment: Double = 0.0
    ): BulkImportResult {
        val now = System.currentTimeMillis()
        val entities = parsedItems.map { item ->
            val adjustedSale = ((item.salePrice * (1.0 + percentAdjustment / 100.0) + flatAdjustment)
                .coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
            CatalogItemEntity(
                userId = userId,
                name = item.name,
                normalizedName = item.name.lowercase(Locale.ROOT),
                code = item.code,
                languageTag = item.languageTag,
                unit = item.unit,
                salePrice = adjustedSale,
                purchasePrice = item.purchasePrice,
                updatedAtMillis = now
            )
        }
        return dao.bulkUpsertWithCapacity(
            userId = userId,
            incoming = entities,
            maxCapacity = VoiceKhataDatabase.MAX_ITEM_CAPACITY
        )
    }

    suspend fun adjustAllCatalogPrices(
        userId: String,
        percentDelta: Double,
        flatDelta: Double,
        adjustPurchase: Boolean
    ): Int {
        return dao.adjustAllPrices(
            userId = userId,
            percentDelta = percentDelta,
            flatDelta = flatDelta,
            adjustPurchase = if (adjustPurchase) 1 else 0,
            nowMillis = System.currentTimeMillis()
        )
    }
}
