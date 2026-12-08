package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PartyType {
    CUSTOMER,
    SUPPLIER;

    companion object {
        fun fromRaw(raw: String?): PartyType =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class BillType {
    SALE,
    PURCHASE,
    PAYMENT_IN,
    PAYMENT_OUT;

    companion object {
        fun fromRaw(raw: String?): BillType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

enum class PaymentStatus(val stampLabel: String) {
    PAID("PAID"),
    UNPAID("UNPAID"),
    HALF_PAID("HALF PAYMENT");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID

        fun compute(totalAmount: Double, receivedAmount: Double): PaymentStatus = when {
            totalAmount <= 0.0 -> PAID
            receivedAmount >= totalAmount - 0.01 -> PAID
            receivedAmount > 0.01 -> HALF_PAID
            else -> UNPAID
        }
    }
}

enum class LanguageTag(val displayLabel: String) {
    HINDI("HINDI"),
    ENGLISH("ENGLISH"),
    HINGLISH("HINGLISH");

    companion object {
        fun fromRaw(raw: String?): LanguageTag =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
    @DocumentId val id: String = "main",
    val userId: String = "",
    val businessName: String = "My Kirana Store",
    val industry: String = "General Store (Kirana)",
    val gstin: String = "",
    val phone1: String = "",
    val phone2: String = "",
    val email: String = "",
    val address: String = "",
    val licenseNumber: String = "",
    val pincode: String = "",
    val description: String = "",
    val upiId: String = "",
    val bankAccountNumber: String = "",
    val ifsc: String = "",
    val logoUri: String = "",
    val signaturePoints: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun completionPercent(): Int {
        val fields = listOf(
            businessName.isNotBlank(),
            industry.isNotBlank(),
            gstin.isNotBlank(),
            phone1.isNotBlank(),
            phone2.isNotBlank(),
            email.isNotBlank(),
            address.isNotBlank(),
            licenseNumber.isNotBlank(),
            pincode.isNotBlank(),
            description.isNotBlank(),
            upiId.isNotBlank(),
            bankAccountNumber.isNotBlank(),
            ifsc.isNotBlank(),
            logoUri.isNotBlank(),
            signaturePoints.isNotBlank()
        )
        val filled = fields.count { it }
        return ((filled * 100f) / fields.size).toInt().coerceIn(0, 100)
    }

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "businessName" to businessName.ifBlank { "My Kirana Store" }.take(120),
        "industry" to industry.take(80),
        "gstin" to gstin.take(20),
        "phone1" to phone1.take(20),
        "phone2" to phone2.take(20),
        "email" to email.take(120),
        "address" to address.take(250),
        "licenseNumber" to licenseNumber.take(80),
        "pincode" to pincode.take(12),
        "description" to description.take(300),
        "upiId" to upiId.take(100),
        "bankAccountNumber" to bankAccountNumber.take(40),
        "ifsc" to ifsc.take(20),
        "logoUri" to logoUri.take(500),
        "signaturePoints" to signaturePoints.take(10000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "businessName" to businessName.ifBlank { "My Kirana Store" }.take(120),
        "industry" to industry.take(80),
        "gstin" to gstin.take(20),
        "phone1" to phone1.take(20),
        "phone2" to phone2.take(20),
        "email" to email.take(120),
        "address" to address.take(250),
        "licenseNumber" to licenseNumber.take(80),
        "pincode" to pincode.take(12),
        "description" to description.take(300),
        "upiId" to upiId.take(100),
        "bankAccountNumber" to bankAccountNumber.take(40),
        "ifsc" to ifsc.take(20),
        "logoUri" to logoUri.take(500),
        "signaturePoints" to signaturePoints.take(10000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Party(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val partyType: String = PartyType.CUSTOMER.name,
    val balance: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: PartyType get() = PartyType.fromRaw(partyType)
}

@Keep
@IgnoreExtraProperties
data class BillLineItem(
    val name: String = "",
    val quantity: Double = 1.0,
    val unit: String = "pcs",
    val pricePerUnit: Double = 0.0,
    val amount: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.take(160),
        "quantity" to quantity.coerceAtLeast(0.0),
        "unit" to unit.ifBlank { "pcs" }.take(24),
        "pricePerUnit" to pricePerUnit.coerceAtLeast(0.0),
        "amount" to amount.coerceAtLeast(0.0)
    )
}

@Keep
@IgnoreExtraProperties
data class Bill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: Long = 1L,
    val billType: String = BillType.SALE.name,
    val partyId: String = "",
    val partyName: String = "Cash Sale",
    val totalAmount: Double = 0.0,
    val receivedAmount: Double = 0.0,
    val balanceAmount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val items: List<BillLineItem> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: BillType get() = BillType.fromRaw(billType)
    val statusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}
