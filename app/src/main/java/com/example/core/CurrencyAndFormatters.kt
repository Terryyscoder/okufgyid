package com.example.core

import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val INR_WHOLE_FORMAT = DecimalFormat("#,##,##0")
private val INR_DECIMAL_FORMAT = DecimalFormat("#,##,##0.00")

fun formatRupees(amount: Double, showDecimalsIfWhole: Boolean = false): String {
    val clean = if (abs(amount) < 0.005) 0.0 else amount
    val isWhole = abs(clean - clean.roundToLong().toDouble()) < 0.005
    val formatted = if (!showDecimalsIfWhole && isWhole) {
        INR_WHOLE_FORMAT.format(clean.roundToLong())
    } else {
        INR_DECIMAL_FORMAT.format(clean)
    }
    return "₹$formatted"
}

fun formatNumberPlain(amount: Double, forceDecimals: Boolean = true): String {
    val clean = if (abs(amount) < 0.005) 0.0 else amount
    return if (forceDecimals) {
        String.format(Locale.US, "%.2f", clean)
    } else {
        val isWhole = abs(clean - clean.roundToLong().toDouble()) < 0.005
        if (isWhole) clean.roundToLong().toString() else String.format(Locale.US, "%.2f", clean)
    }
}

fun formatShortBillDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd MMM, yy", Locale.ENGLISH)
    return sdf.format(date)
}

fun formatInvoiceDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd-MM-yyyy, hh:mm a", Locale.ENGLISH)
    return sdf.format(date)
}

fun detectLanguageTag(text: String): String {
    val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
    if (hasDevanagari) return "HINDI"
    val hinglishHints = setOf(
        "daal", "dal", "chawal", "atta", "aata", "chole", "chana", "moong",
        "rahed", "toor", "masoor", "peeli", "kali", "kilo", "namak", "cheeni",
        "chini", "tel", "ghee", "masala", "haldi", "mirch", "dhaniya", "jeera",
        "sabzi", "aloo", "pyaz", "tamatar", "paneer", "doodh", "dahi", "chai",
        "patti", "suji", "maida", "besan", "poha", "makhana", "badam", "kaju"
    )
    val words = text.lowercase(Locale.ROOT).split(Regex("[^a-zA-Z]+")).filter { it.isNotBlank() }
    return if (words.any { it in hinglishHints }) "HINGLISH" else "ENGLISH"
}

fun amountInIndianWords(amount: Double): String {
    val rupees = amount.toLong().coerceAtLeast(0L)
    val paise = ((amount - rupees) * 100).roundToLong().coerceIn(0L, 99L)
    if (rupees == 0L && paise == 0L) return "Zero Rupees Only"
    val rupeePart = if (rupees > 0L) "${convertNumberToIndianWords(rupees)} Rupees" else ""
    val paisePart = if (paise > 0L) " and ${convertNumberToIndianWords(paise)} Paise" else ""
    return "$rupeePart$paisePart Only".trim()
}

private val ONES = arrayOf(
    "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
    "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
    "Seventeen", "Eighteen", "Nineteen"
)
private val TENS = arrayOf(
    "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
)

private fun twoDigits(n: Int): String = when {
    n == 0 -> ""
    n < 20 -> ONES[n]
    else -> "${TENS[n / 10]}${if (n % 10 != 0) " ${ONES[n % 10]}" else ""}"
}

private fun threeDigits(n: Int): String {
    val h = n / 100
    val rem = n % 100
    return buildString {
        if (h > 0) append("${ONES[h]} Hundred")
        if (rem > 0) {
            if (isNotEmpty()) append(" ")
            append(twoDigits(rem))
        }
    }
}

private fun convertNumberToIndianWords(num: Long): String {
    if (num == 0L) return "Zero"
    var n = num
    val parts = mutableListOf<String>()
    val crores = (n / 10_000_000L).toInt()
    n %= 10_000_000L
    val lakhs = (n / 100_000L).toInt()
    n %= 100_000L
    val thousands = (n / 1_000L).toInt()
    n %= 1_000L
    val remainder = n.toInt()

    if (crores > 0) parts.add("${convertNumberToIndianWords(crores.toLong())} Crore")
    if (lakhs > 0) parts.add("${twoDigits(lakhs)} Lakh")
    if (thousands > 0) parts.add("${twoDigits(thousands)} Thousand")
    if (remainder > 0) parts.add(threeDigits(remainder))
    return parts.joinToString(" ").trim()
}
