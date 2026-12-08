package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {

    @Query("SELECT COUNT(*) FROM catalog_items WHERE userId = :userId")
    fun observeCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM catalog_items WHERE userId = :userId")
    suspend fun getCount(userId: String): Int

    @Query(
        """
        SELECT * FROM catalog_items
        WHERE userId = :userId
          AND (:languageFilter = 'ALL' OR languageTag = :languageFilter)
          AND (
            :query = ''
            OR normalizedName LIKE '%' || :query || '%'
            OR LOWER(code) LIKE '%' || :query || '%'
          )
        ORDER BY updatedAtMillis DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeItems(
        userId: String,
        query: String,
        languageFilter: String,
        limit: Int
    ): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items WHERE userId = :userId ORDER BY name ASC")
    suspend fun getAllForUser(userId: String): List<CatalogItemEntity>

    @Query(
        """
        SELECT * FROM catalog_items
        WHERE userId = :userId
          AND (normalizedName LIKE '%' || :query || '%' OR LOWER(code) = :query)
        ORDER BY CASE WHEN normalizedName = :query THEN 0 ELSE 1 END, LENGTH(name) ASC
        LIMIT 8
        """
    )
    suspend fun searchTopMatches(userId: String, query: String): List<CatalogItemEntity>

    @Query("SELECT * FROM catalog_items WHERE userId = :userId AND normalizedName = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(userId: String, normalizedName: String): CatalogItemEntity?

    @Query("SELECT * FROM catalog_items WHERE userId = :userId AND code != '' AND LOWER(code) = LOWER(:code) LIMIT 1")
    suspend fun findByCode(userId: String, code: String): CatalogItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: CatalogItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CatalogItemEntity>)

    @Update
    suspend fun updateItem(item: CatalogItemEntity)

    @Update
    suspend fun updateAll(items: List<CatalogItemEntity>)

    @Query("DELETE FROM catalog_items WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: Long, userId: String)

    @Query(
        """
        UPDATE catalog_items
        SET salePrice = MAX(0.0, ROUND((salePrice * (1.0 + (:percentDelta / 100.0)) + :flatDelta) * 100.0) / 100.0),
            purchasePrice = CASE
                WHEN purchasePrice IS NOT NULL AND :adjustPurchase = 1
                THEN MAX(0.0, ROUND((purchasePrice * (1.0 + (:percentDelta / 100.0)) + :flatDelta) * 100.0) / 100.0)
                ELSE purchasePrice
            END,
            updatedAtMillis = :nowMillis
        WHERE userId = :userId
        """
    )
    suspend fun adjustAllPrices(
        userId: String,
        percentDelta: Double,
        flatDelta: Double,
        adjustPurchase: Int,
        nowMillis: Long
    ): Int

    @Transaction
    suspend fun bulkUpsertWithCapacity(
        userId: String,
        incoming: List<CatalogItemEntity>,
        maxCapacity: Int = 20_000
    ): BulkImportResult {
        val existingList = getAllForUser(userId)
        val byCode = HashMap<String, CatalogItemEntity>(existingList.size)
        val byName = HashMap<String, CatalogItemEntity>(existingList.size)
        for (item in existingList) {
            if (item.code.isNotBlank()) byCode[item.code.lowercase()] = item
            byName[item.normalizedName] = item
        }

        val toUpdate = mutableListOf<CatalogItemEntity>()
        val toInsert = mutableListOf<CatalogItemEntity>()
        var remainingCapacity = (maxCapacity - existingList.size).coerceAtLeast(0)
        var skippedOverCapacity = 0

        for (candidate in incoming) {
            val match = (if (candidate.code.isNotBlank()) byCode[candidate.code.lowercase()] else null)
                ?: byName[candidate.normalizedName]
            if (match != null) {
                val updated = match.copy(
                    name = candidate.name,
                    normalizedName = candidate.normalizedName,
                    code = candidate.code.ifBlank { match.code },
                    languageTag = candidate.languageTag,
                    unit = candidate.unit.ifBlank { match.unit },
                    salePrice = candidate.salePrice,
                    purchasePrice = candidate.purchasePrice ?: match.purchasePrice,
                    updatedAtMillis = candidate.updatedAtMillis
                )
                toUpdate.add(updated)
                byName[updated.normalizedName] = updated
                if (updated.code.isNotBlank()) byCode[updated.code.lowercase()] = updated
            } else {
                if (remainingCapacity > 0) {
                    toInsert.add(candidate)
                    remainingCapacity--
                    byName[candidate.normalizedName] = candidate
                    if (candidate.code.isNotBlank()) byCode[candidate.code.lowercase()] = candidate
                } else {
                    skippedOverCapacity++
                }
            }
        }

        if (toUpdate.isNotEmpty()) {
            toUpdate.chunked(500).forEach { updateAll(it) }
        }
        if (toInsert.isNotEmpty()) {
            toInsert.chunked(500).forEach { insertAll(it) }
        }

        return BulkImportResult(
            insertedCount = toInsert.size,
            updatedCount = toUpdate.size,
            skippedCount = skippedOverCapacity
        )
    }
}

data class BulkImportResult(
    val insertedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int
)
